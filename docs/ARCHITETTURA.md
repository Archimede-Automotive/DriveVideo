# Architettura

| Parte | Ruolo |
|---|---|
| `:core` | Kotlin puro: blocco di sicurezza, libreria, ripresa. Testato su JVM |
| `:app` | Compose, Media3, Storage Access Framework |

## Blocco video
Serve velocità esattamente 0, autenticata, non più vecchia di 2 s, continua per 3 s. Ogni altro caso blocca e mette in pausa.
La sorgente di produzione (`UnavailableMotionSource`) non restituisce dati.

## Cosa serve a DriveCAN
Un contratto IPC di sola lettura per la velocità: firma verificata nei due sensi, timestamp dell'osservazione reale, nessun rinnovo del dato con la sola rilettura.
Il contratto porte v2 esistente non contiene la velocità e ammette solo DriveHome.

## Audio e integrazione
- Focus audio gestito da Media3: attenuazione per la navigazione, pausa per le chiamate, ripresa solo manuale.
- Avvio da DriveHome con intent launcher; DriveFiles può aprire `content://` video/* (caricato in pausa).
- Nessun IPC con DriveWave, DriveMusic, DrivePhone, DriveNav: basta il focus audio Android.

## Limiti della 0.1.0
- Codec: dipendono dal dispositivo, da provare su NWD G5.
- Nessuna sessione multimediale: tasti al volante non gestiti.
- Rimozione USB: il player si chiude e la libreria viene riletta; da provare sull'hardware.
- Scansione: massimo 8 livelli e 5000 video.
