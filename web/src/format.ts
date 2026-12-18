import { type Day, parseDay, dow } from "./dates.ts";
import { getLang, locale, t, dayNames } from "./i18n.ts";
import { type Rule, totalOf } from "./logic.ts";

export const fmt = (min: number) => `${String(Math.floor(min / 60)).padStart(2, "0")}:${String(min % 60).padStart(2, "0")}`;

export function everyLabel(min: number) {
  return min < 60 ? t("everyLabelMin", min) : min % 60 === 0 ? t("everyLabelH", min / 60) : t("everyLabelHM", Math.floor(min / 60), min % 60);
}
/** Local date at noon: avoids DST edges when only the date is formatted. */
const asDate = (s: Day) => { const p = parseDay(s)!; return new Date(p.y, p.m - 1, p.d, 12); };
export const dateText = (s: Day, opts: Intl.DateTimeFormatOptions) => new Intl.DateTimeFormat(locale(), opts).format(asDate(s));

export function dayLabel(days: number[]): string {
  const set = [...days].sort((a, b) => a - b).join();
  if (set === "1,2,3,4,5,6,7") return t("everyDay");
  if (set === "1,2,3,4,5") return t("weekdaysShort");
  if (set === "6,7") return t("weekend");
  return [...days].sort((a, b) => a - b).map((d) => dayNames()[d - 1]).join(", ");
}

export function repeatLabel(r: Rule): string | null {
  if (!parseDay(r.repeatFrom)) return null;
  if (r.repeatUnit === "WEEK" && r.repeatEvery > 1) return `${t("repeatEveryWeeks", r.repeatEvery)} · ${dayLabel(r.days)}`;
  if (r.repeatUnit === "MONTH") return `${t("repeatMonthly")} · ${dateText(r.repeatFrom, { day: "numeric" })}.`;
  if (r.repeatUnit === "YEAR") return `${t("repeatYearly")} · ${dateText(r.repeatFrom, { day: "numeric", month: "short" })}`;
  return null;
}

export function scheduleLabel(r: Rule, today: Day): string {
  let base: string;
  switch (r.kind) {
    case "FIXED": base = `${fmt(r.time)} · ${repeatLabel(r) ?? dayLabel(r.days)}`; break;
    case "INTERVAL": base = `${everyLabel(r.every)} · ${fmt(r.from)}–${fmt(r.to)} · ${dayLabel(r.days)}`; break;
    case "WEEKLY": base = t("weeklyOpen", totalOf(r)); break;
    case "ONE_TIME": base = parseDay(r.oneTimeDate)
      ? (r.oneTimeDate < today ? t("overdue") : "") + dateText(r.oneTimeDate, { weekday: "short", day: "numeric", month: "short" }) + (r.timed ? ` · ${fmt(r.time)}` : "")
      : "—"; break;
    default: base = repeatLabel(r) ?? dayLabel(r.days);
  }
  return r.optional ? t("optionalTag", base) : base;
}
export { dow, getLang };
