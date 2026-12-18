import { deTraining, enTraining } from "./i18n-training.ts";

export type Lang = "de" | "en";

const de = {
  ...deTraining,
  today: "Heute", goals: "Ziele", history: "Verlauf", settings: "Einstellungen",
  todayEyebrow: "HEUTE", todayTitle: "Heute",
  open: "OFFEN", allDone: "FERTIG", dayDone: "Alles erledigt", dayDoneSub: "Der Tag ist geschafft.",
  mandatory: "AUFGABEN", optionalGoals: "OPTIONAL", weekly: "DIESE WOCHE",
  statusAllDone: "Alles erledigt.", statusNext: "Als Nächstes {0}: {1}", statusOpen: "{0} {1} offen",
  task: "Aufgabe", tasks: "Aufgaben", streak: "{0} Tage in Folge",
  everyLabelMin: "alle {0} Min", everyLabelH: "alle {0} Std", everyLabelHM: "alle {0} Std {1} Min",
  intervalSub: "{0} · {1}/{2}",
  weeklyDone: "Heute erledigt · {0}× pro Woche", weeklyOpen: "{0}× pro Woche", pause: "Heute aussetzen", resume: "Pause beenden", paused: "Pausiert",
  emptyToday: "Noch keine Ziele.", emptyHint: "Lege unter Ziele deine erste Aufgabe an.",
  // setup
  goalsEyebrow: "ROUTINEN", goalsTitle: "Ziele", goalsSub: "Aufgaben und Wochenziele verwalten",
  add: "Ziel hinzufügen", newGoal: "NEUES ZIEL", editGoal: "ZIEL BEARBEITEN",
  name: "Name", kind: "Art", fixed: "Feste Uhrzeit", interval: "Im Zeitabstand", allday: "Ganztägig", onetime: "Einmalig", weeklyKind: "Wochenziel",
  time: "Uhrzeit", from: "Von", to: "Bis", every: "Alle (Min)", weekdays: "Wochentage", perWeek: "Mal pro Woche", dueOn: "Fällig am", withTime: "Mit Uhrzeit",
  optionalToggle: "Optional (zählt nicht für den Tag)", repeat: "Wiederholung", repeatWeekly: "Wöchentlich", repeatEveryWeeks: "Alle {0} Wochen", repeatMonthly: "Monatlich", repeatYearly: "Jährlich",
  repeatEveryN: "Alle", repeatStart: "Ab",
  save: "Speichern", cancel: "Abbrechen", archive: "Archivieren", unarchive: "Wiederherstellen", del: "Löschen", archived: "ARCHIVIERT",
  confirmDelete: "„{0}“ endgültig löschen?", nameRequired: "Bitte einen Namen eingeben.", daysRequired: "Bitte mindestens einen Wochentag wählen.", dateRequired: "Bitte ein Datum wählen.",
  overdue: "Überfällig · ", optionalTag: "Optional · {0}",
  days: ["Mo", "Di", "Mi", "Do", "Fr", "Sa", "So"], everyDay: "Täglich", weekdaysShort: "Mo–Fr", weekend: "Sa, So",
  // history
  historyEyebrow: "RÜCKBLICK", historyTitle: "Verlauf", historySub: "Deine Tage im Überblick",
  last7: "7 Tage", last30: "30 Tage", thatDay: "An diesem Tag", noData: "Keine Daten.", futureDay: "Noch nicht erreicht.",
  // settings
  settingsEyebrow: "APP", settingsTitle: "Einstellungen", settingsSub: "Darstellung, Daten und Backup",
  appearance: "Darstellung", themeAuto: "Auto", themeLight: "Hell", themeDark: "Dunkel", language: "Sprache",
  progressStyle: "Tagesfortschritt", styleBars: "Balken", styleRing: "Kreis", heading: "Überschriften", headingDot: "Punktschrift", headingSerif: "Serif",
  sounds: "Ton beim Abhaken",
  backup: "Backup", exportBtn: "Backup speichern", importBtn: "Backup laden",
  backupHint: "Die Daten liegen nur auf diesem Gerät. Speichere regelmäßig ein Backup in Dateien oder iCloud Drive.",
  importOk: "Backup geladen.", importBad: "Datei ist kein NPlanner-Backup.", importConfirm: "Alle Daten auf diesem Gerät werden durch das Backup ersetzt. Fortfahren?",
  storageFail: "Speichern fehlgeschlagen. Backup erstellen!", storagePersist: "Dauerhafter Speicher: {0}", yes: "ja", no: "nein",
  installTitle: "Als App installieren", installIos: "In Safari auf Teilen tippen, dann „Zum Home-Bildschirm“.", installDismiss: "Verstanden",
  version: "Version {0}",
} as const;

const en: Record<keyof typeof de, string | readonly string[]> = {
  ...enTraining,
  today: "Today", goals: "Goals", history: "History", settings: "Settings",
  todayEyebrow: "TODAY", todayTitle: "Today",
  open: "OPEN", allDone: "DONE", dayDone: "All done", dayDoneSub: "The day is complete.",
  mandatory: "TASKS", optionalGoals: "OPTIONAL", weekly: "THIS WEEK",
  statusAllDone: "All done.", statusNext: "Next at {0}: {1}", statusOpen: "{0} {1} open",
  task: "task", tasks: "tasks", streak: "{0} days in a row",
  everyLabelMin: "every {0} min", everyLabelH: "every {0} h", everyLabelHM: "every {0} h {1} min",
  intervalSub: "{0} · {1}/{2}",
  weeklyDone: "Done today · {0}× per week", weeklyOpen: "{0}× per week", pause: "Skip today", resume: "End pause", paused: "Paused",
  emptyToday: "No goals yet.", emptyHint: "Add your first task under Goals.",
  goalsEyebrow: "ROUTINES", goalsTitle: "Goals", goalsSub: "Manage tasks and weekly goals",
  add: "Add goal", newGoal: "NEW GOAL", editGoal: "EDIT GOAL",
  name: "Name", kind: "Type", fixed: "Fixed time", interval: "At intervals", allday: "All day", onetime: "One time", weeklyKind: "Weekly goal",
  time: "Time", from: "From", to: "To", every: "Every (min)", weekdays: "Weekdays", perWeek: "times per week", dueOn: "Due on", withTime: "With time",
  optionalToggle: "Optional (does not count for the day)", repeat: "Repeat", repeatWeekly: "Weekly", repeatEveryWeeks: "Every {0} weeks", repeatMonthly: "Monthly", repeatYearly: "Yearly",
  repeatEveryN: "Every", repeatStart: "From",
  save: "Save", cancel: "Cancel", archive: "Archive", unarchive: "Restore", del: "Delete", archived: "ARCHIVED",
  confirmDelete: "Delete “{0}” for good?", nameRequired: "Please enter a name.", daysRequired: "Please pick at least one weekday.", dateRequired: "Please pick a date.",
  overdue: "Overdue · ", optionalTag: "Optional · {0}",
  days: ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"], everyDay: "Every day", weekdaysShort: "Mon–Fri", weekend: "Sat, Sun",
  historyEyebrow: "REVIEW", historyTitle: "History", historySub: "Your days at a glance",
  last7: "7 days", last30: "30 days", thatDay: "That day", noData: "No data.", futureDay: "Not reached yet.",
  settingsEyebrow: "APP", settingsTitle: "Settings", settingsSub: "Appearance, data and backup",
  appearance: "Appearance", themeAuto: "Auto", themeLight: "Light", themeDark: "Dark", language: "Language",
  progressStyle: "Daily progress", styleBars: "Bars", styleRing: "Ring", heading: "Headings", headingDot: "Dot matrix", headingSerif: "Serif",
  sounds: "Sound when ticking off",
  backup: "Backup", exportBtn: "Save backup", importBtn: "Load backup",
  backupHint: "Your data lives only on this device. Save a backup to Files or iCloud Drive now and then.",
  importOk: "Backup loaded.", importBad: "File is not an NPlanner backup.", importConfirm: "All data on this device will be replaced by the backup. Continue?",
  storageFail: "Saving failed. Make a backup!", storagePersist: "Persistent storage: {0}", yes: "yes", no: "no",
  installTitle: "Install as app", installIos: "In Safari tap Share, then “Add to Home Screen”.", installDismiss: "Got it",
  version: "Version {0}",
};

export type Key = keyof typeof de;
const dict = { de, en } as const;
let lang: Lang = "de";
export const setLang = (l: Lang) => { lang = l; document.documentElement.lang = l; };
export const getLang = () => lang;
export const locale = () => (lang === "de" ? "de-AT" : "en-GB");

export function t(key: Key, ...args: (string | number)[]): string {
  const v = dict[lang][key];
  const s = typeof v === "string" ? v : String(v);
  return s.replace(/\{(\d+)\}/g, (_, i) => String(args[+i] ?? ""));
}
export const dayNames = (): readonly string[] => dict[lang].days as readonly string[];
