// Ported from NPlannerLogicTest.chartTakesTheBestSetOfEachDay, plus record and import checks.
import { test } from "node:test";
import assert from "node:assert/strict";
import { bestRecord, newExercise, parseExercises, parseLogs, parseNpef, progressPoints, type ExerciseLog } from "../src/training-model.ts";

const log = (p: Partial<ExerciseLog> & { id: string }): ExerciseLog =>
  ({ exerciseId: "b", date: "2026-12-01", weightKg: 0, reps: 0, seconds: 0, workoutId: "", distanceKm: 0, sessionId: "", ...p });
const bench = newExercise({ id: "b", name: "B", muscle: "Brust", kind: "WEIGHT" });

test("chart takes the best set of each day", () => {
  const logs = [log({ id: "1", date: "2026-12-02", weightKg: 60 }), log({ id: "2", date: "2026-12-01", weightKg: 50 }), log({ id: "3", date: "2026-12-02", weightKg: 55 })];
  assert.deepEqual(progressPoints(bench, logs), [["2026-12-01", 50], ["2026-12-02", 60]]);
});

test("weight record: heaviest first, then most reps", () => {
  const logs = [log({ id: "1", weightKg: 60, reps: 5 }), log({ id: "2", weightKg: 60, reps: 8, date: "2026-12-03" }), log({ id: "3", weightKg: 50, reps: 20 })];
  assert.deepEqual(bestRecord(bench, logs), { text: "60 kg × 8", date: "2026-12-03" });
  assert.equal(bestRecord(bench, []), null);
});

test("timed record with reps prefers more reps, then less time", () => {
  const ex = newExercise({ id: "t", name: "T", kind: "TIMED", targetReps: 30 });
  const logs = [log({ id: "1", reps: 30, seconds: 50 }), log({ id: "2", reps: 30, seconds: 40, date: "2026-12-02" })];
  assert.deepEqual(bestRecord(ex, logs), { text: "30× in 40 s", date: "2026-12-02" });
});

test("NPEF import accepts a code block, a bare exercise and rejects other formats", () => {
  let n = 0; const id = () => `id${++n}`;
  const one = parseNpef('```json\n{"name":"Plank","kind":"timed","targetSeconds":60}\n```', id);
  assert.equal(one[0].kind, "TIMED"); assert.equal(one[0].targetSeconds, 60); assert.equal(one[0].muscle, "Ganzkörper");
  assert.throws(() => parseNpef('{"format":"other","exercises":[{"name":"x"}]}', id), /Unbekanntes Dateiformat/);
  assert.throws(() => parseNpef('{"exercises":[{"name":" "}]}', id), /keinen Namen/);
});

test("Android JSON shapes parse", () => {
  assert.equal(parseExercises('[{"id":"1","name":"A","kind":"CARDIO","steps":["x"],"targetWeightKg":0}]')[0].kind, "CARDIO");
  assert.equal(parseLogs('[{"id":"1","exerciseId":"e","date":"2026-01-01","weightKg":20.5,"reps":3}]')[0].weightKg, 20.5);
});
