import { render } from "preact";
import "./styles.css";
import { IdbPrefs } from "./store.ts";
import { App } from "./app.tsx";

async function start() {
  const prefs = await IdbPrefs.load();
  // Ask the browser not to evict our data under storage pressure; iOS grants this for installed apps.
  navigator.storage?.persist?.().catch(() => {});
  render(<App prefs={prefs} />, document.getElementById("app")!);
  if ("serviceWorker" in navigator && import.meta.env.PROD) navigator.serviceWorker.register("./sw.js").catch(() => {});
}
start();
