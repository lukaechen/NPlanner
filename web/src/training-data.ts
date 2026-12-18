import type { Prefs } from "./store.ts";
import { type Exercise, type ExerciseLog, type Workout, parseExercises, parseLogs, parseWorkouts } from "./training-model.ts";

const load = <T,>(prefs: Prefs, key: string, parse: (raw: string) => T[]): T[] => {
  const raw = prefs.getString(key, "");
  if (!raw) return [];
  try { return parse(raw); } catch { return []; }
};
export const loadExercises = (p: Prefs) => load(p, "exercises_v1", parseExercises);
export const loadWorkouts = (p: Prefs) => load(p, "workouts_v1", parseWorkouts);
export const loadLogs = (p: Prefs) => load(p, "exercise_logs_v1", parseLogs);
export const saveExercises = (p: Prefs, v: Exercise[]) => p.edit().putString("exercises_v1", JSON.stringify(v)).apply();
export const saveWorkouts = (p: Prefs, v: Workout[]) => p.edit().putString("workouts_v1", JSON.stringify(v)).apply();
export const saveLogs = (p: Prefs, v: ExerciseLog[]) => p.edit().putString("exercise_logs_v1", JSON.stringify(v)).apply();

/** Running workout. Persisted, so a reload or an iOS app switch does not lose it. */
export interface ActiveSession { workoutId: string; sessionId: string; startedAt: number; live: boolean; restDeadline: number }
export function loadSession(p: Prefs): ActiveSession | null {
  const workoutId = p.getString("active_workout", "");
  if (!workoutId) return null;
  return { workoutId, sessionId: p.getString("active_session", ""), startedAt: p.getInt("started_at", 0), live: p.getBoolean("workout_live_mode", true), restDeadline: p.getInt("rest_deadline", 0) };
}
export function startSession(p: Prefs, workoutId: string, live: boolean) {
  // The id starts with the time, so sessions sort chronologically.
  p.edit().putString("active_workout", workoutId).putString("active_session", `${Date.now()}-${crypto.randomUUID()}`)
    .putInt("started_at", Date.now()).putBoolean("workout_live_mode", live).putInt("rest_deadline", 0).apply();
}
export const setRestDeadline = (p: Prefs, at: number) => p.edit().putInt("rest_deadline", at).apply();
export const endSession = (p: Prefs) => p.edit().remove("active_workout").remove("active_session").remove("started_at").remove("rest_deadline").apply();
