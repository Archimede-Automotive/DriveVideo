# Architettura

| Parte | Ruolo |
|---|---|
| `:core` | Kotlin puro: blocco di sicurezza, libreria, ripresa. Testato su JVM |
| `:app` | Compose, Media3, Storage Access Framework |

## Blocco video
`SafetyGate` giudica la fonte di velocità (0 esatto, autenticato, fresco, per 3 s). `VideoPolicy` decide cosa mostrare al conducente:

| Fonte | Modo predefinito | Conferma manuale |
|---|---|---|
| Veicolo fermo verificato | visibile | visibile |
| Nessun dato mai ricevuto | bloccato | chiede conferma |
| Movimento, dato obsoleto o non valido, fonte persa | bloccato | bloccato |

La conferma decade a ogni nuovo video, all'uscita dal primo piano e al riavvio.

## GPS (facoltativo)
`MovementDetector`: da 1,5 m/s il video del conducente si blocca e la conferma decade, anche con fonte veicolo "fermo". Il blocco resta se il segnale sparisce; si libera dopo 10 s continui sotto 0,8 m/s (poi serve una nuova conferma). Solo `GPS_PROVIDER`, solo con l'app in primo piano. Senza segnale o sotto soglia il movimento non è rilevato.

## DriveCAN (facoltativo)
In futuro: IPC di sola lettura per la velocità, firma verificata nei due sensi, timestamp reale. Oggi `UnavailableMotionSource` non restituisce dati.

## Schermo passeggeri
Solo display Android di categoria presentation, scelto dall'utente. L'app non può verificare che il conducente non lo veda; gli schermi duplicati non sono distinguibili. Presenza di un'uscita sul NWD G5: da verificare. Il video si ferma se l'app lascia il primo piano.

## Audio e integrazione
- Focus audio gestito da Media3: attenuazione per la navigazione, pausa per le chiamate, ripresa solo manuale.
- Avvio da DriveHome con intent launcher; DriveFiles può aprire `content://` video/* (caricato in pausa).
- Nessun IPC con DriveWave, DriveMusic, DrivePhone, DriveNav: basta il focus audio Android.

## Limiti della 0.1.0
- Codec: dipendono dal dispositivo, da provare su NWD G5.
- Nessuna sessione multimediale: tasti al volante non gestiti.
- Rimozione USB: il player si chiude e la libreria viene riletta; da provare sull'hardware.
- Scansione: massimo 8 livelli e 5000 video.
