import { useState } from "preact/hooks";
import type { Ctx } from "./app.tsx";
import { type Rule, type RuleKind, newRule } from "./logic.ts";
import { fmt, scheduleLabel } from "./format.ts";
import { dayNames, t } from "./i18n.ts";

const toMin = (v: string) => { const [h, m] = v.split(":").map(Number); return (h || 0) * 60 + (m || 0); };
const KINDS: [RuleKind, "fixed" | "interval" | "allday" | "onetime" | "weeklyKind"][] =
  [["FIXED", "fixed"], ["INTERVAL", "interval"], ["ALLDAY", "allday"], ["ONE_TIME", "onetime"], ["WEEKLY", "weeklyKind"]];

function Editor({ ctx, initial, onClose }: { ctx: Ctx; initial: Rule | null; onClose: () => void }) {
  const [r, setR] = useState<Rule>(() => initial ?? newRule({
    id: crypto.randomUUID(), name: "", days: [1, 2, 3, 4, 5, 6, 7], createdDate: ctx.date, oneTimeDate: ctx.date, repeatFrom: ctx.date,
  }));
  const [err, setErr] = useState("");
  const set = (p: Partial<Rule>) => setR({ ...r, ...p });
  const showDays = r.kind === "FIXED" || r.kind === "INTERVAL" || r.kind === "ALLDAY";
  const showRepeat = r.kind === "FIXED" || r.kind === "ALLDAY";

  const save = () => {
    const name = r.name.trim();
    if (!name) return setErr(t("nameRequired"));
    if (showDays && !r.days.length && !(r.repeatUnit === "MONTH" || r.repeatUnit === "YEAR")) return setErr(t("daysRequired"));
    if (r.kind === "ONE_TIME" && !r.oneTimeDate) return setErr(t("dateRequired"));
    const next = { ...r, name, to: Math.max(r.to, r.from), every: Math.max(15, r.every) };
    ctx.saveRules(initial ? ctx.rules.map((x) => (x.id === r.id ? next : x)) : [...ctx.rules, next]);
    onClose();
  };
  const remove = () => { if (confirm(t("confirmDelete", r.name))) { ctx.saveRules(ctx.rules.filter((x) => x.id !== r.id)); onClose(); } };
  const archive = () => { ctx.saveRules(ctx.rules.map((x) => (x.id === r.id ? { ...x, archived: !x.archived } : x))); onClose(); };

  return (
    <div class="sheet-bg" onClick={(e) => e.target === e.currentTarget && onClose()}>
      <div class="sheet">
        <div class="eyebrow">{initial ? t("editGoal") : t("newGoal")}</div>
        <label class="field"><span>{t("name")}</span>
          <input type="text" value={r.name} maxLength={80} autofocus={!initial} onInput={(e) => set({ name: e.currentTarget.value })} /></label>
        <div class="field"><span>{t("kind")}</span>
          <div class="seg" style="flex-wrap:wrap;border-radius:var(--r-m)">
            {KINDS.map(([k, label]) => <button key={k} aria-pressed={r.kind === k} onClick={() => set({ kind: k })}>{t(label)}</button>)}
          </div></div>

        {r.kind === "FIXED" && <label class="field"><span>{t("time")}</span>
          <input type="time" value={fmt(r.time)} onInput={(e) => set({ time: toMin(e.currentTarget.value) })} /></label>}
        {r.kind === "INTERVAL" && <>
          <label class="field"><span>{t("from")}</span><input type="time" value={fmt(r.from)} onInput={(e) => set({ from: toMin(e.currentTarget.value) })} /></label>
          <label class="field"><span>{t("to")}</span><input type="time" value={fmt(r.to)} onInput={(e) => set({ to: toMin(e.currentTarget.value) })} /></label>
          <label class="field"><span>{t("every")}</span><input type="number" min={15} step={5} value={r.every} onInput={(e) => set({ every: +e.currentTarget.value || 15 })} /></label>
        </>}
        {r.kind === "WEEKLY" && <label class="field"><span>{t("perWeek")}</span>
          <input type="number" min={1} max={14} value={r.weeklyTarget} onInput={(e) => set({ weeklyTarget: Math.min(14, Math.max(1, +e.currentTarget.value || 1)) })} /></label>}
        {r.kind === "ONE_TIME" && <>
          <label class="field"><span>{t("dueOn")}</span><input type="date" value={r.oneTimeDate} onInput={(e) => set({ oneTimeDate: e.currentTarget.value })} /></label>
          <label class="toggle"><input type="checkbox" checked={r.timed} onChange={(e) => set({ timed: e.currentTarget.checked })} />{t("withTime")}</label>
          {r.timed && <label class="field"><span>{t("time")}</span><input type="time" value={fmt(r.time)} onInput={(e) => set({ time: toMin(e.currentTarget.value) })} /></label>}
        </>}

        {showDays && <div class="field"><span>{t("weekdays")}</span>
          <div class="days">{dayNames().map((d, i) => (
            <button key={d} aria-pressed={r.days.includes(i + 1)}
              onClick={() => set({ days: r.days.includes(i + 1) ? r.days.filter((x) => x !== i + 1) : [...r.days, i + 1].sort() })}>{d.slice(0, 2)}</button>))}
          </div></div>}

        {showRepeat && <>
          <label class="field"><span>{t("repeat")}</span>
            <select value={r.repeatUnit} onChange={(e) => set({ repeatUnit: e.currentTarget.value as Rule["repeatUnit"], repeatEvery: 1, repeatFrom: r.repeatFrom || ctx.date })}>
              <option value="">{t("repeatWeekly")}</option>
              <option value="WEEK">{t("repeatEveryWeeks", "n")}</option>
              <option value="MONTH">{t("repeatMonthly")}</option>
              <option value="YEAR">{t("repeatYearly")}</option>
            </select></label>
          {r.repeatUnit && <>
            <label class="field"><span>{t("repeatEveryN")}</span><input type="number" min={1} max={52} value={r.repeatEvery} onInput={(e) => set({ repeatEvery: Math.min(52, Math.max(1, +e.currentTarget.value || 1)) })} /></label>
            <label class="field"><span>{t("repeatStart")}</span><input type="date" value={r.repeatFrom} onInput={(e) => set({ repeatFrom: e.currentTarget.value })} /></label>
          </>}
        </>}

        {r.kind !== "WEEKLY" && <label class="toggle"><input type="checkbox" checked={r.optional} onChange={(e) => set({ optional: e.currentTarget.checked })} />{t("optionalToggle")}</label>}
        {err && <p class="err">{err}</p>}
        <div class="btns">
          <button class="btn primary" onClick={save}>{t("save")}</button>
          <button class="btn" onClick={onClose}>{t("cancel")}</button>
          {initial && <button class="btn" onClick={archive}>{initial.archived ? t("unarchive") : t("archive")}</button>}
          {initial && <button class="btn danger" onClick={remove}>{t("del")}</button>}
        </div>
      </div>
    </div>
  );
}

export function GoalsScreen({ ctx }: { ctx: Ctx }) {
  const [edit, setEdit] = useState<Rule | "new" | null>(null);
  const active = ctx.rules.filter((r) => !r.archived), archived = ctx.rules.filter((r) => r.archived);
  const list = (rs: Rule[]) => <div class="card">{rs.map((r) => (
    <button key={r.id} class="row" onClick={() => setEdit(r)}>
      <span class="grow"><div class="title">{r.name}</div><div class="meta">{scheduleLabel(r, ctx.date)}</div></span>
    </button>))}</div>;
  return (
    <>
      <div class="eyebrow">{t("goalsEyebrow")}</div>
      <h1 class="heading">{t("goalsTitle")}</h1>
      <p class="sub">{t("goalsSub")}</p>
      {active.length > 0 && list(active)}
      <button class="btn primary fab" onClick={() => setEdit("new")}>{t("add")}</button>
      {archived.length > 0 && <><div class="label">{t("archived")}</div>{list(archived)}</>}
      {edit && <Editor ctx={ctx} initial={edit === "new" ? null : edit} onClose={() => setEdit(null)} />}
    </>
  );
}
