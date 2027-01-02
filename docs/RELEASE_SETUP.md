# Firma permanente (standard Archimede Automotive)

**Via rapida (Codespaces):** `bash scripts/configure-signing.sh` crea la chiave, fa scaricare la copia di sicurezza, salva secret e impronta, li verifica e avvia il workflow.
La chiave si genera **una sola volta**, nel tuo terminale. Mai in chat, mai nel repository.

## Dal telefono (GitHub Codespaces)
1. Apri https://codespaces.new/Archimede-Automotive/DriveVideo (sito nel browser, non app).
2. Nel terminale: `bash scripts/setup-release-credentials.sh` e scegli una password di almeno 12 caratteri.
3. In https://github.com/Archimede-Automotive/DriveVideo/settings/secrets/actions crea i 4 secret e la variabile elencati dallo script, copiando il contenuto dei file omonimi (aprili con `code ~/drivevideo-signing/NOME`).
4. Scarica `drivevideo.p12` (copialo nella cartella del progetto solo per scaricarlo, senza fare commit, poi rimuovilo), conservalo con la password, quindi elimina il Codespace.

Dal PC valgono gli stessi passaggi 2-4, con JDK, `openssl` e Bash.

## Pubblicare l'APK
Apri https://github.com/Archimede-Automotive/DriveVideo/actions/workflows/android.yml → **Run workflow** su `main`.
Il workflow testa, firma, verifica il certificato, pubblica la prerelease in GitHub Releases e ricontrolla checksum e firma del file pubblicato.
