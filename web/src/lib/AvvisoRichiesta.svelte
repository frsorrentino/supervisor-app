<script lang="ts">
  import type { Ask } from './inVista'
  import { t } from './t'
  // Una richiesta appena arrivata da una sessione che non è a schermo (app-richiesta-in-vista-22-12): sta in alto su ogni pagina finché
  // la richiesta è aperta; il tocco apre la chat, dove resta sopra il campo.
  let { ask, onOpen, onClose }: { ask: Ask; onOpen: () => void; onClose: () => void } = $props()
</script>

<div class="av v3" role="alert" data-testid="avviso-richiesta">
  <button class="main" onclick={onOpen}><b>{t.pinFrom(ask.session)}</b><span>{ask.text}</span></button>
  <button class="go" onclick={onOpen}>{t.pinOpen}</button>
  <button class="x" aria-label={t.closeWord} title={t.closeWord} onclick={onClose}><svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true"><path d="M6 6l12 12M18 6 6 18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" /></svg></button>
</div>

<style>
  .av { position: fixed; z-index: 90; top: calc(8px + env(safe-area-inset-top)); left: 50%; width: min(560px, calc(100vw - 24px)); transform: translateX(-50%); display: flex; align-items: center; gap: 6px;
    padding: 10px 6px 10px 16px; border-radius: 16px; color: var(--tx); background: color-mix(in srgb, var(--wait) 16%, var(--s2)); box-shadow: 0 8px 24px rgb(0 0 0 / .35); animation: in .25s cubic-bezier(.23, 1, .32, 1); }
  .main { flex: 1; min-width: 0; display: flex; flex-direction: column; text-align: left; }
  .main b { font: 600 14px/20px var(--display); }
  .main span { font-size: 15.5px; line-height: 22px; overflow-wrap: anywhere; }
  /* Il tasto pieno è il velo ambra col bordo (Tasti B, app-sessioni-compatte-06-11), mai il bianco. */
  .go { flex: none; min-height: 40px; padding: 0 16px; border-radius: 999px; background: color-mix(in srgb, var(--wait) 14%, var(--s2)); box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--wait) 60%, transparent); color: var(--wait); font: 600 14px var(--display); }
  .x { flex: none; width: 40px; height: 40px; border-radius: 50%; display: grid; place-items: center; color: var(--tx2); }
  .x:hover { color: var(--tx); }
  @keyframes in { from { opacity: 0; translate: 0 -12px; } }
  @media (prefers-reduced-motion: reduce) { .av { animation: none; } }
</style>
