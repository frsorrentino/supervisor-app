/**
 * L'articolo italiano davanti al giorno del mese (app-articolo-date-01-01): «il 8/1» si legge «l'8/1», «dal 11» «dall'11». Solo l'8 e l'11
 * cominciano per vocale, anche scritti «08». Come DayArticle.kt, con gli stessi casi; si usa sulle frasi con una data.
 */
export const elide = (s: string): string => s.replace(/\b(il|del|dal|al) (?=(?:0?8|11)(?!\d))/gi, (_, a: string) => (a.toLowerCase() === 'il' ? `${a[0] === 'I' ? 'L' : 'l'}'` : `${a}l'`))
