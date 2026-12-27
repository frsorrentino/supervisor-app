import type { Fetched } from './fileActions'

// I file della chat già scaricati, per la durata della chat (Franz, 16/10 15:59: «il condividi da pwa non funziona, dice
// sempre file pronto tocca di nuovo»). Condividi e copia vogliono l'attivazione del tocco ancora viva: su iOS Safari dura
// pochissimo e un await di rete la consuma. Col file già pronto `tap` fa l'azione nello stesso giro del tocco, senza
// nessun await prima; il file lo prepara l'anteprima o l'apertura della card, così basta il primo tocco.
// Le chiavi sono quelle di `fileKey`: cominciano col nome della sessione.
/** Lo stesso file del PC, da qualunque parte lo si chieda (app-file-una-volta-sola-27-12): percorso e misura. Il 27/12 la stessa foto
 *  scendeva una volta per la chat e una per la scheda. Senza misura, o con un
 *  percorso non completo (in due sessioni sono due file), la chiave resta com'è. */
export const sameFile = (key: string): string => (/^[^\n]*\n(\/|[A-Za-z]:[\\/])[^\u0000]*\u0000size=/.test(key) ? key.slice(key.indexOf('\n') + 1) : key)
const ownerOf = (key: string) => key.split('\n')[0]

export class FileStore {
  private pending = new Map<string, Promise<Fetched | null>>()
  private ready = new Map<string, Fetched>()
  /** Le sessioni che hanno chiesto un file: resta finché una è a schermo. */
  private owners = new Map<string, Set<string>>()
  private own(key: string): string {
    const k = sameFile(key), o = this.owners.get(k)
    if (o) o.add(ownerOf(key)); else this.owners.set(k, new Set([ownerOf(key)]))
    return k
  }

  /** Il file già pronto, senza aspettare. */
  peek(key: string): Fetched | undefined {
    return this.ready.get(sameFile(key))
  }

  /** Il file: pronto, in arrivo o da chiedere con `load`. Un fallimento non resta: il tocco dopo riprova. */
  get(key: string, load: () => Promise<Fetched | null>): Promise<Fetched | null> {
    const k = this.own(key)
    const r = this.ready.get(k)
    if (r) return Promise.resolve(r)
    let p = this.pending.get(k)
    if (!p) {
      p = load().catch(() => null)
      this.pending.set(k, p)
      p.then(v => {
        this.pending.delete(k)
        if (v) this.ready.set(k, v)
      })
    }
    return p
  }

  /** L'azione del tocco: col file pronto parte subito, nello stesso giro; altrimenti dopo il file (e il tocco può essere scaduto). */
  tap<T>(key: string, load: () => Promise<Fetched | null>, run: (f: Fetched) => T): T | Promise<T | null> {
    const r = this.ready.get(this.own(key))
    if (r) return run(r)
    return this.get(key, load).then(f => (f ? run(f) : null))
  }

  /** Come `tap` per più file (Condividi tutti): con tutti pronti parte subito, se no dopo l'ultimo; i file che non arrivano restano fuori. */
  tapAll<T>(items: { key: string; load: () => Promise<Fetched | null> }[], run: (fs: Fetched[]) => T): T | Promise<T | null> {
    const ready = items.map(i => this.ready.get(this.own(i.key)))
    if (ready.every(f => f)) return run(ready as Fetched[])
    return Promise.all(items.map(i => this.get(i.key, i.load))).then(fs => {
      const ok = fs.filter((f): f is Fetched => !!f)
      return ok.length ? run(ok) : null
    })
  }

  /** Tiene solo i file delle chat a schermo. */
  keep(sessions: Iterable<string>) {
    const live = new Set(sessions)
    for (const [k, o] of this.owners) {
      if ([...o].some(s => live.has(s)) || this.pending.has(k)) continue
      this.ready.delete(k); this.owners.delete(k)
    }
  }
}
