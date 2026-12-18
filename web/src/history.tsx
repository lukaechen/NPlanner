import { useState } from "preact/hooks";
import type { Ctx } from "./app.tsx";
import { addDays, dow, lengthOfMonth, parseDay, toDay } from "./dates.ts";
import { type Rule, taskStats, totalOf } from "./logic.ts";
import { dateText } from "./format.ts";
import { dayNames, t } from "./i18n.ts";

function DayDetail({ ctx, date }: { ctx: Ctx; date: string }) {
  const { day } = ctx;
  if (date > ctx.date) return <p class="hint">{t("futureDay")}</p>;
  // Past days: the frozen snapshot (survives deleted rules). Today: the live state.
  let rows: { name: string; done: number; total: number; optional: boolean }[] = [];
  const raw = date < ctx.date ? ctx.prefs.getString(`snap:${date}`, "") : "";
  if (raw) {
    try {
      rows = (JSON.parse(raw).items as unknown[][]).filter((r) => !r[4]).map((r) => ({ name: String(r[0]), done: Number(r[1]), total: Number(r[2]), optional: r[3] === 1 }));
    } catch { /* unreadable snapshot: show nothing */ }
  } else {
    const s = day.daySnapshot(date);
    rows = s.dailyRules.map((r) => ({ name: r.name, done: day.doneCount(r, date), total: totalOf(r), optional: r.optional }));
  }
  if (!rows.length) return <p class="hint">{t("noData")}</p>;
  return (
    <div class="card">{rows.map((r, i) => (
      <div key={i} class={"row" + (r.done >= r.total ? " done" : "")}>
        <span class="check" /><span class="grow"><div class="title">{r.name}</div>{r.total > 1 && <div class="meta">{r.done}/{r.total}</div>}</span>
        {r.optional && <span class="chip">{t("optionalGoals").toLowerCase()}</span>}
      </div>))}</div>
  );
}

export function HistoryScreen({ ctx }: { ctx: Ctx }) {
  const cur = parseDay(ctx.date)!;
  const [ym, setYm] = useState({ y: cur.y, m: cur.m });
  const [sel, setSel] = useState(ctx.date);
  const [range, setRange] = useState(7);
  const first = toDay(ym.y, ym.m, 1), lead = dow(first) - 1, n = lengthOfMonth(ym.y, ym.m);
  const move = (d: number) => { const t0 = ym.y * 12 + ym.m - 1 + d; setYm({ y: Math.floor(t0 / 12), m: (t0 % 12) + 1 }); };
  const stats = taskStats(ctx.rules, ctx.date, range, (r: Rule, d) => ctx.day.doneCount(r, d) >= totalOf(r));
  return (
    <>
      <div class="eyebrow">{t("historyEyebrow")}</div>
      <h1 class="heading">{t("historyTitle")}</h1>
      <p class="sub">{t("historySub")}</p>
      <div class="month">
        <button onClick={() => move(-1)} aria-label="‹">‹</button>
        <b>{dateText(first, { month: "long", year: "numeric" })}</b>
        <button onClick={() => move(1)} aria-label="›">›</button>
      </div>
      <div class="grid">
        {dayNames().map((d) => <div class="dn" key={d}>{d.slice(0, 2)}</div>)}
        {Array.from({ length: lead }, (_, i) => <div key={"l" + i} />)}
        {Array.from({ length: n }, (_, i) => {
          const d = toDay(ym.y, ym.m, i + 1), s = ctx.day.readDayStatus(d), future = d > ctx.date;
          return <button key={d} class={`cell${d === ctx.date ? " today" : ""}${d === sel ? " sel" : ""}${future ? " future" : ""}`}
            data-l={future ? undefined : s.level} onClick={() => setSel(d)}>{i + 1}</button>;
        })}
      </div>
      <div class="label">{dateText(sel, { weekday: "long", day: "numeric", month: "long" })}</div>
      <DayDetail ctx={ctx} date={sel} />
      <div class="seg" style="margin-bottom:12px">
        {[7, 30].map((r) => <button key={r} aria-pressed={range === r} onClick={() => setRange(r)}>{t(r === 7 ? "last7" : "last30")}</button>)}
      </div>
      {stats.length > 0 && <div class="card">{stats.map((s) => (
        <div class="stat" key={s.name}><div class="top"><span>{s.name}</span><span>{s.done}/{s.total} · {s.percent}%</span></div>
          <div class="bar"><i style={`width:${s.percent}%`} /></div></div>))}</div>}
    </>
  );
}
export { addDays };
