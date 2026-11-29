# AGGIORNAMENTO CORRENTE — 29 novembre 2026

> Questo blocco è lo stato operativo corrente. Le sezioni successive, a partire dall'intestazione storica della 0.1.1, sono conservate come cronologia e non devono sovrascrivere queste informazioni.

## Stato live

- Repository privato: `egiuseppepio-cloud/feature-coinflip-intelligence`.
- Branch: `feature/coinflip-intelligence`.
- Ultimo commit applicativo: `1c9cee311adb34b7416f4ef01f3ab2f022af74a4` — `fix: report ambiguous active games consistently`.
- Versione applicativa: **0.1.3**.
- Target invariato: Minecraft Java **26.1 esatto**, Java **25**, Fabric Loader `0.19.5`, Fabric API `0.145.1+26.1`, Loom `1.15.5`, Gradle CI `9.4.0`, SQLite JDBC `3.50.3.0`.
- PR #1: **OPEN**, **DRAFT**, **NOT MERGED**. Non fare merge senza richiesta esplicita.
- Comando client: `/coinflipintel`. Non registrare `/cf`.

## CI 0.1.3 e artifact

Entrambi i workflow hanno completato `gradle --no-daemon clean test build` con successo sul commit applicativo `1c9cee311adb34b7416f4ef01f3ab2f022af74a4`:

- Push run #42: ID `46318319375` — success.
- PR run #43: ID `46318326361` — success.
- Java verificato: Temurin 25.0.5+2.
- Gradle verificato: 9.4.0.
- **29 test automatici PASSED**. Il test nuovo `duplicateEventIsNotFedIntoTheTrackerAgain` verifica che un duplicato scartato dallo storage non raggiunga il tracker.
- Artifact push: ID `15332523293`.
- Artifact PR: ID `15332732909`.
- JAR: `coinflip-intelligence-0.1.3.jar`.
- SHA-256 JAR: `895fa1ff41224010a61952b3b5e0fabdebcf14cb4265de04ee2fcd60fbdf85aa`.
- Manifest verificato: mod 0.1.3, `minecraft: 26.1`, `java: >=25`, `environment: client`, SQLite JDBC incluso.
- Artifact workflow con retention GitHub Actions limitata; non trattare il link come archivio permanente.

## Test reali già eseguiti con 0.1.1

L'utente ha testato l'istanza Modrinth Fabric 26.1 con il database esistente:

- Export: 65 eventi, 26 games, 0 results; CSV con 26 righe.
- Stessi conteggi dopo riavvio: il backfill 0.1.1 completato non ha duplicato record al riavvio.
- Vincitore, avversario e importo estratti dai formati di annuncio osservati.
- Schermata generica `Coinflip (1/1)` ignorata dal tracker.
- Il server testato non ha mostrato una scelta HEADS/TAILS né un esito direzionale esplicito: i risultati zero sono corretti.
- Falso positivo storico trovato: `someone coin flip me` era diventato un record `DISCOVERED` nella 0.1.1. La 0.1.3 impedisce nuove acquisizioni di questo tipo, ma **non cancella** il record storico già salvato.
- Gli annunci di vincita restano record separati dalla creazione finché manca un ID/segnale affidabile.
- Il frammento di log condiviso mostrava warning di resource pack, Feather e rete, non errori attribuibili alla mod.

## Modifiche applicative 0.1.2–0.1.3

### 0.1.2 — stabilizzazione della ricostruzione
1. Collector più selettivo: una menzione casuale di CoinFlip non dimostra l'esistenza di una partita.
2. Tracker multi-candidate: conserva più partite attive. Schermata o risultato anonimo resta non associato se ci sono più candidate.
3. Backfill legacy in una transazione SQLite: un errore rollbacka il rebuild e consente un nuovo tentativo.
4. Deduplicazione prudente di payload identici nella stessa sessione/sorgente entro 250 ms.
5. Test d'integrazione collector -> tracker -> SQLite -> JSON/CSV.

### 0.1.3 — deduplicazione coerente end-to-end
1. `TelemetryStore.saveEvent` restituisce `true` solo se una nuova riga evento è stata inserita.
2. `CoinFlipRuntime` non inoltra al tracker un evento duplicato scartato dallo storage: il duplicato non può creare/aggiornare una partita.
3. HUD e `/coinflipintel stats` mostrano lo stato `AMBIGUOUS (n)` quando ci sono più partite attive, invece di confonderlo con `UNKNOWN`.
4. Aggiunto test end-to-end che verifica che un secondo annuncio duplicato non incrementi eventi o partite.

## Test manuale ancora necessario: 0.1.3

La 0.1.2/0.1.3 **non è ancora stata testata dall'utente dentro Minecraft reale**. La CI verde non sostituisce questa prova.

L'utente deve:
1. Chiudere Minecraft.
2. Nella stessa istanza Modrinth `Fabric 26.1`, sostituire la vecchia JAR CoinFlip Intelligence con una sola JAR 0.1.3.
3. **Conservare** `config/coinflip-intelligence/history.sqlite`: non cancellare, rinominare o resettare il database.
4. Avviare il client e connettersi allo stesso server.
5. Eseguire `/coinflipintel history`, `/coinflipintel stats`, `/coinflipintel export`.
6. Verificare che il client si avvii senza crash e che lo storico rimanga leggibile.
7. Inviare in chat una menzione casuale come `someone coin flip me`: non deve aumentare il numero di eventi o creare una nuova partita.
8. Eseguire una creazione CoinFlip reale e verificare che la partita sia ancora riconosciuta; se il server mostra spinning, controllare che lo stato si aggiorni quando esiste una sola candidata attiva.
9. Eseguire nuovamente history/export e confrontare gli incrementi. Con più candidate attive, le schermate anonime non vanno associate arbitrariamente.
10. Non attendersi risultati HEADS/TAILS se il server non li comunica esplicitamente: `results=0` rimane corretto nel server attuale.

Il database 0.1.1 dell'utente contiene già 26 games, quindi la migrazione 0.1.3 non deve rifare il backfill completato né azzerare le righe. I record storici errati non vengono rimossi automaticamente.

## Lavoro ancora aperto

Consultare `ROADMAP.md`. Priorità:
- Test runtime 0.1.3 con il database reale esistente.
- Correlazione creazione/vincita soltanto con identificatori o segnali univoci.
- Scadenza delle partite PUBLISHED/ACCEPTED/ANIMATION in `INCOMPLETE` con motivazione/audit.
- Recovery esplicito di database già parzialmente ricostruiti da una vecchia versione non atomica; mai cancellare dati per riparare.
- Profili plugin verificati, parser dedicati e fixture reali anonimizzate.
- Rilevamento dei comandi e delle opzioni server solo quando effettivamente comunicate al client; sul server testato non è stata osservata una scelta HEADS/TAILS.
- Parsing GUI più profondo soltanto di informazioni visibili al client e documentate.
- Statistiche walk-forward e calibrazione solo con risultati espliciti e campione adeguato.
- HUD configurabile e bankroll ledger con saldi/importi forniti o osservati, mai inventati.

Regole invarianti: non cambiare Minecraft 26.1 o Java 25; non toccare `/cf`; non cancellare `history.sqlite`; non fare merge della PR senza richiesta esplicita.

---

# CoinFlip Intelligence — Handoff per la prossima chat

**Data del passaggio:** 29 novembre 2026  
**Versione corrente:** 0.1.1  
**Target:** Minecraft Java Edition **26.1 esatto** (non 26.1.x)  
**Scopo del documento:** consentire a una nuova chat di riprendere test, bug fixing e sviluppo senza perdere lo stato del lavoro.

---

## 1. Repository e stato GitHub

- Repository privato: https://github.com/egiuseppepio-cloud/feature-coinflip-intelligence
- Branch di sviluppo: `feature/coinflip-intelligence`
- Pull request: https://github.com/egiuseppepio-cloud/feature-coinflip-intelligence/pull/1
- PR #1: **OPEN**, **DRAFT**, **NON MERGED**. Non fare merge senza richiesta esplicita dell'utente.
- Ultimo commit applicativo verificato (codice 0.1.1):  
  `12b11d857c8c4fc634e9e67bd1097e9321f09c3f` — `Ignore generic CoinFlip inventory screen during reconstruction`
- Commit che aggiunge questo handoff alla root:  
  `b50118ba5354c7edaf343ae6d29d5c2fb01e1068`

La cronologia delle modifiche recenti comprende:
- `540b4ff` — rename dei comandi locali da `/cf` a `/coinflipintel`, per lasciare libero il comando server.
- `792ddc1` — prima correzione della ricostruzione e persistenza delle partite.
- `44defc7` — ripristino della struttura root del repository durante la correzione Git.
- `e791428` e `2b1f096` — backfill dello storico esistente e aggiornamento documentazione.
- `12b11d8` — esclusione della schermata generica d'inventario dalla ricostruzione.

**Attenzione Git:** in un'operazione intermedia con Git Data API il tree è stato creato male e poi corretto. La struttura corrente è stata verificata: sorgenti sotto `src/main/java`, test sotto `src/test/java`, workflow sotto `.github/workflows`, documentazione nella root. Non ricreare tree da zero e non appiattire/rimuovere il prefisso `src/`. Prima di ogni modifica leggere il tree attuale e lavorare sul branch esistente.

## 2. Toolchain e configurazione vincolante

La mod è client-side Fabric e il target è fissato a Minecraft Java **26.1**:

| Componente | Versione |
|---|---|
| Minecraft | `26.1` esatto |
| Java toolchain/release | `25` |
| Fabric Loader | `0.19.5` (metadata minimum >= 0.19.0) |
| Fabric API | `0.145.1+26.1` |
| Fabric Loom | `1.15.5`, plugin `net.fabricmc.fabric-loom` |
| Gradle CI | `9.4.0` |
| SQLite JDBC | `3.50.3.0` |
| Mod version corrente | `0.1.1` |

Non cambiare il target a 26.1.x, versioni Minecraft successive o Java diversa senza richiesta esplicita e verifica di compatibilità.

## 3. Build 0.1.1 pronta per il test manuale

La JAR è stata generata da GitHub Actions dal commit `12b11d857c8c4fc634e9e67bd1097e9321f09c3f`.

- Workflow push run #28: ID `46313989942` — **success**
- Workflow PR run #29: ID `46313996075` — **success**
- Artifact GitHub Actions: ID `15330848709`
- Nome ZIP artifact: `coinflip-intelligence-0.1.1-final-screenfilter.zip`
- JAR fornita all'utente: `CoinFlip-Intelligence-0.1.1-MC-26.1-reconstruction-backfill.jar`
- SHA-256 JAR:  
  `47e21ec4e4e09de36ecf8644e8c504fb2700247e2b9ba1dcb9757f999cda03a6`

La JAR è stata controllata: `fabric.mod.json` riporta mod version `0.1.1`, Minecraft `26.1`, Java `>=25`, ambiente `client` e SQLite JDBC incluso.

In una nuova chat non assumere che il file locale sia automaticamente disponibile: verificare gli allegati della conversazione oppure scaricare l'artifact dal run #28 se ancora disponibile. L'artifact ha retention CI finita (workflow configurato a 30 giorni).

## 4. Cronologia del problema tecnico

La versione 0.1.0 aveva superato i test manuali iniziali dichiarati dall'utente:
- `/cf` server e comandi client funzionanti;
- sottocomandi e HUD funzionanti;
- cinque partite apparentemente ricostruite correttamente durante il test;
- nessun falso positivo osservato nella chat normale;
- database persistente e export JSON/CSV funzionanti;
- nessun crash anomalo.

Successivamente l'utente ha fornito `export.json` e `results.csv` della 0.1.0. Questi export hanno rivelato il difetto end-to-end:
- 15 eventi grezzi salvati;
- array `games` vuoto;
- array `results` vuoto;
- 3 predizioni, tutte con `sample_size = 0` e probabilità 50/50;
- CSV con intestazioni `observed_at,outcome,event_key` ma senza righe dati.

Tra i messaggi rilevati nel vecchio JSON:
- due annunci di vincita, uno da `$200k` e uno da `$60k`, con vincitore e avversario;
- sei annunci di creazione da `$1k`;
- sei schermate `Coinflips - Spinning....`;
- una schermata generica `Coinflip (1/1)`.

**Diagnosi:** il collector salvava gli eventi grezzi, ma il runtime originario non persistiva record nella tabella `games`. Inoltre l'export CSV leggeva solo la tabella `results`. I messaggi di vincita non indicavano necessariamente HEADS/TAILS, quindi non era lecito trasformarli in esiti direzionali inventati.

## 5. Correzioni introdotte nella 0.1.1

### Ricostruzione
File principali:
- `src/main/java/dev/coinflipintelligence/model/CoinFlipGame.java`
- `src/main/java/dev/coinflipintelligence/model/StoredTelemetryEvent.java`
- `src/main/java/dev/coinflipintelligence/reconstruction/CoinFlipGameTracker.java`
- `src/main/java/dev/coinflipintelligence/reconstruction/CoinFlipHistoryRebuilder.java`
- `src/main/java/dev/coinflipintelligence/runtime/CoinFlipRuntime.java`

Comportamento implementato:
- Il tracker ricostruisce oggetti partita e li inoltra allo storage.
- Gli annunci come `You have successfully created a coinflip for $1k` producono una partita pubblicata e possono fornire puntata/creatore quando presenti nel testo.
- Le schermate di spinning aggiornano lo stato della partita attiva.
- Gli annunci nel formato `ImNotStryker has won a coinflip of $200k against selofy` vengono registrati come partita completata con vincitore, avversario e importo.
- L'annuncio di vincita **non** viene interpretato come HEADS o TAILS.
- Vengono registrati HEADS/TAILS solo per messaggi che soddisfano i pattern di esito esplicito.
- Una schermata generica d'inventario come `CoinFlip GUI: Coinflip (1/1)` viene ignorata dal tracker, perché non dimostra l'inizio di una partita. Il collector può comunque conservarla come evento grezzo.

### Persistenza e migrazione
File: `src/main/java/dev/coinflipintelligence/storage/TelemetryStore.java`

- `saveGame` inserisce/aggiorna la partita in `games`.
- Aggiunte colonne opzionali per sorgente, importo, creatore, vincitore, avversario, outcome, ultimo evento e numero eventi.
- Aggiunta `game_id` a `results` per collegare l'esito alla partita.
- La migrazione schema è forward-compatible con database 0.1.0 già esistenti: non richiede la cancellazione di `history.sqlite`.
- HUD e storico mostrano anche il conteggio partite.

### Backfill dello storico 0.1.0
`CoinFlipHistoryRebuilder.rebuildIfEmpty(...)` legge gli eventi già salvati e tenta di ricostruire le partite quando la tabella `games` è vuota. La ricostruzione è ordinata per timestamp e resetta il tracker quando cambia la sessione. Il test verifica che un secondo backfill non duplichi le partite.

### Export CSV
Ora il CSV è orientato alle partite e usa `games LEFT JOIN results`. Contiene anche le partite senza lato noto; `outcome` resta vuoto. Le partite prive di HEADS/TAILS non contribuiscono ai conteggi statistici.

## 6. Stato dei test automatici

Ultima CI sul commit finale 0.1.1:
- compilazione Java: OK;
- compilazione test: OK;
- `gradle --no-daemon clean test build`: **BUILD SUCCESSFUL**;
- **21 test passati**.

Distribuzione test nel log:
- 6 `CoinFlipGameTrackerTest`;
- 3 `PredictionEngineTest`;
- 4 `StatisticsMathTest`;
- 4 `TelemetryStoreTest`;
- 4 `TelemetryCollectorTest`.

Copertura aggiunta importante:
- ricostruzione creazione + spinning;
- estrazione vincitore/avversario/importo;
- outcome solo se esplicito;
- nessun falso outcome per `Heads up` o `Heads or tails?`;
- filtro schermata generica `Coinflip (1/1)`;
- persistenza gioco anche senza esito;
- collegamento di un esito esplicito alla partita;
- migrazione di schema 0.1.0;
- backfill eventi legacy senza inventare lato e senza duplicare le righe.

**Nota:** la CI che ha generato la JAR finale è verde. La CI non equivale a una prova runtime dentro Minecraft reale. La 0.1.1 deve ancora essere provata dall'utente sul suo client/server.

## 7. Istruzioni per il prossimo test manuale

L'utente deve:
1. chiudere Minecraft;
2. rimuovere dalla cartella `mods` la vecchia JAR 0.1.0 e lasciare una sola versione della mod;
3. inserire la JAR 0.1.1;
4. **non cancellare** `config/coinflip-intelligence/history.sqlite`: contiene gli eventi legacy da recuperare;
5. avviare Minecraft 26.1 con Fabric e connettersi al server;
6. controllare `logs/latest.log` per il messaggio di backfill, se sono state recuperate partite;
7. eseguire `/coinflipintel history`, `/coinflipintel stats` e `/coinflipintel export`;
8. controllare i nuovi `export.json` e `results.csv`;
9. giocare alcune nuove partite, incluse una che termini con annuncio di vincita e, se possibile, una in cui il server mostri esplicitamente HEADS o TAILS;
10. eseguire nuovamente export e confrontare eventi, giochi e risultati.

Aspettative:
- `games` non deve più rimanere vuoto quando gli eventi contengono messaggi supportati.
- CSV deve contenere righe di partita anche con `outcome` vuoto.
- I messaggi di vincita devono salvare vincitore/avversario/importo quando presenti.
- Conteggi statistici HEADS/TAILS possono restare a zero se il server non pubblica mai il lato uscito. Questo è corretto e preferibile a dati falsi.
- La schermata generica `Coinflip (1/1)` non deve creare una partita.
- Nessuna perdita dello storico precedente, nessun crash, nessun falso positivo nella chat ordinaria.
- Non assumere a priori che il numero di partite ricostruite debba essere esattamente cinque: nel dump legacy ci sono sei annunci di creazione e due annunci di vincita in sessioni differenti. Bisogna spiegare le righe risultanti e confrontarle con la sequenza reale giocata dall'utente, distinguendo duplicati e partite distinte.

**Privacy:** export e log possono includere nomi giocatore, importi e identificativi di sessione. Non pubblicarli in repository o issue pubbliche; il repository corrente è privato.

## 8. Limiti e rischi ancora da affrontare

Questa release risolve la mancata persistenza e l'export privo di righe; non è una ricostruzione universale di tutti i plugin CoinFlip.

Priorità di verifica e sviluppo:
1. **Backfill robusto in caso di interruzione:** oggi il backfill parte solo se `games` è completamente vuota. Se il processo si interrompesse a metà, alcune righe sarebbero già presenti e un nuovo avvio salterebbe il backfill residuo. Valutare una transazione unica e/o una tabella di stato migrazione esplicita, con idempotenza dimostrata.
2. **Deduplicazione eventi:** la chiave telemetry include il timestamp corrente; due identici messaggi ricevuti in millisecondi diversi possono essere entrambi conservati. Valutare deduplica semantica prudente (per source, sessione, payload e finestra temporale), senza cancellare partite realmente distinte.
3. **Correlazione partite:** il tracker attuale mantiene una sola partita attiva. Più CoinFlip contemporanei o messaggi intercalati possono essere associati male. Introdurre una correlazione multi-game solo con segnali disponibili (ID partita, giocatori, importo, sessione, timestamp), esplicitando i casi ambigui.
4. **Annuncio di vincita:** attualmente viene registrato come nuovo record completato. Non è automaticamente collegato alla precedente creazione perché non esiste nel testo un ID affidabile. Non associarlo a una partita solo per vicinanza temporale senza una regola verificabile.
5. **Pattern linguistici e plugin:** il parser supporta un sottoinsieme di messaggi inglesi/italiani e formati importo specifici. Servono fixture reali anonimizzate per ogni plugin prima di dichiarare supporto.
6. **Outcome espliciti:** ampliare i pattern solo con messaggi reali osservati e test. Non inferire testa/croce da vincitore, payout, animazione, posizione di item GUI o nome giocatore.
7. **Risultati incompleti:** definire stati e scadenza per partite pubblicate/spinning senza conclusione; evitare partite attive permanenti.
8. **Test runtime:** aggiungere test d'integrazione/fixture per l'intera pipeline collector -> tracker -> SQLite -> JSON/CSV.
9. Solo dopo stabilizzazione della pipeline, proseguire con le funzionalità più ampie previste: fingerprinting plugin verificato, packet/sound telemetry, GUI parsing profondo, analisi/calibrazione walk-forward, fasi A/B/C, bankroll manager e HUD configurabile.

## 9. Criteri di completamento del prossimo ciclo

Non dichiarare il problema risolto definitivamente finché:
- un database 0.1.0 reale viene aggiornato senza perdita;
- il backfill recupera in modo idempotente gli eventi legacy;
- la tabella `games` e il CSV mostrano partite ricostruite;
- i messaggi normali non creano giochi;
- un outcome esplicito crea un record `results` collegato al game corretto;
- un annuncio di vincita privo di lato resta senza outcome;
- nuovi test automatici passano;
- l'utente conferma un test runtime positivo con la 0.1.1.

## 10. Prompt da incollare nella prossima chat

Copia integralmente il testo seguente nella nuova chat. Mantieni il prompt in italiano.

```text
Continuiamo il progetto CoinFlip Intelligence dal punto esatto raggiunto nel repository GitHub.

REPOSITORY
- Repository privato: egiuseppepio-cloud/feature-coinflip-intelligence
- Branch: feature/coinflip-intelligence
- PR #1: https://github.com/egiuseppepio-cloud/feature-coinflip-intelligence/pull/1
- PR aperta in bozza, NON fare merge.
- Ultimo commit applicativo atteso: 12b11d857c8c4fc634e9e67bd1097e9321f09c3f (il branch HEAD include poi il commit docs dell'handoff b50118ba5354c7edaf343ae6d29d5c2fb01e1068)
- Prima di modificare qualsiasi file, verifica branch, HEAD, tree e PR correnti: non assumere che il repository sia rimasto invariato.

STATO PROGETTO
- Mod Fabric esclusivamente client-side.
- Target obbligatorio Minecraft Java 26.1 esatto, Java 25.
- Toolchain: Fabric Loader 0.19.5, Fabric API 0.145.1+26.1, Loom 1.15.5, Gradle 9.4.0, SQLite JDBC 3.50.3.0.
- Versione corrente 0.1.1.
- Comando client root /coinflipintel. NON registrare /cf perché appartiene al server.
- La 0.1.0 raccoglieva eventi ma esportava games=[] e results=[].
- La 0.1.1 ha introdotto ricostruzione CoinFlipGame, persistenza in games, migrazione SQLite, CSV basato sulle partite, backfill degli eventi legacy e filtro della schermata generica "Coinflip (1/1)".
- Backfill e risultati: non dedurre HEADS/TAILS da un annuncio "X has won a coinflip". Memorizza vincitore, avversario e importo se espliciti; outcome deve restare NULL finché non è dichiarato esplicitamente.
- CI finale 0.1.1: run push #28 ID 46313989942 e run PR #29 ID 46313996075, entrambi success. BUILD SUCCESSFUL, 21 test passati. Artifact ID 15330848709.
- JAR test manuale da far provare all'utente: CoinFlip-Intelligence-0.1.1-MC-26.1-reconstruction-backfill.jar, SHA256 47e21ec4e4e09de36ecf8644e8c504fb2700247e2b9ba1dcb9757f999cda03a6.
- L'utente deve installare la 0.1.1 conservando config/coinflip-intelligence/history.sqlite, eseguire /coinflipintel history e /coinflipintel export, quindi fornire nuovi export.json e results.csv. Non ha ancora confermato il runtime test della 0.1.1.

ISTRUZIONI DI LAVORO
1. Leggi HANDOFF_NEXT_CHAT.md nella root del repository: contiene il riepilogo completo, il piano test e i rischi noti.
2. Ispeziona le implementazioni attuali prima di proporre modifiche, in particolare CoinFlipGameTracker, CoinFlipHistoryRebuilder, TelemetryStore, TelemetryCollector e CoinFlipRuntime.
3. Per prima cosa aiuta a completare il test manuale della 0.1.1. Quando l'utente fornisce i file export, analizzali davvero e confronta eventi, games, results e CSV. Non chiedere di nuovo dati già disponibili.
4. Verifica soprattutto se il backfill crea partite incomplete o duplicate. Il vecchio export contiene 6 messaggi di creazione da $1k, 6 schermate Spinning, 2 annunci di vincita (in una sessione differente) e una schermata generica Coinflip (1/1). Non imporre il conteggio di 5 partite senza ricostruire la sequenza.
5. Non considerare un risultato statistico noto quando il server rivela solo vincitore e importo. HEADS/TAILS va ricavato solo da una prova esplicita.
6. Poi sviluppa per piccoli incrementi testati. Priorità:
   a. backfill atomico/resumable: oggi parte solo con games vuota; un crash a metà potrebbe lasciare backfill parziale non ripetibile;
   b. deduplicazione prudente degli eventi identici;
   c. correlazione multi-game e gestione messaggi intercalati;
   d. collegamento tra creazione e annuncio di vincita soltanto con identificatori/segnali affidabili;
   e. parser multi-plugin, ma solo su fixture reali anonimizzate;
   f. test d'integrazione collector -> tracker -> SQLite -> JSON/CSV;
   g. gestione partite incomplete e stati terminali.
7. Dopo ogni modifica esegui clean test build, controlla il log e il codice SHA a cui si riferisce la CI. Non dichiarare una build pronta finché il workflow relativo all'ultimo commit non è success.
8. Non cambiare Minecraft 26.1, Java 25 o /coinflipintel senza necessità e test.
9. Non cancellare o sovrascrivere la history.sqlite dell'utente. La migrazione deve preservarla.
10. Non fare merge della PR, non pubblicare release e non cambiare visibilità del repository senza esplicita richiesta.
11. Quando crei una nuova JAR, verifica fabric.mod.json, versione, target Minecraft e SHA-256; fornisci un link al file effettivamente creato.
12. Comunica in italiano. Fai progressi concreti, non promettere lavoro in background. Se un test dipende dal server reale, dichiara chiaramente che va eseguito dall'utente.

Obiettivo immediato: verificare la 0.1.1 con gli export reali dell'utente e correggere eventuali discrepanze prima di passare a nuove funzionalità.
```

---

**Regola di continuità:** la prossima chat deve considerare questo documento come handoff, ma verificare comunque lo stato live del branch, della PR e dei workflow prima di scrivere.