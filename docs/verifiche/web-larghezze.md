# La web alle larghezze tipiche

Compito app-web-responsiva-02-12. Franz, 02/12/2026 alle 18:23, dall'app con uno screenshot: «da ottimizzare la responsività della
versione web». La master, 03/12 alle 03:55: provare e correggere a 360, 412 e 430 px (telefono), 600, 800 e 1024 (tablet, verticale e
orizzontale), 1280, 1440 e 1920 (PC), con la master aperta e chiusa; nella prova gli screenshot per larghezza.

## Come si rifà

Con la web in sviluppo (`cd web && npx vite --port 5177`):

```
node docs/verifiche/web-larghezze.mjs <cartella> [larghezze]
```

Lo script apre la demo in un Chromium senza finestra con un profilo temporaneo (Edge su Windows, `BROWSER` per un altro, `WEB` per un altro
indirizzo) e per ogni larghezza salva uno screenshot per scena e `misure.json`:

- sotto 840 px, una colonna come il telefono: la home con la master chiusa in fondo, il foglio della master a metà e in alto, una sessione
  aperta;
- da 840 px, la plancia: le colonne di sessione con la master chiusa, la master aperta dalla maniglia a metà e in alto, poi tutte le
  colonne chiuse (il cruscotto, con la master in colonna).

Le tre misure di ogni scena: lo scorrimento orizzontale della pagina, i pannelli che il bordo destro taglia e i tasti tondi che coprono
un testo che si vede accanto a loro.

## Esito del 03/12

| Larghezza | Disposizione | Scene | Scorrimento orizzontale | Pannelli tagliati | Tasti sopra un testo |
| --- | --- | --- | --- | --- | --- |
| 360, 412, 430 | telefono | home, master a metà e in alto, sessione | no | no | no |
| 600, 800 | telefono, più largo | home, master a metà e in alto, sessione | no | no | no |
| 1024 | plancia | colonne, master a metà e in alto, cruscotto | no | no | no |
| 1280, 1440, 1920 | plancia | colonne, master a metà e in alto, cruscotto | no | no | no |

L'unico caso che la misura segnala è voluto: nella riga della master chiusa il sottotitolo («04:14 · Fase 2.2 avviata su payments-api»)
sfuma prima del ▶, che gli sta sopra solo dove il testo è già trasparente.

Niente da correggere nella web di oggi.

## Lo screenshot del 02/12

Lo screenshot di Franz non viene dalla web di oggi:

- il fumetto tondo che galleggia sopra la chat e copre «1128 token scritti» è stato tolto il 25/11 in tutte e due le app (`65e5d02c`,
  Franz 25/11 12:30): «Vai ai tuoi messaggi» è l'ultima voce del menu del +;
- «Scrivi a master» c'è solo nell'app Android, quando la master si apre come pagina di una sessione; la web scrive «Scrivi alla master»
  dal 05/10.

Sono due segni dell'app Android in una versione di prima del 25/11.
