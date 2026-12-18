// Port of the training data classes from NPlannerModels.kt plus bestRecordText, progressPoints and NPEF import.
import type { Day } from "./dates.ts";

export type ExerciseKind = "WEIGHT" | "BODYWEIGHT" | "TIMED" | "CARDIO" | "AMRAP";
export const EXERCISE_KINDS: ExerciseKind[] = ["WEIGHT", "BODYWEIGHT", "TIMED", "CARDIO", "AMRAP"];
export type WorkoutKind = "CLASSIC" | "AMRAP" | "FOR_TIME" | "EMOM";

export interface Exercise {
  id: string; name: string; muscle: string; primaryMuscleId: string; secondaryMuscleIds: string[];
  kind: ExerciseKind; description: string; steps: string[]; mediaPath: string; mediaIsVideo: boolean;
  targetWeightKg: number; targetReps: number; targetSeconds: number;
}
export interface ExerciseLog {
  id: string; exerciseId: string; date: Day; weightKg: number; reps: number; seconds: number;
  workoutId: string; distanceKm: number; sessionId: string;
}
export interface Workout {
  id: string; name: string; exerciseIds: string[]; note: string; kind: WorkoutKind; durationSeconds: number;
  amrapTargets: Record<string, number>; targetWeights: Record<string, number>;
}

/** Muscle groups of the Android catalogue's top level; the stored value stays the German name, like on Android. */
export const MUSCLE_GROUPS = ["Brust", "Rücken", "Schultern", "Arme", "Bauch & Core", "Beine", "Gesäß", "Waden", "Nacken", "Ganzkörper", "Sonstiges"] as const;
export const MUSCLE_EN: Record<string, string> = {
  "Brust": "Chest", "Rücken": "Back", "Schultern": "Shoulders", "Arme": "Arms", "Bauch & Core": "Abs & core", "Beine": "Legs",
  "Gesäß": "Glutes", "Waden": "Calves", "Nacken": "Neck", "Ganzkörper": "Full body", "Sonstiges": "Other",
};

export const newExercise = (p: Partial<Exercise> & { id: string; name: string }): Exercise => ({
  muscle: "Ganzkörper", primaryMuscleId: "", secondaryMuscleIds: [], kind: "WEIGHT", description: "", steps: [],
  mediaPath: "", mediaIsVideo: false, targetWeightKg: 40, targetReps: 10, targetSeconds: 45, ...p,
});
export const newWorkout = (p: Partial<Workout> & { id: string; name: string }): Workout => ({
  exerciseIds: [], note: "", kind: "CLASSIC", durationSeconds: 0, amrapTargets: {}, targetWeights: {}, ...p,
});

const arr = (s: string): unknown[] => { const a = JSON.parse(s); if (!Array.isArray(a)) throw new Error("not an array"); return a; };
const num = (v: unknown, d = 0) => (typeof v === "number" && isFinite(v) ? v : d);
const str = (v: unknown, d = "") => (typeof v === "string" ? v : d);
const numMap = (v: unknown): Record<string, number> =>
  v && typeof v === "object" ? Object.fromEntries(Object.entries(v).filter(([, x]) => typeof x === "number")) as Record<string, number> : {};

/** Parsers accept the JSON the Android app stores under exercises_v1, workouts_v1 and exercise_logs_v1. */
export const parseExercises = (raw: string): Exercise[] => arr(raw).flatMap((o: any) => !o?.id ? [] : [newExercise({
  id: String(o.id), name: str(o.name), muscle: str(o.muscle, "Ganzkörper"), primaryMuscleId: str(o.primaryMuscleId),
  secondaryMuscleIds: Array.isArray(o.secondaryMuscleIds) ? o.secondaryMuscleIds.map(String) : [],
  kind: EXERCISE_KINDS.includes(o.kind) ? o.kind : "WEIGHT", description: str(o.description),
  steps: Array.isArray(o.steps) ? o.steps.map(String) : [], mediaPath: str(o.mediaPath), mediaIsVideo: o.mediaIsVideo === true,
  targetWeightKg: num(o.targetWeightKg, 40), targetReps: num(o.targetReps, 10), targetSeconds: num(o.targetSeconds, 45),
})]);
export const parseWorkouts = (raw: string): Workout[] => arr(raw).flatMap((o: any) => !o?.id ? [] : [newWorkout({
  id: String(o.id), name: str(o.name), exerciseIds: Array.isArray(o.exerciseIds) ? o.exerciseIds.map(String) : [], note: str(o.note),
  kind: ["CLASSIC", "AMRAP", "FOR_TIME", "EMOM"].includes(o.kind) ? o.kind : "CLASSIC", durationSeconds: num(o.durationSeconds),
  amrapTargets: numMap(o.amrapTargets), targetWeights: numMap(o.targetWeights),
})]);
export const parseLogs = (raw: string): ExerciseLog[] => arr(raw).flatMap((o: any) => !o?.id ? [] : [{
  id: String(o.id), exerciseId: str(o.exerciseId), date: str(o.date), weightKg: num(o.weightKg), reps: num(o.reps), seconds: num(o.seconds),
  workoutId: str(o.workoutId), distanceKm: num(o.distanceKm), sessionId: str(o.sessionId),
}]);

/** kg with at most one decimal: 60 or 62.5. */
export const fmtKg = (kg: number) => (Number.isInteger(kg) ? String(kg) : kg.toFixed(1)).replace(".", ",");

export function bestRecord(ex: Exercise, logs: ExerciseLog[]): { text: string; date: Day } | null {
  if (!logs.length) return null;
  const max = <T,>(cmp: (a: ExerciseLog, b: ExerciseLog) => number) => logs.reduce((a, b) => (cmp(b, a) > 0 ? b : a));
  switch (ex.kind) {
    case "WEIGHT": { const b = max((a, c) => a.weightKg - c.weightKg || a.reps - c.reps); return { text: `${fmtKg(b.weightKg)} kg × ${b.reps}`, date: b.date }; }
    case "BODYWEIGHT": { const b = max((a, c) => a.reps - c.reps); return { text: `${b.reps}×`, date: b.date }; }
    case "CARDIO": { const b = max((a, c) => a.seconds - c.seconds); return { text: `${Math.floor(b.seconds / 60)} min`, date: b.date }; }
    case "AMRAP": { const b = max((a, c) => a.reps - c.reps); return { text: `${b.reps} Wdh.`, date: b.date }; }
    case "TIMED": {
      const b = ex.targetReps > 1 ? max((a, c) => a.reps - c.reps || c.seconds - a.seconds) : max((a, c) => a.seconds - c.seconds);
      return { text: b.reps > 1 ? `${b.reps}× in ${b.seconds} s` : `${b.seconds} s`, date: b.date };
    }
  }
}

/** Best value of each training day, oldest first, in the unit the exercise's record uses. */
export function progressPoints(ex: Exercise, logs: ExerciseLog[]): [Day, number][] {
  const byDay = new Map<Day, number>();
  for (const l of logs) {
    const v = ex.kind === "WEIGHT" ? l.weightKg : ex.kind === "CARDIO" || (ex.kind === "TIMED" && ex.targetReps <= 1) ? l.seconds : l.reps;
    byDay.set(l.date, Math.max(byDay.get(l.date) ?? -Infinity, v));
  }
  return [...byDay].sort(([a], [b]) => (a < b ? -1 : 1));
}

export const logSummary = (ex: Exercise, l: ExerciseLog): string => {
  switch (ex.kind) {
    case "CARDIO": return `${Math.floor(l.seconds / 60)}:${String(l.seconds % 60).padStart(2, "0")} min` + (l.distanceKm > 0 ? ` · ${fmtKg(l.distanceKm)} km` : "");
    case "AMRAP": return `${l.reps} Wdh. · ${Math.floor(l.seconds / 60)} min`;
    case "WEIGHT": return `${fmtKg(l.weightKg)} kg × ${l.reps}`;
    case "BODYWEIGHT": return `${l.reps}×`;
    case "TIMED": return l.reps > 1 ? `${l.reps}× in ${l.seconds} s` : `${l.seconds} s`;
  }
};

export const exerciseSummary = (ex: Exercise): string => {
  switch (ex.kind) {
    case "CARDIO": return `${Math.floor(ex.targetSeconds / 60)} min`;
    case "AMRAP": return `${Math.floor(ex.targetSeconds / 60)} min · ${ex.targetReps} Wdh.`;
    case "WEIGHT": return `${fmtKg(ex.targetWeightKg)} kg × ${ex.targetReps}`;
    case "BODYWEIGHT": return `${ex.targetReps}×`;
    case "TIMED": return ex.targetReps > 1 ? `${ex.targetReps}× in ${ex.targetSeconds} s` : `${ex.targetSeconds} s`;
  }
};

export function suggestWorkoutName(existing: Workout[], now = new Date(), days: readonly string[], parts: readonly [string, string, string, string, string]): string {
  const h = now.getHours();
  const part = h >= 5 && h <= 9 ? parts[0] : h <= 11 && h >= 10 ? parts[1] : h === 12 ? parts[2] : h >= 13 && h <= 16 ? parts[3] : parts[4];
  const base = `${days[(now.getDay() + 6) % 7]} ${part}`;
  const used = new Set(existing.map((w) => w.name.trim()));
  if (!used.has(base)) return base;
  let n = 2;
  while (used.has(`${base} (${n})`)) n++;
  return `${base} (${n})`;
}

export const NPEF_FORMAT_ID = "nplanner.exercise.v1";
const clamp = (n: number, lo: number, hi: number) => Math.min(hi, Math.max(lo, n));

/** Parses the AI/import format "nplanner.exercise.v1"; throws an Error with a readable message. */
export function parseNpef(rawInput: string, newId: () => string): Exercise[] {
  const cleaned = rawInput.trim().replace(/^```(json|JSON)?/, "").replace(/```$/, "").trim();
  let root: any = JSON.parse(cleaned);
  if (Array.isArray(root)) root = { format: NPEF_FORMAT_ID, exercises: root };
  else if (!root.exercises && root.name) root = { format: NPEF_FORMAT_ID, exercises: [root] };
  const format = root.format ?? NPEF_FORMAT_ID;
  if (format !== NPEF_FORMAT_ID) throw new Error(`Unbekanntes Dateiformat „${format}“. Erwartet wird „${NPEF_FORMAT_ID}“.`);
  if (!Array.isArray(root.exercises) || !root.exercises.length) throw new Error("Keine Übungen im JSON gefunden.");
  return root.exercises.map((o: any, i: number) => {
    const name = String(o?.name ?? "").trim();
    if (!name) throw new Error(`Übung #${i + 1} hat keinen Namen.`);
    const kind = String(o.kind ?? "WEIGHT").toUpperCase();
    return newExercise({
      id: newId(), name: name.slice(0, 60), muscle: (String(o.muscle ?? "").trim() || "Ganzkörper").slice(0, 32),
      kind: EXERCISE_KINDS.includes(kind as ExerciseKind) ? (kind as ExerciseKind) : "WEIGHT",
      description: String(o.description ?? "").trim().slice(0, 400),
      steps: Array.isArray(o.steps) ? o.steps.map((s: unknown) => String(s).trim()).filter(Boolean) : [],
      targetWeightKg: clamp(num(o.targetWeightKg, 20), 0, 500), targetReps: clamp(Math.trunc(num(o.targetReps, 10)), 1, 500),
      targetSeconds: clamp(Math.trunc(num(o.targetSeconds, 45)), 1, 3600),
    });
  });
}
