import { useEffect, useRef } from "preact/hooks";
import type { Ctx } from "./app.tsx";
import { type Rule, nextTimedGoal, slots, totalOf } from "./logic.ts";
import { dateText, everyLabel, fmt, scheduleLabel, dayLabel } from "./format.ts";
import { t } from "./i18n.ts";
import { tickFeedback } from "./feedback.ts";

function Progress({ done, total, style, complete }: { done: number; total: number; style: string; complete: boolean }) {
  return (
    <div>
      <div class="hero">
        <div class="count">{done}<small>/{total}</small></div>
        <div class="tag">{complete ? t("allDone") : t("open")}</div>
      </div>
      {style === "ring" ? <Ring done={done} total={total} /> : (
        <div class={"bars" + (total > 10 ? " many" : "")} aria-hidden="true">
          {Array.from({ length: Math.max(total, 1) }, (_, i) => <i class={i < done ? "on" : ""} />)}
        </div>
      )}
    </div>
  );
}

function Ring({ done, total }: { done: number; total: number }) {
  const r = 70, c = 2 * Math.PI * r, frac = total ? done / total : 0;
  return (
    <svg class="ring" width="180" height="180" viewBox="0 0 180 180" aria-hidden="true">
      <circle cx="90" cy="90" r={r} fill="none" stroke="var(--track)" stroke-width="12" />
      <circle cx="90" cy="90" r={r} fill="none" stroke={frac >= 1 ? "var(--accent)" : "var(--fg)"} stroke-width="12" stroke-linecap="round"
        stroke-dasharray={`${c * frac} ${c}`} transform="rotate(-90 90 90)" style="transition: stroke-dasharray .4s ease" />
    </svg>
  );
}

function TaskRow({ ctx, rule, hot, optional }: { ctx: Ctx; rule: Rule; hot: boolean; optional: boolean }) {
  const c = ctx.day.doneCount(rule), total = totalOf(rule), done = c >= total;
  const sub = rule.kind === "INTERVAL" ? t("intervalSub", everyLabel(rule.every), c, total)
    : rule.kind === "ONE_TIME" ? scheduleLabel(rule, ctx.date) : dayLabel(rule.days);
  const chip = rule.kind === "FIXED" ? fmt(rule.time) : rule.kind === "INTERVAL" && slots(rule)[c] !== undefined ? fmt(slots(rule)[c]) : null;
  const onTap = () => {
    const res = ctx.day.toggle(rule, false);
    if (res) tickFeedback(ctx.ui.get("sound", "1") === "1", res.dayFinished ? "day" : res.becameDone ? "done" : "undo");
    ctx.refresh();
  };
  return (
    <button class={"row" + (done ? " done" : "")} onClick={onTap} aria-pressed={done}>
      <span class="check" />
      <span class="grow"><div class="title">{rule.name}</div><div class="meta">{optional ? t("optionalTag", sub) : sub}</div></span>
      {chip && <span class={"chip" + (hot ? " hot" : "")}>{chip}</span>}
    </button>
  );
}

function WeeklyRow({ ctx, rule }: { ctx: Ctx; rule: Rule }) {
  const { day } = ctx;
  const count = day.doneCount(rule), target = totalOf(rule), checked = day.doneTodayForWeekly(rule), paused = day.isWeeklyPaused(rule);
  const feedback = (res: ReturnType<typeof day.toggle>) => { if (res) tickFeedback(ctx.ui.get("sound", "1") === "1", res.dayFinished ? "day" : res.becameDone ? "done" : "undo"); ctx.refresh(); };
  const canPause = !checked && (paused || count < target);
  return (
    <div class={"row" + (checked || paused ? " done" : "")}>
      <button class="check" aria-label={rule.name} aria-pressed={checked} disabled={paused} onClick={() => feedback(day.toggle(rule, false))} />
      <span class="grow">
        <div class="title">{rule.name}</div>
        <div class="meta">{paused ? t("paused") : checked ? t("weeklyDone", target) : t("weeklyOpen", target)} · {count}/{target}</div>
      </span>
      {canPause && <button class="chip" onClick={() => feedback(day.toggleWeeklyPause(rule))}>{paused ? t("resume") : t("pause")}</button>}
    </div>
  );
}

export function TodayScreen({ ctx }: { ctx: Ctx }) {
  const { day, date, nowMin } = ctx;
  const daily = day.dailyRules, weekly = day.weeklyRules;
  const mandatory = daily.filter((r) => !r.optional), optional = daily.filter((r) => r.optional);
  const p = day.progress();
  const next = nextTimedGoal(mandatory, (r) => day.doneCount(r), nowMin);
  const open = p.total - p.done;
  const streak = day.streak();
  let status = open === 0 ? t("statusAllDone")
    : next ? t("statusNext", fmt(next[1]), next[0].name)
    : t("statusOpen", open, open === 1 ? t("task") : t("tasks"));
  if (streak >= 2) status += "\n" + t("streak", streak);
  // Replay the pop animation each time the day becomes complete.
  const was = useRef(p.complete);
  const popKey = useRef(0);
  useEffect(() => { if (p.complete && !was.current) popKey.current++; was.current = p.complete; });

  return (
    <>
      <div class="eyebrow">{t("todayEyebrow")}</div>
      <h1 class="heading">{t("todayTitle")}</h1>
      <p class="sub">{dateText(date, { weekday: "long", day: "numeric", month: "long" })}</p>
      <Progress done={p.done} total={p.total} style={ctx.ui.get("style", "bars")} complete={p.complete} />
      <div class="status">{status}</div>

      {daily.length + weekly.length === 0 && <div class="celebrate"><h2 class="heading">{t("emptyToday")}</h2><p>{t("emptyHint")}</p></div>}
      {p.total > 0 && p.complete && (
        <div class="celebrate pop" key={popKey.current}><h2 class="heading">{t("dayDone")}</h2><p>{t("dayDoneSub")}</p></div>
      )}
      {mandatory.length > 0 && <>
        <div class="label">{t("mandatory")}</div>
        <div class="card">{mandatory.map((r) => <TaskRow key={r.id} ctx={ctx} rule={r} hot={next?.[0] === r} optional={false} />)}</div>
      </>}
      {optional.length > 0 && <>
        <div class="label">{t("optionalGoals")}</div>
        <div class="card">{optional.map((r) => <TaskRow key={r.id} ctx={ctx} rule={r} hot={false} optional />)}</div>
      </>}
      {weekly.length > 0 && <>
        <div class="label">{t("weekly")}</div>
        <div class="card">{weekly.map((r) => <WeeklyRow key={r.id} ctx={ctx} rule={r} />)}</div>
      </>}
    </>
  );
}
