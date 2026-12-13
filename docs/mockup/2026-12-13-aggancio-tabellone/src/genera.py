#!/usr/bin/env python3
"""Le quattro pagine dei mockup da mock.html: in src/ coi font accanto, e nella cartella sopra autonome (font in base64)."""
import base64, os, re
here = os.path.dirname(os.path.abspath(__file__))
T = open(os.path.join(here, 'mock.html'), encoding='utf-8').read()
V = {
 'oggi': ('Oggi', 'La home com’è adesso. Sul telefono tabellone, fascia «Avvisi e suggerimenti» e riga Sessioni sono tre carte staccate, 8 dp fra l’una e l’altra. Sul web la fascia è una carta dentro il tabellone, rientrata di 8 px col suo filo ambra, e Sessioni una riga piatta.', 'Nessuna animazione d’aggancio: oggi i blocchi entrano con l’entrata della home (dall’alto, sfocati, molla 220/15).'),
 'A': ('A · Lastra: fascia e Sessioni diventano voci del tabellone', 'Una carta sola: i tre numeri, poi la fascia e la riga Sessioni come righe del tabellone, divise da un filo di 1 px, lo stesso delle voci che porti lassù. La fascia perde il suo bordo ambra: l’ambra resta sulla lampadina e sul titolo. Sessioni chiude la lastra sul telefono; sul web la lista resta dentro come oggi.', 'Aggancio: la riga arriva 28 px sotto il suo posto, al 97% e sollevata (ombra), come tenuta dal dito; la molla di --spring-bounce (620 ms) la porta su; all’ 85% della strada gli angoli che si toccano si chiudono in 140 ms, l’ombra si spegne in 200 ms e il filo fra i due si accende d’ambra e torna grigio in 320 ms. Sessioni parte 90 ms dopo la fascia. Movimento ridotto: tutto già al suo posto, solo il filo che si spegne e il contenuto della fascia che compare in 150 ms.'),
 'B': ('B · Incastro: moduli innestati', 'Tre moduli che si innestano: fra l’uno e l’altro una fessura di 3 px, angoli interni di 6 px ed esterni di 14. La fascia ha un fondo appena caldo al posto del filo ambra, così si riconosce senza essere una carta nella carta.', 'Aggancio: come A, ma al contatto la fessura si stringe da 12 a 3 px e gli angoli interni passano da 14 a 6, lo scatto dell’innesto. Movimento ridotto: moduli già innestati, il filo in alto che si spegne e il contenuto che compare in 150 ms.'),
 'C': ('C · Linguetta: fascia e Sessioni appese sotto il tabellone', 'Il tabellone sta sopra; fascia e riga Sessioni sono linguette appese sotto il suo bordo, rientrate di 8 px per lato, con la cima nascosta sotto il pezzo di sopra e un’ombra corta che dice chi sta sopra.', 'Aggancio: la linguetta sale da sotto, sollevata, e infila la cima sotto il bordo del tabellone; al contatto rientra di 8 px e prende l’ombra del pezzo di sopra. Movimento ridotto: già appese, il filo che si spegne e il contenuto che compare.'),
}
# I font sono quelli dei mockup dell'11/12, già nel repo: mock.html li chiede accanto a sé, le pagine autonome li hanno in base64.
fd = os.path.join(here, '..', '..', '2026-12-11-ospite-home')
fonts = {f: base64.b64encode(open(os.path.join(fd, f), 'rb').read()).decode() for f in os.listdir(fd) if f.endswith('.woff2')}
for k, (title, lead, notes) in V.items():
    h = T.replace('__TITLE__', title).replace('__LEAD__', lead).replace('__NOTES__', notes).replace("'__V__'", repr(k))
    s = re.sub(r'url\(([a-z0-9-]+\.woff2)\)', lambda m: f'url(data:font/woff2;base64,{fonts[m.group(1)]})', h)
    open(os.path.join(here, '..', f'{k}.html'), 'w', encoding='utf-8').write(s)
print('ok', list(V))
