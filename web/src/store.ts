// Same idea as NPlannerPreferences on Android: one flat key-value map with the same keys and
// JSON shapes ("rules", "done:<date>:<id>", "snap:<date>", ...), kept in memory and mirrored to IndexedDB.
export type Value = string | number | boolean;

export interface Prefs {
  getString(key: string, def: string): string;
  getInt(key: string, def: number): number;
  getBoolean(key: string, def: boolean): boolean;
  contains(key: string): boolean;
  /** Changes become visible on apply(), like SharedPreferences.Editor. */
  edit(): Editor;
  keys(): string[];
}
export interface Editor {
  putString(key: string, v: string): Editor;
  putInt(key: string, v: number): Editor;
  putBoolean(key: string, v: boolean): Editor;
  remove(key: string): Editor;
  apply(): void;
}

export class MemoryPrefs implements Prefs {
  protected values = new Map<string, Value>();
  protected onChange: (changed: [string, Value | undefined][]) => void = () => {};
  getString(key: string, def: string) { const v = this.values.get(key); return typeof v === "string" ? v : def; }
  getInt(key: string, def: number) { const v = this.values.get(key); return typeof v === "number" ? v : def; }
  getBoolean(key: string, def: boolean) { const v = this.values.get(key); return typeof v === "boolean" ? v : def; }
  contains(key: string) { return this.values.has(key); }
  keys() { return [...this.values.keys()]; }
  edit(): Editor {
    const ops: [string, Value | undefined][] = [];
    const e: Editor = {
      putString: (k, v) => (ops.push([k, v]), e),
      putInt: (k, v) => (ops.push([k, v]), e),
      putBoolean: (k, v) => (ops.push([k, v]), e),
      remove: (k) => (ops.push([k, undefined]), e),
      apply: () => {
        for (const [k, v] of ops) v === undefined ? this.values.delete(k) : this.values.set(k, v);
        this.onChange(ops);
        ops.length = 0;
      },
    };
    return e;
  }
}

const DB = "nplanner-web", STORE = "kv";
const open = () => new Promise<IDBDatabase>((res, rej) => {
  const r = indexedDB.open(DB, 1);
  r.onupgradeneeded = () => r.result.createObjectStore(STORE);
  r.onsuccess = () => res(r.result);
  r.onerror = () => rej(r.error);
});
const done = (t: IDBTransaction) => new Promise<void>((res, rej) => { t.oncomplete = () => res(); t.onerror = () => rej(t.error); t.onabort = () => rej(t.error); });

export class IdbPrefs extends MemoryPrefs {
  private db!: IDBDatabase;
  /** Set when a write to IndexedDB failed, so the UI can warn instead of losing data silently. */
  failed = false;
  static async load(): Promise<IdbPrefs> {
    const p = new IdbPrefs();
    p.db = await open();
    const t = p.db.transaction(STORE, "readonly");
    const keys = t.objectStore(STORE).getAllKeys(), vals = t.objectStore(STORE).getAll();
    await done(t);
    (keys.result as string[]).forEach((k, i) => p.values.set(k, vals.result[i]));
    p.onChange = (ops) => p.persist(ops);
    return p;
  }
  private persist(ops: [string, Value | undefined][]) {
    const t = this.db.transaction(STORE, "readwrite");
    const s = t.objectStore(STORE);
    for (const [k, v] of ops) v === undefined ? s.delete(k) : s.put(v, k);
    done(t).catch(() => { this.failed = true; });
  }
  /** Replaces everything (backup restore). */
  async replaceAll(entries: Record<string, Value>) {
    const t = this.db.transaction(STORE, "readwrite");
    const s = t.objectStore(STORE);
    s.clear();
    for (const [k, v] of Object.entries(entries)) s.put(v, k);
    await done(t);
    this.values = new Map(Object.entries(entries));
  }
  snapshot(): Record<string, Value> { return Object.fromEntries(this.values); }
}
