# Prova T1: il cestino dell'app svuota anche il cloud di Google Foto?

Guida passo passo, tutta da fare sul telefono. Usa **solo file di prova che puoi perdere**. Non usare foto vere.

Se in un qualsiasi punto qualcosa non torna, o il telefono blocca qualcosa, **fermati e chiedi**: non cambiare impostazioni di sicurezza.

## 0. Preparazione

1. Installa l'app «Foto Pulizia - Prova» (vedi README, sezione «Come ottenere l'APK»). Se c'è una versione precedente, disinstallala prima.
2. Crea **6 file di prova nuovi**, con la fotocamera del telefono:
   - **5 foto**: inquadra qualcosa di riconoscibile, per esempio un foglio con scritto un numero grande: 1, 2, 3, 4, 5.
   - **1 video** breve (3 secondi): inquadra un foglio con scritto 6.
3. Apri l'app **Google Foto** e controlla che tutti e 6 siano **salvati su Google Foto**: la nuvoletta con la spunta, oppure, aprendo una foto e scorrendo verso l'alto, la scritta «Backup eseguito». Se non lo sono, aspetta col Wi-Fi acceso finché non lo sono.
4. Apri **photos.google.com** dal browser (sul telefono o su un computer) e controlla che i 6 file compaiano anche lì.
5. Assegna i ruoli:

| Foglio | File | Ruolo |
|---|---|---|
| 1 | foto | Test A (cestino) |
| 2 | foto | Test A (cestino) |
| 6 | video | Test A (cestino) |
| 3 | foto | Test B (album Da eliminare) |
| 4 | foto | Test B (album Da eliminare) |
| 5 | foto | **Controllo**: non toccarla |

## 1. Dare l'accesso solo ai 6 file

1. Apri l'app. Premi **Concedi accesso**.
2. Quando Android chiede, scegli **Seleziona foto e video** (accesso parziale), poi spunta **solo i 6 file di prova** e conferma.
   Non selezionare mai altro che i 6 fogli, nemmeno nei passaggi successivi.
3. L'app deve mostrare «Accesso parziale (scelta consigliata)» e l'elenco con i 6 file. Se ne vedi altri, usa **Cambia foto consentite** e correggi la scelta.

## 2. Test A: cestino di sistema

1. Nell'app seleziona i fogli **1, 2 e 6** (2 foto e il video). Il contatore deve dire «Selezionati: 3 di 6».
2. Premi **Sposta nel cestino**, leggi l'elenco, premi **Continua**, poi conferma nella finestra di Android.
3. Leggi l'esito nell'app: deve dire «verificato: nel cestino» per ognuno. Se dice «probabilmente riuscito, ma l'app non riesce più a leggere il file», non è un errore: controlla che i file non siano più nella galleria e annotalo. Con «non riuscito» fermati.
4. Controlla ora e dopo, in **tutti e due** i posti (app Google Foto e photos.google.com):
   - subito;
   - dopo **5 minuti**;
   - dopo **1 ora**;
   - dopo **24 ore**.
   Per ogni controllo guarda se i fogli 1, 2 e 6 sono ancora nella libreria principale e se compaiono nel **Cestino** di Google Foto (Raccolta > Cestino, oppure «Cestino» nel menu laterale sul sito). I fogli 3, 4 e 5 devono essere sempre al loro posto.
   Suggerimento: apri l'app Google Foto e trascina per aggiornare, oppure chiudila e riaprila, prima di guardare.
5. **Dopo il controllo delle 24 ore**, prova il **ripristino**: nell'app premi **Ripristina dal cestino**, conferma, poi controlla che l'esito dica «verificato: ripristinato» e che i 3 file tornino nella galleria e in Google Foto (app e sito). Controlla anche che non ci siano **doppioni**, subito e dopo 1 ora.

Come leggere il Test A:

- Tutti e 3 spariscono dalla libreria di photos.google.com entro 24 ore: **A funziona**, anche se compaiono nel Cestino di Google Foto.
- Dopo 24 ore, con il Wi-Fi attivo e Google Foto aperto a ogni controllo, sono ancora nella libreria del sito: **A non funziona**. Prima delle 24 ore non si può concludere.
- Ne spariscono solo alcuni (per esempio le foto ma non il video): **risultato parziale**, annota quali.
- Il cestino di Google Foto li mostra come eliminati dal telefono: scrivilo nelle note, è un'informazione utile.

## 3. Test B: album «Da eliminare»

Puoi farlo mentre aspetti le 24 ore del Test A: usa file diversi.

1. Nell'app seleziona i fogli **3 e 4** (le altre due foto). Il contatore deve dire «Selezionati: 2 di 6».
2. Premi **Sposta nell'album Da eliminare**, **Continua**, conferma in Android.
3. L'esito deve dire «verificato: percorso ora DCIM/Da eliminare/». Annotalo.
4. Apri l'app Google Foto e controlla:
   - compare un album/cartella del dispositivo chiamato **Da eliminare** con le foto 3 e 4? (Raccolta > cartelle sul dispositivo)
   - nel cloud, i fogli 3 e 4 sono **duplicati** (due copie) oppure ce n'è una sola? Controlla anche su photos.google.com. Aspetta 5 minuti e ricontrolla, poi di nuovo dopo 1 ora.
   - il backup della cartella «Da eliminare» è attivo o spento? Annotalo senza cambiarlo: se è spento, l'assenza di duplicati non dimostra nulla.
5. Se vuoi provare il percorso inverso, fallo **adesso**: **Riporta al posto originale**, poi ripeti i passaggi 1-3.
6. Controlla che nella cartella «Da eliminare» ci siano **solo i fogli 3 e 4**. Poi, **dall'app Google Foto**, elimina le foto 3 e 4 dalla cartella «Da eliminare» (scegli le opzioni che le rimuovono sia dal telefono sia da Google Foto, se Google Foto le propone).
7. Controlla di nuovo in **tutti e due** i posti (app e photos.google.com): le foto 3 e 4 sono sparite dal telefono? Sono sparite dal cloud? Il foglio 5 (controllo) deve essere ancora ovunque.

Come leggere il Test B:

- Album visibile, nessun duplicato nel cloud (o duplicato che sparisce con l'eliminazione), eliminazione da Google Foto che toglie le foto da telefono e cloud: **B funziona**.
- Se compaiono duplicati permanenti, o l'album non compare, o l'eliminazione lascia copie: **B non funziona** del tutto: annota cosa è successo.

## 4. Condividi il registro

Nell'app premi **Condividi registro** e invia il testo a te stesso (per esempio nelle note o in un messaggio). Serve a controllare data, nome, esito di ogni operazione.

## 5. Tabella dei risultati

Compila (S = sì, N = no, ? = non so):

| Controllo | Subito | 5 min | 1 ora | 24 ore | Note |
|---|---|---|---|---|---|
| A: esito nell'app (verificato nel cestino?) | | | | | |
| A: foglio 1 ancora nella libreria Google Foto (app) | | | | | |
| A: foglio 2 ancora nella libreria Google Foto (app) | | | | | |
| A: foglio 6 (video) ancora nella libreria Google Foto (app) | | | | | |
| A: stessi 3 file ancora su photos.google.com | | | | | |
| A: 3 file nel Cestino di Google Foto | | | | | |
| A: dopo il ripristino i 3 file sono tornati (app e sito) | | | | | |
| A: doppioni dopo il ripristino | | | | | |
| B: backup della cartella «Da eliminare» attivo | | | | | |
| B: esito nell'app (percorso verificato?) | | | | | |
| B: album «Da eliminare» visibile in Google Foto | | | | | |
| B: duplicati nel cloud (fogli 3 e 4) | | | | | |
| B: dopo l'eliminazione da Google Foto, fogli 3 e 4 spariti dal telefono | | | | | |
| B: dopo l'eliminazione da Google Foto, fogli 3 e 4 spariti dal cloud | | | | | |
| Controllo: foglio 5 sempre al suo posto ovunque | | | | | |

## 6. Regola di decisione

- **A funziona** (i file nel cestino dell'app spariscono anche dal cloud, e il ripristino li riporta): si usa il **cestino**.
- **Solo B funziona**: si usa la strada dell'**album «Da eliminare»**, svuotato poi dall'app Google Foto.
- **Risultato parziale** (per esempio foto sì e video no, o doppioni dopo il ripristino): non si decide da soli, si guarda insieme il registro.
- **Nessuno dei due funziona**: **ci si ferma** e si ripensa il progetto. Non si procede con foto vere.

Nota: se il foglio 5 (controllo) è sparito o è cambiato, qualcosa non è andato come previsto: fermati e racconta cosa è successo.
