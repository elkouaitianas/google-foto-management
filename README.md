# Foto Pulizia - Prova (T1)

App Android minima, solo di **prova**, per un Samsung Galaxy S25 (Android 15/16).

## A cosa serve

Il progetto finale servirà a liberare spazio su Google Foto permettendo di rivedere e mettere nel cestino foto e video locali. Questa prova (T1) risponde a una sola domanda:

> Quando **questa app** sposta nel cestino di sistema un file già salvato su Google Foto, Google Foto lo rimuove anche dal cloud?
> Se no, il piano B (un album sul telefono chiamato «Da eliminare», che poi si svuota dall'app Google Foto) è praticabile?

## Cosa fa l'app

Un'unica schermata con istruzioni, pulsante per i permessi e l'elenco dei 30 file (foto e video) più recenti accessibili, ciascuno con miniatura, nome, data, dimensione, cartella e casella di selezione.

Azioni:

- **Sposta nel cestino**: conferma nell'app, poi conferma di Android (cestino di sistema, reversibile).
- **Ripristina dal cestino**: ripristina i file che questa app ha messo nel cestino (dal registro).
- **Sposta nell'album Da eliminare**: sposta i file in `DCIM/Da eliminare/` (cambio di cartella, il file resta sul telefono).
- **Riporta al posto originale**: annulla lo spostamento precedente usando il percorso salvato nel registro.
- **Condividi registro**: invia il testo del registro con l'app che scegli tu.

Dopo ogni operazione l'app **rilegge lo stato reale** dei file da MediaStore (cestino incluso) invece di fidarsi del codice di risposta, e mostra l'esito verificato.

## Regole di sicurezza

1. Nessuna eliminazione definitiva: il codice non usa né `createDeleteRequest` né `ContentResolver.delete`. Solo cestino (`createTrashRequest`) e cambio di cartella. La CI fallisce se queste chiamate compaiono nei sorgenti.
2. Nessun permesso INTERNET, MANAGE_MEDIA o MANAGE_EXTERNAL_STORAGE. La CI controlla l'APK compilato con `aapt2` e fallisce se uno di questi compare.
3. Niente preselezionato, niente «seleziona tutto». Massimo 6 file per operazione (logica pura con test).
4. Ogni operazione inviata ad Android è scritta nel registro locale: data e ora, operazione, nome, URI MediaStore, dimensione, cartella, esito (confermato / da controllare / annullato / errore). «Da controllare» vuol dire che il sistema ha probabilmente eseguito l'operazione, ma l'app non riesce più a leggere il file.
5. Se chiudi la finestra di conferma di Android senza confermare, non cambia nulla e viene registrato «annullato».

L'app è pensata per l'accesso parziale di Android 14+ («Seleziona foto e video»): concedi solo i 6 file di prova.

## Come ottenere l'APK

1. Apri la pagina del repository su GitHub (serve il login GitHub).
2. Vai su **Actions** e apri l'**ultima esecuzione** del workflow «build» terminata con successo (segno verde).
3. In fondo alla pagina, nella sezione **Artifacts**, scarica `foto-pulizia-prova`. È un file **zip**: aprilo sul telefono (o sul computer) per estrarre `app-debug.apk`.
4. Apri l'APK per installarlo. È normale che Android chieda se consentire l'installazione da quella specifica app (per esempio il browser o Archivio): decidi tu, e se accetti puoi togliere il consenso subito dopo.

**Importante:** ogni build della CI può essere firmata con una chiave di debug diversa. Se hai già installato una versione precedente, **disinstalla prima quella vecchia** (il registro locale va perso: condividilo prima se ti serve).

Se compare un blocco diverso, per esempio «Blocco automatico» di Samsung o un avviso di Play Protect, **fermati e chiedi**: non disattivare protezioni per aggirarlo.

## Struttura

- `app/src/main/java/it/anas/fotopulizia/logic/`: logica pura, senza import Android, con test JUnit in `app/src/test/`.
- `app/src/main/java/it/anas/fotopulizia/`: schermata, accesso a MediaStore, registro su disco.
- `docs/PROVA-T1.md`: guida passo passo alla prova.
- `.github/workflows/build.yml`: test, build, controlli di sicurezza e caricamento dell'APK.

## Build

Gradle 8.9, AGP 8.7.3, Kotlin 2.0.21, Java 17, minSdk 33, compileSdk/targetSdk 35. Nessuna dipendenza oltre alla libreria standard di Kotlin (e JUnit per i test). La CI installa Gradle: non c'è il wrapper.
