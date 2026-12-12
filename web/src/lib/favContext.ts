// app-preferiti-12-12: quello che i preferiti chiedono all'app (App.svelte lo mette nel contesto): aggiungere e togliere, subito e con
// l'Annulla di 5 s; il tocco su una voce o su un figlio di un gruppo; una sessione nuova nella cartella; una pratica nuova in un gruppo.
import { getContext } from 'svelte'
import type { CmdResult, Favorite, FavoriteChild } from './contract'

export type FavCtx = {
  add: (path: string, group: boolean, name: string) => void
  remove: (path: string, name: string, group: boolean) => void
  tap: (item: Favorite | FavoriteChild) => void
  launch: (item: FavoriteChild) => void
  newPratica: ((parent: string, name: string, first: string, confirm: boolean) => Promise<CmdResult | null>) | null
  /** Contratto 1.177 (app-ospite-12-12): «Condividi con accesso limitato» sulla cartella; null se il relay non lo sa fare. */
  share?: ((path: string) => void) | null
}

export const FAV_CTX = 'favorites'
/** Null fuori dall'app (i test dei componenti, la plancia senza App): allora le voci non fanno niente. */
export const favCtx = (): FavCtx | null => getContext<FavCtx | undefined>(FAV_CTX) ?? null
