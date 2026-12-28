<script lang="ts">
  import { untrack } from 'svelte'
  import type { CmdResult, ResultsSummary } from './contract'
  import { mode } from './lavoriAree'
  import { loadWorks, worksFailed, worksOf } from './worksStore.svelte'
  import { newCmd } from './transport'
  import { t } from './t'
  import LavoriAree from './LavoriAree.svelte'
  import ResultsRow from './ResultsRow.svelte'
  // La scheda «Lavori» della sessione (app-lavori-per-aree-27-12): legge l'op `works` quando è aperta e la mostra; con solo file consegnati
  // mostra la pagina dei file di prima. `onCount` dà alla riga di icone il numero verde dei risultati non visti, dallo stato.
  let { run, look, session, rev, fresh, summary, active, now, asked = null, still = false, onFile, onAll, onChat, onCount }: {
    run: (c: ReturnType<typeof newCmd>) => Promise<CmdResult | null>
    /** Le miniature si chiedono in silenzio: una che manca, o una copertina che il PC non conosce, lascia l'icona o la piccola, senza avvisi. */
    look: (c: ReturnType<typeof newCmd>) => Promise<CmdResult | null>; session: string; rev: string | null; fresh: number; summary: ResultsSummary | null | undefined
    active: boolean; now: number; asked?: string | null; still?: boolean; onFile: (id: string | null) => void; onAll: () => void; onChat: ((at: number) => void) | null
    onCount: ((fresh: number, all: number) => void) | null
  } = $props()
  const page = $derived(worksOf(session))
  let tries = $state(0)
  $effect(() => { void tries; if (active) { const r = rev; untrack(() => void loadWorks(run, session, r)) } })
  $effect(() => { const n = fresh; untrack(() => onCount?.(n, 1)) })
  $effect(() => () => untrack(() => onCount?.(0, 0)))
</script>

{#if page && mode(page) === 'files'}
  <div class="files" data-rows><ResultsRow {run} {session} {summary} bare own onOpen={onFile} /></div>
{:else if page}<LavoriAree {page} {now} {asked} {still} run={look} {onFile} {onAll} {onChat} />
{:else if worksFailed(session)}<p class="none">{t.worksFailedRead} <button type="button" onclick={() => tries++}>{t.watchRetry}</button></p>
{:else}<p class="none" role="status">{t.worksReading}</p>{/if}

<style>
  .files { background: var(--s1); border: 1px solid var(--line); border-radius: 14px; overflow: hidden; }
  .none { margin: 8px 14px; color: var(--tx2); }
  .none button { min-height: 44px; padding: 0 8px; font: inherit; color: var(--busy); background: none; border: 0; cursor: pointer; }
</style>
