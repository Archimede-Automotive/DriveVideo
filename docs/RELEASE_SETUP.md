# Firma permanente
La chiave si genera una sola volta, su un computer fidato (non in chat, non in CI).

Servono `gh` (con accesso al repository), `keytool` (JDK), `openssl`, Bash.

    gh auth login
    bash scripts/setup-release-credentials.sh "$HOME/.archimede-keys/drivevideo.p12"

Lo script imposta i secret `DRIVEVIDEO_KEYSTORE_BASE64`, `DRIVEVIDEO_STORE_PASSWORD`, `DRIVEVIDEO_KEY_PASSWORD` e la variabile `DRIVEVIDEO_CERT_SHA256`.
Poi il workflow su `main` firma, verifica il certificato, calcola SHA-256 e pubblica la prerelease. Conservare una copia sicura di chiave e password.
