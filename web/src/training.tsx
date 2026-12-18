import { useEffect, useMemo, useState } from "preact/hooks";
import type { Ctx } from "./app.tsx";
import { dateText } from "./format.ts";
import { getLang, t } from "./i18n.ts";
import { tickFeedback } from "./feedback.ts";
import {
  EXERCISE_KINDS, MUSCLE_EN, MUSCLE_GROUPS, NPEF_FORMAT_ID, bestRecord, exerciseSummary, fmtKg, logSummary, newExercise, newWorkout,
  parseNpef, progressPoints, suggestWorkoutName, type Exercise, type ExerciseKind, type ExerciseLog, type Workout,
} from "./training-model.ts";
import {
  endSession, loadExercises, loadLogs, loadSession, loadWorkouts, saveExercises, saveLogs, saveWorkouts, setRestDeadline, startSession,
} from "./training-data.ts";

const kindLabel = (k: ExerciseKind) => t(`k${k}` as "kWEIGHT");
const muscleLabel = (m: string) => (getLang() === "en" ? MUSCLE_EN[m] ?? m : m);
const mmss = (ms: number) => { const s = Math.max(0, Math.floor(ms / 1000)); return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, "0")}`; };
const uuid = () => crypto.randomUUID();
const AI_PROMPT = `Erstelle für meine Fitness-App NPlanner eine oder mehrere Übungen im JSON-Format "${NPEF_FORMAT_ID}".
Antworte ausschließlich mit einem gültigen JSON-Codeblock.
"kind": WEIGHT (Zusatzgewicht: targetWeightKg + targetReps), BODYWEIGHT (targetReps), TIMED (targetSeconds, optional targetReps), CARDIO (targetSeconds), AMRAP (targetSeconds + targetReps).
Schema: {"format":"${NPEF_FORMAT_ID}","exercises":[{"name":"","muscle":"Brust","kind":"WEIGHT","description":"","steps":["",""],"targetWeightKg":60,"targetReps":8,"targetSeconds":0}]}
Übung(en): [HIER ÜBUNGSNAME(N) EINFÜGEN]`;

function Sheet({ children, onClose }: { children: preact.ComponentChildren; onClose: () => void }) {
  return <div class="sheet-bg" onClick={(e) => e.target === e.currentTarget && onClose()}><div class="sheet">{children}</div></div>;
}
function NumField({ label, value, onChange, step = 1, min = 0 }: { label: string; value: number; onChange: (n: number) => void; step?: number; min?: number }) {
  return <label class="field"><span>{label}</span><input type="number" inputMode="decimal" min={min} step={step} value={value}
    onInput={(e) => onChange(Math.max(min, parseFloat(e.currentTarget.value.replace(",", ".")) || 0))} /></label>;
}

// ---------- exercises ----------

function ExerciseEditor({ ctx, initial, onClose }: { ctx: Ctx; initial: Exercise | null; onClose: () => void }) {
  const [e, setE] = useState<Exercise>(() => initial ?? newExercise({ id: uuid(), name: "" }));
  const [steps, setSteps] = useState((initial?.steps ?? []).join("\n"));
  const [err, setErr] = useState("");
  const set = (p: Partial<Exercise>) => setE({ ...e, ...p });
  const groups = MUSCLE_GROUPS.includes(e.muscle as never) ? [...MUSCLE_GROUPS] : [...MUSCLE_GROUPS, e.muscle];
  const save = () => {
    if (!e.name.trim()) return setErr(t("exNameRequired"));
    const next = { ...e, name: e.name.trim(), steps: steps.split("\n").map((s) => s.trim()).filter(Boolean),
      targetReps: Math.max(1, Math.round(e.targetReps)), targetSeconds: Math.max(1, Math.round(e.targetSeconds)) };
    const all = loadExercises(ctx.prefs);
    saveExercises(ctx.prefs, initial ? all.map((x) => (x.id === e.id ? next : x)) : [...all, next]);
    ctx.refresh(); onClose();
  };
  const remove = () => {
    if (!confirm(t("confirmDeleteExercise", e.name))) return;
    saveExercises(ctx.prefs, loadExercises(ctx.prefs).filter((x) => x.id !== e.id));
    saveWorkouts(ctx.prefs, loadWorkouts(ctx.prefs).map((w) => ({ ...w, exerciseIds: w.exerciseIds.filter((id) => id !== e.id) })));
    ctx.refresh(); onClose();
  };
  const k = e.kind;
  return (
    <Sheet onClose={onClose}>
      <div class="eyebrow">{initial ? t("editExercise") : t("newExerciseEyebrow")}</div>
      <label class="field"><span>{t("exName")}</span><input type="text" value={e.name} maxLength={60} onInput={(ev) => set({ name: ev.currentTarget.value })} /></label>
      <div class="field"><span>{t("exKind")}</span><div class="seg" style="flex-wrap:wrap;border-radius:var(--r-m)">
        {EXERCISE_KINDS.map((x) => <button key={x} aria-pressed={k === x} onClick={() => set({ kind: x })}>{kindLabel(x)}</button>)}</div></div>
      <label class="field"><span>{t("muscle")}</span>
        <select value={e.muscle} onChange={(ev) => set({ muscle: ev.currentTarget.value })}>{groups.map((m) => <option key={m} value={m}>{muscleLabel(m)}</option>)}</select></label>
      {k === "WEIGHT" && <NumField label={t("kgLabel")} value={e.targetWeightKg} step={0.5} onChange={(n) => set({ targetWeightKg: n })} />}
      {(k === "WEIGHT" || k === "BODYWEIGHT" || k === "TIMED" || k === "AMRAP") && <NumField label={t("repsLabel")} value={e.targetReps} min={1} onChange={(n) => set({ targetReps: n })} />}
      {(k === "TIMED") && <NumField label={t("secondsLabel")} value={e.targetSeconds} min={1} onChange={(n) => set({ targetSeconds: n })} />}
      {(k === "CARDIO" || k === "AMRAP") && <NumField label={t("minutesLabel")} value={Math.round(e.targetSeconds / 60)} min={1} onChange={(n) => set({ targetSeconds: n * 60 })} />}
      <label class="field"><span>{t("description")}</span><input type="text" value={e.description} maxLength={400} onInput={(ev) => set({ description: ev.currentTarget.value })} /></label>
      <label class="field"><span>{t("stepsLabel")}</span>
        <textarea rows={4} value={steps} onInput={(ev) => setSteps(ev.currentTarget.value)} /></label>
      {err && <p class="err">{err}</p>}
      <div class="btns">
        <button class="btn primary" onClick={save}>{t("save")}</button>
        <button class="btn" onClick={onClose}>{t("cancel")}</button>
        {initial && <button class="btn danger" onClick={remove}>{t("del")}</button>}
      </div>
    </Sheet>
  );
}

function ImportSheet({ ctx, onClose }: { ctx: Ctx; onClose: () => void }) {
  const [text, setText] = useState("");
  const [msg, setMsg] = useState("");
  const run = () => {
    try {
      const list = parseNpef(text, uuid);
      saveExercises(ctx.prefs, [...loadExercises(ctx.prefs), ...list]);
      ctx.refresh(); alert(t("imported", list.length)); onClose();
    } catch (e) { setMsg(e instanceof Error ? e.message : String(e)); }
  };
  const copy = async () => { try { await navigator.clipboard.writeText(AI_PROMPT); setMsg(t("promptCopied")); } catch { setText(AI_PROMPT); } };
  return (
    <Sheet onClose={onClose}>
      <div class="eyebrow">{t("importAi")}</div>
      <div class="btns"><button class="btn" onClick={copy}>{t("copyPrompt")}</button></div>
      <label class="field"><span>{t("pasteJson")}</span><textarea rows={8} value={text} onInput={(e) => setText(e.currentTarget.value)} /></label>
      {msg && <p class="hint">{msg}</p>}
      <div class="btns"><button class="btn primary" onClick={run} disabled={!text.trim()}>{t("doImport")}</button><button class="btn" onClick={onClose}>{t("cancel")}</button></div>
    </Sheet>
  );
}

function ExercisesPane({ ctx }: { ctx: Ctx }) {
  const exercises = loadExercises(ctx.prefs);
  const [q, setQ] = useState("");
  const [kind, setKind] = useState<ExerciseKind | "">("");
  const [edit, setEdit] = useState<Exercise | "new" | null>(null);
  const [imp, setImp] = useState(false);
  const collator = new Intl.Collator(getLang());
  const shown = exercises.filter((e) => (!kind || e.kind === kind) && e.name.toLowerCase().includes(q.toLowerCase()))
    .sort((a, b) => EXERCISE_KINDS.indexOf(a.kind) - EXERCISE_KINDS.indexOf(b.kind) || collator.compare(a.name, b.name));
  return (
    <>
      <input type="text" placeholder={t("search")} value={q} onInput={(e) => setQ(e.currentTarget.value)} style="margin-bottom:10px" />
      <div class="seg" style="margin-bottom:12px;overflow-x:auto">
        {([["", t("allKinds")], ...EXERCISE_KINDS.map((k) => [k, kindLabel(k)])] as [string, string][]).map(([k, label]) =>
          <button key={k} aria-pressed={kind === k} onClick={() => setKind(k as ExerciseKind | "")} style="white-space:nowrap;padding:9px 12px">{label}</button>)}
      </div>
      {shown.length > 0 ? <div class="card">{shown.map((e) => (
        <button key={e.id} class="row" onClick={() => setEdit(e)}>
          <span class="grow"><div class="title">{e.name}</div><div class="meta">{kindLabel(e.kind)} · {muscleLabel(e.muscle)} · {exerciseSummary(e)}</div></span>
        </button>))}</div> : <p class="hint">{t("noExercises")}</p>}
      <div class="btns"><button class="btn primary" onClick={() => setEdit("new")}>{t("newExercise")}</button><button class="btn" onClick={() => setImp(true)}>{t("importAi")}</button></div>
      {edit && <ExerciseEditor ctx={ctx} initial={edit === "new" ? null : edit} onClose={() => setEdit(null)} />}
      {imp && <ImportSheet ctx={ctx} onClose={() => setImp(false)} />}
    </>
  );
}

// ---------- workouts ----------

function WorkoutEditor({ ctx, initial, onClose }: { ctx: Ctx; initial: Workout | null; onClose: () => void }) {
  const exercises = loadExercises(ctx.prefs);
  const [w, setW] = useState<Workout>(() => initial ?? newWorkout({
    id: uuid(), name: suggestWorkoutName(loadWorkouts(ctx.prefs), new Date(), t("weekdaysLong") as unknown as string[], t("dayParts") as unknown as [string, string, string, string, string]),
  }));
  const byId = new Map(exercises.map((e) => [e.id, e]));
  const free = exercises.filter((e) => !w.exerciseIds.includes(e.id));
  const move = (i: number, d: number) => {
    const ids = [...w.exerciseIds]; const j = i + d;
    if (j < 0 || j >= ids.length) return;
    [ids[i], ids[j]] = [ids[j], ids[i]]; setW({ ...w, exerciseIds: ids });
  };
  const save = () => {
    if (!w.name.trim()) return;
    const next = { ...w, name: w.name.trim() };
    const all = loadWorkouts(ctx.prefs);
    saveWorkouts(ctx.prefs, initial ? all.map((x) => (x.id === w.id ? next : x)) : [...all, next]);
    ctx.refresh(); onClose();
  };
  const remove = () => { if (confirm(t("confirmDeleteExercise", w.name))) { saveWorkouts(ctx.prefs, loadWorkouts(ctx.prefs).filter((x) => x.id !== w.id)); ctx.refresh(); onClose(); } };
  return (
    <Sheet onClose={onClose}>
      <div class="eyebrow">{initial ? t("editWorkout") : t("newWorkoutEyebrow")}</div>
      <label class="field"><span>{t("name")}</span><input type="text" value={w.name} maxLength={60} onInput={(e) => setW({ ...w, name: e.currentTarget.value })} /></label>
      <label class="field"><span>{t("noteLabel")}</span><input type="text" value={w.note} onInput={(e) => setW({ ...w, note: e.currentTarget.value })} /></label>
      <div class="label">{t("workoutExercises")}</div>
      {w.exerciseIds.length > 0 && <div class="card">{w.exerciseIds.map((id, i) => (
        <div class="row" key={id}>
          <span class="grow"><div class="title">{byId.get(id)?.name ?? "?"}</div></span>
          <button class="chip" aria-label={t("moveUp")} onClick={() => move(i, -1)}>↑</button>
          <button class="chip" aria-label={t("moveDown")} onClick={() => move(i, 1)}>↓</button>
          <button class="chip" aria-label={t("del")} onClick={() => setW({ ...w, exerciseIds: w.exerciseIds.filter((x) => x !== id) })}>✕</button>
        </div>))}</div>}
      {free.length > 0 ? <label class="field" style="margin-top:12px"><span>{t("addExercise")}</span>
        <select value="" onChange={(e) => { const v = e.currentTarget.value; if (v) setW({ ...w, exerciseIds: [...w.exerciseIds, v] }); }}>
          <option value="">{t("pickExercise")}</option>{free.map((e) => <option key={e.id} value={e.id}>{e.name}</option>)}</select></label>
        : exercises.length === 0 && <p class="hint">{t("noExercisesHint")}</p>}
      {w.kind !== "CLASSIC" && <p class="hint">{t("timerKindNote", w.kind)}</p>}
      <div class="btns">
        <button class="btn primary" onClick={save}>{t("save")}</button><button class="btn" onClick={onClose}>{t("cancel")}</button>
        {initial && <button class="btn danger" onClick={remove}>{t("del")}</button>}
      </div>
    </Sheet>
  );
}

interface PastSession { key: string; workoutId: string; date: string; logs: ExerciseLog[] }
function pastSessions(logs: ExerciseLog[]): PastSession[] {
  const groups = new Map<string, PastSession>();
  for (const l of logs) {
    if (!l.workoutId) continue;
    const key = l.sessionId || `${l.workoutId}:${l.date}`;
    const g = groups.get(key) ?? { key, workoutId: l.workoutId, date: l.date, logs: [] };
    g.logs.push(l); groups.set(key, g);
  }
  return [...groups.values()].sort((a, b) => (a.date === b.date ? (a.key < b.key ? 1 : -1) : a.date < b.date ? 1 : -1));
}

function WorkoutsPane({ ctx }: { ctx: Ctx }) {
  const workouts = loadWorkouts(ctx.prefs), exercises = loadExercises(ctx.prefs), logs = loadLogs(ctx.prefs);
  const [edit, setEdit] = useState<Workout | "new" | null>(null);
  const [live, setLive] = useState(ctx.prefs.getBoolean("workout_live_mode", true));
  const past = pastSessions(logs).slice(0, 30);
  const exById = new Map(exercises.map((e) => [e.id, e]));
  const start = (w: Workout) => { startSession(ctx.prefs, w.id, live); ctx.refresh(); };
  const delSession = (s: PastSession) => {
    if (!confirm(t("confirmDeleteSession"))) return;
    const ids = new Set(s.logs.map((l) => l.id));
    saveLogs(ctx.prefs, loadLogs(ctx.prefs).filter((l) => !ids.has(l.id))); ctx.refresh();
  };
  return (
    <>
      <div class="seg" style="margin-bottom:12px">
        <button aria-pressed={live} onClick={() => setLive(true)}>{t("startLive")}</button>
        <button aria-pressed={!live} onClick={() => setLive(false)}>{t("startLog")}</button>
      </div>
      {workouts.length > 0 ? <div class="card">{workouts.map((w) => (
        <div class="row" key={w.id}>
          <button class="grow" style="text-align:left" onClick={() => setEdit(w)}>
            <div class="title">{w.name}</div>
            <div class="meta">{w.exerciseIds.map((id) => exById.get(id)?.name).filter(Boolean).join(" · ") || "—"}</div>
          </button>
          <button class="chip hot" disabled={!w.exerciseIds.length} onClick={() => start(w)}>{t("start")}</button>
        </div>))}</div> : <p class="hint">{t("noWorkouts")}</p>}
      <div class="btns"><button class="btn primary" onClick={() => setEdit("new")}>{t("newWorkout")}</button></div>
      {past.length > 0 && <>
        <div class="label">{t("pastWorkouts")}</div>
        <div class="card">{past.map((s) => (
          <details class="row" style="display:block" key={s.key}>
            <summary style="list-style:none;cursor:pointer;display:flex;justify-content:space-between;gap:10px">
              <span><div class="title">{workouts.find((w) => w.id === s.workoutId)?.name ?? "—"}</div>
                <div class="meta">{dateText(s.date, { weekday: "short", day: "numeric", month: "short" })} · {t("totalSets", s.logs.length)}</div></span>
            </summary>
            <div style="margin-top:10px">{s.logs.map((l) => { const ex = exById.get(l.exerciseId); return ex && <div class="meta" key={l.id}>{ex.name}: {logSummary(ex, l)}</div>; })}
              <div class="btns"><button class="btn danger" onClick={() => delSession(s)}>{t("deleteSession")}</button></div></div>
          </details>))}</div>
      </>}
      {edit && <WorkoutEditor ctx={ctx} initial={edit === "new" ? null : edit} onClose={() => setEdit(null)} />}
    </>
  );
}

// ---------- running workout ----------

type Draft = { kg: number; reps: number; sec: number; km: number };
function initialDraft(ex: Exercise, w: Workout, logs: ExerciseLog[]): Draft {
  const last = [...logs].reverse().find((l) => l.exerciseId === ex.id);
  if (last) return { kg: last.weightKg, reps: last.reps, sec: last.seconds, km: last.distanceKm };
  return { kg: w.targetWeights[ex.id] ?? ex.targetWeightKg, reps: w.amrapTargets[ex.id] ?? ex.targetReps, sec: ex.targetSeconds, km: 0 };
}

function SetInputs({ ex, d, onChange }: { ex: Exercise; d: Draft; onChange: (d: Draft) => void }) {
  const k = ex.kind;
  return (
    <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(90px,1fr));gap:8px">
      {k === "WEIGHT" && <NumField label="kg" value={d.kg} step={0.5} onChange={(n) => onChange({ ...d, kg: n })} />}
      {(k === "WEIGHT" || k === "BODYWEIGHT" || k === "AMRAP" || (k === "TIMED" && ex.targetReps > 1)) && <NumField label={t("repsLabel")} value={d.reps} onChange={(n) => onChange({ ...d, reps: Math.round(n) })} />}
      {k === "TIMED" && <NumField label={t("secondsLabel")} value={d.sec} onChange={(n) => onChange({ ...d, sec: Math.round(n) })} />}
      {(k === "CARDIO" || k === "AMRAP") && <NumField label="min" value={Math.round(d.sec / 60)} onChange={(n) => onChange({ ...d, sec: Math.round(n) * 60 })} />}
      {k === "CARDIO" && <NumField label="km" value={d.km} step={0.1} onChange={(n) => onChange({ ...d, km: n })} />}
    </div>
  );
}

function Session({ ctx }: { ctx: Ctx }) {
  const { prefs } = ctx;
  const session = loadSession(prefs)!;
  const workout = loadWorkouts(prefs).find((w) => w.id === session.workoutId);
  const exercises = loadExercises(prefs);
  const all = loadLogs(prefs);
  const mine = all.filter((l) => l.sessionId === session.sessionId);
  const [now, setNow] = useState(Date.now());
  const [drafts, setDrafts] = useState<Record<string, Draft>>({});
  const restSec = Math.min(600, Math.max(5, parseInt(ctx.ui.get("rest", "90"), 10) || 90));
  const sound = ctx.ui.get("sound", "1") === "1";

  useEffect(() => { const id = setInterval(() => setNow(Date.now()), 500); return () => clearInterval(id); }, []);
  // Rest over: beep once. The deadline is a wall-clock time, so it stays right after the phone slept.
  useEffect(() => {
    if (session.restDeadline && now >= session.restDeadline) { setRestDeadline(prefs, 0); tickFeedback(sound, "day"); ctx.refresh(); }
  }, [now, session.restDeadline]);

  if (!workout) { endSession(prefs); return null; }
  const list = workout.exerciseIds.map((id) => exercises.find((e) => e.id === id)).filter((e): e is Exercise => !!e);
  const resting = session.restDeadline > now;

  const addSet = (ex: Exercise) => {
    const d = drafts[ex.id] ?? initialDraft(ex, workout, [...all.filter((l) => l.exerciseId === ex.id)]);
    const log: ExerciseLog = { id: uuid(), exerciseId: ex.id, date: ctx.date, weightKg: ex.kind === "WEIGHT" ? d.kg : 0,
      reps: ex.kind === "CARDIO" ? 0 : d.reps, seconds: ex.kind === "TIMED" || ex.kind === "CARDIO" || ex.kind === "AMRAP" ? d.sec : 0,
      workoutId: workout.id, distanceKm: ex.kind === "CARDIO" ? d.km : 0, sessionId: session.sessionId };
    saveLogs(prefs, [...loadLogs(prefs), log]);
    tickFeedback(sound, "done");
    if (session.live) setRestDeadline(prefs, Date.now() + restSec * 1000);
    ctx.refresh();
  };
  const delSet = (id: string) => { saveLogs(prefs, loadLogs(prefs).filter((l) => l.id !== id)); ctx.refresh(); };
  const finish = () => { if (confirm(t("confirmFinish"))) { endSession(prefs); ctx.refresh(); } };
  const cancel = () => {
    if (!confirm(t("confirmDeleteSession"))) return;
    saveLogs(prefs, loadLogs(prefs).filter((l) => l.sessionId !== session.sessionId)); endSession(prefs); ctx.refresh();
  };

  return (
    <>
      <div class="eyebrow">{t("workoutActive")}</div>
      <h1 class="heading">{workout.name}</h1>
      <p class="sub">{mmss(now - session.startedAt)} · {t("totalSets", mine.length)}</p>
      {resting && (
        <div class="banner" style="display:flex;align-items:center;justify-content:space-between;position:sticky;top:0;z-index:2">
          <span><b style="margin:0">{t("rest")}</b><span class="count" style="font-size:44px">{mmss(session.restDeadline - now)}</span></span>
          <span class="btns" style="margin:0">
            <button class="chip" onClick={() => { setRestDeadline(prefs, session.restDeadline + 15000); ctx.refresh(); }}>+15 s</button>
            <button class="chip" onClick={() => { setRestDeadline(prefs, 0); ctx.refresh(); }}>{t("skipRest")}</button>
          </span>
        </div>
      )}
      {list.map((ex) => {
        const sets = mine.filter((l) => l.exerciseId === ex.id);
        const d = drafts[ex.id] ?? initialDraft(ex, workout, all.filter((l) => l.exerciseId === ex.id));
        const prev = [...all].reverse().find((l) => l.exerciseId === ex.id && l.sessionId !== session.sessionId);
        return (
          <div key={ex.id}>
            <div class="label">{ex.name} · {exerciseSummary(ex)}</div>
            <div class="card" style="padding:6px 16px 16px">
              {sets.map((l, i) => (
                <div class="row" key={l.id} style="min-height:44px;padding:8px 0">
                  <span class="grow"><b style="font-weight:500">{t("set")} {i + 1}</b> · {logSummary(ex, l)}</span>
                  <button class="chip" aria-label={t("deleteSet")} onClick={() => delSet(l.id)}>✕</button>
                </div>))}
              {sets.length === 0 && <p class="hint">{t("noSetsYet")}{prev ? ` ${t("lastTime", logSummary(ex, prev))}` : ""}</p>}
              <SetInputs ex={ex} d={d} onChange={(nd) => setDrafts({ ...drafts, [ex.id]: nd })} />
              <button class="btn primary" style="margin-top:12px;width:100%" onClick={() => addSet(ex)}>{t("addSet")}</button>
            </div>
          </div>
        );
      })}
      <div class="btns"><button class="btn primary" onClick={finish}>{t("finish")}</button><button class="btn danger" onClick={cancel}>{t("cancelSession")}</button></div>
    </>
  );
}

// ---------- records ----------

function Chart({ points }: { points: [string, number][] }) {
  const pts = points.slice(-30);
  if (pts.length < 2) return null;
  const lo = Math.min(...pts.map((p) => p[1])), span = Math.max(...pts.map((p) => p[1])) - lo || 1;
  const xy = pts.map(([, v], i) => [8 + (i / (pts.length - 1)) * 304, 92 - ((v - lo) / span) * 84] as const);
  const [lx, ly] = xy[xy.length - 1];
  return (
    <svg viewBox="0 0 320 100" width="100%" height="100" role="img" aria-label={`${t("chartTitle")}: ${pts.length}`}>
      <polyline points={xy.map(([x, y]) => `${x},${y}`).join(" ")} fill="none" stroke="var(--fg)" stroke-width="2" stroke-linejoin="round" />
      {xy.slice(0, -1).map(([x, y], i) => <circle key={i} cx={x} cy={y} r="3" fill="var(--fg)" />)}
      <circle cx={lx} cy={ly} r="4.5" fill="var(--accent)" />
    </svg>
  );
}

function RecordDetail({ ex, logs, onClose }: { ex: Exercise; logs: ExerciseLog[]; onClose: () => void }) {
  const best = bestRecord(ex, logs)!;
  const pts = progressPoints(ex, logs);
  const gain = pts.length > 1 ? Math.max(...pts.map((p) => p[1])) - pts[0][1] : 0;
  const unit = ex.kind === "WEIGHT" ? " kg" : ex.kind === "CARDIO" || (ex.kind === "TIMED" && ex.targetReps <= 1) ? " s" : "";
  return (
    <Sheet onClose={onClose}>
      <div class="eyebrow">{t("best")}</div>
      <h1 class="heading" style="font-size:30px">{ex.name}</h1>
      <p class="sub">{best.text} · {dateText(best.date, { day: "numeric", month: "short", year: "numeric" })}{gain > 0 ? ` · +${fmtKg(gain)}${unit} ${t("since")}` : ""}</p>
      <div class="label">{t("chartTitle")}</div>
      <div class="card" style="padding:12px"><Chart points={pts} /></div>
      <div class="label">{t("lastSets")}</div>
      <div class="card">{[...logs].reverse().slice(0, 10).map((l) => (
        <div class="row" key={l.id} style="min-height:44px"><span class="grow">{logSummary(ex, l)}</span><span class="chip">{dateText(l.date, { day: "numeric", month: "short" })}</span></div>))}</div>
      <div class="btns"><button class="btn" onClick={onClose}>{t("cancel")}</button></div>
    </Sheet>
  );
}

function RecordsPane({ ctx }: { ctx: Ctx }) {
  const exercises = loadExercises(ctx.prefs), logs = loadLogs(ctx.prefs);
  const [open, setOpen] = useState<Exercise | null>(null);
  const rows = useMemo(() => exercises.flatMap((e) => {
    const l = logs.filter((x) => x.exerciseId === e.id);
    const b = bestRecord(e, l);
    return b ? [{ e, l, b }] : [];
  }), [exercises.length, logs.length]);
  if (!rows.length) return <p class="hint">{t("noRecords")}</p>;
  return (
    <>
      <div class="card">{rows.map(({ e, b }) => (
        <button key={e.id} class="row" onClick={() => setOpen(e)}>
          <span class="grow"><div class="title">{e.name}</div><div class="meta">{dateText(b.date, { day: "numeric", month: "short", year: "numeric" })}</div></span>
          <span class="chip">{b.text}</span>
        </button>))}</div>
      {open && <RecordDetail ex={open} logs={logs.filter((l) => l.exerciseId === open.id)} onClose={() => setOpen(null)} />}
    </>
  );
}

export function TrainingScreen({ ctx }: { ctx: Ctx }) {
  const [pane, setPane] = useState<"workouts" | "exercises" | "records">("workouts");
  if (loadSession(ctx.prefs)) return <Session ctx={ctx} />;
  return (
    <>
      <div class="eyebrow">{t("trainingEyebrow")}</div>
      <h1 class="heading">{t("trainingTitle")}</h1>
      <p class="sub">{t("trainingSub")}</p>
      <div class="seg" style="margin-bottom:14px">
        {(["workouts", "exercises", "records"] as const).map((p) => <button key={p} aria-pressed={pane === p} onClick={() => setPane(p)}>{t(p)}</button>)}
      </div>
      {pane === "workouts" && <WorkoutsPane ctx={ctx} />}
      {pane === "exercises" && <ExercisesPane ctx={ctx} />}
      {pane === "records" && <RecordsPane ctx={ctx} />}
    </>
  );
}
