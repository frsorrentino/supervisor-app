<script lang="ts">
  import { chiaveIn } from './scelta'
  import { untrack } from 'svelte'
  import type { CmdResult, ResultItem, ResultsPage, ResultsSummary, TranscriptFile } from './contract'
  import { line, note as cleanNote, NOTE_MAX, older, others, pos, splitSeen, thumb, withUnseen, type Line } from './guardare'
  import { newCmd } from './transport'
  import { t } from './t'
  import LongText from './LongText.svelte'
  import CatIcon from './CatIcon.svelte'
  import ImageViewer from './ImageViewer.svelte'
  import LimitRing from './LimitRing.svelte'
  import { later } from './undo.svelte'
  import { loadPreview, previewKey, shownOf, wantsPreview, type Shown } from './thumbs'
  // «Da guardare» (app-da-guardare-02-11, mockup della master delle 08:16; contratto 1.106), porta di GuardareUi.kt: in home le
  // ultime versioni non viste con Visto e Nota; la pagina coi lavori e le versioni precedenti (anche di una sessione sola); il
  // risultato aperto col lettore della chat e la nota che va alla sessione col secondo in cui si è.
  let { run, summary, mode, session = null, openId = null, getFile, onExternal, onExternalFile = null, onSession, onAll = () => {}, onOpen = () => {}, thumbs = false, own = false }: {
    run: (c: ReturnType<typeof newCmd>) => Promise<CmdResult | null>; summary: ResultsSummary | null | undefined; mode: 'body' | 'page'
    session?: string | null; openId?: string | null
    getFile: (r: ResultItem, f: TranscriptFile, quiet: boolean) => Promise<Blob | null>; onExternal: (r: ResultItem) => void; onSession: (name: string) => void
    onAll?: () => void; onOpen?: (r: ResultItem) => void
    /** Un altro file della stessa consegna, aperto come «Apri il file» (app-carta-immagini-26-11). */
    onExternalFile?: ((r: ResultItem, f: TranscriptFile) => void) | null
    /** Contratto 1.136: il relay sa fare le anteprime dei documenti (op `thumb`); senza, resta l'icona. */
    thumbs?: boolean
    /** Contratto 1.184 (app-lavori-per-aree-27-12): `results` sa dare i file di una sessione, a pagine, e una consegna sola dal suo id. */
    own?: boolean
  } = $props()
  let page = $state<ResultsPage | null>(null)
  let failed = $state(false)
  let opened = $state<string | null>(null)
  // Un tocco sull'immagine la apre a tutto schermo, dove si ingrandisce (app-immagini-ingrandibili-03-11: dal telefono non si leggeva).
  let zoomed = $state<{ src: string; name: string } | null>(null)
  // Aperto dall'elenco della pagina: la sua freccia torna all'elenco; aperto dalla home, la freccia della pagina torna alla home.
  let fromList = $state(false)
  $effect(() => { opened = openId; fromList = false })
  // Con `own` la pagina di una sessione chiede solo i suoi file: quella di tutte, oltre i 60 KB, perde i più vecchi.
  const mineOnly = $derived(own && mode === 'page' && !!session)
  let tail = $state<ResultsPage['groups']>([]), next = $state<number | null>(null), paging = $state(false)
  async function load() {
    const r = await run(newCmd('results', null, mineOnly ? `session=${session}` : null)); failed = !r?.ok
    if (r?.ok) try { const p = JSON.parse(r.text) as ResultsPage; page = p; if (!tail.length) next = p.more ? p.next ?? null : null } catch { failed = true }
  }
  async function loadMore() {
    if (next == null || paging) return
    paging = true
    try {
      const r = await run(newCmd('results', null, `session=${session}&before=${next}`))
      if (r?.ok) { const p = JSON.parse(r.text) as ResultsPage; tail = [...tail, ...p.groups]; next = p.more ? p.next ?? null : null }
    } catch { /* il tasto resta */ } finally { paging = false }
  }
  // Il file di un lavoro aperto da «Lavori» può essere più vecchio della pagina: si chiede lui solo.
  let single = $state<ResultItem | null>(null)
  $effect(() => {
    const id = openId
    if (!own || !id) return
    void run(newCmd('results', null, `id=${id}`)).then(r => { if (r?.ok && id === openId) try { single = (JSON.parse(r.text) as ResultsPage).groups[0]?.items[0] ?? null } catch { /* resta la pagina */ } })
  })
  $effect(() => { void session; untrack(() => { tail = []; next = null }) })
  // Si rilegge quando cambiano i non visti o l'ultimo risultato, non a ogni stato (app-letture-leggere-11-11).
  const sumSig = $derived(`${summary?.n_unseen ?? ''}|${summary?.items?.[0]?.id ?? ''}`)
  $effect(() => { void sumSig; void load() })
  // app-per-te-solo-scelte-26-12: anche i non visti che la pagina del relay lascia fuori (guardare.withUnseen).
  // I più vecchi chiesti con «Altri file più vecchi» in fondo, senza ripetere un lavoro che la prima pagina porta già.
  const all = $derived.by(() => {
    const first = withUnseen(page?.groups ?? [], summary?.items), key = (g: { title: string; session?: string | null }) => `${g.title}|${g.session}`, have = new Set(first.map(key))
    return [...first, ...tail.filter(g => !have.has(key(g)) && have.add(key(g)))]
  })
  const full = (r: ResultItem) => page?.groups.flatMap(g => g.items).find(x => x.id === r.id) ?? r
  const groups = $derived(all.filter(g => !session || g.session === session))
  const current = $derived(opened ? page?.groups.flatMap(g => g.items).find(x => x.id === opened) ?? tail.flatMap(g => g.items).find(x => x.id === opened) ?? summary?.items.find(x => x.id === opened) ?? (single?.id === opened ? single : null) : null)
  let seenIds = $state(new Set<string>())
  // Voce 4 di app-animazioni-seconde-26-11: Visto parte dopo 5 s, con «Annulla» che lo rimette tra i non visti.
  // Aprire un risultato lo segna visto subito: l'Annulla è solo del tasto Visto.
  function seen(r: ResultItem, undoable = true) {
    if (seenIds.has(r.id)) return
    seenIds = new Set([...seenIds, r.id])
    const back = () => { seenIds = new Set([...seenIds].filter(i => i !== r.id)) }
    const go = async () => {
      const x = await run(newCmd('result_seen', null, r.id))
      if (!x?.ok) back()
      void load()
    }
    if (undoable) later(t.undoSeen(line(r).title), go, back)
    else void go()
  }
  // Le miniature e il file aperto: URL locali dal blob, rilasciati quando il componente se ne va.
  // Chiesti si segna fuori dallo stato: il render non scrive stato (state_unsafe_mutation), lo fa solo l'arrivo del file.
  let urls = $state<Record<string, string>>({})
  // I file che non sono arrivati (rete, PC, file sparito): il visore lo dice e offre «Riprova» (app-bug-notte-03-11).
  let failedFiles = $state<Record<string, true>>({})
  const asked = new Set<string>()
  const made: string[] = []
  $effect(() => () => { for (const u of made) URL.revokeObjectURL(u) })
  function urlOf(r: ResultItem, f: TranscriptFile, quiet: boolean): string | null {
    const k = `${r.id}:${f.path}`
    if (!asked.has(k)) {
      asked.add(k)
      queueMicrotask(() => void getFile(r, f, quiet).catch(() => null).then(b => { if (b) { const u = URL.createObjectURL(b); made.push(u); urls = { ...urls, [k]: u } } else failedFiles = { ...failedFiles, [k]: true } }))
    }
    return urls[k] ?? null
  }
  // Le anteprime dei documenti (app-anteprime-verifica-11-11): chieste una volta per versione (thumbs.ts), come i file delle miniature.
  let previews = $state<Record<string, Shown>>({})
  const previewAsked = new Set<string>()
  function previewOf(r: ResultItem): Shown {
    if (!thumbs || !wantsPreview(r)) return null
    const k = previewKey(r)
    if (!previewAsked.has(k)) { previewAsked.add(k); queueMicrotask(() => void loadPreview(r, run).then(p => { previews = { ...previews, [k]: shownOf(p) } })) }
    return previews[k] ?? null
  }
  // Il tocco richiede il file subito: il riquadro dipende solo da `urls`, e con `asked` svuotato e basta non ripartirebbe.
  function retry(r: ResultItem, f: TranscriptFile) { const k = `${r.id}:${f.path}`; asked.delete(k); const { [k]: _, ...rest } = failedFiles; failedFiles = rest; urlOf(r, f, false) }
  const sub = (l: Line, withSession = true) => [withSession ? l.session : null, l.seconds != null ? `${t.watchKind[l.kind]}, ${t.watchSeconds(l.seconds)}` : t.watchKind[l.kind], hm(l.at)].filter(Boolean).join(' · ')
  const hm = (s: number) => new Date(s * 1000).toLocaleTimeString(undefined, { hour: '2-digit', minute: '2-digit' })
  const titleOf = (l: Line) => (l.version != null ? t.watchTitleVersion(l.title, l.version) : l.title)
  // Aprire un risultato è vederlo (app-risultati-visti-03-11): esce dall'elenco dei non visti anche senza il tocco su Visto.
  function open(r: ResultItem) { if (r.seen_at == null) seen(r, false); if (mode === 'body') onOpen(full(r)); else { opened = r.id; fromList = true } }
  const split = $derived(splitSeen(groups, seenIds))
  let seenOpen = $state(false)
  let olderOpen = $state<Record<string, boolean>>({})
  let text = $state(''), at = $state<number | null>(null), sent = $state<string | null>(null)
  async function sendNote(r: ResultItem) {
    const x = cleanNote(text); if (!x) return
    const res = await run(newCmd('result_note', null, r.id, x, undefined, at != null && line(r).kind === 'video' ? { pos_s: Math.round(at * 10) / 10 } : undefined))
    if (res?.ok) { text = ''; sent = r.session ?? null; void load() }
  }
</script>

{#snippet thumbOf(r: ResultItem, big = false)}
  {@const f = thumb(r)}
  {@const u = f ? urlOf(r, f, true) : null}
  {@const pv = f ? null : previewOf(r)}
  <!-- Un documento: la sua anteprima dal relay nella stessa casella (app-anteprime-verifica-11-11), le prime righe come una pagina. -->
  <span class="th" class:big class:page={pv?.kind === 'lines'} data-testid={pv ? 'anteprima' : undefined}>{#if u}<img src={u} alt="" />{:else if pv?.kind === 'image'}<img src={pv.src} alt="" />{:else if pv?.kind === 'lines'}<span class="lines">{pv.text}</span>{/if}{#if line(r).kind === 'video'}<span class="ms play" aria-hidden="true">play_circle</span>{:else if !u && !pv}<span class="doc"><CatIcon name="doc" size={28} /></span>{/if}</span>
{/snippet}
{#snippet seenNote(r: ResultItem)}
  <span class="acts">
    {#if r.seen_at == null}<button class="pill" class:done={seenIds.has(r.id)} disabled={seenIds.has(r.id)} onclick={(e) => { e.stopPropagation(); void seen(r) }}><span class="ms" aria-hidden="true">check</span>{t.watchSeen}</button>{/if}
    <button class="pill" onclick={(e) => { e.stopPropagation(); open(r) }}><CatIcon name="pencil" size={18} />{t.watchNote}</button>
  </span>
{/snippet}
{#snippet grp(g: import('./contract').ResultGroup)}
      {@const k = g.title + '|' + g.session}
  <section class="grp lit">
    <h3>{g.title}</h3>
    {#each [g.items[0], ...(olderOpen[k] ? older(g) : [])].filter(Boolean) as r (r.id)}
      {@const l = line(r)}
      <div class="row" role="button" tabindex="0" onclick={() => open(r)} onkeydown={(e) => e.key === 'Enter' && open(r)}>
        {@render thumbOf(r)}
        <span class="col"><b class="t">{#if l.unseen}<i class="dot"></i>{/if}{t.watchVersion(r.version)}</b>
          <span class="sub">{[hm(r.at), r.changed?.trim() || null, l.unseen ? null : t.watchSeenWord].filter(Boolean).join(' · ')}</span>
          {#if l.unseen}{@render seenNote(r)}{/if}</span>
      </div>
      {#each r.notes ?? [] as n, i (i)}{@render noteLine(n)}{/each}
    {/each}
    {#if older(g).length}<button class="older" onclick={() => (olderOpen = { ...olderOpen, [k]: !olderOpen[k] })}><span class="ms" aria-hidden="true">{olderOpen[k] ? 'expand_less' : 'expand_more'}</span>{t.watchOlder}&nbsp;&nbsp;{older(g).length}</button>{/if}
  </section>
{/snippet}
{#snippet noteLine(n: { text: string; pos_s?: number | null })}
  <!-- app-play-lettura-ovunque-27-11: la matita resta fuori, la nota ha il ▶ accanto se va oltre una riga. -->
  <div class="note"><CatIcon name="pencil" size={18} /><div class="nt"><LongText text={n.pos_s != null ? t.watchYourNoteAt(pos(n.pos_s), n.text) : t.watchYourNote(n.text)} /></div></div>
{/snippet}

{#if current}
  {@const r = current}
  {@const l = line(r)}
  {@const show = thumb(r) ?? (l.kind === 'video' ? { path: r.path, mime: r.mime, size: r.size } : null)}
  {@const u = show ? urlOf(r, show, true) : null}
  {@const rest = others(r)}
  <div class="viewer" data-testid="risultato-aperto">
    <div class="vh">{#if fromList}<button class="back" aria-label={t.back} onclick={() => { opened = null; fromList = false }}><CatIcon name="back" size={24} /></button>{/if}<h2>{l.title}</h2></div>
    {#if u && l.kind === 'video'}<!-- svelte-ignore a11y_media_has_caption --><video src={u} controls playsinline ontimeupdate={(e) => (at = (e.currentTarget as HTMLVideoElement).currentTime)}></video>
    {:else if u}<button class="zoom" aria-label={t.imageOpenFull} data-testid="risultato-immagine" onclick={() => (zoomed = { src: u, name: l.title })}><img class="full" src={u} alt={l.title} /></button>
    {:else if show && failedFiles[`${r.id}:${show.path}`]}<div class="ph fail" data-testid="risultato-non-arrivato"><p>{t.watchFileFailed}</p><button class="pill" onclick={() => retry(r, show)}>{t.watchRetry}</button></div>
    {:else if show}<div class="ph"></div>
    {:else}{@const pv = previewOf(r)}{#if pv?.kind === 'image'}<img class="full pv" src={pv.src} alt={l.title} data-testid="anteprima-aperta" />{:else if pv?.kind === 'lines'}<div class="pvlines" data-testid="anteprima-aperta">{pv.text}</div>{/if}{/if}
    {#if l.kind !== 'video' && l.kind !== 'image'}<button class="pill" onclick={() => onExternal(r)}>{t.watchOpenFile}</button>{/if}
    {#if rest.length}
      <!-- app-carta-immagini-26-11: tutti i file dell'invio, le immagini in griglia (un tocco le ingrandisce), gli altri una riga l'uno. -->
      <div class="others" data-testid="risultato-altri">
        <p class="oh">{t.watchOtherFiles(rest.length)}</p>
        {#if rest.some(f => f.mime?.startsWith('image/'))}<div class="ogrid">
          {#each rest.filter(f => f.mime?.startsWith('image/')) as f, i (chiaveIn(i, f))}{@const ou = urlOf(r, f, true)}{@const nm = f.path.split('/').pop() ?? f.path}
            <button class="otile" aria-label={t.imageOpenFull} title={nm} onclick={() => { if (ou) zoomed = { src: ou, name: nm } }}>{#if ou}<img src={ou} alt={nm} />{:else if failedFiles[`${r.id}:${f.path}`]}<span class="onm">{nm}</span>{/if}</button>
          {/each}
        </div>{/if}
        {#each rest.filter(f => !f.mime?.startsWith('image/')) as f, i (chiaveIn(i, f))}
          <button class="orow" disabled={!onExternalFile} onclick={() => onExternalFile?.(r, f)}><CatIcon name="doc" size={18} /><span>{f.path.split('/').pop()}</span></button>
        {/each}
      </div>
    {/if}
    <p class="vline"><b>{t.watchVersionOf(r.version, r.versions)}</b><span class="mono">{[hm(r.at), l.seconds != null ? t.watchSeconds(l.seconds) : null].filter(Boolean).join(' · ')}</span></p>
    <!-- app-play-lettura-ovunque-27-11: cosa è cambiato col ▶ accanto se va oltre una riga; l'etichetta resta scritta, si legge il testo. -->
    {#if r.changed?.trim()}<div class="changed"><LongText text={r.changed}>{#snippet body()}<b>{t.watchChanged}</b> {r.changed}{/snippet}</LongText></div>{/if}
    {#if r.caption?.trim() && r.caption !== r.title}<div class="sub"><LongText text={r.caption} /></div>{/if}
    {#if r.replaced}<p class="sub warn">{t.watchReplaced}</p>{/if}
    <span class="acts">
      {#if r.seen_at == null}<button class="pill filled" class:done={seenIds.has(r.id)} disabled={seenIds.has(r.id)} onclick={() => seen(r)}><span class="ms" aria-hidden="true">check</span>{t.watchSeen}</button>{/if}
      {#if r.session}<button class="pill" onclick={() => onSession(r.session!)}><span class="ms" aria-hidden="true">chevron_right</span>{t.watchOpenSession}</button>{/if}
    </span>
    {#each r.notes ?? [] as n, i (i)}{@render noteLine(n)}{/each}
    {#if r.session}
      <form class="nform" onsubmit={(e) => { e.preventDefault(); void sendNote(r) }}>
        <input data-testid="nota-risultato" bind:value={text} maxlength={NOTE_MAX} placeholder={t.watchNoteHint(r.session)} />
        {#if text.length}<LimitRing length={text.length} max={NOTE_MAX} />{/if}
        <button class="pill" disabled={!text.trim()}>{t.watchSend}{at != null && l.kind === 'video' ? ` ${t.watchAtPos(pos(at))}` : ''}</button>
      </form>
      <p class="sub">{sent ? t.watchNoteSent(sent) : t.watchNoteExplain}</p>
    {/if}
  </div>
{:else if mode === 'body'}
  <div class="list" data-testid="corpo-guardare">
    {#if !summary?.items.length}<p class="sub">{t.watchEmpty}</p>{/if}
    {#each (summary?.items ?? []).slice(0, 3).map(full) as r (r.id)}
      {@const l = line(r)}
      <div class="row" role="button" tabindex="0" data-testid="risultato-{r.id}" onclick={() => open(r)} onkeydown={(e) => e.key === 'Enter' && open(r)}>
        {@render thumbOf(r)}
        <span class="col"><b class="t">{#if l.unseen}<i class="dot"></i>{/if}{titleOf(l)}</b><span class="sub">{sub(l)}</span>{@render seenNote(r)}</span>
      </div>
    {/each}
    <button class="all" data-testid="risultati-tutti" onclick={onAll}>{t.watchAll}</button>
  </div>
{:else}
  <div class="pg" data-testid="da-guardare">
    {#if failed && !page}<p class="sub">{t.watchReadFailed}</p>{:else if !page}<p class="sub">{t.watchLoading}</p>{:else if !groups.length}<p class="sub">{t.watchEmpty}</p>{/if}
    <!-- In elenco solo i lavori non visti; i visti in fondo, chiusi (app-risultati-visti-03-11). -->
    {#if page && groups.length && !split.fresh.length}<p class="sub">{t.watchAllSeen}</p>{/if}
    {#each split.fresh as g (g.title + g.session)}{@render grp(g)}{/each}
    {#if split.seen.length}<button class="older" data-testid="risultati-visti" onclick={() => (seenOpen = !seenOpen)}><span class="ms" aria-hidden="true">{seenOpen ? 'expand_less' : 'expand_more'}</span>{t.watchSeenGroups}&nbsp;&nbsp;{split.seen.length}</button>{/if}
    {#if seenOpen}{#each split.seen as g (g.title + g.session)}{@render grp(g)}{/each}{/if}
    {#if next != null && (seenOpen || !split.seen.length)}<button class="older" data-testid="risultati-altri" disabled={paging} onclick={() => void loadMore()}><span class="ms" aria-hidden="true">expand_more</span>{t.watchMore}</button>{/if}
  </div>
{/if}

{#if zoomed}<ImageViewer src={zoomed.src} name={zoomed.name} onClose={() => (zoomed = null)} />{/if}

<style>
  .others { display: flex; flex-direction: column; gap: 8px; }
  .oh { font-size: 14px; color: var(--tx2); }
  .ogrid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px; }
  .otile { aspect-ratio: 4 / 3; border-radius: 10px; overflow: hidden; background: var(--s2); padding: 0; display: grid; place-items: center; }
  .otile img { width: 100%; height: 100%; object-fit: cover; object-position: top; display: block; }
  .onm { font-size: 12.5px; color: var(--tx2); padding: 6px; overflow-wrap: anywhere; }
  .orow { display: flex; align-items: center; gap: 8px; min-height: 44px; text-align: left; color: var(--tx); font-size: 15px; text-decoration: underline; text-decoration-color: var(--tx3); text-underline-offset: 3px; }
  .list, .pg { display: flex; flex-direction: column; gap: 4px; }
  .pg { gap: 12px; padding: 8px 16px 24px; }
  .row { display: flex; gap: 12px; padding: 8px 0; cursor: pointer; border-bottom: 1px solid var(--line, rgba(255,255,255,.08)); text-align: left; }
  .col { display: flex; flex-direction: column; gap: 4px; min-width: 0; flex: 1; }
  .t { display: flex; align-items: center; gap: 8px; font-size: 15.5px; font-weight: 600; color: var(--tx); }
  .dot { width: 9px; height: 9px; border-radius: 50%; background: var(--wait); flex: none; }
  .sub { color: var(--tx2); font-size: 14px; margin: 0; }
  .sub.warn { color: var(--wait); }
  /* Sugli schermi stretti la miniatura cede spazio ai tasti (app-bug-notte-03-11). */
  .th { width: min(118px, 28%); aspect-ratio: 118 / 74; height: auto; flex: none; border-radius: 10px; background: var(--s3); position: relative; overflow: hidden; display: grid; place-items: center; }
  .th img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; object-position: top; }
  .th .play { position: relative; font-size: 34px; color: var(--tx); }
  .th .doc { color: var(--tx2); display: grid; }
  /* Le prime righe di un documento su un foglio, come la prima pagina (app-anteprime-verifica-11-11). */
  .th.page { background: var(--s1); place-items: start; }
  .th .lines { position: absolute; inset: 0; padding: 6px; font-size: 7px; line-height: 9px; color: var(--tx2); white-space: pre-wrap; overflow: hidden; text-align: left; }
  .pv { max-width: 100%; border-radius: 12px; }
  .pvlines { padding: 14px; border-radius: 12px; background: var(--s1); color: var(--tx2); font-size: 13px; line-height: 18px; white-space: pre-wrap; min-height: 160px; }
  .acts { display: flex; gap: 8px; flex-wrap: wrap; }
  /* La pillola resta alta 36 px, ma l'area di tocco arriva a 48 (app-bug-notte-03-11). */
  .pill { position: relative; }
  .pill::after { content: ''; position: absolute; inset: -6px 0; }
  .pill { min-height: 36px; padding: 0 14px; display: inline-flex; align-items: center; gap: 6px; border-radius: 18px; background: var(--s3); color: var(--tx); font-size: 14px; }
  .pill .ms { font-size: 18px; }
  .pill.filled { background: var(--act); color: var(--on-act, #000); }
  .pill.done { background: var(--good); color: #000; }
  .all, .older { min-height: 48px; align-self: center; color: var(--act); padding: 10px; font-size: 14px; display: inline-flex; align-items: center; gap: 4px; }
  .older { align-self: flex-start; color: var(--tx2); }
  .grp { background: var(--s1); border-radius: 14px; padding: 14px; display: flex; flex-direction: column; gap: 6px; }
  .grp h3 { margin: 0; font-size: 17px; color: var(--tx); border-bottom: 1px solid var(--line, rgba(255,255,255,.08)); padding-bottom: 6px; }
  .note { display: flex; gap: 8px; color: var(--tx2); font-size: 14px; margin: 0 0 4px; }
  .note .nt { flex: 1; min-width: 0; }
  .note .ms { font-size: 18px; }
  .viewer { display: flex; flex-direction: column; gap: 10px; padding: 8px 16px 24px; }
  /* «Apri il file» e «Riprova» sono pillole, non barre a tutta larghezza (app-bug-notte-03-11). */
  .viewer > .pill { align-self: flex-start; }
  .vh { display: flex; align-items: center; gap: 6px; }
  .vh h2 { margin: 0; font-size: 20px; color: var(--tx); }
  .back { width: 40px; height: 40px; display: grid; place-items: center; border-radius: 20px; color: var(--tx); }
  video, .full { width: 100%; border-radius: 12px; background: #000; }
  .zoom { display: block; width: 100%; padding: 0; border: 0; background: none; cursor: zoom-in; }
  .ph { width: 100%; aspect-ratio: 16 / 9; border-radius: 12px; background: var(--s2); }
  .ph.fail { display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 10px; color: var(--tx2); text-align: center; padding: 16px; box-sizing: border-box; }
  .ph.fail p { margin: 0; }
  .vline { display: flex; gap: 10px; align-items: baseline; margin: 0; color: var(--tx); }
  .mono { font-family: var(--mono, monospace); color: var(--tx2); font-size: 12.5px; }
  .changed { margin: 0; color: var(--tx); }
  .nform { display: flex; gap: 8px; }
  .nform input { flex: 1; min-height: 44px; border-radius: 22px; padding: 0 16px; background: transparent; border: 1px solid var(--line, rgba(255,255,255,.2)); color: var(--tx); font: inherit; }
</style>
