<script lang="ts">
  import { tick } from 'svelte'
  import type { FilmWord } from './contract'
  import { clean, minute, stateOf, type Letto, type Origine, type Pronto } from './filmato'
  import { sizeText } from './scelta'
  import { t } from './t'
  // app-filma-28-12 (contratto 1.194; disegno idea-5, secondo riquadro): un filmato allegato, prima di mandarlo. Si carica appena scelto,
  // il PC ne legge le parole e qui si rileggono col minuto: la matita le apre, si correggono o si tolgono. «Manda» si può toccare appena
  // il filmato è sul PC, anche mentre legge o se non ci riesce: le parole le legge poi lui da solo. Oltre il limite si dice prima di
  // caricare. Non si chiude toccando fuori: una ripresa non si rifà. Come FilmSheet.kt.
  let { upload, read, limit }: {
    /** Porta il filmato in /share e torna l'id; se non arriva, l'errore col motivo. */
    upload: (f: File) => Promise<string>
    read: (id: string) => Promise<Letto | null>
    limit: number
  } = $props()

  let dlg: HTMLDialogElement | undefined = $state()
  let item = $state<{ file: File; url: string; to: string | null; text: string; from: Origine; attach: boolean } | null>(null)
  let phase = $state<'tooBig' | 'uploading' | 'failed' | 'reading' | 'words' | 'silent' | 'unread'>('uploading')
  let why = $state('')
  let duration = $state<number | null>(null)
  let words = $state<(FilmWord & { k: number })[]>([])
  let edit = $state(false)
  let id = '', at = 0, turn = 0
  let done: ((p: Pronto | 'again' | null) => void) | null = null

  let cam: HTMLInputElement | undefined = $state()
  let take: (files: File[]) => void = () => {}
  /** L'ingresso della fotocamera sta qui e non nel campo che la apre: vedi `Foglio.shoot`. */
  export function shoot(to: (files: File[]) => void) { take = to; cam?.click() }
  function shot() { const xs = [...(cam?.files ?? [])]; if (cam) cam.value = ''; if (xs.length) take(xs) }

  export function ask(file: File, o: { to: string | null; text: string; from: Origine; attach?: boolean }): Promise<Pronto | 'again' | null> {
    finish(null)
    item = { file, url: URL.createObjectURL(file), to: o.to, text: o.text.trim(), from: o.from, attach: !!o.attach }
    words = []; edit = false; duration = null; why = ''
    dlg?.showModal()
    if (file.size > limit) phase = 'tooBig'
    else void start()
    return new Promise(ok => { done = ok })
  }

  async function start() {
    const mine = ++turn, f = item!.file
    phase = 'uploading'
    try { const got = await upload(f); if (mine !== turn) return; id = got } catch (e) {
      if (mine === turn) { phase = 'failed'; why = e instanceof Error ? e.message : String(e) }
      return
    }
    at = Date.now() / 1000
    phase = 'reading'
    const l = await read(id).catch(() => null)
    if (mine !== turn) return
    phase = stateOf(l)
    duration = l?.duration ?? duration
    words = (l?.words ?? []).map((w, k) => ({ ...w, k }))
  }

  function finish(p: Pronto | 'again' | null) {
    const d = done
    done = null; turn++
    if (dlg?.open) dlg.close()
    if (item) URL.revokeObjectURL(item.url)
    item = null
    d?.(p)
  }
  const ready = $derived(phase === 'reading' || phase === 'words' || phase === 'silent' || phase === 'unread')
  const send = () => finish({ id, at, read: phase === 'words' || phase === 'silent', words: phase === 'words' ? clean(words) : null })
  async function pencil() {
    edit = !edit
    if (!edit) { words = words.filter(w => w.text.trim()); return }
    await tick(); dlg?.querySelector<HTMLTextAreaElement>('textarea')?.focus()
  }
</script>

<input bind:this={cam} type="file" accept="video/*" capture="environment" hidden data-testid="filma-ingresso" onchange={shot} />
<dialog bind:this={dlg} class="film" aria-labelledby="film-title" data-testid="filmato" onclose={() => finish(null)}>
  {#if item}
    <header>
      <h3 id="film-title">{item.to ? t.filmFor(item.to) : t.filmTitle}</h3>
      <button class="x" aria-label={t.closeWord} data-testid="filmato-chiudi" onclick={() => finish(null)}><svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><path d="M6 6l12 12M18 6 6 18" /></svg></button>
    </header>
    <div class="body">
      <div class="shot">
        <!-- svelte-ignore a11y_media_has_caption (le parole sono scritte sotto) -->
        <video src={item.url} controls playsinline preload="metadata" onloadedmetadata={(e) => { const d = e.currentTarget.duration; if (duration == null && Number.isFinite(d)) duration = d }}></video>
        {#if duration != null}<span class="len"><b>{minute(duration)}</b>{#if phase === 'words'}<i>{t.filmVoice}</i>{/if}</span>{/if}
      </div>
      {#if phase === 'words' && (words.length || edit)}
        <div class="words" class:edit data-testid="filmato-parole">
          <ul>
            {#each words as w, i (w.k)}
              <li>
                <span class="at">{minute(w.from)}</span>
                {#if edit}
                  <textarea rows="1" maxlength="600" aria-label={t.filmPhrase(minute(w.from))} bind:value={words[i].text}></textarea>
                  <button class="x" aria-label={t.filmPhraseRemove(minute(w.from))} onclick={() => (words = words.filter(y => y.k !== w.k))}><svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true"><path d="M6 6l12 12M18 6 6 18" /></svg></button>
                {:else}<span class="tx">{w.text}</span>{/if}
              </li>
            {/each}
          </ul>
          <button class="x pen" aria-label={edit ? t.filmEditDone : t.filmEdit} aria-pressed={edit} data-testid="filmato-matita" onclick={pencil}>
            <svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true">{#if edit}<path d="M5 12.5 10 17 19 7.5" />{:else}<path d="M4 20l1-4.5L16 4.5l3.5 3.5L8.5 19zM14 6.5 17.5 10" />{/if}</svg>
          </button>
        </div>
      {/if}
      <p class="st" class:bad={phase === 'failed' || phase === 'tooBig'} role="status" data-testid="filmato-stato">
        {#if phase === 'tooBig'}{t.filmTooBig(sizeText(item.file.size), sizeText(limit))}
        {:else if phase === 'uploading'}{t.filmUploading}
        {:else if phase === 'failed'}{t.filmFailed(why)}
        {:else if phase === 'reading'}{t.filmReading}
        {:else if phase === 'silent'}{t.filmSilent}
        {:else if phase === 'unread'}{t.filmUnread}
        {:else if !words.length}{t.filmNoWords}
        {:else}{t.filmCheck}{/if}
      </p>
      {#if item.text}<p class="with">{t.filmWith(item.text)}</p>{/if}
      <p class="note">{t.filmNote}</p>
    </div>
    <footer>
      {#if item.from}<button class="ck" data-testid="filmato-rifai" onclick={() => finish('again')}>{item.from === 'film' ? t.filmAgain : t.filmOther}</button>{/if}
      {#if phase === 'failed'}<button class="ck main" data-testid="filmato-riprova" onclick={() => void start()}>{t.filmRetry}</button>
      {:else if phase !== 'tooBig'}<button class="ck main" disabled={!ready} data-testid="filmato-manda" onclick={send}>{item.attach ? t.filmAttach : t.filmSend}</button>{/if}
    </footer>
  {/if}
</dialog>

<style>
  dialog[open] { display: flex; flex-direction: column; }
  dialog { margin: auto auto max(12px, env(safe-area-inset-bottom)); border: 1px solid var(--line); color: var(--text); background: var(--s2); padding: 0;
    width: min(560px, calc(100vw - 24px)); max-width: none; max-height: calc(100dvh - 24px); border-radius: 20px; box-shadow: 0 -8px 32px rgb(0 0 0 / .45); overflow: hidden; }
  dialog::backdrop { background: rgb(0 0 0 / .5); }
  header { display: flex; align-items: center; gap: 8px; padding: 12px 8px 8px 16px; }
  h3 { flex: 1; min-width: 0; margin: 0; font-size: 20px; overflow-wrap: anywhere; }
  .body { flex: 1; min-height: 0; overflow-y: auto; overscroll-behavior: contain; padding: 0 16px 4px; display: flex; flex-direction: column; gap: 10px; }
  .shot { position: relative; flex: none; border-radius: 14px; overflow: hidden; background: #000; }
  video { display: block; width: 100%; max-height: 38dvh; object-fit: contain; }
  .len { position: absolute; top: 8px; left: 8px; display: flex; gap: 10px; padding: 3px 9px; border-radius: 999px; background: rgb(0 0 0 / .72); color: #fff; font-size: 13.5px; pointer-events: none; }
  .len b { font-weight: 600; font-variant-numeric: tabular-nums; } .len i { font-style: normal; color: #ffb340; }
  .words { display: flex; align-items: flex-start; gap: 4px; border-radius: 14px; background: var(--bg); padding: 6px 4px 6px 14px; }
  ul { flex: 1; min-width: 0; list-style: none; margin: 0; padding: 0; }
  li { display: flex; align-items: flex-start; gap: 10px; padding: 6px 0; font-size: 15.5px; line-height: 22px; }
  .at { flex: none; min-width: 34px; color: var(--wait); font-weight: 600; font-variant-numeric: tabular-nums; }
  /* Mentre si corregge il segno di fine va sotto: accanto toglierebbe spazio alle frasi. */
  .words.edit { flex-direction: column; align-items: stretch; padding-right: 8px; } .edit .pen { align-self: flex-end; }
  .edit .at { padding-top: 9px; }
  .tx { min-width: 0; overflow-wrap: anywhere; }
  textarea { flex: 1; min-width: 0; width: 100%; height: auto; field-sizing: content; min-block-size: 40px; max-block-size: 8lh; resize: none; box-sizing: border-box; font: inherit; color: var(--text);
    background: var(--s2); border: 1px solid var(--line); border-radius: 10px; padding: 8px 10px; }
  textarea:focus-visible { outline: 2px solid var(--wait); outline-offset: 0; }
  .x { flex: none; width: 40px; height: 40px; border-radius: 50%; display: grid; place-items: center; color: var(--text2); background: none; cursor: pointer; }
  .x svg { fill: none; stroke: currentColor; stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
  .x:focus-visible, .ck:focus-visible { outline: 2px solid var(--wait); outline-offset: 2px; }
  .st, .with, .note { margin: 0; font-size: 14px; line-height: 20px; overflow-wrap: anywhere; }
  .st { color: var(--text); } .st.bad { color: var(--gone); } .with, .note { color: var(--text2); }
  footer { display: flex; gap: 8px; padding: 12px 16px 14px; }
  .ck { min-height: 44px; padding: 8px 18px; border-radius: 999px; background: var(--s3); color: var(--text); font: 600 16px var(--display); cursor: pointer; }
  .ck.main { flex: 1; background: var(--wait); color: var(--bg); }
  .ck:disabled { opacity: .5; cursor: default; }
  @media (hover: hover) and (pointer: fine) { .x:hover { background: var(--s3); } }
  @media (prefers-reduced-motion: no-preference) { dialog[open] { animation: up 250ms cubic-bezier(.23, 1, .32, 1); } }
  @keyframes up { from { opacity: 0; translate: 0 16px; } }
</style>
