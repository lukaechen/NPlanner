import type { Ctx } from "./app.tsx";
import type { Value } from "./store.ts";
import { t } from "./i18n.ts";

declare const __VERSION__: string;
const isIos = /iPhone|iPad|iPod/.test(navigator.userAgent) || (navigator.platform === "MacIntel" && navigator.maxTouchPoints > 1);
const standalone = (navigator as unknown as { standalone?: boolean }).standalone === true || matchMedia("(display-mode: standalone)").matches;

function Choice({ ctx, k, def, options }: { ctx: Ctx; k: string; def: string; options: [string, string][] }) {
  const cur = ctx.ui.get(k, def);
  return <div class="seg">{options.map(([v, label]) => <button key={v} aria-pressed={cur === v} onClick={() => ctx.ui.set(k, v)}>{label}</button>)}</div>;
}

function exportBackup(ctx: Ctx) {
  const blob = new Blob([JSON.stringify({ app: "nplanner-web", format: 1, savedAt: new Date().toISOString(), data: ctx.prefs.snapshot() })], { type: "application/json" });
  const a = document.createElement("a");
  a.href = URL.createObjectURL(blob);
  a.download = `nplanner-backup-${ctx.date}.json`;
  a.click();
  setTimeout(() => URL.revokeObjectURL(a.href), 10_000);
}

async function importBackup(ctx: Ctx, file: File) {
  try {
    const j = JSON.parse(await file.text());
    const data = j?.data;
    const ok = j?.app === "nplanner-web" && data && typeof data === "object" &&
      Object.values(data).every((v) => ["string", "number", "boolean"].includes(typeof v));
    if (!ok) return alert(t("importBad"));
    if (!confirm(t("importConfirm"))) return;
    await ctx.prefs.replaceAll(data as Record<string, Value>);
    ctx.refresh();
    alert(t("importOk"));
  } catch { alert(t("importBad")); }
}

export function SettingsScreen({ ctx }: { ctx: Ctx }) {
  const dismissed = ctx.ui.get("installDismissed", "0") === "1";
  return (
    <>
      <div class="eyebrow">{t("settingsEyebrow")}</div>
      <h1 class="heading">{t("settingsTitle")}</h1>
      <p class="sub">{t("settingsSub")}</p>

      {isIos && !standalone && !dismissed && (
        <div class="banner"><b>{t("installTitle")}</b>{t("installIos")}
          <div class="btns"><button class="btn" onClick={() => ctx.ui.set("installDismissed", "1")}>{t("installDismiss")}</button></div></div>
      )}

      <div class="label">{t("appearance")}</div>
      <Choice ctx={ctx} k="theme" def="auto" options={[["auto", t("themeAuto")], ["light", t("themeLight")], ["dark", t("themeDark")]]} />
      <div class="label">{t("language")}</div>
      <Choice ctx={ctx} k="lang" def={navigator.language?.startsWith("de") ? "de" : "en"} options={[["de", "Deutsch"], ["en", "English"]]} />
      <div class="label">{t("progressStyle")}</div>
      <Choice ctx={ctx} k="style" def="bars" options={[["bars", t("styleBars")], ["ring", t("styleRing")]]} />
      <div class="label">{t("heading")}</div>
      <Choice ctx={ctx} k="heading" def="dot" options={[["dot", t("headingDot")], ["serif", t("headingSerif")]]} />
      <div class="label">{t("sounds")}</div>
      <Choice ctx={ctx} k="sound" def="1" options={[["1", t("yes")], ["0", t("no")]]} />

      <div class="label">{t("restSeconds")}</div>
      <Choice ctx={ctx} k="rest" def="90" options={[["60", "60"], ["90", "90"], ["120", "120"], ["180", "180"]]} />

      <div class="label">{t("backup")}</div>
      <p class="hint">{t("backupHint")}</p>
      <div class="btns">
        <button class="btn primary" onClick={() => exportBackup(ctx)}>{t("exportBtn")}</button>
        <label class="btn" style="cursor:pointer">{t("importBtn")}
          <input type="file" accept="application/json,.json" hidden onChange={(e) => { const f = e.currentTarget.files?.[0]; e.currentTarget.value = ""; if (f) importBackup(ctx, f); }} /></label>
      </div>
      <p class="hint" style="margin-top:28px">NPlanner Web · {t("version", __VERSION__)}</p>
    </>
  );
}
