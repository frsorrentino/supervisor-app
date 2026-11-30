// app-condividi-subito-30-11: quanto è arrivato (0-1) dei file in arrivo e il tasto toccato che aspetta il suo file, per chiave di fileKey.
// Il tasto in attesa mostra l'anello con l'avanzamento; finché il PC prepara i pezzi l'avanzamento non c'è e l'anello gira.
export const fileProgress = $state<Record<string, number>>({})
export const filePending = $state<Record<string, string>>({})
