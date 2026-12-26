// Le barre del Model Picker (Franz 16/12 via master, opzione B; mockup proposta-home.html): velocità, qualità e costo da 1 a 5. Sono un
// GIUDIZIO INDICATIVO, non una misura: il picker lo scrive. Il costo è ancorato al listino Anthropic (prezzo d'ingresso per milione di
// token): Fable 5.2 il più caro, Haiku il meno. La tabella sta qui, non nel contratto: per cambiare un valore basta un commit.
// Chiave = id del modello senza la variante «[1m]»; un modello senza riga non ha barre.

export type Bars = { speed: number; quality: number; cost: number; source: string }

export const MODEL_BARS: Record<string, Bars> = {
  'claude-opus-5-6': { speed: 3, quality: 5, cost: 4, source: 'listino $4/MTok in; velocità un filo sopra 5.5, qualità come 5.5: giudizio' },
  'claude-sonnet-5-6': { speed: 4, quality: 4, cost: 2, source: 'listino $2/MTok in; velocità e qualità: giudizio' },
  'claude-opus-5-5': { speed: 2, quality: 5, cost: 4, source: 'listino $4/MTok in; velocità e qualità: giudizio' },
  'claude-sonnet-5-5': { speed: 4, quality: 4, cost: 2, source: 'listino $2/MTok in; velocità e qualità: giudizio' },
  'claude-haiku-5-5': { speed: 5, quality: 3, cost: 1, source: 'il più economico e veloce; giudizio' },
  'claude-fable-5-1': { speed: 3, quality: 3, cost: 5, source: 'listino $10/MTok in, il più caro, sopra 5.2; qualità un filo sotto 5.2: giudizio' },
  'claude-fable-5-2': { speed: 3, quality: 4, cost: 5, source: 'listino $8/MTok in, il più caro; velocità e qualità: giudizio' },
}

/** Le barre di un modello, o null se la tabella non lo conosce. */
export function barsOf(id: string | null | undefined): Bars | null {
  if (!id) return null
  return MODEL_BARS[id.split('[')[0]] ?? null
}
