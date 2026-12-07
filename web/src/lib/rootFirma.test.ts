import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { b64u, cmdBytes, comandoSha256, impronta, keyId, normalizzaCodice, valoreD, valoreR, firmaWebauthn } from './rootFirma'

// app-root-approva-07-12: il valore che il telefono firma per un comando di root (PROTOCOLLO.md di approva-root, §4 e §8), sui
// vettori del servizio (contract/root-vettori.json). L'app lo ricalcola dall'argv che mostra, mai da un campo arrivato dal relay.
const v = JSON.parse(readFileSync(new URL('../../../contract/root-vettori.json', import.meta.url), 'utf8'))
const hex = (b: Uint8Array) => [...b].map(x => x.toString(16).padStart(2, '0')).join('')

describe('comando di root: il valore firmato D (§4)', () => {
  for (const a of v.approva) {
    it(`argv ${JSON.stringify(a.comando)}`, async () => {
      expect(hex(cmdBytes(a.comando))).toBe(a.cmd_bytes_hex)
      expect(b64u.enc(await comandoSha256(a.comando))).toBe(a.comando_sha256)
      expect(b64u.enc(await valoreD(a.id, a.sfida, a.comando))).toBe(a.D)
    })
  }

  it('un argomento diverso, anche di un carattere, cambia D', async () => {
    const a = v.approva[0]
    const altro = [...a.comando.slice(0, -1), a.comando.at(-1) + 'x']
    expect(b64u.enc(await valoreD(a.id, a.sfida, altro))).not.toBe(a.D)
  })

  it('un id o una sfida di lunghezza sbagliata non si firma', async () => {
    const a = v.approva[0]
    await expect(valoreD(a.id.slice(2), a.sfida, a.comando)).rejects.toThrow()
    await expect(valoreD(a.id, b64u.enc(new Uint8Array(31)), a.comando)).rejects.toThrow()
  })
})

describe('registrazione del telefono: R, impronta, key_id (§8)', () => {
  const r = v.registra[0]
  it('il codice si normalizza: maiuscolo, senza spazi né trattini, 10 caratteri dell\'alfabeto', () => {
    expect(normalizzaCodice(r.codice)).toBe(r.codice_normalizzato)
    expect(normalizzaCodice(' k7m2q 9xhtr ')).toBe(r.codice_normalizzato)
    expect(normalizzaCodice('K7M2Q-9XHT')).toBeNull()
    expect(normalizzaCodice('K7M2Q-9XHT1')).toBeNull() // 1 non è nell'alfabeto
  })
  it('R, impronta e key_id della chiave pubblica', async () => {
    const spki = b64u.dec(r.spki)
    expect(b64u.enc(await valoreR(r.reg_id, r.nonce, r.codice, spki))).toBe(r.R)
    expect(await impronta(spki)).toBe(r.impronta)
    expect(await keyId(spki)).toBe(r.key_id)
  })
  it('un codice sbagliato dà un R diverso', async () => {
    const spki = b64u.dec(r.spki)
    expect(b64u.enc(await valoreR(r.reg_id, r.nonce, 'K7M2Q-9XHTS', spki))).not.toBe(r.R)
  })
})

describe('la firma WebAuthn come la vuole il servizio (§5)', () => {
  it('i campi dell\'asserzione in base64url senza «=», tipo webauthn', () => {
    const w = v.firme.find((f: { firma: { tipo: string } }) => f.firma.tipo === 'webauthn').firma
    const got = firmaWebauthn({
      rawId: b64u.dec(w.credential_id),
      authenticatorData: b64u.dec(w.authenticator_data),
      clientDataJSON: b64u.dec(w.client_data_json),
      signature: b64u.dec(w.firma),
    })
    expect(got).toEqual(w)
    expect(JSON.stringify(got)).not.toContain('=')
  })
})
