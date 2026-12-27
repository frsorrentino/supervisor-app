<script lang="ts">
  import { untrack } from 'svelte'
  import type { WorkFile } from './contract'
  import { kindOf } from './guardare'
  import { loadCover, loadWorkThumb, shownOf, type Run } from './thumbs'
  // L'immagine di un'area o di un lavoro (app-lavori-aspetto-27-12): riempie la casella che la contiene, che ha già la sua misura. Chiede la
  // miniatura solo quando è in vista. Se la prima non è un'immagine prova la successiva (`files`, al massimo tre); se non ce n'è, l'icona del tipo.
  // `big`: le due copertine grandi, che poi chiedono anche l'immagine da 1080 px; mai per le caselle. Gemella di Cover in LavoriAreeUi.kt.
  let { files, run, big = false, small = false, onShown = null }: { files: WorkFile[]; run: Run | null; big?: boolean; small?: boolean; onShown?: ((f: WorkFile) => void) | null } = $props()
  let box = $state<HTMLElement>()
  let near = $state(false)
  let at = $state(0)
  let src = $state.raw<string | null>(null)
  let wide = $state.raw<{ id: string; src: string } | null>(null)
  const key = $derived(files.map(f => f.id).join(' '))
  const file = $derived(files[at] ?? files[0])
  $effect(() => {
    if (!box || near) return
    if (typeof IntersectionObserver === 'undefined') { near = true; return }
    const io = new IntersectionObserver((l) => { if (l.some(e => e.isIntersecting)) near = true })
    io.observe(box)
    return () => io.disconnect()
  })
  $effect(() => {
    void key
    if (!near || !run) return
    const l = untrack(() => files), ask = run
    let off = false
    void (async () => {
      for (let i = 0; i < l.length; i++) {
        const s = shownOf(await loadWorkThumb(l[i].id, ask))
        if (off) return
        if (s?.kind === 'image') { at = i; src = s.src; return }
      }
      at = 0; src = null
    })()
    return () => { off = true }
  })
  $effect(() => { const f = file; if (f) untrack(() => onShown?.(f)) })
  $effect(() => {
    const f = file
    if (!big || !run || !src || !f || kindOf(f.kind) === 'other') return
    let off = false
    void loadCover(f.id, run).then(p => {
      const s = shownOf(p)
      if (off || s?.kind !== 'image') return
      // Prima si decodifica: la piccola resta finché la grande non è pronta, senza un lampo.
      const im = new Image(); im.src = s.src
      const put = () => { if (!off) wide = { id: f.id, src: s.src } }
      im.decode().then(put, () => {})
    })
    return () => { off = true }
  })
  const shown = $derived(big && wide?.id === file?.id ? wide!.src : src)
  const video = $derived(!!file && kindOf(file.kind) === 'video')
</script>

<span class="co" class:small bind:this={box}>
  {#if shown}<img src={shown} alt="" />
  {:else if file && !video}<svg class="ty" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 5h16v14H4zM4 15l4.5-4.5 4 4 2.5-2.5L20 17M15.5 9.5h.01" /></svg>{/if}
  {#if video}<span class="pl" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M7 4.5v15l12.5-7.5z" /></svg></span>{/if}
</span>

<style>
  .co { position: absolute; inset: 0; display: grid; place-items: center; overflow: hidden; border-radius: inherit; background: var(--s3); }
  /* Un'immagine bianca sul fondo chiaro, o nera sul nero, ha lo stesso un bordo. */
  .co::after { content: ''; position: absolute; inset: 0; border-radius: inherit; box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--tx) 10%, transparent); }
  img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; object-position: var(--taglio, 50% 0); }
  .ty { width: 24px; height: 24px; fill: none; stroke: var(--tx2); stroke-width: 1.7; stroke-linecap: round; stroke-linejoin: round; }
  .small .ty { width: 19px; height: 19px; }
  /* Sopra un'immagine qualunque: fondo scuro fisso, di giorno e di notte. */
  .pl { position: absolute; right: 8px; bottom: 8px; z-index: 1; display: grid; place-items: center; width: 22px; height: 22px; border-radius: 50%; background: rgb(0 0 0 / .66); }
  .pl svg { width: 12px; height: 12px; fill: #fff; }
  .small .pl { right: auto; left: 5px; bottom: 5px; width: 18px; height: 18px; }
  .small .pl svg { width: 10px; height: 10px; }
</style>
