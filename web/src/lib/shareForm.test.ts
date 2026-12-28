import { render } from 'svelte/server'
import { describe, expect, it } from 'vitest'
import ShareForm from './ShareForm.svelte'
import { t } from './t'

// app-condividi-nome-28-12 (Franz 28/12 16:27, «condividi con accesso limitato non genera il qrcode»): senza il nome il tasto era spento e
// niente lo diceva. Ora il tasto è sempre acceso; toccato senza nome porta al campo e dice che cosa manca.
const html = (over: object = {}) => render(ShareForm, { props: { folder: '/w/personali/pratiche-demo', onClose: () => {}, onSubmit: () => {}, ...over } }).body
const tag = (b: string, id: string) => b.match(new RegExp(`<(?:button|input)[^>]*data-testid="${id}"[^>]*>`))![0]

describe('app-condividi-nome-28-12: il nome che manca si vede', () => {
  it('senza nome il tasto resta acceso, e all’apertura nessun errore', () => {
    const b = html()
    expect(tag(b, 'condividi-crea')).not.toContain('disabled')
    expect(tag(b, 'condividi-nome')).toContain('aria-invalid="false"'); expect(tag(b, 'condividi-nome')).toContain('required')
    expect(b).not.toContain(t.aclNameMissing)
  })
  it('mentre il PC risponde il tasto è spento', () => expect(tag(html({ busy: true, initialName: 'Ospite' }), 'condividi-crea')).toContain('disabled'))
})
