// Ported from app/src/test/.../NPlannerLogicTest.kt: the same cases must give the same results.
import { test } from "node:test";
import assert from "node:assert/strict";
import { addDays, dow } from "../src/dates.ts";
import { MemoryPrefs } from "../src/store.ts";
import { NpDay, newRule, occursOn, parseRules, serializeRules, slots, type Rule } from "../src/logic.ts";

const monday = "2026-12-14";
const every = [1, 2, 3, 4, 5, 6, 7];
const R = (p: Partial<Rule> & { id: string }) => newRule({ name: p.id.toUpperCase(), ...p });
function setup() {
  const prefs = new MemoryPrefs();
  return { prefs, day: (rules: Rule[], date = monday) => new NpDay(prefs, rules, date) };
}

test("monday is 1, sunday is 7", () => { assert.equal(dow(monday), 1); assert.equal(dow(addDays(monday, 6)), 7); });

test("ticking the last task finishes the day and can be undone", () => {
  const { day } = setup(); const r = R({ id: "a", days: every }); const d = day([r]);
  assert.equal(d.toggle(r, false)!.dayFinished, true);
  assert.equal(d.doneCount(r), 1);
  assert.equal(d.toggle(r, false)!.becameUndone, true);
  assert.equal(d.doneCount(r), 0);
});

test("interval counts every slot", () => {
  const { day } = setup(); const r = R({ id: "i", days: every, kind: "INTERVAL", every: 120, from: 480, to: 720 });
  const d = day([r]); for (let i = 0; i < 3; i++) d.toggle(r, false);
  assert.equal(d.doneCount(r), 3); assert.equal(d.progress().complete, true);
});

test("weekly goal counts once per day", () => {
  const { day } = setup(); const r = R({ id: "w", kind: "WEEKLY", weeklyTarget: 3 }); const d = day([r]);
  d.stepWeeklyRule(r, 1, false);
  assert.equal(d.stepWeeklyRule(r, 1, false), null);
  assert.equal(d.doneCount(r), 1);
  const tue = day([r], addDays(monday, 1)); tue.stepWeeklyRule(r, 1, false);
  assert.equal(tue.doneCount(r), 2);
});

test("paused weekly goal counts as done for the day", () => {
  const { day } = setup(); const r = R({ id: "w", kind: "WEEKLY", weeklyTarget: 2 }); const d = day([r]);
  assert.equal(d.toggleWeeklyPause(r)!.dayFinished, true);
  assert.equal(d.stepWeeklyRule(r, 1, false), null);
});

test("one-time task shows from its due date", () => {
  const { day } = setup(); const r = R({ id: "o", kind: "ONE_TIME", oneTimeDate: monday });
  assert.equal(day([r], addDays(monday, -1)).dailyRules.length, 0);
  assert.equal(day([r], addDays(monday, 2)).dailyRules.length, 1);
});

test("past days come from their snapshot even after the rules are gone", () => {
  const { day } = setup(); const r = R({ id: "a", days: every }); day([r]).toggle(r, false);
  const later = day([], addDays(monday, 1));
  assert.equal(later.readDayStatus(monday).state, "ALL");
  assert.equal(later.readDayStatus(addDays(monday, 5)).state, "NONE");
});

test("streak counts finished days and ignores an open today", () => {
  const { day } = setup(); const r = R({ id: "a", days: every, createdDate: addDays(monday, -5) });
  day([r], addDays(monday, -2)).toggle(r, false); day([r], addDays(monday, -1)).toggle(r, false);
  assert.equal(day([r]).streak(), 2);
  day([r]).toggle(r, false);
  assert.equal(day([r]).streak(), 3);
});

test("streak skips days without goals", () => {
  const { day } = setup(); const r = R({ id: "m", days: [1], createdDate: addDays(monday, -14) });
  day([r], addDays(monday, -7)).toggle(r, false);
  assert.equal(day([r]).streak(), 1);
});

test("repeat every 2 weeks, monthly (clamped), yearly", () => {
  const biweekly = R({ id: "b", days: [1], repeatUnit: "WEEK", repeatEvery: 2, repeatFrom: monday });
  assert.equal(occursOn(biweekly, monday), true);
  assert.equal(occursOn(biweekly, addDays(monday, 7)), false);
  assert.equal(occursOn(biweekly, addDays(monday, 14)), true);
  const monthly = R({ id: "m", repeatUnit: "MONTH", repeatFrom: "2026-01-31" });
  assert.equal(occursOn(monthly, "2026-02-28"), true);
  assert.equal(occursOn(monthly, "2026-02-27"), false);
  assert.equal(occursOn(monthly, "2025-12-31"), false);
  const yearly = R({ id: "y", repeatUnit: "YEAR", repeatFrom: "2024-02-29" });
  assert.equal(occursOn(yearly, "2026-02-28"), true);
  assert.equal(occursOn(yearly, "2026-03-01"), false);
});

test("rules JSON round trips and slots are capped", () => {
  const rules = [R({ id: "a", days: [1, 3], kind: "INTERVAL", every: 60, from: 480, to: 600 })];
  assert.deepEqual(parseRules(serializeRules(rules)), rules);
  assert.deepEqual(slots(rules[0]), [480, 540, 600]);
  assert.equal(slots(R({ id: "x", every: 1, from: 0, to: 1439 })).length, 48);
});
