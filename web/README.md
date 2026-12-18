# NPlanner Web (PWA)

Web version of NPlanner for iPhone (and anything else with a browser). Not a conversion of the Android code: a TypeScript port
of the same logic (`src/logic.ts` ports `NPlannerDayLogic.kt`, tests in `test/` port `NPlannerLogicTest.kt`) with the same
storage keys, so the behaviour matches.

## Status

| Area | State |
|---|---|
| Today, goals, weekly goals, history, streak, backup (JSON file) | done |
| Training: exercises (incl. AI import), classic workouts, live mode with rest timer, log mode, records with chart | done |
| Timer workouts (AMRAP, For Time, EMOM), exercise images/videos, muscle maps | planned |
| Constellation / flower progress, snow, NType font | planned / not possible (font licence) |
| Home screen widgets, reminders, Drive backup, in-app updater | not possible on an iPhone PWA |

## Run

```bash
cd web
npm ci
npm test        # logic tests (node:test, no extra dependency)
npm run dev
npm run build   # output in web/dist
```

## Install on an iPhone

Open the page in Safari, tap Share, then "Add to Home Screen". Data lives on the device (IndexedDB). Use Settings, Backup now and then.

## Deploy

`.github/workflows/web.yml` builds on every push and deploys to GitHub Pages from `main`.
One-time setup: repository Settings, Pages, Source = GitHub Actions.
