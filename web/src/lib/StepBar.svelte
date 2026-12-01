<script lang="ts">
  import type { ProofSteps } from './contract'
  import { ICON } from './icons'
  import { molla, motore, clamp, type Molla } from './molla'
  import { current, tone, word, type Tone } from './passiProva'
  import { t } from './t'
  // Le tappe della prova come riga di stato (app-pulsanti-ci-prova-30-11, variante A «Riga di stato», provvisoria finché Franz non sceglie
  // fra A, B e C; Franz 30/11 22:46, «i 2 pulsanti non mi convincono», e 22:56, «CI e Prova non sono chiari come testi e aspetto»): sotto
  // il compito che verificano, una riga di testo che va a capo se non ci sta. Ogni tappa ha il suo segno e il suo colore e dice con parole
  // intere cosa è successo o cosa aspetta Franz: «✓ Build verde», «✋ Da provare tu». Niente riquadri che sembrano tasti e niente riga sotto
  // che ripeteva la stessa cosa. Uguale sul telefono (KStepBar in SessionKViews.kt).
  // Il moto fedele dei passi (app-animazioni-fedeli-26-11) resta dove ha ancora senso: la spunta si disegna 120 ms dopo che la tappa è
  // passata (molla 140 20), la tappa che diventa quella di adesso fa il pop da 0,7 (500 14, spinta 6), in corso la rotella (un giro in
  // 0,8 s) e l'onda sul nome (50 ms per lettera). Moto ridotto: al posto, la rotella ferma.
  let { steps }: { steps: ProofSteps } = $props()
  const other = { running: t.proofRunning, failed: t.proofFailed, todo: t.proofTodo }

  type S = { c: Molla; p: Molla; tone: Tone; timer?: ReturnType<typeof setTimeout> }
  const springs = new Map<string, S>()
  let root = $state<HTMLElement>()
  function render() {
    if (!root) return
    for (const el of root.querySelectorAll<HTMLElement>('.st')) {
      const s = springs.get(el.dataset.k ?? '')
      if (!s) continue
      el.style.setProperty('--c', clamp(s.c.x, 0, 1).toFixed(4))
      el.style.setProperty('--p', s.p.x.toFixed(4))
    }
  }
  let cur: { vai: () => void; stop: () => void } | null = null
  $effect(() => {
    for (const st of steps.items) {
      const x = tone(st)
      const done = x === 'done' ? 1 : 0
      let s = springs.get(st.key)
      if (!s) {
        springs.set(st.key, { c: molla(done, 140, 20), p: molla(1, 500, 14), tone: x })
        continue
      }
      if (s.tone === x) continue
      const was = s.tone
      s.tone = x
      clearTimeout(s.timer)
      if (done) { const c = s.c; s.timer = setTimeout(() => { c.t = 1; cur?.vai() }, 120) } else { s.c.x = s.c.t = 0; s.c.v = 0 }
      if (current(x) && !current(was)) { s.p.x = 0.7; s.p.v = 6 }
    }
    cur?.stop()
    const mm = motore([...springs.values()].flatMap((s) => [s.c, s.p]), render)
    cur = mm
    queueMicrotask(() => { render(); mm.vai() })
    return () => mm.stop()
  })
  $effect(() => () => springs.forEach((s) => clearTimeout(s.timer)))
</script>

{#if steps.items.length}
  <div class="sl" bind:this={root} data-testid="passi-prova">
    {#each steps.items as s (s.key)}
      {@const x = tone(s)}
      {@const w = word(s, t.stepWords, other)}
      <span class="st {x}" data-k={s.key} data-testid="tappa-{s.key}">
        {#if x === 'done'}<svg class="ic" viewBox="0 0 24 24" aria-hidden="true"><path class="sb-ck" d="M5 12.5l4.5 4.5L19 7.5" pathLength="1" /></svg>
        {:else if x === 'failed'}<svg class="ic" viewBox="0 0 24 24" aria-hidden="true"><path d="M7 7l10 10M17 7L7 17" /></svg>
        {:else if x === 'run'}<svg class="ic sp" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 3a9 9 0 0 1 9 9" /></svg>
        {:else if x === 'you'}<svg class="ic hd" viewBox="0 0 24 24" aria-hidden="true">{#each ICON.hand as d (d)}<path {d} />{/each}</svg>{/if}
        {#if x === 'run'}<span aria-hidden="true">{#each [...w] as ch, j (j)}<span class="wv" style:animation-delay="{j * 50}ms">{ch}</span>{/each}</span><span class="vh">{w}</span>
        {:else}<span>{w}</span>{/if}
      </span>
    {/each}
  </div>
{/if}

<style>
  /* Come .sl del mockup: 14 px fra le tappe, 4 fra le righe, Barlow media 14/20, segni da 16 px. align-self: in una colonna che allinea
     a sinistra (la scheda della chiusura) la riga resta larga quanto la scheda. */
  .sl { display: flex; flex-wrap: wrap; gap: 4px 14px; margin-top: 8px; align-self: stretch; font: 500 14px/20px var(--sans); }
  .st { --c: 0; --p: 1; display: inline-flex; align-items: center; gap: 4px; min-width: 0; white-space: nowrap; transform: scale(var(--p)); }
  .st.done { color: var(--good); }
  .st.run { color: var(--busy); }
  .st.failed { color: var(--red); }
  .st.you { color: var(--wait); }
  .st.todo { color: var(--tx3); }
  .ic { flex: none; width: 16px; height: 16px; fill: none; stroke: currentColor; stroke-width: 2.6; stroke-linecap: round; stroke-linejoin: round; }
  .ic.hd { stroke-width: 2.4; }
  /* sb-ck e non ck: .ck è il tasto della chiusura, globale in v3.css, e colorava la spunta di bianco. */
  .sb-ck { stroke-dasharray: 1; stroke-dashoffset: calc(1 - var(--c)); }
  .sp { animation: sb-turn 0.8s linear infinite; }
  @keyframes sb-turn { to { transform: rotate(360deg); } }
  .wv { animation: sb-wave 1.6s cubic-bezier(0.42, 0, 0.58, 1) infinite; }
  @keyframes sb-wave { 50% { opacity: 0.3; } }
  .vh { position: absolute; width: 1px; height: 1px; overflow: hidden; clip-path: inset(50%); white-space: nowrap; }
  @media (prefers-reduced-motion: reduce) { .sp, .wv { animation: none; } }
</style>
