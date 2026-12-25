/**
 * Le parole mentre una sessione pensa (app-parole-pensiero-25-12): al posto di «sta pensando», una parola scherzosa al gerundio, senza
 * «sto», come quelle del terminale di Claude Code (Franz 25/12 01:30); i passi veri restano in prima persona. Il gemello di
 * Pensiero.kt: stesso elenco e stesso conto, provati sugli stessi casi (core/src/test/resources/pensiero-cases.json). La parola
 * viene dal nome della sessione, dall'inizio del turno e dalla finestra di 20 secondi: telefono, web e orologio dicono la stessa nello
 * stesso momento senza passarsela. Sono 67, un numero primo: con qualunque passo si girano tutte prima di ripetersi.
 */
export const PAROLE: readonly string[] = [
  // pensare
  'rimuginando', 'almanaccando', 'arzigogolando', 'lambiccandomi', 'cogitando',
  'ruminando', 'ponderando', 'elucubrando', 'filosofeggiando', 'scervellandomi',
  'escogitando', 'divagando',
  // confondersi
  'scombussolandomi', 'raccapezzandomi', 'ricomponendomi', 'cincischiando', 'tergiversando',
  'ciondolando', 'farfugliando', 'gingillandomi', 'traccheggiando',
  // cucinare
  'impastando', 'lievitando', 'sobbollendo', 'infornando', 'soffriggendo',
  'montando a neve', 'fermentando', 'mantecando', 'tagliando alla julienne', 'filtrando il caffè',
  'sfogliando la cipolla', 'girando il ragù',
  // gironzolare
  'gironzolando', 'bighellonando', 'zampettando', 'andando a zigzag', 'caracollando',
  'sgusciando', 'camminando sulla luna', 'volteggiando', 'levitando', 'girovagando',
  // armeggiare
  'armeggiando', 'smanettando', 'cesellando', 'sbrogliando la matassa', 'rammendando',
  'mettendo insieme i pezzi',
  // natura e scienza
  'germogliando', 'cristallizzando', "covando l'idea", 'facendo fotosintesi', 'orbitando',
  'sublimando', 'trasmutando', 'impollinando', 'ondeggiando',
  // spettacolo
  'gesticolando', 'strimpellando', 'strombazzando', 'ancheggiando', 'saltellando',
  'piroettando', 'facendo baccano', 'improvvisando in jazz', 'pontificando',
]

const FINESTRA_S = 20

/** `turn` = l'inizio del turno, `now` = adesso, in secondi. Coi puntini. */
export function pensiero(session: string, turn: number, now: number): string {
  // FNV-1a a 32 bit sui byte UTF-8, uguale in Kotlin.
  let h = 0x811c9dc5
  for (const b of new TextEncoder().encode(`${session}|${turn}`)) h = Math.imul(h ^ b, 0x01000193) >>> 0
  const n = PAROLE.length
  const step = 1 + (Math.floor(h / n) % (n - 1))
  const k = Math.floor(Math.max(0, now - turn) / FINESTRA_S) % n
  return `${PAROLE[((h % n) + k * step) % n]}…`
}
