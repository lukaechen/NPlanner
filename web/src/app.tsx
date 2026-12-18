import { useEffect, useMemo, useState } from "preact/hooks";
import type { IdbPrefs } from "./store.ts";
import { type Day, today as todayOf, minuteOfDay } from "./dates.ts";
import { type Rule, NpDay, parseRules, serializeRules, newRule } from "./logic.ts";
import { type Lang, setLang, t } from "./i18n.ts";
import { TodayScreen } from "./today.tsx";
import { GoalsScreen } from "./goals.tsx";
import { HistoryScreen } from "./history.tsx";
import { SettingsScreen } from "./settings.tsx";
import { TrainingScreen } from "./training.tsx";

export type Tab = "today" | "goals" | "training" | "history" | "settings";
export interface Ctx {
  prefs: IdbPrefs; rules: Rule[]; date: Day; nowMin: number; day: NpDay;
  saveRules(rules: Rule[]): void; refresh(): void;
  ui: { get(key: string, def: string): string; set(key: string, v: string): void };
}

function loadRules(prefs: IdbPrefs): Rule[] {
  const raw = prefs.getString("rules", "");
  if (!raw) return [];
  try { return parseRules(raw); } catch { return []; }
}
const detectLang = (): Lang => (navigator.language?.startsWith("de") ? "de" : "en");

export function App({ prefs }: { prefs: IdbPrefs }) {
  const [, setRev] = useState(0);
  const refresh = () => setRev((n) => n + 1);
  const [tab, setTab] = useState<Tab>(() => (prefs.getString("active_workout", "") ? "training" : "today"));
  const [now, setNow] = useState(() => ({ date: todayOf(), min: minuteOfDay() }));

  // Keep "today" right across midnight and after the app was in the background.
  useEffect(() => {
    const tick = () => setNow({ date: todayOf(), min: minuteOfDay() });
    const id = setInterval(tick, 30_000);
    document.addEventListener("visibilitychange", tick);
    return () => { clearInterval(id); document.removeEventListener("visibilitychange", tick); };
  }, []);

  const ui = useMemo(() => ({
    get: (k: string, d: string) => prefs.getString(`ui:${k}`, d),
    set: (k: string, v: string) => { prefs.edit().putString(`ui:${k}`, v).apply(); refresh(); },
  }), [prefs]);

  const lang = (ui.get("lang", detectLang()) as Lang);
  setLang(lang);
  const theme = ui.get("theme", "auto");
  const heading = ui.get("heading", "dot");
  useEffect(() => {
    const mq = matchMedia("(prefers-color-scheme: light)");
    const apply = () => {
      const light = theme === "light" || (theme === "auto" && mq.matches);
      document.documentElement.dataset.theme = light ? "light" : "dark";
      document.querySelector('meta[name="theme-color"]')?.setAttribute("content", light ? "#f8f8f5" : "#080808");
    };
    apply(); mq.addEventListener("change", apply);
    return () => mq.removeEventListener("change", apply);
  }, [theme]);
  useEffect(() => { document.documentElement.dataset.heading = heading; }, [heading]);

  const rules = loadRules(prefs);
  const ctx: Ctx = {
    prefs, rules, date: now.date, nowMin: now.min, ui, refresh,
    day: new NpDay(prefs, rules, now.date),
    saveRules: (next) => { prefs.edit().putString("rules", serializeRules(next)).apply(); new NpDay(prefs, next, now.date).persistTodaySnapshot(); refresh(); },
  };

  const tabs: [Tab, string][] = [["today", t("today")], ["goals", t("goals")], ["training", t("training")], ["history", t("history")], ["settings", t("settings")]];
  return (
    <div class="shell">
      <main class="page">
        {prefs.failed && <div class="banner"><b>{t("storageFail")}</b></div>}
        {tab === "today" && <TodayScreen ctx={ctx} />}
        {tab === "goals" && <GoalsScreen ctx={ctx} />}
        {tab === "training" && <TrainingScreen ctx={ctx} />}
        {tab === "history" && <HistoryScreen ctx={ctx} />}
        {tab === "settings" && <SettingsScreen ctx={ctx} />}
      </main>
      <nav class="nav">
        {tabs.map(([k, label]) => <button key={k} aria-current={tab === k ? "page" : undefined} onClick={() => setTab(k)}>{label}</button>)}
      </nav>
    </div>
  );
}
export { newRule };
