<script lang="ts">
  import type { Scelta, Voce } from './perTe'
  import { mainLabel, openText, reasonOf, type Reason } from './urgenti'
  import HoldButton from './HoldButton.svelte'
  import VoceMiniature from './VoceMiniature.svelte'
  import { t } from './t'
  // app-schede-urgenti-28-12 (contratto 1.193; disegno idea-6, secondo riquadro): la fascia «Urgente» in cima a «Per te», in home e nella
  // sessione. Ogni scheda: l'icona del motivo, il titolo, cosa succede intanto in parole semplici, da quanto è aperta col consiglio, e i
  // tasti: la risposta (o un tasto per opzione, come in Voce) e «Dettagli», che apre la scheda. I testi vanno a capo interi: qui una riga
  // tagliata nasconderebbe proprio il motivo dell'urgenza. Il rosso non è mai solo: c'è la parola, e ogni motivo ha icona e nome.
  // Il tasto pieno è uno, quello della più vecchia. `flat`: dentro un blocco che ha già il suo bordo.
  let { items, now, act, open, flat = false, gap = false }: {
    items: readonly (Voce & { session?: string | null })[]; now: number
    act: (v: Voce, p?: Scelta) => void; open: (v: Voce) => void; flat?: boolean; gap?: boolean
  } = $props()
  const ICON: Record<Reason, string> = {
    falla: 'M7 11V7a5 5 0 0 1 9.6-2M5 11h14a1 1 0 0 1 1 1v8a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1v-8a1 1 0 0 1 1-1zM12 16h.01',
    fermo: 'M3 3l18 18M9.5 5.4A7 7 0 0 1 16.7 10h.8a4.5 4.5 0 0 1 3 7.8M6.3 8.2A7 7 0 0 0 9 19h8.5',
    scadenza: 'M12 7v5l3 2M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z',
    altro: 'M12 8v5M12 16.5h.01M10.3 4 2.7 17.5A2 2 0 0 0 4.4 20.5h15.2a2 2 0 0 0 1.7-3L13.7 4a2 2 0 0 0-3.4 0z',
  }
</script>

<section class="urg" class:flat class:gap aria-label={t.urgentTitle} data-testid="per-te-urgenti">
  <div class="gh"><span class="dot"></span><b>{t.urgentTitle}</b><span class="st">{t.perTeGroupN(items.length)}</span></div>
  {#each items as v, i (v.key)}{@const why = reasonOf(v.wait.urgency!)}
    <!-- svelte-ignore a11y_click_events_have_key_events, a11y_no_static_element_interactions (dalla tastiera c'è «Dettagli») -->
    <div class="u" data-testid="urgente-{v.key}" onclick={() => open(v)}>
      <span class="ic" role="img" aria-label={t.urgentReason[why]}><svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><path d={ICON[why]} /></svg></span>
      <div class="tx">
        <span class="ti">{v.title}</span>
        <span class="mw">{v.wait.urgency!.meanwhile}</span>
        <span class="op">{openText(v, now, v.session ?? null)}</span>
      </div>
      <VoceMiniature wait={v.wait} />
      <div class="keys">
        {#if v.picks.length}
          {#each v.picks as p (p.index)}
            {#if p.tap}<HoldButton mode="tap" size="mini" tone={p.recommended ? (i === 0 ? 'full' : 'amber') : 'grey'} label={p.label} aria={t.sceltaPickAria(p.letter, p.label.slice(p.letter.length + 3))} said={t.holdSaidOk} stop testid="urgente-{v.key}-{p.letter}" onDone={() => act(v, p)} />
            {:else}<button class="mini" class:rec={p.recommended} data-testid="urgente-{v.key}-{p.letter}" onclick={(e) => { e.stopPropagation(); act(v, p) }}>{p.label}</button>{/if}
          {/each}
        {:else if v.main?.tap}
          <HoldButton mode="tap" size="mini" tone={i === 0 ? 'full' : 'amber'} label={mainLabel(v)} said={t.holdSaidOk} stop testid="urgente-{v.key}-tasto" onDone={() => act(v)} />
        {:else if v.main}
          <button class="mini" class:full={i === 0} class:rec={i > 0} data-testid="urgente-{v.key}-tasto" onclick={(e) => { e.stopPropagation(); act(v) }}>{mainLabel(v)}</button>
        {/if}
        <button class="mini" data-testid="urgente-{v.key}-dettagli" onclick={(e) => { e.stopPropagation(); open(v) }}>{t.urgentDetails}</button>
      </div>
    </div>
  {/each}
</section>

<style>
  .urg { --head: color-mix(in srgb, var(--red) 20%, var(--s2)); --tile: color-mix(in srgb, var(--red) 14%, var(--s1));
    border-radius: 16px; background: var(--s1); border: 1px solid var(--line); overflow: hidden; }
  .urg.gap { margin-bottom: 8px; }
  .urg.flat { border: 0; border-radius: 0; border-top: 1px solid var(--line); }
  .gh { display: flex; align-items: center; gap: 10px; min-height: 48px; padding: 0 16px; background: var(--head); color: var(--tx); }
  .gh b { font: 600 16px var(--display); }
  .gh .st { font-size: 13px; color: var(--tx); opacity: .8; }
  .dot { flex: none; width: 10px; height: 10px; border-radius: 50%; background: var(--red); }
  .u { display: grid; grid-template-columns: 32px minmax(0, 1fr); column-gap: 10px; padding: 12px; color: var(--tx); cursor: pointer; }
  .u + .u { border-top: 1px solid var(--line); }
  .ic { width: 32px; height: 32px; border-radius: 10px; display: grid; place-items: center; background: var(--tile); color: var(--red); }
  .ic svg { fill: none; stroke: currentColor; stroke-width: 1.9; stroke-linecap: round; stroke-linejoin: round; }
  .tx { min-width: 0; display: flex; flex-direction: column; overflow-wrap: anywhere; }
  .ti { font: 600 16.5px/21px var(--display); }
  .mw { font-size: 14px; line-height: 19px; color: var(--tx2); }
  .op { margin-top: 6px; font-size: 13.5px; line-height: 18px; color: var(--wait); }
  .keys { grid-column: 2 / -1; display: flex; flex-wrap: wrap; gap: 8px; margin-top: 8px; }
  .mini { font: 600 14.5px var(--display); min-height: 36px; padding: 6px 14px; border-radius: 999px; background: var(--s3); color: var(--tx); white-space: nowrap; cursor: pointer; }
  .mini.full { background: var(--wait); color: var(--bg); }
  .mini.rec { background: color-mix(in srgb, var(--wait) 14%, var(--s1)); color: var(--wait); box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--wait) 45%, transparent); }
  .mini:focus-visible { outline: 2px solid var(--wait); outline-offset: 2px; }
  @media (hover: hover) and (pointer: fine) { .mini:hover { filter: brightness(1.12); } }
</style>
