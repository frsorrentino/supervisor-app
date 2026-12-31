// app-percorsi-in-dolphin-31-12: dove un percorso è un link. App.svelte dà la funzione solo nella finestra di questo PC; altrove è null e i
// percorsi restano testo, sul telefono e al polso compresi.
type Mostra = (percorso: string) => unknown
let mostra = $state.raw<Mostra | null>(null)

export const percorsiPc = { get attivi() { return !!mostra } }
export const setMostraPercorso = (f: Mostra | null) => { mostra = f }
export const mostraPercorso = (p: string) => { void mostra?.(p) }

/** Questo PC: la finestra con l'uid in `state.pc_devices`, o l'API locale (il pannello, che un uid non ce l'ha); sempre con la op offerta. */
export const inQuestoPc = (st: { pc_devices?: string[] | null; ops?: string[] | null }, uid: string | null | undefined, locale: boolean): boolean =>
  !!st.ops?.includes('show_path') && (locale || (!!uid && !!st.pc_devices?.includes(uid)))
