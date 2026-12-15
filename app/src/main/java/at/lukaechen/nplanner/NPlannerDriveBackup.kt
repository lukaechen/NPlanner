package at.lukaechen.nplanner

import android.accounts.Account
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Process
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.work.*
import androidx.activity.result.IntentSenderRequest
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.Scopes
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Tasks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.*
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val DRIVE_SCOPE="https://www.googleapis.com/auth/drive.appdata"
private const val BACKUP_NAME="nplanner-backup-v1.zip"
private const val PREFS="nplanner-drive-backup"
private const val KEY_ENABLED="enabled"
private const val KEY_LAST_SYNC="last_sync"
private const val KEY_LAST_ERROR="last_error"
private const val KEY_ACCOUNT="account"
private const val KEY_LEGACY_CHECKED="legacy_checked"
private const val PERIODIC_WORK="nplanner-drive-periodic-backup"
private const val DB_NAME="nplanner_room_v1.db"

// Follows the app's light/dark palette instead of fixed dark colors.
private val BackupPanel get()=NPlannerAppearance.palette.panel
private val BackupPanel2 get()=NPlannerAppearance.palette.panel2
private val BackupWhite get()=NPlannerAppearance.palette.foreground
private val BackupMuted get()=NPlannerAppearance.palette.muted
private val BackupRed get()=NPlannerAppearance.palette.accent
private val BackupBg get()=NPlannerAppearance.palette.background

data class DriveBackupState(val account:String="",val enabled:Boolean=false,val lastSync:Long=0,val error:String="")

object NPlannerDriveBackup {
    fun state(context:Context):DriveBackupState {
        val p=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        return DriveBackupState(account(context).orEmpty(),p.getBoolean(KEY_ENABLED,false),p.getLong(KEY_LAST_SYNC,0),p.getString(KEY_LAST_ERROR,"").orEmpty())
    }
    /** E-mail of the connected Google account, or null. */
    private fun account(context:Context):String?{
        val p=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        if(!p.getBoolean(KEY_LEGACY_CHECKED,false)){
            // One-time takeover of an account connected with the old Google Sign-In, so existing users stay connected.
            // shortcut: uses the deprecated GoogleSignIn once; delete these lines when play-services-auth drops it.
            @Suppress("DEPRECATION") val legacy=GoogleSignIn.getLastSignedInAccount(context)?.email
            p.edit().putBoolean(KEY_LEGACY_CHECKED,true).apply{if(!legacy.isNullOrBlank())putString(KEY_ACCOUNT,legacy)}.apply()
        }
        return p.getString(KEY_ACCOUNT,null)?.takeIf{it.isNotBlank()}
    }
    private fun authorizationRequest(email:String?)=AuthorizationRequest.builder()
        .setRequestedScopes(listOf(Scope(DRIVE_SCOPE),Scope(Scopes.EMAIL)))
        .apply{if(email!=null)setAccount(Account(email,"com.google"))}.build()
    /** Asks Google for Drive access. If the result has a resolution, the user still has to pick an account / agree. */
    suspend fun authorize(context:Context):AuthorizationResult=withContext(Dispatchers.IO){
        Tasks.await(Identity.getAuthorizationClient(context).authorize(authorizationRequest(null)))
    }
    fun resultFromIntent(context:Context,data:Intent?):AuthorizationResult=Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
    /** Stores the account that granted access; returns its e-mail. */
    suspend fun completeConnect(context:Context,result:AuthorizationResult):Result<String> = withContext(Dispatchers.IO){runCatching{
        val token=result.accessToken?:error("Kein Zugriff auf Google Drive erhalten")
        val email=JSONObject(String(request("https://www.googleapis.com/oauth2/v3/userinfo","GET",token))).optString("email")
        require(email.isNotBlank()){"Google-Konto ohne E-Mail-Adresse"}
        context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putBoolean(KEY_LEGACY_CHECKED,true).putString(KEY_ACCOUNT,email).remove(KEY_LAST_ERROR).apply()
        email
    }}
    fun setEnabled(context:Context,enabled:Boolean){
        context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putBoolean(KEY_ENABLED,enabled).apply()
        if(enabled) schedule(context) else WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK)
    }
    fun schedule(context:Context){
        val constraints=Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val request=PeriodicWorkRequestBuilder<NPlannerDriveBackupWorker>(24,TimeUnit.HOURS)
            .setConstraints(constraints).setBackoffCriteria(BackoffPolicy.EXPONENTIAL,30,TimeUnit.MINUTES).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(PERIODIC_WORK,ExistingPeriodicWorkPolicy.UPDATE,request)
    }
    fun enqueueNow(context:Context){
        val request=OneTimeWorkRequestBuilder<NPlannerDriveBackupWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        WorkManager.getInstance(context).enqueueUniqueWork("nplanner-drive-manual",ExistingWorkPolicy.REPLACE,request)
    }
    suspend fun backup(context:Context):Result<String> = withContext(Dispatchers.IO){
        runCatching{
            val token=token(context)
            val zip=createBackup(context)
            val existing=findBackup(token)
            if(existing==null) createRemote(token,zip) else updateRemote(token,existing,zip)
            zip.delete()
            context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putLong(KEY_LAST_SYNC,System.currentTimeMillis()).remove(KEY_LAST_ERROR).apply()
            "OK"
        }.onFailure{context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putString(KEY_LAST_ERROR,it.message?:it.javaClass.simpleName).apply()}
    }
    suspend fun restore(context:Context):Result<Unit> = withContext(Dispatchers.IO){runCatching{
        val token=token(context);val id=findBackup(token)?:error("Kein Backup in Google Drive gefunden")
        val response=request("https://www.googleapis.com/drive/v3/files/$id?alt=media","GET",token)
        stage(context,File(context.cacheDir,"restore-download.zip").apply{writeBytes(response)})
    }}
    /** Writes the same ZIP as the Drive backup into a file the user picked. */
    suspend fun exportTo(context:Context,uri:Uri):Result<Unit> = withContext(Dispatchers.IO){runCatching{
        val zip=createBackup(context)
        try{(context.contentResolver.openOutputStream(uri,"wt")?:error("Datei nicht beschreibbar")).use{out->zip.inputStream().use{it.copyTo(out)}}}finally{zip.delete()}
        Unit
    }}
    /** Prepares a restore from a picked file; [restart] then applies it. */
    suspend fun importFrom(context:Context,uri:Uri):Result<Unit> = withContext(Dispatchers.IO){runCatching{
        val zip=File(context.cacheDir,"restore-download.zip")
        (context.contentResolver.openInputStream(uri)?:error("Datei nicht lesbar")).use{input->zip.outputStream().use{input.copyTo(it)}}
        stage(context,zip)
    }}
    private fun stage(context:Context,zip:File){
        val target=File(context.filesDir,"nplanner-restore").apply{deleteRecursively();mkdirs()}
        unzipInto(zip,target)
        val db=File(target,DB_NAME)
        // A file that is not an NPlanner database must never replace the live one.
        require(db.isFile&&runCatching{SQLiteDatabase.openDatabase(db.path,null,SQLiteDatabase.OPEN_READONLY).use{d->d.rawQuery("SELECT 1 FROM tasks, settings LIMIT 1",null).use{};true}}.getOrDefault(false)){"Backup enthält keine gültige Datenbank"}
        File(context.filesDir,"pending-shared-prefs").deleteRecursively()
        File(target,"shared_prefs").takeIf{it.isDirectory}?.copyRecursively(File(context.filesDir,"pending-shared-prefs"),overwrite=true)
        db.copyTo(File(context.filesDir,"pending-nplanner-restore.db"),true)
        zip.delete()
    }
    fun applyPendingRestore(context:Context):Boolean{
        val pending=File(context.filesDir,"pending-nplanner-restore.db");if(!pending.exists())return false
        NPlannerStore.flush();NPlannerDatabase.closeInstance();NPlannerStore.reset()
        val target=context.getDatabasePath(DB_NAME);target.parentFile?.mkdirs();if(target.exists())target.copyTo(File(context.filesDir,"before-restore.db"),true);listOf(target,File(target.path+"-wal"),File(target.path+"-shm")).forEach{it.delete()};pending.copyTo(target,true);pending.delete()
        val pendingPrefs=File(context.filesDir,"pending-shared-prefs");if(pendingPrefs.isDirectory){val targetPrefs=File(context.applicationInfo.dataDir,"shared_prefs");targetPrefs.mkdirs();pendingPrefs.listFiles()?.forEach{it.copyTo(File(targetPrefs,it.name),true)};pendingPrefs.deleteRecursively()}
        // Restore the persisted workout lifecycle exactly as it existed in the backup.
        // active_workout present  -> running workout
        // workout object only     -> prepared workout
        // workout_session only    -> completed workout
        NPlannerStore.reset()
        return true
    }
    fun restart(context:Context){NPlannerStore.flush();val i=context.packageManager.getLaunchIntentForPackage(context.packageName)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK);if(i!=null)context.startActivity(i);Process.killProcess(Process.myPid())}
    /** Forgets the account locally (like the old signOut); the Drive grant itself stays with Google. */
    fun disconnect(context:Context,onDone:()->Unit){setEnabled(context,false);context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().clear().putBoolean(KEY_LEGACY_CHECKED,true).apply();onDone()}
    /** Blocking; call off the main thread. Works without UI as long as the user granted access before. */
    private fun token(context:Context):String{
        val email=account(context)?:error("Kein Google-Konto verbunden")
        val result=Tasks.await(Identity.getAuthorizationClient(context).authorize(authorizationRequest(email)))
        if(result.hasResolution())error("Google-Drive-Zugriff abgelaufen, bitte Konto neu verbinden")
        return result.accessToken?:error("Kein Zugriff auf Google Drive erhalten")
    }
    private fun createBackup(context:Context):File{
        // SharedPreferences.apply() updates memory immediately but writes XML asynchronously.
        // A manual backup can start before those pending writes reach disk. Force a real
        // synchronous write/remove cycle so the ZIP always sees the same durable state as NPlanner.
        val livePrefs=NPlannerStore.get(context)
        val syncKey="__backup_sync_v2__"
        check(livePrefs.edit().putLong(syncKey,System.currentTimeMillis()).commit()){"SharedPreferences konnten nicht synchronisiert werden"}
        check(livePrefs.edit().remove(syncKey).commit()){"SharedPreferences konnten nicht finalisiert werden"}
        // The query is lazy: without reading the row the checkpoint never runs and the copy misses recent changes.
        NPlannerDatabase.get(context).openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use{it.moveToFirst()}
        val out=File(context.cacheDir,BACKUP_NAME)
        ZipOutputStream(out.outputStream().buffered()).use{zip->
            zip.putNextEntry(ZipEntry("metadata.json"));zip.write(JSONObject().put("format","nplanner-backup").put("version",2).put("createdAt",System.currentTimeMillis()).put("package",context.packageName).toString().toByteArray());zip.closeEntry()
            val db=context.getDatabasePath(DB_NAME);require(db.isFile){"NPlanner-Datenbank nicht gefunden"};zip.putNextEntry(ZipEntry(DB_NAME));db.inputStream().use{it.copyTo(zip)};zip.closeEntry()
            val prefsDir=File(context.applicationInfo.dataDir,"shared_prefs");prefsDir.listFiles()?.filter{it.extension=="xml"&&it.nameWithoutExtension!=PREFS}?.forEach{f->zip.putNextEntry(ZipEntry("shared_prefs/${f.name}"));f.inputStream().use{it.copyTo(zip)};zip.closeEntry()}
        };return out
    }
    private fun findBackup(token:String):String?{val q=java.net.URLEncoder.encode("name='$BACKUP_NAME' and trashed=false","UTF-8");val json=JSONObject(String(request("https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=$q&fields=files(id,name)&pageSize=1","GET",token)));return json.optJSONArray("files")?.optJSONObject(0)?.optString("id")?.takeIf{it.isNotBlank()}}
    private fun createRemote(token:String,file:File){val boundary="nplanner-${System.currentTimeMillis()}";val meta=JSONObject().put("name",BACKUP_NAME).put("parents",org.json.JSONArray().put("appDataFolder")).toString();val body=ByteArrayOutputStream();body.write("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n--$boundary\r\nContent-Type: application/zip\r\n\r\n".toByteArray());body.write(file.readBytes());body.write("\r\n--$boundary--".toByteArray());request("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart","POST",token,body.toByteArray(),"multipart/related; boundary=$boundary")}
    private fun updateRemote(token:String,id:String,file:File){request("https://www.googleapis.com/upload/drive/v3/files/$id?uploadType=media","PATCH",token,file.readBytes(),"application/zip")}
    private fun request(url:String,method:String,token:String,body:ByteArray?=null,contentType:String?=null):ByteArray{val c=URL(url).openConnection() as HttpURLConnection;c.requestMethod=method;c.setRequestProperty("Authorization","Bearer $token");c.connectTimeout=20000;c.readTimeout=30000;if(body!=null){c.doOutput=true;c.setRequestProperty("Content-Type",contentType);c.outputStream.use{it.write(body)}};val code=c.responseCode;val bytes=(if(code in 200..299)c.inputStream else c.errorStream).use{it?.readBytes()?:byteArrayOf()};if(code !in 200..299)error("Google Drive HTTP $code: ${String(bytes).take(300)}");return bytes}
}

class NPlannerDriveBackupWorker(context:Context,params:WorkerParameters):CoroutineWorker(context,params){override suspend fun doWork():Result{val s=NPlannerDriveBackup.state(applicationContext);if(!s.enabled)return Result.success();return NPlannerDriveBackup.backup(applicationContext).fold({Result.success()},{if(runAttemptCount<4)Result.retry()else Result.failure()})}}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NPlannerDriveBackupSettings(){
    val context=LocalContext.current;val scope=rememberCoroutineScope();var state by remember{mutableStateOf(NPlannerDriveBackup.state(context))};var busy by remember{mutableStateOf(false)};var message by remember{mutableStateOf("")};var messageError by remember{mutableStateOf(false)};var confirmRestore by remember{mutableStateOf(false)}
    fun connected(r:Result<String>){r.onSuccess{state=NPlannerDriveBackup.state(context);message=npString(R.string.np_d4c095f2c5f5);messageError=false}.onFailure{message=npString(R.string.np_532b4ce76727,it.message);messageError=true};busy=false}
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()){result->
        if(result.resultCode==Activity.RESULT_OK)scope.launch{connected(runCatching{NPlannerDriveBackup.resultFromIntent(context,result.data)}.fold({NPlannerDriveBackup.completeConnect(context,it)},{Result.failure(it)}))} else busy=false
    }
    // Google shows its own account picker / consent screen only when access was not granted yet.
    val connect:()->Unit={busy=true;scope.launch{runCatching{NPlannerDriveBackup.authorize(context)}.fold({r->val pending=r.pendingIntent;if(r.hasResolution()&&pending!=null)launcher.launch(IntentSenderRequest.Builder(pending.intentSender).build()) else connected(NPlannerDriveBackup.completeConnect(context,r))},{connected(Result.failure(it))})}}
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
        Surface(color=BackupPanel,shape=NpRadius.Medium,modifier=Modifier.fillMaxWidth()){
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(8.dp).background(if(state.account.isNotBlank())BackupWhite else BackupMuted.copy(alpha=.45f),CircleShape));Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f)){Text(if(state.account.isBlank())npString(R.string.np_abbedd33723c) else state.account,color=BackupWhite,fontSize=NpType.Body);Text(npString(R.string.np_da58ce1049c6),color=BackupMuted,fontSize=NpType.Caption)}}
                if(state.account.isBlank())Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End){NpDialogButton(onClick=connect,kind=NpButtonKind.Primary,label=npString(R.string.np_e7e7c61f31fd),enabled=!busy)}
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(npString(R.string.np_e93ae2b7c3ad),color=BackupWhite,fontSize=NpType.Body);Text(npString(R.string.np_55d7ec1d936c),color=BackupMuted,fontSize=NpType.Caption)};Switch(checked=state.enabled,onCheckedChange={enabled->if(state.account.isBlank()){if(!busy)connect()}else{NPlannerDriveBackup.setEnabled(context,enabled);state=NPlannerDriveBackup.state(context)}})}
                val last=if(state.lastSync==0L)npString(R.string.np_b41d066fff41)else DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT,npLocale()).format(Date(state.lastSync));Text(npString(R.string.np_64970b3f9e69,last),color=BackupMuted,fontSize=NpType.Caption)
                // Same pills as the app's dialogs: quiet frosted for secondary actions, white for the main one.
                if(state.account.isNotBlank())FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End,verticalArrangement=Arrangement.spacedBy(8.dp)){
                    NpDialogButton(onClick={NPlannerDriveBackup.disconnect(context){state=NPlannerDriveBackup.state(context)}},kind=NpButtonKind.Quiet,label=npString(R.string.np_513198fb51e2),enabled=!busy)
                    NpDialogButton(onClick={confirmRestore=true},kind=NpButtonKind.Quiet,label=npString(R.string.np_98f492b5e015),enabled=!busy)
                    NpDialogButton(onClick={busy=true;scope.launch{val r=NPlannerDriveBackup.backup(context);message=if(r.isSuccess)npString(R.string.np_223bca3610fc)else npString(R.string.np_486674669052,r.exceptionOrNull()?.message);messageError=r.isFailure;state=NPlannerDriveBackup.state(context);busy=false}},kind=NpButtonKind.Primary,label=if(busy)npString(R.string.np_9a72c0e59159)else npString(R.string.np_1d044bbe1695),enabled=!busy)
                }
                if(message.isNotBlank())Text(message,color=if(messageError)BackupRed else BackupMuted,fontSize=NpType.Caption)
                if(state.error.isNotBlank()&&message.isBlank())Text(npString(R.string.np_5a238a13c3e7,state.error),color=BackupRed,fontSize=NpType.Caption)
            }
        }
    }
    if(confirmRestore)AlertDialog(onDismissRequest={confirmRestore=false},containerColor=BackupPanel,shape=NpRadius.Large,properties=androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth=false),modifier=Modifier.fillMaxWidth().padding(horizontal=16.dp),title={NpDialogTitle(npString(R.string.np_115d7316a0ad))},text={Text(npString(R.string.np_ad990c747244),color=BackupMuted)},confirmButton={NpDialogButton(kind=NpButtonKind.Destructive,label=npString(R.string.np_98f492b5e015),onClick={confirmRestore=false;busy=true;scope.launch{val r=NPlannerDriveBackup.restore(context);if(r.isSuccess)NPlannerDriveBackup.restart(context)else{message=npString(R.string.np_98da3ea010fd,r.exceptionOrNull()?.message);messageError=true;busy=false}}})},dismissButton={NpDialogButton(onClick={confirmRestore=false},kind=NpButtonKind.Quiet,label=npString(R.string.np_07af7cb30fca))})
}

/** Backup into a file of the user's choice; needs no Google account. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NPlannerFileBackupSettings(){
    val context=LocalContext.current;val scope=rememberCoroutineScope();var message by remember{mutableStateOf("")};var failed by remember{mutableStateOf(false)};var picked by remember{mutableStateOf<Uri?>(null)}
    fun report(r:Result<Unit>,ok:Int){failed=r.isFailure;message=if(r.isSuccess)npString(ok)else npString(R.string.np_file_backup_failed,r.exceptionOrNull()?.message)}
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")){uri->if(uri!=null)scope.launch{report(NPlannerDriveBackup.exportTo(context,uri),R.string.np_file_backup_saved)}}
    val import=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->picked=uri}
    Surface(color=BackupPanel,shape=NpRadius.Medium,modifier=Modifier.fillMaxWidth().padding(top=10.dp)){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Text(npString(R.string.np_file_backup_title),color=BackupWhite,fontSize=NpType.Body)
            Text(npString(R.string.np_file_backup_desc),color=BackupMuted,fontSize=NpType.Caption)
            FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End,verticalArrangement=Arrangement.spacedBy(8.dp)){
                NpDialogButton(onClick={import.launch(arrayOf("application/zip","application/octet-stream"))},kind=NpButtonKind.Quiet,label=npString(R.string.np_file_backup_import))
                NpDialogButton(onClick={export.launch("nplanner-backup.zip")},kind=NpButtonKind.Primary,label=npString(R.string.np_file_backup_export))
            }
            if(message.isNotBlank())Text(message,color=if(failed)BackupRed else BackupMuted,fontSize=NpType.Caption)
        }
    }
    picked?.let{uri->AlertDialog(onDismissRequest={picked=null},containerColor=BackupPanel,shape=NpRadius.Large,title={NpDialogTitle(npString(R.string.np_115d7316a0ad))},text={Text(npString(R.string.np_file_backup_confirm),color=BackupMuted)},
        confirmButton={NpDialogButton(kind=NpButtonKind.Destructive,label=npString(R.string.np_file_backup_import),onClick={picked=null;scope.launch{val r=NPlannerDriveBackup.importFrom(context,uri);if(r.isSuccess)NPlannerDriveBackup.restart(context)else report(r,R.string.np_file_backup_saved)}})},
        dismissButton={NpDialogButton(onClick={picked=null},kind=NpButtonKind.Quiet,label=npString(R.string.np_07af7cb30fca))})}
}

/** Unpacks [zip] into [target]; an entry that would land outside [target] (zip slip, "../x") aborts the restore. */
internal fun unzipInto(zip:File,target:File){
    ZipInputStream(zip.inputStream().buffered()).use{zin->var entry=zin.nextEntry;while(entry!=null){
        val out=File(target,entry.name);require(out.canonicalPath.startsWith(target.canonicalPath+File.separator)){"Ungültiger Pfad im Backup"};if(!entry.isDirectory){out.parentFile?.mkdirs();out.outputStream().use{zin.copyTo(it)}};entry=zin.nextEntry}}
}
