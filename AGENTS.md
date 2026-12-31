# Regole per chi sviluppa DriveVideo
Leggere prima il protocollo in Archimede-Automotive/DriveHub (AGENTS.md, apps/DriveVideo.md, AUTORADIO_SPECIFICATIONS.md).

- Offline: nessun permesso nel manifest; `scripts/check_permissions.py` deve restare verde.
- Sicurezza (decisione utente 2026-12-31): la superficie video del conducente esiste solo se `VideoPolicy` restituisce VISIBLE. La conferma manuale vale solo senza fonte di velocità; non aggiungere opzioni che mostrino video con movimento rilevato. Niente GPS o dati simulati senza una nuova decisione.
- L'audio non viene mai bloccato. DriveCAN è facoltativo.
- Nessuna riproduzione avviata senza un gesto dell'utente; nessuna riproduzione in background.
- Layout da dimensioni e insets runtime, mai fissi.
- Grafica approvata solo dal proprietario. CI verde non è collaudo.
- APK solo in GitHub Releases, mai Artifacts. Mai chiavi o segreti nel repository.
- Logica pura in `:core` con test.
