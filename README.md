# DriveVideo

Lettore video locale, offline, per l'ecosistema FordFiesta | Archimede Automotive. Versione 0.1.0 (non ancora rilasciata).

> **Il video è sempre bloccato in questa versione.** Non esiste ancora una fonte autenticata della velocità del veicolo: senza dato affidabile la visualizzazione resta bloccata, senza scorciatoie.

## Contenuto
- Cartelle e USB scelte con il selettore di sistema, libreria, miniature locali, ricerca, ordinamento, preferiti, cronologia, playlist
- Ripresa su scelta, velocità, proporzioni, tracce audio, sottotitoli (anche file affiancati), errori e rimozione USB
- Italiano e inglese, tema giorno/notte (grafica provvisoria, da approvare)
- Nessun permesso richiesto, nessuna rete

## Compilazione
JDK 17 e Android SDK 35: `./gradlew :core:test :app:lintDebug :app:assembleRelease`

APK firmati solo in GitHub Releases. Vedi [docs/ARCHITETTURA.md](docs/ARCHITETTURA.md) e [docs/RELEASE_SETUP.md](docs/RELEASE_SETUP.md).
