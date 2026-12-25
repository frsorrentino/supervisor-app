import { describe, expect, it } from 'vitest'
import fixture from '../../../contract/guest-sample.json'
import type { State } from './contract'
import { parseInvite } from './pairing'
import { inviteLeft, pastConversations, shareEntries, shareInvite } from './shares'
import { busRoute } from './busRoute'

describe('contratto 1.177, accesso limitato', () => {
  it("lo stato del canale dell'ospite dice chi è, il tetto e le op", () => {
    const s = fixture.state as unknown as State
    expect(s.guest?.name).toBe('Ospite')
    expect(s.guest?.folder).toBe('pratiche')
    expect(s.guest?.usage.cap).toBe(20)
    expect(s.guest?.settings.past).toBe(true)
    expect(s.ops).toContain('conversations')
    expect(s.ops).not.toContain('share_create')
  })

  it('shares dà le voci con impostazioni e dispositivi', () => {
    const [e] = shareEntries(fixture.share_ops.results[1].text)
    expect(e.name).toBe('Ospite')
    expect(e.folder).toBe('/home/user/workspaces/personali/pratiche')
    expect(e.week_pct).toBe(3.4)
    expect(e.settings.at_cap).toBe('stop')
    expect(e.settings.quota_week).toBe(20)
    expect(e.devices).toHaveLength(1)
    expect(e.invite_open).toBe(false)
  })

  it("share_create dà un QR che l'abbinamento legge come invito d'ospite", () => {
    const text = JSON.stringify({ invite: { qr: fixture.qr, expires_at: 1797071400 } })
    const inv = shareInvite(text)!
    expect(inv.expiresAt).toBe(1797071400)
    const q = parseInvite(inv.qr)!
    expect(q.m).toBe('guest')
    expect(q.g).toBe('R3Vlc3RJZDAxMjM0NTY3OA')
    expect(q.f.t).toBe('g-R3Vlc3RJZDAxMjM0NTY3OA')
  })

  it("un invito d'ospite senza g non è un invito", () => {
    const { g: _g, ...rest } = fixture.qr
    expect(parseInvite(JSON.stringify(rest))).toBeNull()
  })

  it('conversations dà le conversazioni passate', () => {
    const [c] = pastConversations(fixture.results[1].text)
    expect(c.id).toBe('9a1f0c2e-0000-4000-8000-000000000009')
    expect(c.folder).toBe('collaudo-fontana')
    expect(c.title).toBe('Collaudo della fontana: relazione finale')
  })

  it('il tempo che resta al QR', () => {
    expect(inviteLeft(1797071400, 1797070819)).toBe('9:41')
    expect(inviteLeft(1797071400, 1797071500)).toBe('0:00')
  })

  it("le rotte del canale dell'ospite", () => {
    const g = 'R3Vlc3RJZDAxMjM0NTY3OA'
    expect(busRoute(null, 'state')).toBe('state')
    expect(busRoute(g, 'state')).toBe(`g/${g}/state`)
    expect(busRoute(g, 'events')).toBe(`g/${g}/events`)
    expect(busRoute(g, 'seen/u1')).toBe(`g/${g}/seen/u1`)
    expect(busRoute(g, 'share/x/parts/0')).toBe(`g/${g}/share/x/parts/0`)
    expect(busRoute(g, 'file/x')).toBe(`g/${g}/file/x`)
    expect(busRoute(g, 'result/c1')).toBe(`g/${g}/result/c1`)
    expect(busRoute(g, 'cmd/c1')).toBe(`gcmd/${g}/c1`)
    expect(busRoute(g, 'pair/abc/ok')).toBe('pair/abc/ok')
  })
})

describe('contratto 1.177, lo stato di Franz', () => {
  it("una sessione di una cartella condivisa porta il nome dell'accesso", () => {
    expect(fixture.maintainer_session.guest).toBe('Ospite')
    expect(fixture.maintainer_session.account).toBe('ospiti')
    // Mai nello stato dell'ospite.
    expect(fixture.state.sessions.every(s => !('guest' in s))).toBe(true)
  })
})
