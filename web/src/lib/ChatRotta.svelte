<script module lang="ts">
  const last = new Map<string, number>()
</script>
<script lang="ts">
  // Al posto di una chat che non si è disegnata (app-pannello-chat-ferma-30-12): senza campo, così non si scrive a nessuno. Riprova da sola una volta.
  import { onMount } from 'svelte'
  import { retryAlone } from './panelGuard'
  import { t } from './t'
  let { name, retry }: { name: string; retry: () => void } = $props()
  let alone = $state(true)
  onMount(() => {
    alone = retryAlone(last, name, Date.now())
    if (!alone) return
    const id = setTimeout(retry, 400)
    return () => clearTimeout(id)
  })
</script>

<div class="rotta" role="status" data-testid="chat-rotta">
  {#if !alone}<p>{t.chatBroken(name)}</p><button class="ton" onclick={retry}>{t.chatBrokenRetry}</button>{/if}
</div>

<style>
  .rotta { margin: auto; padding: 32px 16px; display: flex; flex-direction: column; align-items: center; gap: 16px; text-align: center; color: var(--text2); font-size: 14px; }
  .rotta p { margin: 0; max-width: 46ch; }
  .ton { height: 40px; padding: 0 20px; border: 0; border-radius: 20px; background: var(--icon); color: var(--bg); font: inherit; font-weight: 600; cursor: pointer; }
</style>
