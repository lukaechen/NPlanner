package at.lukaechen.nplanner

import android.content.Context
import android.content.SharedPreferences
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import org.json.JSONArray
import org.json.JSONObject
import android.util.Log
import java.util.concurrent.Callable
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.Future

@Entity(tableName = "tasks")
data class DbTask(@PrimaryKey val id: String, val name: String, val kind: String, val timeMin: Int, val everyMin: Int, val fromMin: Int, val toMin: Int, val weeklyTarget: Int, val createdDate: String, val oneTimeDate: String, val archived: Boolean, val optional: Boolean, val sortOrder: Int, @androidx.room.ColumnInfo(defaultValue = "0") val timed: Boolean = false, @androidx.room.ColumnInfo(defaultValue = "") val repeatUnit: String = "", @androidx.room.ColumnInfo(defaultValue = "1") val repeatEvery: Int = 1, @androidx.room.ColumnInfo(defaultValue = "") val repeatFrom: String = "")
@Entity(tableName = "task_days", primaryKeys = ["taskId", "day"])
data class DbTaskDay(val taskId: String, val day: Int)
@Entity(tableName = "exercises")
data class DbExercise(@PrimaryKey val id: String, val name: String, val muscle: String, val primaryMuscleId: String, val secondaryJson: String, val kind: String, val description: String, val stepsJson: String, val mediaPath: String, val mediaIsVideo: Boolean, val targetWeightKg: Double, val targetReps: Int, val targetSeconds: Int)
@Entity(tableName = "workouts")
data class DbWorkout(@PrimaryKey val id: String, val name: String, val note: String, val kind: String, val durationSeconds: Int, val amrapTargetsJson: String, val targetWeightsJson: String, val sortOrder: Int)
@Entity(tableName = "workout_exercises", primaryKeys = ["workoutId", "exerciseId"])
data class DbWorkoutExercise(val workoutId: String, val exerciseId: String, val position: Int)
@Entity(tableName = "exercise_sets")
data class DbExerciseSet(@PrimaryKey val id: String, val exerciseId: String, val date: String, val weightKg: Double, val reps: Int, val seconds: Int, val workoutId: String, val distanceKm: Double, val sessionId: String)
@Entity(tableName = "task_values", primaryKeys = ["key"])
data class DbTaskValue(val key: String, val intValue: Int, val boolValue: Boolean, val stringValue: String)
@Entity(tableName = "records")
data class DbRecord(@PrimaryKey val key: String, val payload: String)
@Entity(tableName = "settings")
data class DbSetting(@PrimaryKey val key: String, val type: String, val value: String)

@Dao
interface NPlannerDao {
    @Query("SELECT * FROM tasks ORDER BY sortOrder") fun tasks(): List<DbTask>
    @Query("SELECT * FROM task_days") fun taskDays(): List<DbTaskDay>
    @Query("DELETE FROM task_days") fun clearTaskDays()
    @Query("DELETE FROM tasks") fun clearTasks()
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun putTasks(v: List<DbTask>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun putTaskDays(v: List<DbTaskDay>)
    @Transaction fun replaceTasks(t: List<DbTask>, d: List<DbTaskDay>) { clearTaskDays(); clearTasks(); if (t.isNotEmpty()) putTasks(t); if (d.isNotEmpty()) putTaskDays(d) }

    @Query("SELECT * FROM exercises ORDER BY name COLLATE NOCASE") fun exercises(): List<DbExercise>
    @Query("DELETE FROM exercises") fun clearExercises()
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun putExercises(v: List<DbExercise>)
    @Transaction fun replaceExercises(v: List<DbExercise>) { clearExercises(); if (v.isNotEmpty()) putExercises(v) }

    @Query("SELECT * FROM workouts ORDER BY sortOrder") fun workouts(): List<DbWorkout>
    @Query("SELECT * FROM workout_exercises ORDER BY position") fun workoutExercises(): List<DbWorkoutExercise>
    @Query("DELETE FROM workout_exercises") fun clearWorkoutExercises()
    @Query("DELETE FROM workouts") fun clearWorkouts()
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun putWorkouts(v: List<DbWorkout>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun putWorkoutExercises(v: List<DbWorkoutExercise>)
    @Transaction fun replaceWorkouts(w: List<DbWorkout>, x: List<DbWorkoutExercise>) { clearWorkoutExercises(); clearWorkouts(); if (w.isNotEmpty()) putWorkouts(w); if (x.isNotEmpty()) putWorkoutExercises(x) }

    @Query("SELECT * FROM exercise_sets ORDER BY date, id") fun sets(): List<DbExerciseSet>
    @Query("DELETE FROM exercise_sets") fun clearSets()
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun putSets(v: List<DbExerciseSet>)
    @Query("DELETE FROM exercise_sets WHERE id IN (:ids)") fun deleteSets(ids: List<String>)
    /** Chunked: SQLite on Android 11 and older takes at most 999 values per statement. */
    @Transaction fun updateSets(gone: List<String>, changed: List<DbExerciseSet>) { gone.chunked(500).forEach { deleteSets(it) }; if (changed.isNotEmpty()) putSets(changed) }

    @Query("SELECT * FROM task_values WHERE `key`=:key LIMIT 1") fun taskValue(key: String): DbTaskValue?
    @Query("SELECT * FROM task_values") fun taskValues(): List<DbTaskValue>
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun putTaskValue(v: DbTaskValue)
    @Query("DELETE FROM task_values WHERE `key`=:key") fun removeTaskValue(key: String)

    @Query("SELECT * FROM records WHERE `key`=:key LIMIT 1") fun record(key: String): DbRecord?
    @Query("SELECT * FROM records") fun records(): List<DbRecord>
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun putRecord(v: DbRecord)
    @Query("DELETE FROM records WHERE `key`=:key") fun removeRecord(key: String)

    @Query("SELECT * FROM settings WHERE `key`=:key LIMIT 1") fun setting(key: String): DbSetting?
    @Query("SELECT * FROM settings") fun settings(): List<DbSetting>
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun putSetting(v: DbSetting)
    @Query("DELETE FROM settings WHERE `key`=:key") fun removeSetting(key: String)

    @Query("DELETE FROM tasks") fun wipeTasks(); @Query("DELETE FROM task_days") fun wipeTaskDays()
    @Query("DELETE FROM exercises") fun wipeExercises(); @Query("DELETE FROM workouts") fun wipeWorkouts()
    @Query("DELETE FROM workout_exercises") fun wipeWorkoutExercises(); @Query("DELETE FROM exercise_sets") fun wipeSets()
    @Query("DELETE FROM task_values") fun wipeTaskValues(); @Query("DELETE FROM records") fun wipeRecords(); @Query("DELETE FROM settings") fun wipeSettings()
    @Transaction fun wipeAll() { wipeTaskDays(); wipeTasks(); wipeExercises(); wipeWorkoutExercises(); wipeWorkouts(); wipeSets(); wipeTaskValues(); wipeRecords(); wipeSettings() }
}

@Database(entities=[DbTask::class,DbTaskDay::class,DbExercise::class,DbWorkout::class,DbWorkoutExercise::class,DbExerciseSet::class,DbTaskValue::class,DbRecord::class,DbSetting::class], version=3, exportSchema=true)
abstract class NPlannerDatabase: RoomDatabase() {
    abstract fun dao(): NPlannerDao
    companion object {
        /** One-time tasks can now have a time of day. */
        private val MIGRATION_1_2=object:androidx.room.migration.Migration(1,2){
            override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){db.execSQL("ALTER TABLE tasks ADD COLUMN timed INTEGER NOT NULL DEFAULT 0")}
        }
        /** Goals can repeat every few weeks, monthly or yearly. */
        private val MIGRATION_2_3=object:androidx.room.migration.Migration(2,3){
            override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){
                db.execSQL("ALTER TABLE tasks ADD COLUMN repeatUnit TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tasks ADD COLUMN repeatEvery INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE tasks ADD COLUMN repeatFrom TEXT NOT NULL DEFAULT ''")
            }
        }
        @Volatile private var instance: NPlannerDatabase?=null
        fun get(context: Context)=instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext,NPlannerDatabase::class.java,"nplanner_room_v1.db")
                .addMigrations(MIGRATION_1_2,MIGRATION_2_3).build().also{instance=it}
        }
        fun closeInstance() = synchronized(this) { instance?.close(); instance = null }
    }
}

/** Room is the only persistent store for NPlanner user data. JSON is generated only in memory
 * to keep the established UI code compatible; large arrays are never stored as JSON blobs.
 *
 * Like Android's SharedPreferences, all rows are mirrored in memory: reads never touch Room on the
 * calling thread, and writes update the mirror at once and reach Room in order on one writer thread.
 * commit() waits for its write, apply() does not; flush() waits for everything queued so far. */
class NPlannerPreferences internal constructor(private val dao: NPlannerDao): SharedPreferences {
    private val listeners=CopyOnWriteArraySet<SharedPreferences.OnSharedPreferenceChangeListener>()
    /** In-memory copy of every table, kept in the same order Room's queries return. */
    private class Mem(dao:NPlannerDao){
        val settings=LinkedHashMap<String,DbSetting>().apply{dao.settings().forEach{put(it.key,it)}}
        val taskValues=LinkedHashMap<String,DbTaskValue>().apply{dao.taskValues().forEach{put(it.key,it)}}
        val records=LinkedHashMap<String,DbRecord>().apply{dao.records().forEach{put(it.key,it)}}
        var tasks=dao.tasks(); var taskDays=dao.taskDays(); var exercises=dao.exercises()
        var workouts=dao.workouts(); var workoutExercises=dao.workoutExercises(); var sets=dao.sets(); var setsCache:Pair<List<DbExerciseSet>,String>?=null
        fun wipe(){settings.clear();taskValues.clear();records.clear();tasks=emptyList();taskDays=emptyList();exercises=emptyList();workouts=emptyList();workoutExercises=emptyList();sets=emptyList()}
    }
    @Volatile private var loading:Future<Mem> = writer.submit(Callable{Mem(dao)})
    private val m:Mem get()=try{loading.get()}catch(e:ExecutionException){throw e.cause?:e}
    /** After a failed Room write the mirror would show changes the database does not have: rebuild it from the database.
     *  shortcut: edits made in the few ms between the failure and the rebuild are missing from the mirror until the next start, only after a failed write. */
    private fun mirrorFromDatabase(){writer.submit(Runnable{val fresh=Mem(dao);synchronized(lock){loading=java.util.concurrent.CompletableFuture.completedFuture(fresh)}})}
    private val lock=Any()
    private inline fun <T> read(block:Mem.()->T):T=synchronized(lock){m.block()}

    override fun getAll(): MutableMap<String, *> = read{ entries("").apply {
        put("rules",rulesJson());put("exercises_v1",exercisesJson());put("workouts_v1",workoutsJson());put("exercise_logs_v1",setsJson())
    }}
    /** Stored values whose key starts with [prefix]; the four JSON views of the tables are not included. */
    fun entriesWithPrefix(prefix:String):Map<String,Any?> = read{entries(prefix)}
    private fun Mem.entries(prefix:String)=mutableMapOf<String,Any>().also{out->
        settings.values.forEach { if(it.key.startsWith(prefix)) out[it.key]=decode(it) }
        taskValues.values.forEach { if(it.key.startsWith(prefix)) out[it.key]=when { it.stringValue.isNotEmpty()->it.stringValue; it.boolValue->true; else->it.intValue } }
        records.values.forEach { if(it.key.startsWith(prefix)) out[it.key]=it.payload }
    }
    private fun decode(s:DbSetting):Any=when(s.type){"b"->s.value.toBoolean();"i"->s.value.toInt();"l"->s.value.toLong();"f"->s.value.toFloat();"ss"->if(s.value.isBlank()) emptySet<String>() else s.value.split('\u001f').toSet();else->s.value}
    override fun getString(key:String,def:String?):String?=read{when(key){
        "rules" -> if (tasks.isEmpty()) def else rulesJson()
        "exercises_v1" -> if (exercises.isEmpty()) def else exercisesJson()
        "workouts_v1" -> if (workouts.isNotEmpty() || settings["workouts_initialized"]?.value == "true") workoutsJson() else def
        "exercise_logs_v1" -> if (sets.isEmpty()) def else setsJson()
        else -> records[key]?.payload ?: settings[key]?.value ?: taskValues[key]?.stringValue?.takeIf{it.isNotEmpty()} ?: def
    }}
    override fun getStringSet(key:String,def:Set<String>?):Set<String>?=read{settings[key]?.takeIf{it.type=="ss"}?.let{ if(it.value.isBlank()) mutableSetOf() else it.value.split('\u001f').toMutableSet() }?:def}
    override fun getInt(key:String,def:Int)=read{taskValues[key]?.intValue?:settings[key]?.value?.toIntOrNull()?:def}
    override fun getLong(key:String,def:Long)=read{settings[key]?.value?.toLongOrNull()?:def}
    override fun getFloat(key:String,def:Float)=read{settings[key]?.value?.toFloatOrNull()?:def}
    override fun getBoolean(key:String,def:Boolean)=read{taskValues[key]?.let{it.boolValue||it.intValue>0}?:settings[key]?.value?.toBooleanStrictOrNull()?:def}
    override fun contains(key:String)=read{when(key){
        "rules" -> tasks.isNotEmpty()
        "exercises_v1" -> exercises.isNotEmpty()
        "workouts_v1" -> workouts.isNotEmpty() || settings["workouts_initialized"]?.value == "true"
        "exercise_logs_v1" -> sets.isNotEmpty()
        else -> settings.containsKey(key) || taskValues.containsKey(key) || records.containsKey(key)
    }}
    override fun edit():SharedPreferences.Editor=EditorImpl()
    override fun registerOnSharedPreferenceChangeListener(l:SharedPreferences.OnSharedPreferenceChangeListener){listeners+=l}
    override fun unregisterOnSharedPreferenceChangeListener(l:SharedPreferences.OnSharedPreferenceChangeListener){listeners-=l}
    private fun notifyKey(k:String)=listeners.forEach{it.onSharedPreferenceChanged(this,k)}

    private inner class EditorImpl:SharedPreferences.Editor{
        private val values=linkedMapOf<String,Any?>();private var clear=false
        override fun putString(k:String,v:String?)=apply{values[k]=v}; override fun putStringSet(k:String,v:Set<String>?)=apply{values[k]=v}
        override fun putInt(k:String,v:Int)=apply{values[k]=v};override fun putLong(k:String,v:Long)=apply{values[k]=v};override fun putFloat(k:String,v:Float)=apply{values[k]=v};override fun putBoolean(k:String,v:Boolean)=apply{values[k]=v};override fun remove(k:String)=apply{values[k]=null};override fun clear()=apply{clear=true}
        override fun commit():Boolean=runCatching{applyNow().get();true}.getOrElse{Log.e(TAG,"commit failed",it);false};override fun apply(){applyNow()}
        /** Updates the mirror now and queues the same changes for Room, in call order. */
        private fun applyNow():Future<*>{
            val ops=mutableListOf<(NPlannerDao)->Unit>()
            val job=synchronized(lock){val mem=m
                if(clear){mem.wipe();ops.add{it.wipeAll()}}
                values.forEach{(k,v)->if(v==null){mem.settings.remove(k);mem.taskValues.remove(k);mem.records.remove(k);ops.add{it.removeSetting(k);it.removeTaskValue(k);it.removeRecord(k)}}else ops.add(when(k){"rules"->mem.writeRules(v.toString());"exercises_v1"->mem.writeExercises(v.toString());"workouts_v1"->mem.writeWorkouts(v.toString());"exercise_logs_v1"->mem.writeSets(v.toString());else->mem.writeValue(k,v)})}
                writer.submit(Runnable{try{ops.forEach{op->op(dao)}}catch(e:Exception){Log.e(TAG,"Room write failed",e);mirrorFromDatabase();onWriteError?.invoke();throw e}})
            }
            values.keys.forEach(::notifyKey);return job
        }
    }

    private fun Mem.writeValue(k:String,v:Any):(NPlannerDao)->Unit=when{ k.startsWith("done:")||k.startsWith("cnt:")||k.startsWith("wk:")||k.startsWith("wk_cnt:")||k.startsWith("one_time_done_date:")->DbTaskValue(k,(v as? Number)?.toInt()?:0,v as? Boolean?:false,v as? String?:"").let{row->taskValues[k]=row;{d:NPlannerDao->d.putTaskValue(row)}}; k.startsWith("snap:")||k.startsWith("workout_session:")||k.startsWith("amrap_session:")||k.startsWith("workout_template:")||k.startsWith("journal:")->DbRecord(k,v.toString()).let{row->records[k]=row;{d:NPlannerDao->d.putRecord(row)}};else->{val (t,x)=when(v){is Boolean->"b" to v.toString();is Int->"i" to v.toString();is Long->"l" to v.toString();is Float->"f" to v.toString();is Set<*>->"ss" to v.joinToString("\u001f");else->"s" to v.toString()};DbSetting(k,t,x).let{row->settings[k]=row;{d:NPlannerDao->d.putSetting(row)}}}}

    private fun Mem.writeRules(raw:String):(NPlannerDao)->Unit{val a=runCatching{JSONArray(raw)}.getOrElse{JSONArray()};val t=mutableListOf<DbTask>();val d=mutableListOf<DbTaskDay>();for(i in 0 until a.length()){val o=a.optJSONObject(i)?:continue;val id=o.optString("id");if(id.isBlank())continue;t+=DbTask(id,o.optString("name"),o.optString("kind","ALLDAY"),o.optInt("time",480),o.optInt("every",120),o.optInt("from",480),o.optInt("to",1200),o.optInt("weeklyTarget",1),o.optString("createdDate"),o.optString("oneTimeDate"),o.optBoolean("archived"),o.optBoolean("optional"),i,o.optBoolean("timed"),o.optString("repeatUnit"),o.optInt("repeatEvery",1),o.optString("repeatFrom"));val x=o.optJSONArray("days")?:JSONArray();for(j in 0 until x.length())x.optInt(j).takeIf{it in 1..7}?.let{d+=DbTaskDay(id,it)}}
        tasks=t.replaced{it.id}.sortedBy{it.sortOrder};taskDays=d.replaced{it.taskId to it.day};return{it.replaceTasks(t,d)}}
    private fun Mem.rulesJson():String{val days=taskDays.groupBy{it.taskId};return JSONArray().also{a->tasks.forEach{r->a.put(JSONObject().put("id",r.id).put("name",r.name).put("days",JSONArray(days[r.id].orEmpty().map{it.day})).put("kind",r.kind).put("time",r.timeMin).put("every",r.everyMin).put("from",r.fromMin).put("to",r.toMin).put("weeklyTarget",r.weeklyTarget).put("createdDate",r.createdDate).put("oneTimeDate",r.oneTimeDate).put("archived",r.archived).put("optional",r.optional).put("timed",r.timed).put("repeatUnit",r.repeatUnit).put("repeatEvery",r.repeatEvery).put("repeatFrom",r.repeatFrom))}}.toString()}
    private fun Mem.writeExercises(raw:String):(NPlannerDao)->Unit{val a=runCatching{JSONArray(raw)}.getOrElse{JSONArray()};val v=(0 until a.length()).mapNotNull{i->val o=a.optJSONObject(i)?:return@mapNotNull null;val id=o.optString("id");if(id.isBlank())null else DbExercise(id,o.optString("name"),o.optString("muscle"),o.optString("primaryMuscleId"),(o.optJSONArray("secondaryMuscleIds")?:JSONArray()).toString(),o.optString("kind","WEIGHT"),o.optString("description"),(o.optJSONArray("steps")?:JSONArray()).toString(),o.optString("mediaPath"),o.optBoolean("mediaIsVideo"),o.optDouble("targetWeightKg").sqlReal(),o.optInt("targetReps"),o.optInt("targetSeconds"))}
        exercises=v.replaced{it.id}.sortedWith{x,y->sqlNoCase(x.name,y.name)};return{it.replaceExercises(v)}}
    private fun Mem.exercisesJson()=JSONArray().also{a->exercises.forEach{e->a.put(JSONObject().put("id",e.id).put("name",e.name).put("muscle",e.muscle).put("primaryMuscleId",e.primaryMuscleId).put("secondaryMuscleIds",JSONArray(e.secondaryJson)).put("kind",e.kind).put("description",e.description).put("steps",JSONArray(e.stepsJson)).put("mediaPath",e.mediaPath).put("mediaIsVideo",e.mediaIsVideo).put("targetWeightKg",e.targetWeightKg).put("targetReps",e.targetReps).put("targetSeconds",e.targetSeconds))}}.toString()
    private fun Mem.writeWorkouts(raw:String):(NPlannerDao)->Unit{val a=runCatching{JSONArray(raw)}.getOrElse{JSONArray()};val w=mutableListOf<DbWorkout>();val x=mutableListOf<DbWorkoutExercise>();for(i in 0 until a.length()){val o=a.optJSONObject(i)?:continue;val id=o.optString("id");if(id.isBlank())continue;w+=DbWorkout(id,o.optString("name"),o.optString("note"),o.optString("kind","CLASSIC"),o.optInt("durationSeconds"),(o.optJSONObject("amrapTargets")?:JSONObject()).toString(),(o.optJSONObject("targetWeights")?:JSONObject()).toString(),i);val ids=o.optJSONArray("exerciseIds")?:JSONArray();for(j in 0 until ids.length())x+=DbWorkoutExercise(id,ids.optString(j),j)}
        val flag=DbSetting("workouts_initialized","b","true");workouts=w.replaced{it.id}.sortedBy{it.sortOrder};workoutExercises=x.replaced{it.workoutId to it.exerciseId}.sortedBy{it.position};settings[flag.key]=flag;return{it.replaceWorkouts(w,x);it.putSetting(flag)}}
    private fun Mem.workoutsJson():String{val links=workoutExercises.groupBy{it.workoutId};return JSONArray().also{a->workouts.forEach{w->a.put(JSONObject().put("id",w.id).put("name",w.name).put("note",w.note).put("exerciseIds",JSONArray(links[w.id].orEmpty().sortedBy{it.position}.map{it.exerciseId})).put("kind",w.kind).put("durationSeconds",w.durationSeconds).put("amrapTargets",JSONObject(w.amrapTargetsJson)).put("targetWeights",JSONObject(w.targetWeightsJson)))}}.toString()}
    private fun Mem.writeSets(raw:String):(NPlannerDao)->Unit{val a=runCatching{JSONArray(raw)}.getOrElse{JSONArray()};val v=(0 until a.length()).mapNotNull{i->val o=a.optJSONObject(i)?:return@mapNotNull null;val id=o.optString("id");if(id.isBlank())null else DbExerciseSet(id,o.optString("exerciseId"),o.optString("date"),o.optDouble("weightKg").sqlReal(),o.optInt("reps"),o.optInt("seconds"),o.optString("workoutId"),o.optDouble("distanceKm").sqlReal(),o.optString("sessionId"))}
        // Writes only the difference: a new set is one row, not the whole history.
        // shortcut: a failed write is no longer repaired by the next full rewrite; reload the mirror if that ever shows up.
        val before=sets.associateBy{it.id};sets=v.replaced{it.id}.sortedWith(compareBy<DbExerciseSet>{it.date}.thenBy{it.id})
        val kept=sets.mapTo(HashSet()){it.id};val gone=before.keys.filter{it !in kept};val changed=sets.filter{before[it.id]!=it};return{it.updateSets(gone,changed)}}
    /** The set list is replaced, never edited in place, so the same list instance means the same JSON. */
    private fun Mem.setsJson():String{
        setsCache?.let{ if(it.first===sets) return it.second }
        return buildSetsJson().also{ setsCache=sets to it }
    }
    private fun Mem.buildSetsJson()=JSONArray().also{a->sets.forEach{s->a.put(JSONObject().put("id",s.id).put("exerciseId",s.exerciseId).put("date",s.date).put("weightKg",s.weightKg).put("reps",s.reps).put("seconds",s.seconds).put("workoutId",s.workoutId).put("distanceKm",s.distanceKm).put("sessionId",s.sessionId))}}.toString()

    companion object{
        private const val TAG="NPlannerPreferences"
        /** One thread for every Room access of the facade, so writes land in call order. */
        private val writer=Executors.newSingleThreadExecutor{r->Thread(r,"nplanner-room").apply{isDaemon=true}}
        /** Called on the writer thread when a change could not be saved; the UI shows a message. */
        @Volatile var onWriteError:(()->Unit)?=null
        @Volatile private var instance:NPlannerPreferences?=null
        fun get(context:Context)=instance?:synchronized(this){instance?:NPlannerPreferences(NPlannerDatabase.get(context).dao()).also{instance=it}}
        fun reset() = synchronized(this) { instance = null }
        /** Blocks until every write queued so far has reached Room. */
        fun flush(){writer.submit(Runnable{}).get()}
    }
}

/** Mirrors OnConflictStrategy.REPLACE: a later row with the same key replaces the earlier one and moves to the end. */
private inline fun <T,K> List<T>.replaced(key:(T)->K):List<T> {val m=LinkedHashMap<K,T>();forEach{val k=key(it);m.remove(k);m[k]=it};return m.values.toList()}
/** SQLite stores NaN as NULL, which Room reads back as 0.0. */
private fun Double.sqlReal()=if(isNaN()) 0.0 else this
/** SQLite COLLATE NOCASE: only ASCII A-Z fold, everything else compares by code point. */
private fun sqlNoCase(a:String,b:String):Int{
    var i=0;var j=0
    while(i<a.length&&j<b.length){var x=a.codePointAt(i);var y=b.codePointAt(j);if(x in 65..90)x+=32;if(y in 65..90)y+=32;if(x!=y)return x.compareTo(y);i+=Character.charCount(x);j+=Character.charCount(y)}
    return (a.length-i).compareTo(b.length-j)
}

/** Like getAll() filtered by key, but cheap: NPlanner's getAll() serializes the whole database. */
internal fun SharedPreferences.withPrefix(prefix:String):Map<String,Any?> =
    if(this is NPlannerPreferences) entriesWithPrefix(prefix) else all.filterKeys{it.startsWith(prefix)}

object NPlannerStore {
    fun get(context:Context):SharedPreferences=NPlannerPreferences.get(context)
    fun reset()=NPlannerPreferences.reset()
    fun flush()=NPlannerPreferences.flush()
}
