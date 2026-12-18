// Dates are plain "YYYY-MM-DD" strings in local time. Never new Date("YYYY-MM-DD"): that parses as UTC.
export type Day = string;

const MS = 86_400_000;
const pad = (n: number) => String(n).padStart(2, "0");

export function parseDay(s: string): { y: number; m: number; d: number } | null {
  const x = /^(\d{4})-(\d{2})-(\d{2})$/.exec(s ?? "");
  if (!x) return null;
  const y = +x[1], m = +x[2], d = +x[3];
  const t = new Date(Date.UTC(y, m - 1, d));
  return t.getUTCFullYear() === y && t.getUTCMonth() === m - 1 && t.getUTCDate() === d ? { y, m, d } : null;
}
export const isDay = (s: string) => parseDay(s) !== null;
export const toDay = (y: number, m: number, d: number): Day => `${String(y).padStart(4, "0")}-${pad(m)}-${pad(d)}`;
export const epochDay = (s: Day) => { const p = parseDay(s)!; return Math.floor(Date.UTC(p.y, p.m - 1, p.d) / MS); };
export const fromEpochDay = (n: number): Day => { const t = new Date(n * MS); return toDay(t.getUTCFullYear(), t.getUTCMonth() + 1, t.getUTCDate()); };
export const addDays = (s: Day, n: number): Day => fromEpochDay(epochDay(s) + n);
/** Monday = 1 ... Sunday = 7, like java.time.DayOfWeek. */
export const dow = (s: Day): number => { const w = new Date(epochDay(s) * MS).getUTCDay(); return w === 0 ? 7 : w; };
export const lengthOfMonth = (y: number, m: number) => new Date(Date.UTC(y, m, 0)).getUTCDate();
export const weekStart = (s: Day): Day => addDays(s, -(dow(s) - 1));
export function today(now = new Date()): Day { return toDay(now.getFullYear(), now.getMonth() + 1, now.getDate()); }
export const minuteOfDay = (now = new Date()) => now.getHours() * 60 + now.getMinutes();
export const monthsBetween = (a: Day, b: Day) => { const p = parseDay(a)!, q = parseDay(b)!; return (q.y - p.y) * 12 + (q.m - p.m); };
