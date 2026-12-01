<script lang="ts">
  import type { ProofSteps } from './contract'
  import { ICON } from './icons'
  import { molla, motore, clamp, type Molla } from './molla'
  import { current, filled, points, word, type Tone } from './passiProva'
  import { t } from './t'
  // Le tappe della prova come filo a tre punti (app-pulsanti-ci-prova-30-11, variante B «Il filo»; Franz 01/12: «va bene b ma aggiungerei
  // un punto precedente anche se sarà sempre già fatto, 3 punti sono più chiari di 2»). Sotto il compito che verificano, tre pallini su
  // una linea sottile e sotto i nomi in parole intere (points in passiProva.ts): il lavoro della sessione, sempre fatto; la build, verde
  // quando la si può installare; la prova, ambra con la mano e l'alone quando tocca a Franz. Niente riquadri che sembrano tasti e niente
  // riga sotto che ripete. Uguale sul telefono (KStepBar in SessionKViews.kt).
  // Il moto fedele dei passi (app-animazioni-fedeli-26-11) sul filo: il verde arriva al primo punto non passato con la molla 160 22, un
  // punto passato si riempie di verde (260 24) e la spunta si disegna 120 ms dopo (140 20), il punto che diventa quello di adesso fa il
  // pop da 0,7 (500 14, spinta 6), in corso l'anello gira (un giro in 0,8 s) e il nome ha l'onda (50 ms per lettera). Moto ridotto: tutto
  // al posto e l'anello fermo, che col suo spacco dice comunque «in corso».
  let { steps }: { steps: ProofSteps } = $props()
  const pts = $derived(points(steps))

  type S = { f: Molla; c: Molla; p: Molla; tone: Tone; timer?: ReturnType<typeof setTimeout> }
  const springs = new Map<string, S>()
  let bar: Molla | null = null
  let root = $state<HTMLElement>()
  function render() {
    if (!root) return
    if (bar) root.style.setProperty('--fill', clamp(bar.x, 0, 1).toFixed(4))
    for (const el of root.querySelectorAll<HTMLElement>('.nd')) {
      const s = springs.get(el.dataset.k ?? '')
      if (!s) continue
      el.style.setProperty('--f', clamp(s.f.x, 0, 1).toFixed(4))
      el.style.setProperty('--c', clamp(s.c.x, 0, 1).toFixed(4))
      el.style.setProperty('--p', s.p.x.toFixed(4))
    }
  }
  let cur: { vai: () => void; stop: () => void } | null = null
  $effect(() => {
    const list = pts
    const to = filled(list)
    if (!bar) bar = molla(to, 160, 22)
    else bar.t = to
    for (const pt of list) {
      const x = pt.tone
      const done = x === 'done' ? 1 : 0
      const s = springs.get(pt.kind)
      if (!s) {
        springs.set(pt.kind, { f: molla(done, 260, 24), c: molla(done, 140, 20), p: molla(1, 500, 14), tone: x })
        continue
      }
      if (s.tone === x) continue
      s.tone = x
      s.f.t = done
      clearTimeout(s.timer)
      if (done) { const c = s.c; s.timer = setTimeout(() => { c.t = 1; cur?.vai() }, 120) } else { s.c.x = s.c.t = 0; s.c.v = 0 }
      if (current(x)) { s.p.x = 0.7; s.p.v = 6 }
    }
    cur?.stop()
    const mm = motore([bar, ...[...springs.values()].flatMap((s) => [s.f, s.c, s.p])], render)
    cur = mm
    queueMicrotask(() => { render(); mm.vai() })
    return () => mm.stop()
  })
  $effect(() => () => springs.forEach((s) => clearTimeout(s.timer)))
</script>

{#if pts.length}
  <div class="fl" bind:this={root} data-testid="passi-prova" style:--d={Math.max(1, pts.length - 1)}>
    <div class="rw" aria-hidden="true">
      {#each Array.from({ length: pts.length - 1 }) as _, i (i)}<span class="sg" style:--i={i}><span class="sf"></span></span>{/each}
      {#each pts as p, i (p.kind)}
        <span class="nd {p.tone}" data-k={p.kind} style:--i={i}>
          {#if p.tone === 'done'}<svg viewBox="0 0 24 24"><path class="sb-ck" d="M5 12.5l4.5 4.5L19 7.5" pathLength="1" /></svg>
          {:else if p.tone === 'failed'}<svg viewBox="0 0 24 24"><path d="M8 8l8 8M16 8l-8 8" /></svg>
          {:else if p.tone === 'you'}<svg class="hd" viewBox="0 0 24 24">{#each ICON.hand as d (d)}<path {d} />{/each}</svg>{/if}
        </span>
      {/each}
    </div>
    <div class="lb n{Math.min(pts.length, 3)}">
      {#each pts as p, i (p.kind)}
        {@const w = word(p, t.stepWords)}
        <span class={p.tone} class:first={i === 0} class:last={i > 0 && i === pts.length - 1} data-testid="tappa-{p.kind}">
          {#if p.tone === 'run'}<span aria-hidden="true">{#each [...w] as ch, j (j)}<span class="wv" style:animation-delay="{j * 50}ms">{ch}</span>{/each}</span><span class="vh">{w}</span>
          {:else}{w}{/if}
        </span>
      {/each}
    </div>
  </div>
{/if}

<style>
  /* Come .fl del mockup: pallini da 20 px su una linea da 2, il primo e l'ultimo a filo dei bordi, il verde fin dove si è arrivati.
     La linea va da un pallino all'altro e i pallini sono vuoti dentro: il filo sta bene su ogni fondo (la scheda aperta è s2 di notte,
     bianca di giorno). align-self: in una colonna che allinea a sinistra il filo resta largo quanto la scheda. */
  .fl { --fill: 0; margin-top: 10px; align-self: stretch; }
  .rw { position: relative; height: 20px; }
  .sg { position: absolute; top: 9px; height: 2px; overflow: hidden; background: var(--line);
    left: calc(20px + (100% - 20px) * var(--i) / var(--d)); width: calc((100% - 20px) / var(--d) - 20px); }
  .sf { display: block; height: 100%; background: var(--good); width: calc(clamp(0, var(--fill) * var(--d) - var(--i), 1) * 100%); }
  .nd { --f: 0; --c: 0; --p: 1; position: absolute; top: 0; left: calc(10px + (100% - 20px) * var(--i) / var(--d)); width: 20px; height: 20px; margin-left: -10px;
    box-sizing: border-box; border-radius: 50%; display: grid; place-items: center; color: var(--s1); scale: var(--p);
    background: color-mix(in srgb, var(--good) calc(var(--f) * 100%), transparent); border: 2px solid color-mix(in srgb, var(--good) calc(var(--f) * 100%), var(--tx3)); }
  .nd svg { width: 15px; height: 15px; fill: none; stroke: currentColor; stroke-width: 2.8; stroke-linecap: round; stroke-linejoin: round; }
  .nd .hd { width: 13px; height: 13px; stroke-width: 2.4; }
  /* sb-ck e non ck: .ck è il tasto della chiusura, globale in v3.css, e colorava la spunta. */
  .sb-ck { stroke-dasharray: 1; stroke-dashoffset: calc(1 - var(--c)); }
  .nd.failed { background: var(--red); border-color: var(--red); }
  .nd.you { border-color: var(--wait); color: var(--wait); box-shadow: 0 0 0 4px color-mix(in srgb, var(--wait) 18%, transparent); }
  /* .nd.run: l'anello blu con lo spacco a destra, che gira (rotate e scale separati, così il pop e il giro non si pestano). */
  .nd.run { border-color: var(--busy); border-right-color: transparent; animation: sb-ring 0.8s linear infinite; }
  @keyframes sb-ring { to { rotate: 360deg; } }
  /* I nomi come .lb del mockup, Barlow media 13/20: il primo a sinistra sotto il primo punto, l'ultimo a destra sotto l'ultimo, quello in
     mezzo centrato sotto il suo (le due colonne ai lati sono uguali). Un nome che non ci sta va a capo, non finisce sopra un altro. */
  .lb { margin-top: 6px; font: 500 13px/20px var(--sans); }
  .lb.n3 { display: grid; grid-template-columns: minmax(0, 1fr) auto minmax(0, 1fr); column-gap: 8px; }
  .lb.n2 { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); column-gap: 8px; }
  .lb > span { min-width: 0; justify-self: center; text-align: center; }
  .lb > span.first { justify-self: start; text-align: left; }
  .lb > span.last { justify-self: end; text-align: right; }
  .lb .done { color: var(--good); }
  .lb .run { color: var(--busy); }
  .lb .failed { color: var(--red); }
  .lb .you { color: var(--wait); }
  .lb .todo { color: var(--tx3); }
  .wv { animation: sb-wave 1.6s cubic-bezier(0.42, 0, 0.58, 1) infinite; }
  @keyframes sb-wave { 50% { opacity: 0.3; } }
  .vh { position: absolute; width: 1px; height: 1px; overflow: hidden; clip-path: inset(50%); white-space: nowrap; }
  @media (prefers-reduced-motion: reduce) { .nd.run, .wv { animation: none; } }
</style>
