// Port of NPlannerModels.kt (Rule), NPlannerDayLogic.kt (NpDay) and the helpers from MainActivity.kt.
import { type Day, addDays, dow, epochDay, isDay, lengthOfMonth, minuteOfDay as _m, monthsBetween, parseDay, weekStart } from "./dates.ts";
import type { Prefs } from "./store.ts";

export type RuleKind = "FIXED" | "INTERVAL" | "ALLDAY" | "ONE_TIME" | "WEEKLY";
export const RULE_KINDS: RuleKind[] = ["FIXED", "INTERVAL", "ALLDAY", "ONE_TIME", "WEEKLY"];

export interface Rule {
  id: string; name: string;
  /** Monday = 1 ... Sunday = 7. */
  days: number[];
  kind: RuleKind;
  time: number; every: number; from: number; to: number;
  weeklyTarget: number;
  createdDate: Day; oneTimeDate: Day;
  archived: boolean; optional: boolean; timed: boolean;
  repeatUnit: "" | "WEEK" | "MONTH" | "YEAR"; repeatEvery: number; repeatFrom: Day;
}

export function newRule(p: Partial<Rule> & { id: string; name: string }): Rule {
  return {
    days: [], kind: "ALLDAY", time: 480, every: 120, from: 480, to: 1200, weeklyTarget: 1,
    createdDate: "", oneTimeDate: "", archived: false, optional: false, timed: false,
    repeatUnit: "", repeatEvery: 1, repeatFrom: "", ...p,
  };
}

const clamp = (n: number, lo: number, hi: number) => Math.min(hi, Math.max(lo, n));
const num = (v: unknown, def: number) => (typeof v === "number" && isFinite(v) ? v : def);
const str = (v: unknown) => (typeof v === "string" ? v : "");
const bool = (v: unknown) => v === true;

/** Parses the stored "rules" JSON, the same shape the Android app writes. */
export function parseRules(raw: string): Rule[] {
  const a = JSON.parse(raw);
  if (!Array.isArray(a)) throw new Error("rules is not an array");
  return a.map((o) => newRule({
    id: String(o.id), name: String(o.name),
    days: Array.isArray(o.days) ? o.days.map(Number).filter((d: number) => d >= 1 && d <= 7) : [],
    kind: RULE_KINDS.includes(o.kind) ? o.kind : "ALLDAY",
    time: num(o.time, 480), every: num(o.every, 120), from: num(o.from, 480), to: num(o.to, 1200),
    weeklyTarget: clamp(num(o.weeklyTarget, 1), 1, 14),
    createdDate: str(o.createdDate), oneTimeDate: str(o.oneTimeDate),
    archived: bool(o.archived), optional: bool(o.optional), timed: bool(o.timed),
    repeatUnit: ["WEEK", "MONTH", "YEAR"].includes(o.repeatUnit) ? o.repeatUnit : "",
    repeatEvery: clamp(num(o.repeatEvery, 1), 1, 52), repeatFrom: str(o.repeatFrom),
  }));
}

export const serializeRules = (rules: Rule[]) => JSON.stringify(rules.map((r) => ({
  id: r.id, name: r.name, days: r.days, kind: r.kind, time: r.time, every: r.every, from: r.from, to: r.to,
  weeklyTarget: clamp(r.weeklyTarget, 1, 14), createdDate: r.createdDate, oneTimeDate: r.oneTimeDate,
  archived: r.archived, optional: r.optional, timed: r.timed,
  repeatUnit: r.repeatUnit, repeatEvery: r.repeatEvery, repeatFrom: r.repeatFrom,
})));

/** Whether a recurring (non one-time) goal falls on [date]. Months and years use the day of repeatFrom, clamped to short months. */
export function occursOn(r: Rule, date: Day): boolean {
  const from = parseDay(r.repeatFrom);
  if (!r.repeatUnit || !from) return r.days.includes(dow(date));
  if (date < r.repeatFrom) return false;
  const n = Math.max(1, r.repeatEvery);
  const d = parseDay(date)!;
  const sameDay = d.d === Math.min(from.d, lengthOfMonth(d.y, d.m));
  switch (r.repeatUnit) {
    case "WEEK": return r.days.includes(dow(date)) && ((epochDay(weekStart(date)) - epochDay(weekStart(r.repeatFrom))) / 7) % n === 0;
    case "MONTH": return sameDay && monthsBetween(r.repeatFrom, date) % n === 0;
    case "YEAR": return sameDay && d.m === from.m && (d.y - from.y) % n === 0;
  }
}

export function slots(r: Rule): number[] {
  const step = Math.max(r.every, 15);
  const list: number[] = [];
  for (let t = r.from; t <= r.to && list.length < 48; t += step) list.push(t);
  return list.length ? list : [r.from];
}
export const totalOf = (r: Rule): number => r.kind === "INTERVAL" ? slots(r).length : r.kind === "WEEKLY" ? clamp(r.weeklyTarget, 1, 14) : 1;
export const nextTime = (r: Rule, done: number): number | null =>
  r.kind === "FIXED" ? (done < 1 ? r.time : null) : r.kind === "INTERVAL" ? (slots(r)[done] ?? null) : null;
export const sortKey = (r: Rule): number =>
  r.kind === "FIXED" ? r.time : r.kind === "INTERVAL" ? r.from : r.kind === "ONE_TIME" ? (r.timed ? r.time : 100_000) : 100_000;
export const weekStartKey = weekStart;
export const minuteOfDay = _m;

export interface TaskStat { name: string; done: number; total: number; percent: number }
/** Per goal: on how many of the last [days] days (up to [today]) it applied and on how many it was done. */
export function taskStats(rules: Rule[], today: Day, days: number, isDone: (r: Rule, d: Day) => boolean): TaskStat[] {
  const out: TaskStat[] = [];
  for (const r of rules) {
    if (r.archived || r.kind === "WEEKLY" || r.kind === "ONE_TIME") continue;
    const created = isDay(r.createdDate) ? r.createdDate : null;
    const applicable = Array.from({ length: days }, (_, i) => addDays(today, -i)).filter((d) => (!created || d >= created) && occursOn(r, d));
    if (!applicable.length) continue;
    const done = applicable.filter((d) => isDone(r, d)).length;
    out.push({ name: r.name, done, total: applicable.length, percent: Math.floor((done * 100 + applicable.length / 2) / applicable.length) });
  }
  return out;
}

export interface TodayProgress { done: number; total: number; complete: boolean }
export function calculateTodayProgress(daily: Rule[], weekly: Rule[], count: (r: Rule) => number,
  checkedToday: (r: Rule) => boolean, pausedToday: (r: Rule) => boolean): TodayProgress {
  const md = daily.filter((r) => !r.optional);
  const mw = weekly.filter((r) => !r.optional && (checkedToday(r) || pausedToday(r) || count(r) < totalOf(r)));
  const done = md.filter((r) => count(r) >= totalOf(r)).length + mw.filter((r) => checkedToday(r) || pausedToday(r)).length;
  const total = md.length + mw.length;
  return { done, total, complete: total > 0 && done === total };
}

/** The next timed, still open required goal from [nowMin] on (null when none is left today). */
export function nextTimedGoal(mandatoryDaily: Rule[], count: (r: Rule) => number, nowMin: number): [Rule, number] | null {
  let best: [Rule, number] | null = null;
  for (const r of mandatoryDaily) {
    if (count(r) >= totalOf(r)) continue;
    const t = nextTime(r, count(r));
    if (t !== null && t >= nowMin && (!best || t < best[1])) best = [r, t];
  }
  return best;
}

export interface ToggleResult { becameDone: boolean; becameUndone: boolean; dayFinished: boolean }
export type DayState = "ALL" | "PARTIAL" | "NONE";
export interface HistoryDay { date: Day; state: DayState; ratio: number; hasGoals: boolean; level: number }
export interface WeeklyEntry { id: string | null; name: string; count: number; target: number; checked: boolean; paused: boolean }
export interface DaySnapshot { date: Day; done: number; total: number; dailyRules: Rule[]; weeklyEntries: WeeklyEntry[] }

const historyDay = (date: Day, state: DayState, ratio = 0, hasGoals = false): HistoryDay => ({
  date, state, ratio, hasGoals,
  level: state === "ALL" ? 4 : state === "NONE" ? 0 : ratio >= 0.67 ? 3 : ratio >= 0.34 ? 2 : 1,
});

/** Today's goals and their done state for [date], read from and written to [prefs]. One source of truth. */
export class NpDay {
  private prefs: Prefs; private rules: Rule[]; readonly date: Day;
  // No constructor parameter properties: Node runs this file with type stripping only.
  constructor(prefs: Prefs, rules: Rule[], date: Day) { this.prefs = prefs; this.rules = rules; this.date = date; }

  weekKey = (r: Rule, d = this.date) => `wk:${weekStart(d)}:${r.id}`;
  weekCountKey = (r: Rule, d = this.date) => `wk_cnt:${weekStart(d)}:${r.id}`;
  weeklyDayKey = (r: Rule, d = this.date) => `wk_day:${d}:${r.id}`;
  weeklyPauseKey = (r: Rule) => `wk_skip:${this.date}:${r.id}`;

  doneCount(r: Rule, d = this.date): number {
    if (r.kind === "INTERVAL") return clamp(this.prefs.getInt(`cnt:${d}:${r.id}`, 0), 0, totalOf(r));
    if (r.kind === "WEEKLY") {
      if (this.prefs.contains(this.weekCountKey(r, d))) return clamp(this.prefs.getInt(this.weekCountKey(r, d), 0), 0, totalOf(r));
      return this.prefs.getBoolean(this.weekKey(r, d), false) ? 1 : 0;
    }
    return this.prefs.getBoolean(`done:${d}:${r.id}`, false) ? 1 : 0;
  }
  doneTodayForWeekly = (r: Rule, d = this.date) => this.prefs.getBoolean(this.weeklyDayKey(r, d), false);
  isWeeklyPaused = (r: Rule) => this.prefs.getBoolean(this.weeklyPauseKey(r), false);
  oneTimeDue = (r: Rule): Day | null => (isDay(r.oneTimeDate) ? r.oneTimeDate : null);
  private oneTimeDoneOn(r: Rule): Day | null { const s = this.prefs.getString(`one_time_done_date:${r.id}`, ""); return isDay(s) ? s : null; }

  private _daily?: Rule[];
  /** Goals shown on Today: overdue one-time goals first, then by time. */
  get dailyRules(): Rule[] {
    return this._daily ??= this.rules.filter((r) => {
      if (r.archived || r.kind === "WEEKLY") return false;
      if (r.kind === "ONE_TIME") { const due = this.oneTimeDue(r); return due !== null && this.date >= due; }
      return occursOn(r, this.date);
    }).map((r, i) => [r, i] as const).sort(([a, i], [b, j]) => {
      const overdue = (r: Rule) => r.kind === "ONE_TIME" && (this.oneTimeDue(r) ?? this.date) < this.date;
      const oa = overdue(a) ? 0 : 1, ob = overdue(b) ? 0 : 1;
      return oa - ob || sortKey(a) - sortKey(b) || i - j;
    }).map(([r]) => r);
  }
  get weeklyRules(): Rule[] { return this.rules.filter((r) => r.kind === "WEEKLY" && !r.archived); }

  progress = (): TodayProgress => calculateTodayProgress(this.dailyRules, this.weeklyRules, (r) => this.doneCount(r), (r) => this.doneTodayForWeekly(r), (r) => this.isWeeklyPaused(r));

  weeklyProgressThroughDay(r: Rule, d: Day): number {
    const ws = weekStart(d);
    let n = 0;
    for (let o = 0; o < dow(d); o++) if (this.prefs.getBoolean(this.weeklyDayKey(r, addDays(ws, o)), false)) n++;
    return clamp(n, 0, totalOf(r));
  }

  private appliesOn(r: Rule, d: Day): boolean {
    if (r.kind === "ONE_TIME") {
      const due = this.oneTimeDue(r), doneOn = this.oneTimeDoneOn(r);
      return due !== null && d >= due && (doneOn === null || d <= doneOn);
    }
    return occursOn(r, d);
  }

  daySnapshot(d: Day): DaySnapshot {
    const all = this.rules.filter((r) => r.kind !== "WEEKLY" && this.appliesOn(r, d) && (!r.createdDate || r.createdDate <= d));
    const mandatory = all.filter((r) => !r.optional);
    const weeklyEntries: WeeklyEntry[] = d > this.date ? [] : this.rules
      .filter((r) => r.kind === "WEEKLY" && (!r.createdDate || r.createdDate <= d))
      .flatMap((r) => {
        const checked = this.doneTodayForWeekly(r, d);
        const paused = this.prefs.getBoolean(`wk_skip:${d}:${r.id}`, false);
        if (!checked && !paused && (d !== this.date || r.archived)) return [];
        return [{ id: r.id, name: r.name, count: this.weeklyProgressThroughDay(r, d), target: totalOf(r), checked, paused }];
      });
    return { date: d, done: mandatory.filter((r) => this.doneCount(r, d) >= totalOf(r)).length, total: mandatory.length, dailyRules: all, weeklyEntries };
  }

  persistTodaySnapshot(d = this.date) {
    const s = this.daySnapshot(d);
    const items: unknown[] = s.dailyRules.map((r) => [r.name, this.doneCount(r, d), totalOf(r), r.optional ? 1 : 0]);
    for (const w of s.weeklyEntries.filter((w) => w.checked || w.paused))
      items.push([w.name, w.count, w.target, 1, { kind: "weekly", id: w.id, checked: w.checked, paused: w.paused }]);
    this.prefs.edit().putString(`snap:${d}`, JSON.stringify({ done: s.done, total: s.total, items })).apply();
  }

  readDayStatus(d: Day): HistoryDay {
    if (d > this.date) return historyDay(d, "NONE");
    let daily: [number, number] | null = null;
    const liveDaily = (): [number, number] => daily ??= (() => {
      let done = 0, total = 0;
      for (const r of this.rules) {
        if (r.optional || r.kind === "WEEKLY" || (r.createdDate && r.createdDate > d)) continue;
        if (!this.appliesOn(r, d)) continue;
        total++;
        if (this.doneCount(r, d) >= totalOf(r)) done++;
      }
      return [done, total];
    })();
    const hasWeeklyCheck = (excluded: Set<string> = new Set()) => this.rules.some((r) =>
      r.kind === "WEEKLY" && !excluded.has(r.id) && (!r.createdDate || r.createdDate <= d) && this.doneTodayForWeekly(r, d));
    const state = (done: number, total: number, weekly: boolean) => historyDay(d,
      total > 0 && done >= total ? "ALL" : done > 0 || weekly ? "PARTIAL" : "NONE",
      total > 0 ? clamp(done / total, 0, 1) : 0, total > 0);
    if (d < this.date) {
      const raw = this.prefs.getString(`snap:${d}`, "");
      if (raw) {
        try {
          const obj = JSON.parse(raw);
          const rows: unknown[] = Array.isArray(obj.items) ? obj.items : [];
          const savedWeekly = new Set<string>();
          let hasDailyRows = false, weeklyChecked = false, done = 0, total = 0;
          for (const row of rows) {
            if (!Array.isArray(row)) continue;
            const name = String(row[0] ?? "");
            if (!name.trim()) continue;
            const optional = row[3] === 1;
            const meta = row[4] && typeof row[4] === "object" ? row[4] as Record<string, unknown> : null;
            if (meta && meta.kind === "weekly") { savedWeekly.add(String(meta.id ?? "")); weeklyChecked ||= meta.checked === true; }
            else if (!meta && optional && name.endsWith(" (Wochenziel)")) weeklyChecked = true;
            else if (!optional) {
              hasDailyRows = true;
              const target = typeof row[2] === "number" ? row[2] : 1;
              done += Math.min(Number(row[1]) || 0, target);
              total += target;
            } else hasDailyRows = true;
          }
          if (!hasDailyRows) { done = typeof obj.done === "number" ? obj.done : liveDaily()[0]; total = typeof obj.total === "number" ? obj.total : liveDaily()[1]; }
          return state(done, total, weeklyChecked || hasWeeklyCheck(savedWeekly));
        } catch { /* broken snapshot: fall through to the live state */ }
      }
    }
    const [done, total] = liveDaily();
    return state(done, total, hasWeeklyCheck());
  }

  /** Days in a row with every required goal done. An unfinished today does not break it; days without goals are skipped. */
  streak(): number {
    if (!this.rules.length) return 0;
    const created = this.rules.map((r) => r.createdDate).filter(isDay).sort();
    const earliest = created[0] ?? null;
    let d = this.date, days = 0;
    for (let i = 0; i < 3650; i++) {
      const s = this.readDayStatus(d);
      if (s.hasGoals) { if (s.state === "ALL") days++; else if (d !== this.date) return days; }
      d = addDays(d, -1);
      if (earliest && d < earliest) return days;
    }
    return days;
  }

  toggleWeeklyPause(r: Rule): ToggleResult | null {
    if (r.kind !== "WEEKLY" || r.archived || this.doneTodayForWeekly(r)) return null;
    const paused = this.isWeeklyPaused(r);
    if (!paused && this.doneCount(r) >= totalOf(r)) return null;
    const was = this.progress().complete;
    const e = this.prefs.edit();
    paused ? e.remove(this.weeklyPauseKey(r)) : e.putBoolean(this.weeklyPauseKey(r), true);
    e.apply();
    this.persistTodaySnapshot();
    return { becameDone: !paused, becameUndone: paused, dayFinished: !paused && !was && this.progress().complete };
  }

  stepWeeklyRule(r: Rule, delta: number, testMode: boolean): ToggleResult | null {
    if (this.isWeeklyPaused(r)) return null;
    const was = this.progress().complete;
    const target = totalOf(r), current = this.doneCount(r), checked = this.doneTodayForWeekly(r);
    const e = this.prefs.edit();
    const finish = (res: ToggleResult) => { e.apply(); this.persistTodaySnapshot(); return res; };
    if (testMode) {
      const next = clamp(current + delta, 0, target);
      if (next === current) return null;
      e.putInt(this.weekCountKey(r), next).putBoolean(this.weekKey(r), next >= target);
      if (delta > 0) e.putBoolean(this.weeklyDayKey(r), true); else if (next === 0) e.putBoolean(this.weeklyDayKey(r), false);
      return finish({ becameDone: delta > 0, becameUndone: delta < 0, dayFinished: delta > 0 && !was && this.progress().complete });
    }
    if (delta > 0 && !checked && current < target) {
      const next = clamp(current + 1, 0, target);
      e.putInt(this.weekCountKey(r), next).putBoolean(this.weekKey(r), next >= target).putBoolean(this.weeklyDayKey(r), true);
      return finish({ becameDone: true, becameUndone: false, dayFinished: !was && this.progress().complete });
    }
    if (delta < 0 && checked && current > 0) {
      const next = clamp(current - 1, 0, target);
      e.putInt(this.weekCountKey(r), next).putBoolean(this.weekKey(r), next >= target).putBoolean(this.weeklyDayKey(r), false);
      return finish({ becameDone: false, becameUndone: true, dayFinished: false });
    }
    return null;
  }

  /** Ticks a goal off or back on, exactly like a tap on Today. Null = nothing changed. */
  toggle(r: Rule, testMode: boolean): ToggleResult | null {
    if (r.kind === "WEEKLY") return this.stepWeeklyRule(r, this.doneTodayForWeekly(r) ? -1 : 1, testMode);
    const e = this.prefs.edit();
    let becameDone: boolean, becameUndone: boolean;
    if (r.kind === "INTERVAL") {
      const c = this.doneCount(r), next = c >= totalOf(r) ? c - 1 : c + 1;
      e.putInt(`cnt:${this.date}:${r.id}`, next);
      becameDone = next > c; becameUndone = next < c;
    } else {
      const was = this.doneCount(r) >= totalOf(r);
      e.putBoolean(`done:${this.date}:${r.id}`, !was);
      if (r.kind === "ONE_TIME") e.putString(`one_time_done_date:${r.id}`, was ? "" : this.date);
      becameDone = !was; becameUndone = was;
    }
    const wasComplete = this.progress().complete;
    e.apply();
    this.persistTodaySnapshot();
    return { becameDone, becameUndone, dayFinished: becameDone && !wasComplete && this.progress().complete };
  }
}
