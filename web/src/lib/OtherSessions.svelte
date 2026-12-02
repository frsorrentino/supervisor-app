<script lang="ts">
  import type { Session } from './contract'
  import type { Alert } from './elsewhere'
  import Badge from './Badge.svelte'
  import { since } from './durations'
  import { waitingSince } from './kpi'
  import { stop } from './strongAlert'
  import { t } from './t'
  // La tendina della quarta icona, le altre sessioni (app-header-altre-sessioni-02-12, proposta E scelta da Franz il 02/12 alle 23:28, «ok
  // finestre sovrapposte»): le sessioni che ti aspettano, la più vecchia in alto, ognuna col suo Rispondi; senza, il turno finito altrove
  // con Apri. Fa quello che prima della riga di icone faceva l'avviso sotto la barra (ElsewherePill). Come OtherSessions.kt.
  let { alert, sessions, now, onOpen }: { alert: Alert; sessions: readonly Session[]; now: number; onOpen: (name: string) => void } = $props()

  const flat = (x: string | null | undefined) => x?.replace(/\s+/g, ' ').trim() || null
  const rows = $derived(
    (alert.type === 'waiting' ? alert.sessions.map((n) => ({ n, waiting: true })) : [{ n: alert.session, waiting: false }])
      .map(({ n, waiting }) => ({ s: sessions.find((o) => o.name === n), waiting }))
      .filter((r): r is { s: Session; waiting: boolean } => !!r.s)
      .map(({ s, waiting }) => ({
        s, waiting,
        head: waiting ? since(waitingSince(s) ?? s.since, now) : t.othersFinished,
        tail: flat(waiting ? s.question?.text ?? stop(s)?.text : s.outcome?.short),
      })),
  )
</script>

{#each rows as r (r.s.name)}
  <div class="row" data-testid="altra-sessione-{r.s.name}">
    <Badge s={r.s} size={28} />
    <span class="txt"><b>{r.s.name}</b><small><i class:wait={r.waiting}>{r.head}</i>{r.tail ? ` · ${r.tail}` : ''}</small></span>
    <button class="ck" onclick={() => onOpen(r.s.name)}>{r.waiting ? t.elsewhereReply : t.elsewhereOpen}</button>
  </div>
{/each}

<style>
  .row { display: flex; align-items: center; gap: 12px; padding: 12px 12px 12px 14px; }
  .row + .row { border-top: 1px solid var(--line); }
  .txt { flex: 1; min-width: 0; }
  .txt b { display: block; font: 600 18px/22px var(--display); color: var(--tx); white-space: nowrap; overflow: hidden; }
  /* Due righe al massimo, tagliate senza «…» (regole di larghezza del 12/09). */
  .txt small { display: block; font: 400 15px/20px var(--sans); color: var(--tx2); max-height: 40px; overflow: hidden; overflow-wrap: anywhere; }
  .txt i { font-style: normal; }
  .txt i.wait { color: var(--b-warn); }
  .ck { flex: none; }
</style>
