# DriveVideo

Lettore video locale, offline, per l'ecosistema FordFiesta | Archimede Automotive. Versione 0.1.0 (non ancora rilasciata).

## Blocco video
- L'audio, la libreria e i comandi restano sempre disponibili.
- Predefinito: video sul display del conducente solo con segnale verificato di veicolo fermo.
- In Impostazioni si può scegliere la conferma manuale "auto parcheggiata", valida per un video e finché l'app è in primo piano. **Non rileva il movimento.**
- Se una fonte di velocità fornisce dati, prevale sempre sulla conferma.
- Uno schermo secondario di Android, dichiarato dall'utente come riservato ai passeggeri, riceve il video.
- GPS facoltativo (spento in origine): rileva il movimento e blocca; non sblocca mai.
- DriveCAN è un'integrazione futura e facoltativa.

## Contenuto
- Cartelle e USB scelte con il selettore di sistema, libreria, miniature locali, ricerca, ordinamento, preferiti, cronologia, playlist
- Ripresa su scelta, velocità, proporzioni, tracce audio, sottotitoli (anche file affiancati), errori e rimozione USB
- Italiano e inglese, tema giorno/notte (grafica provvisoria, da approvare)
- Nessuna rete; posizione richiesta solo se si attiva il GPS

## Compilazione
JDK 17 e Android SDK 35: `./gradlew :core:test :app:lintDebug :app:assembleRelease`

APK firmati solo in GitHub Releases. Vedi [docs/ARCHITETTURA.md](docs/ARCHITETTURA.md) e [docs/RELEASE_SETUP.md](docs/RELEASE_SETUP.md).
