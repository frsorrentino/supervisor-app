<script lang="ts">
  import { onMount } from 'svelte'
  import { growFromPress } from './motion'
  import SegnoStagione from './SegnoStagione.svelte'
  import { STAGIONI, type Stagione } from './stagioni'
  import { accendi, scegli, stagioni } from './stagioniAccese.svelte'
  import { t } from './t'

  // Il menu della stagione nel campo (app-stagioni-bozza-31-12), aperto dal tasto o dal «+» dove il campo è stretto. Sta nello strato in cima come quello del «+»; il fuoco
  // va sulla voce attiva e alla chiusura torna al tasto. Frecce, Inizio, Fine e le iniziali spostano, Esc e Tab chiudono.
  let { ancora, onClose }: { ancora: HTMLElement; onClose: () => void } = $props()
  let strato: HTMLElement | undefined = $state(), menu: HTMLElement | undefined = $state()
  const voci: { id: string; s: Stagione | 'data'; nome: string; spenta?: boolean }[] = [{ id: 'data', s: 'data', nome: t.seasonDate }, ...STAGIONI.map(s => ({ id: s as string, s, nome: t.seasonName(s) })), { id: 'spenta', s: 'inverno', nome: t.seasonOff, spenta: true }]
  const attiva = $derived(stagioni.accese ? stagioni.scelta ?? 'data' : 'spenta')
  function chiudi() { const a = ancora; onClose(); a.focus({ preventScroll: true }) } // chiudendo `ancora` diventa null
  function prendi(id: string) { if (id === 'spenta') accendi(false); else scegli(id === 'data' ? null : id as Stagione); chiudi() }
  function tasti(e: KeyboardEvent) {
    const b = [...menu!.querySelectorAll<HTMLElement>('[role=menuitemradio]')], i = b.indexOf(document.activeElement as HTMLElement)
    const va = (k: number) => { e.preventDefault(); b[(k + b.length) % b.length].focus() }
    if (e.key === 'Escape') { e.preventDefault(); e.stopPropagation(); chiudi() }
    else if (e.key === 'Tab') { e.preventDefault(); chiudi() }
    else if (e.key === 'ArrowDown') va(i + 1)
    else if (e.key === 'ArrowUp') va(i - 1)
    else if (e.key === 'Home') va(0)
    else if (e.key === 'End') va(-1)
    else if (e.key.length === 1 && e.key !== ' ') { const k = voci.findIndex((v, n) => n > i && v.nome[0].toLowerCase() === e.key.toLowerCase()); const j = k < 0 ? voci.findIndex(v => v.nome[0].toLowerCase() === e.key.toLowerCase()) : k; if (j >= 0) va(j) }
  }
  function posto() {
    const r = ancora.getBoundingClientRect(), box = strato!.getBoundingClientRect(), w = menu!.offsetWidth
    strato!.style.setProperty('--mx', `${Math.round(Math.max(8, Math.min(r.left - box.left, box.width - w - 8, r.right - box.left - w > 8 ? r.right - box.left - w : Infinity)))}px`)
    strato!.style.setProperty('--my', `${Math.round(box.bottom - r.top + 8)}px`)
  }
  /** Prima il posto, poi la crescita: il punto da cui nasce si misura sul menu già dov'è, se no nasceva fuori dal bordo e saltava. */
  let messo = false
  const cresci = (node: HTMLElement) => {
    // Alla chiusura Svelte la richiama, e `ancora` non c'è più: il posto è già quello.
    if (!messo) {
      messo = true; strato = node.parentElement!; menu = node
      try { strato.showPopover() } catch { /* senza Popover API lo strato resta fisso sulla finestra */ }
      posto()
    }
    return growFromPress(node)
  }
  onMount(() => {
    menu!.querySelector<HTMLElement>('[aria-checked=true]')?.focus({ preventScroll: true })
    addEventListener('resize', posto)
    return () => removeEventListener('resize', posto)
  })
</script>

<div class="pop" popover="manual" bind:this={strato}>
  <button type="button" class="scrim" tabindex="-1" aria-label={t.closeWord} onclick={chiudi} oncontextmenu={(e) => { e.preventDefault(); chiudi() }}></button>
  <!-- svelte-ignore a11y_interactive_supports_focus -->
  <div class="menu" role="menu" aria-label={t.seasonMenu} data-testid="menu-stagioni" bind:this={menu} transition:cresci onkeydown={tasti}>
    {#each voci as v (v.id)}
      <button type="button" role="menuitemradio" tabindex="-1" aria-checked={attiva === v.id} data-stagione={v.id} onclick={() => prendi(v.id)}>
        <span class="icona"><SegnoStagione s={v.s} spenta={v.spenta} /></span><span class="nome">{v.nome}</span>
        <svg class="si" viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><path d="m5 12.5 4.5 4.5L19 7.5" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" /></svg>
      </button>
    {/each}
  </div>
</div>

<style>
  .pop { position: fixed; inset: 0; z-index: 9; display: block; width: auto; height: auto; margin: 0; padding: 0; border: 0; background: none; color: inherit; overflow: visible; }
  .scrim { position: fixed; inset: 0; cursor: default; }
  .menu { position: absolute; left: var(--mx, 0px); bottom: var(--my, 0px); max-height: calc(100% - var(--my, 0px) - 8px); overflow-y: auto; overscroll-behavior: contain; min-width: 208px;
    background: var(--surface); --fondo-segno: var(--surface); border-radius: 12px; padding: 8px 0; box-shadow: 0 12px 40px rgb(0 0 0 / .5); border: 1px solid var(--line); }
  .menu button { display: flex; align-items: center; gap: 12px; width: 100%; padding: 11px 14px 11px 16px; font-size: 15px; text-align: left; white-space: nowrap; }
  .menu button:is(:hover, :focus-visible) { background: var(--high); --fondo-segno: var(--high); outline: 0; }
  .icona { color: var(--icon); display: grid; }
  .nome { flex: 1; }
  .si { color: var(--icon); visibility: hidden; }
  [aria-checked=true] .si { visibility: visible; }
</style>
