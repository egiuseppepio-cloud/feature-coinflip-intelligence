# COINFLIP INTELLIGENCE — HANDOFF OPERATIVO

**Aggiornato:** 30 novembre 2026  
**Versione applicativa installata e verificata:** 0.1.3  
**Repository:** egiuseppepio-cloud/feature-coinflip-intelligence (privato)  
**Branch:** feature/coinflip-intelligence  
**PR:** #1 — OPEN, DRAFT, NOT MERGED  
**Target immutabile:** Minecraft Java 26.1 esatto, Java 25, Fabric  
**Documenti correlati:** [ROADMAP.md](ROADMAP.md) · [PROMPT_NEXT_CHAT.md](PROMPT_NEXT_CHAT.md) · [PLAYER_STREAK_INTELLIGENCE.md](PLAYER_STREAK_INTELLIGENCE.md)

> Questo è il documento operativo corrente. La cronologia precedente alla 0.1.3 è riassunta qui e non deve prevalere sullo stato live. Prima di ogni intervento verificare sempre il repository, il branch e i sorgenti attuali.

---

## 1. Stato GitHub verificato

- Repository privato: https://github.com/egiuseppepio-cloud/feature-coinflip-intelligence
- Branch di lavoro: feature/coinflip-intelligence
- PR #1: https://github.com/egiuseppepio-cloud/feature-coinflip-intelligence/pull/1
- Stato PR verificato il 30 novembre 2026: OPEN, DRAFT, NOT MERGED.
- HEAD branch/PR verificato: 1ed3d425f6395570d8e196e2a539979dc4d72bdc — fix: import lifecycle transition model.
- Incremento lifecycle: 1c445a26e78a1ba4d6cb4e8b7d64ef90d09cb161 — feat: track incomplete game lifecycle transitions.
- Ultimo commit applicativo della baseline 0.1.3: 1c9cee311adb34b7416f4ef01f3ab2f022af74a4.
- CI sul nuovo codice: push run #53 e PR run #54 SUCCESS, 32 test superati, Java 25 e Gradle 9.4.0.
- Artifact push run #53: ID 15333759582, nome coinflip-intelligence-minecraft-26.1. Il versionamento Gradle resta 0.1.3 e il nuovo JAR non è ancora stato validato nel client reale.
- Non fare merge, non chiudere la PR e non cambiare la base senza richiesta esplicita.

### Toolchain obbligatoria

| Componente | Versione |
|---|---|
| Minecraft Java | 26.1 esatto |
| Java | 25 |
| Fabric Loader | 0.19.5 |
| Fabric API | 0.145.1+26.1 |
| Fabric Loom | 1.15.5 |
| Gradle CI | 9.4.0 |
| SQLite JDBC | 3.50.3.0 |

La mod è client-side. Il comando locale è /coinflipintel. **Non registrare /cf**, che appartiene al server.

### CI 0.1.3

I workflow verificati sull'ultimo commit applicativo 1c9cee311adb34b7416f4ef01f3ab2f022af74a4 hanno entrambi completato clean test build con successo:

- Push run #42, ID 46318319375: success.
- PR run #43, ID 46318326361: success.
- Java Temurin 25.0.5+2.
- Gradle 9.4.0.
- 29 test automatici superati.
- Artifact push ID 15332523293.
- Artifact PR ID 15332732909.
- JAR: coinflip-intelligence-0.1.3.jar.
- SHA-256: 895fa1ff41224010a61952b3b5e0fabdebcf14cb4265de04ee2fcd60fbdf85aa.
- Manifest verificato: versione 0.1.3, Minecraft 26.1, Java >=25, environment client, SQLite JDBC incluso.

I workflow e gli artifact sopra descritti appartengono al commit applicativo indicato, non necessariamente ai successivi commit soltanto documentali. Dopo ogni nuovo cambiamento di codice verificare la CI del nuovo SHA.

### Incremento lifecycle successivo alla baseline 0.1.3

Sul branch è stato implementato e verificato in CI il commit `1ed3d425f6395570d8e196e2a539979dc4d72bdc`:

- Il tracker registra le transizioni iniziali e quelle osservate fra PUBLISHED, ACCEPTED, ANIMATION e COMPLETED.
- Dopo 10 minuti senza osservazioni supportate una partita attiva diventa INCOMPLETE, senza inventare esito.
- Il runtime effettua lo sweep ogni 5 secondi sul tick client.
- La tabella additiva `game_state_transitions` registra `from_state`, `to_state`, timestamp e reason; l'export JSON la include.
- Snapshot, transizioni e risultato esplicito sono salvati in transazione; il backfill legacy registra le transizioni nella propria transazione.
- Push #53 e PR #54: success, 32 test superati e build completata con Java 25 / Gradle 9.4.0.

**Non ancora verificato:** installazione del JAR modificato nel profilo Modrinth Fabric 26.1 e timeout su una partita reale. Il timeout è per ora fisso a 10 minuti. Non modificare o resettare `history.sqlite`.

---

## 2. Ambiente reale e database dell'utente

L'utente usa Modrinth App, profilo Fabric 26.1.

Cartella dati:

C:\Users\HOME\AppData\Roaming\ModrinthApp\profiles\Fabric 26.1\config\coinflip-intelligence

File principali:

- history.sqlite — database da preservare sempre.
- export.json — export eventi, games, results e dati correlati.
- results.csv — export tabellare delle partite.

Log:

C:\Users\HOME\AppData\Roaming\ModrinthApp\profiles\Fabric 26.1\logs\latest.log

Non usare il percorso standard .minecraft: non è l'istanza corretta.

L'utente potrebbe non poter inviare allegati. Per future verifiche preparare script PowerShell brevi e robusti che leggano i dati dall'istanza Modrinth, stampino riepiloghi e copino il report negli appunti. Non chiedere di caricare nuovamente file o informazioni già disponibili.

**Vincolo assoluto:** non cancellare, rinominare, resettare o sovrascrivere history.sqlite. Qualunque migrazione o riparazione deve preservare il database e avere test di rollback/backup e ripetibilità.

---

## 3. Risultato del test reale 0.1.3 — COMPLETATO

L'utente ha installato e avviato la 0.1.3 sulla stessa istanza Modrinth Fabric 26.1, mantenendo il database storico.

Report PowerShell generato il 29 novembre 2026 alle 23:48:19:

- Export path: profilo Modrinth Fabric 26.1, config/coinflip-intelligence/export.json.
- Dimensione JSON: 38.443 byte.
- Eventi: 75.
- Games: 33.
- Results: 0.
- Righe di dati CSV: 33.
- Identificativi game_id distinti: 33.
- Gli ID games del JSON corrispondono agli ID del CSV.
- Distribuzione stati:
  - COMPLETED: 15
  - ANIMATION: 14
  - PUBLISHED: 2
  - DISCOVERED: 2

### Cosa è stato confermato

1. Il database storico resta leggibile e l'export JSON contiene i dati.
2. La tabella/export games è popolata.
3. Il CSV contiene le partite, comprese quelle senza outcome.
4. Vincitore, avversario e importo sono estratti dai formati di annuncio osservati.
5. Le schermate generiche Coinflip (1/1) sono conservate come eventi osservabili ma non creano autonomamente una partita.
6. Gli eventi di spinning sono riconosciuti e in almeno una sequenza osservata sono stati associati alla partita creata.
7. Il report non mostra un crash o un errore SQLite attribuibile alla mod.
8. L'utente ha poi confermato che il test di riavvio della 0.1.3 funziona: il riavvio non ha generato duplicazioni osservabili.

La conferma di riavvio è una conferma dell'utente. Il report completo incollato è quello generato prima/durante la verifica; non è stato incollato un secondo export integrale post-riavvio. Non dichiarare un secondo export numericamente verificato se non viene fornito.

### Nuovi annunci di vincita osservati nell'export 0.1.3

| Vincitore | Avversario | Importo |
|---|---|---:|
| Einfachda_ | SomeRandom | $949.6K |
| 1Royal90 | Einfachda_ | $95K |
| Einfachda_ | selofy | $400K |
| sharpys67 | daemonchadfyre | $2M |

I dati sono stati letti dai record games e dai messaggi grezzi. I messaggi di vincita non contengono un lato esplicito, quindi outcome è rimasto vuoto.

### Interpretazione corretta dei due record DISCOVERED

I due messaggi che hanno originato record storici DISCOVERED sono:

- someone coin flip me
- holy i was going to do that coinflip

L'utente ha chiarito esplicitamente che **entrambi i messaggi sono stati inviati prima di cambiare versione e installare la 0.1.3**. Non sono quindi una prova di un bug del collector 0.1.3. Sono record storici ereditati dal database e non vanno cancellati automaticamente.

La 0.1.2/0.1.3 ha introdotto il filtro delle menzioni casuali. I prossimi test del parser devono usare messaggi casuali nuovi, osservati dopo l'installazione della versione in prova, e verificare che non generino partite.

### Correlazione creazione/spinning: osservazione da approfondire, non verdetto

Nel report si osservano due creazioni da $1K dell'utente:

- Una sequenza creazione + schermata spinning è rappresentata da un record ANIMATION con event_count 2.
- Una seconda creazione resta PUBLISHED mentre una schermata spinning anonima arriva quando può esserci più di una partita candidata attiva.

La logica multi-candidate 0.1.2/0.1.3 deve lasciare una schermata anonima non associata se più partite sono plausibili. Non è corretto forzare l'associazione alla partita più recente. Questo caso deve essere coperto da test di ambiguità e, se possibile, da nuove fixture reali; non etichettarlo automaticamente come bug.

### HEADS/TAILS

Sul server testato dall'utente non è stata osservata una schermata o un comando che consenta di scegliere HEADS/TAILS, né un messaggio esplicito che riveli il lato uscito.

Pertanto results=0 è atteso e corretto per questa sessione. Non chiedere all'utente di eseguire un test di scelta o di outcome se il server non mette a disposizione tale funzione.

Tenere separati:
- player_choice: lato scelto dal giocatore, solo se osservato.
- outcome: lato effettivamente uscito, solo se comunicato esplicitamente.
- winner: vincitore dichiarato dal server.
- stake: puntata, solo se osservata.
- payout: vincita/payout, solo se il significato è chiaro.

Non dedurre HEADS/TAILS da vincitore, importo, payout, posizione GUI, animazione o nome del giocatore.

---

## 4. Cronologia tecnica delle versioni

### 0.1.0 — difetto iniziale

Gli eventi grezzi venivano raccolti, ma games e results risultavano vuoti nell'export. Il CSV non rappresentava le partite. Il problema ha richiesto la ricostruzione delle partite persistenti.

### 0.1.1 — persistenza e backfill iniziale

- Ricostruzione di CoinFlipGame da eventi supportati.
- Persistenza in games.
- Export JSON e CSV basato sulle partite, incluse partite senza outcome.
- Migrazione dello schema SQLite senza cancellare il database.
- Filtro della schermata generica Coinflip (1/1).
- Il test reale ha mostrato 65 eventi, 26 games, 0 results.
- Gli stessi conteggi erano stati osservati dopo un riavvio; l'utente ha confermato che il test di riavvio 0.1.1 non duplicava il backfill completato.
- Limite noto della prima implementazione: rebuildIfEmpty poteva non riprendere un backfill parziale non transazionale.

### 0.1.2 — stabilizzazione della ricostruzione

- Collector più selettivo: una menzione casuale di CoinFlip non dimostra l'esistenza di una partita.
- Tracker multi-candidate: conserva più partite attive.
- Schermata o risultato anonimo resta non associato se ci sono più candidate.
- Backfill legacy eseguito in una transazione SQLite: errore durante il rebuild => rollback completo, così il tentativo può essere ripetuto.
- Deduplicazione prudente di payload identici nella stessa sessione/sorgente entro 250 ms.
- Test di integrazione collector -> tracker -> SQLite -> JSON/CSV.

### 0.1.3 — deduplicazione end-to-end e ambiguità visibile

- TelemetryStore.saveEvent restituisce true solo quando viene inserito un nuovo evento.
- CoinFlipRuntime non inoltra al tracker un duplicato rifiutato dallo storage.
- HUD e /coinflipintel stats rappresentano AMBIGUOUS (n) quando sono presenti più partite attive ambigue, invece di confondere questa situazione con UNKNOWN.
- Test end-to-end: un secondo evento duplicato non incrementa nuovamente eventi o games.
- CI con 29 test automatici superati.

---

## 5. Cosa è già implementato e non va riscritto senza motivo

Questi elementi risultano presenti nel codice/documentazione del branch e coperti dalla CI 0.1.3. Verificare sempre le implementazioni attuali prima di intervenire:

- Raccolta di eventi chat/GUI visibili al client.
- Persistenza SQLite di eventi, games, results e predizioni/sessioni correlate.
- Export JSON e CSV.
- Migrazione dello schema senza cancellare il database.
- Ricostruzione delle partite da eventi supportati.
- Backfill legacy in transazione atomica.
- Filtro delle menzioni CoinFlip casuali.
- Filtro della schermata generica Coinflip (1/1) dal tracker.
- Tracker multi-candidate.
- Stato di ambiguità esplicito.
- Deduplicazione evento esatto nella finestra di 250 ms per stessa sessione/sorgente.
- Storage che indica se l'evento è realmente nuovo e runtime che inoltra solo eventi inseriti.
- 29 test automatici nella CI 0.1.3.
- Test runtime 0.1.3 sulla stessa istanza Modrinth con database conservato e conferma positiva del riavvio.

Non duplicare o reimplementare quanto già presente. Prima leggere i file reali e i test.

---

## 6. Roadmap completa verso la 1.0

La lista dettagliata, con deliverable e criteri di accettazione, è in ROADMAP.md. Le aree ancora da implementare o completare sono:

### PRIORITÀ 1 — Identità, correlazione e ciclo di vita delle partite

- Usare un game ID nativo quando il plugin lo espone.
- Correlare una creazione con una vincita soltanto con identificatore condiviso o prova univoca.
- Non collegare partite usando la sola vicinanza temporale, importo o un singolo nickname.
- Gestire eventi fuori ordine e più partite contemporanee.
- Conservare stati ambigui e record non associati senza forzare una scelta.
- Introdurre scadenza per PUBLISHED/ACCEPTED/ANIMATION rimasti senza conclusione.
- Introdurre stato INCOMPLETE e motivazione/audit della transizione.
- Preservare cronologia delle transizioni, non sovrascrivere silenziosamente i dati.

### PRIORITÀ 2 — Integrità e recupero dei database

- Completare test di backfill transazionale con fault injection in ogni fase.
- Recuperare e riconciliare in sicurezza database già parzialmente ricostruiti da versioni precedenti non atomiche.
- Aggiungere controlli di consistenza e report diagnostico.
- Garantire idempotenza delle riparazioni.
- Non cancellare o resettare dati automaticamente.
- Verificare backup/restore e migrazioni successive.

### PRIORITÀ 3 — Deduplicazione semantica

- Mantenere la deduplicazione esatta già presente.
- Valutare fingerprint semantici specifici per plugin.
- Non accorpare due CoinFlip reali solo perché hanno importo, giocatori o testo uguali.
- Testare falsi positivi e falsi negativi con fixture di partite realmente ripetute.

### PRIORITÀ 4 — Compatibilità plugin e rilevamento comandi

- Profili verificati per plugin specifici, basati su documentazione, firme e fixture riproducibili.
- Parser dedicato per ciascun formato.
- Fixture reali anonimizzate per messaggi di creazione, accettazione, spinning, risultato, annullamento e timeout.
- Rilevare help, suggerimenti di comando e controlli GUI solo quando effettivamente esposti al client.
- Catalogo dei comandi/modalità con fonte e livello di confidenza.
- Distinguere plugin identificato, probabile e sconosciuto.
- Non inventare comandi. Non registrare /cf. Non inviare comandi al server automaticamente.

### PRIORITÀ 5 — Telemetria e GUI avanzate

- Parsing facoltativo di testo, pulsanti, slot e tooltip visibili nelle GUI.
- Analizzare solo informazioni effettivamente disponibili al client.
- Valutare eventi packet/sound solo con API Fabric 26.1 stabili, documentate e appropriate.
- Non tentare di leggere dati server-only o hidden state.
- Rendere esplicita la provenienza e la confidenza di ogni dato osservato.

### PRIORITÀ 6 — Modello dati statistico corretto

- Separare player_choice, outcome, winner, stake e payout.
- Conservare NULL/unknown senza sostituzioni arbitrarie.
- Statistiche descrittive per player, opponent, importo, plugin e sessione.
- Conteggiare outcomes direzionali solo se espliciti.
- Campioni minimi, intervalli di confidenza e indicatori di qualità.
- Valutazione cronologica walk-forward.
- Curve di calibrazione, Brier score e log-loss.
- Evitare leakage tra dati di addestramento e valutazione.
- Nessuna pretesa di vantaggio predittivo su RNG indipendente/equo senza prove robuste.

### PRIORITÀ 7 — HUD configurabile e dashboard

- On/off.
- Posizione, dimensione/scala e trasparenza configurabili.
- Preferenze persistenti tra riavvii.
- Sezioni selezionabili.
- Partite attive e stato AMBIGUOUS.
- Statistiche e indicatori di qualità del dato.
- Stato plugin riconosciuto/non riconosciuto.
- Layout leggibile e non invasivo.

### PRIORITÀ 8 — Bankroll Manager

- Saldo iniziale inserito dall'utente.
- Registro di stake, payout, fee, profitto/perdita e correzioni.
- Distinguere pot, stake personale e payout lordo/netto.
- Esposizione, variazione netta e drawdown separati.
- Sessioni, storico e saldo persistenti.
- Undo/correzione auditabile.
- Non inventare valori mancanti.
- Non effettuare puntate né inviare comandi server.

### PRIORITÀ 9 — Hardening, UX e release 1.0

- Configurazione e diagnostica chiare.
- Error handling e recovery senza perdita dati.
- Test d'integrazione e regressione.
- Documentazione utente e sviluppatore.
- Verifica installazione pulita e upgrade da database reali precedenti.
- Build esatta Minecraft 26.1 e Java 25.
- CI verde sull'ultimo commit.
- Test client reale finale.
- PR #1 resta draft e non merged senza autorizzazione.

---

## 7. Regole fondamentali di correttezza

1. Non dedurre HEADS o TAILS da vincitore, importo, payout, animazione o nome del giocatore.
2. Non inventare statistiche né presentare stime come risultati osservati.
3. Non creare partite da normali conversazioni.
4. Non associare eventi ambigui alla partita più recente per comodità.
5. Non correlare creazione e vincita senza prove sufficienti.
6. Non cancellare record storici per "ripulire" il database.
7. Segnalare i valori sconosciuti come sconosciuti.
8. Rispettare la separazione fra scelta giocatore e lato effettivamente uscito.
9. Nessun comando server deve essere eseguito automaticamente.
10. /cf resta intoccato.

---

## 8. Regole operative per ogni modifica

1. Verificare repository, branch, HEAD, stato PR e workflow.
2. Leggere HANDOFF_NEXT_CHAT.md, ROADMAP.md e PROMPT_NEXT_CHAT.md.
3. Esaminare i sorgenti e i test effettivamente coinvolti.
4. Proporre una modifica piccola e ben definita.
5. Aggiungere test unitari/integration/regression prima o insieme alla modifica.
6. Eseguire con Java 25 e Gradle 9.4.0: clean test build.
7. Ispezionare i log e non ignorare warning/errori pertinenti.
8. Verificare CI associata allo SHA preciso dell'ultimo commit.
9. Aggiornare roadmap/handoff con ciò che è realmente completato.
10. Non dire "finito" finché test, build, CI e prove runtime richieste non sono superati.

Per ogni JAR: verificare fabric.mod.json, versione, target Minecraft, dipendenze, contenuto e SHA-256. Fornire solo artifact realmente esistente.

---

## 9. Criteri di completamento 1.0

La 1.0 può essere dichiarata pronta soltanto quando:

- Storage e migrazioni hanno test di interruzione, rollback, ripresa e integrità.
- Database reali precedenti possono essere aggiornati senza perdere dati.
- Messaggi casuali e schermate generiche non creano partite.
- Partite contemporanee e ambigue non vengono associate arbitrariamente.
- Creazione/vincita sono correlate con fixture positive e negative.
- Stati incompleti scadono e conservano motivazione.
- Ogni plugin dichiarato supportato ha profilo, evidenze e fixture anonimizzate.
- JSON/CSV preservano valori null e unknown e sono round-trip tested.
- Statistiche direzionali utilizzano solo outcomes verificati; i modelli sono valutati cronologicamente con campioni adeguati.
- HUD e bankroll persistono dopo il riavvio e hanno test.
- Tutti i test automatici, clean test build e CI sull'ultimo SHA sono verdi.
- Test client reale su Minecraft 26.1 / Java 25 completato.
- Il database dell'utente è intatto.
- /cf non viene registrato o intercettato.
- La PR non viene unita senza consenso esplicito.

---

## 9. Player Streak Intelligence — specificata, non implementata

Vedere [PLAYER_STREAK_INTELLIGENCE.md](PLAYER_STREAK_INTELLIGENCE.md) per contratto dati, criteri di ammissione, identità, scope, regole di streak, interpretazione statistica e test.

Caso riferito: `selofy`, 14 sconfitte dichiarate nella stessa sessione contro 14 avversari distinti, fonte verbale. Stato UNVERIFIED; non è evidenza acquisita, non è fixture positiva e non deve entrare in `games`, `results`, `players`, training o previsioni.

Distinzione di schema:
- `results` resta riservata a HEADS/TAILS.
- PSI usa una proiezione player-level WIN/LOSS/UNKNOWN da match completati con partecipanti e vincitore espliciti.
- Niente aggregazione fra i tre client se manca un canonical server match ID: una stessa comunicazione pubblica può essere osservata da tutte e tre le finestre.

## 10. Prossimo passo

La prossima chat deve usare PROMPT_NEXT_CHAT.md come istruzione di lavoro, ROADMAP.md come checklist vincolante e PLAYER_STREAK_INTELLIGENCE.md per il lavoro sulle serie dei giocatori.

Non limitarsi a riassumere la roadmap: dopo aver verificato repository e sorgenti, iniziare l'implementazione per fasi, con priorità alla correlazione/ciclo di vita delle partite e alla consistenza/recupero del database. Procedere in incrementi verificabili, senza chiedere nuovamente informazioni già presenti qui.

**Stato attuale: 0.1.3 è ancora la versione installata e testata dall'utente. Il branch prepara 0.1.4 al commit `2cd0b09795a6f3e3899488b2cf472cdfb3a5ff1d`, con CI push e pull_request verde, clean test build su Java 25/Gradle 9.4.0 e 39 test superati. Artifact Actions `coinflip-intelligence-minecraft-26.1` disponibile nel run https://github.com/egiuseppepio-cloud/feature-coinflip-intelligence/actions/runs/46323719350. La 0.1.4 non è ancora stata installata/testata nel client. Player Streak Intelligence include analyzer W/L session-scoped, comandi `/coinflipintel players` e `/coinflipintel player <nickname>`, query SQLite filtrate per COMPLETED/source=game e test unitari/integration. Guida test: `TEST_PLAN_NEXT_SESSION.md`. Caso `selofy`: 14 sconfitte dichiarate nella stessa sessione contro 14 avversari, fonte verbale UNVERIFIED; non inserire nel database/training. Prossimo passo: test client BoxPvP della 0.1.4, verificare che gli annunci vincitore arrivino dal canale GAME e che `/cf` resti del server; poi correggere eventuali parser mismatch. Caso di ricerca: `selofy`, 14 sconfitte consecutive dichiarate nella stessa sessione contro 14 avversari differenti, fonte verbale UNVERIFIED; non inserire nel database o nel training. Prossimi task: lifecycle su disconnect, identità/correlazione verificabili, poi completare la validazione runtime della provenienza degli annunci BoxPvP, migliorare la correlazione cross-sessione solo se il server espone un ID canonico e ampliare PSI con test d'integrazione.**
