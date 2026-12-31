// app-chat-prima-31-12 (Franz 31/12 18:11: «spesso il primo caricamento delle sessioni è più lungo»). Chrome tiene al più sei richieste insieme verso lo stesso indirizzo, e
// una è il flusso dello stato: con `kpi` e `timeline` a 10-17 secondi la conversazione restava in coda nel browser. Le letture della home, che possono essere lente, passano
// da qui: partono dopo la prima chat e sono al più due insieme, tre con una pagina aperta, la cui lettura passa davanti. Tutte le altre non aspettano.
/** In ordine: prima i numeri che la home mostra subito, per ultimi i conti. */
export const LENTE = ['kpi', 'timeline', 'night', 'done', 'agenda', 'monitors', 'fd_runs', 'conti']

export class Corsia {
  /** C'è una pagina aperta: quello che si chiede adesso lo sta aspettando chi guarda. */
  pagina = false
  private aperta = false
  private volo = 0
  private fila: { via: () => void; posto: number }[] = []

  /** Aspetta il proprio turno; quello che torna si chiama a lettura finita e libera il posto. */
  async entra(op: string): Promise<() => void> {
    const posto = LENTE.indexOf(op)
    if (posto < 0) return () => {}
    await new Promise<void>(via => { this.fila.push({ via, posto: this.pagina ? -1 : posto }); this.fila.sort((a, b) => a.posto - b.posto); this.muovi() })
    let fuori = false
    return () => { if (!fuori) { fuori = true; this.volo--; this.muovi() } }
  }
  /** La prima chat si legge, o non ce n'è una da aspettare. */
  apri() { this.aperta = true; this.muovi() }
  private muovi() { while (this.aperta && this.fila.length && this.volo < (this.pagina ? 3 : 2)) { this.volo++; this.fila.shift()!.via() } }
}
