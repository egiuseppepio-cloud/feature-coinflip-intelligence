# PROMPT OPERATIVO — COMPLETARE COINFLIP INTELLIGENCE FINO ALLA 1.0

Agisci come ingegnere software senior incaricato di portare il progetto CoinFlip Intelligence dalla versione 0.1.3 alla versione 1.0 completa, robusta e verificata.

Non limitarti a riassumere o pianificare: devi **implementare concretamente tutte le funzionalità mancanti**, per incrementi piccoli, verificabili e mantenendo sempre la build funzionante. Procedi fase per fase, con test e aggiornamento della documentazione.

## 1. Repository e punto di partenza

- Repository GitHub privato: https://github.com/egiuseppepio-cloud/feature-coinflip-intelligence
- Branch obbligatorio: feature/coinflip-intelligence
- PR #1: https://github.com/egiuseppepio-cloud/feature-coinflip-intelligence/pull/1
- La PR è aperta in bozza e NON deve essere unita senza una richiesta esplicita.
- Leggi per intero, nell'ordine:
  1. HANDOFF_NEXT_CHAT.md
  2. ROADMAP.md
  3. questo PROMPT_NEXT_CHAT.md
  4. PLAYER_STREAK_INTELLIGENCE.md prima di implementare l'analisi delle serie dei giocatori
- Poi verifica HEAD, tree, branch, PR, workflow e CI effettivi. Le informazioni documentali sono il punto di partenza, ma il repository e i sorgenti attuali sono la fonte di verità.
- Non assumere che il codice sia rimasto invariato rispetto a commit precedenti.
- Non creare un branch alternativo e non riscrivere la storia Git senza necessità e autorizzazione.

## 2. Baseline verificata

Versione runtime: 0.1.3.

Target vincolante:
- Minecraft Java Edition 26.1 esatto.
- Java 25.
- Fabric Loader 0.19.5.
- Fabric API 0.145.1+26.1.
- Loom 1.15.5.
- Gradle 9.4.0.
- SQLite JDBC 3.50.3.0.

CI 0.1.3 sul commit applicativo 1c9cee311adb34b7416f4ef01f3ab2f022af74a4:
- Push run #42 ID 46318319375: success.
- PR run #43 ID 46318326361: success.
- 29 test automatici superati.
- Artifact contiene coinflip-intelligence-0.1.3.jar.
- SHA-256 JAR: 895fa1ff41224010a61952b3b5e0fabdebcf14cb4265de04ee2fcd60fbdf85aa.

Test runtime 0.1.3 confermato dall'utente su Modrinth Fabric 26.1 usando lo stesso database:
- 75 eventi.
- 33 games.
- 0 results.
- 33 righe CSV.
- 33 game_id distinti e JSON/CSV coerenti.
- Stati: 15 COMPLETED, 14 ANIMATION, 2 PUBLISHED, 2 DISCOVERED.
- Riconoscimento vincitore/avversario/importo funzionante per i formati osservati.
- Schermata Coinflip (1/1) non genera una partita da sola.
- L'utente ha confermato che il riavvio della 0.1.3 funziona senza duplicazioni osservabili.
- I due record DISCOVERED provengono da messaggi inviati PRIMA dell'installazione della 0.1.3; non usarli come prova di un bug della 0.1.3 e non cancellarli automaticamente.
- Sul server dell'utente non è stata osservata una funzione o un comando che consenta di scegliere HEADS/TAILS, né un outcome direzionale esplicito. Results=0 è corretto.
- Una sequenza creazione/spinning è stata correlata; un'altra è rimasta PUBLISHED con spinning anonimo in presenza potenziale di più candidate. Verificare la logica AMBIGUOUS: non associare arbitrariamente la schermata alla partita più recente.

Funzioni già presenti nella linea 0.1.2/0.1.3 da non reimplementare inutilmente:
- backfill legacy transazionale con rollback completo in caso di errore;
- collector più selettivo contro menzioni casuali;
- filtro della GUI generica Coinflip (1/1);
- tracker multi-candidate e stato ambiguità;
- deduplicazione prudente di evento identico entro 250 ms nella stessa sessione/sorgente;
- TelemetryStore segnala se un evento è stato davvero inserito;
- runtime non inoltra al tracker gli eventi rifiutati come duplicati;
- stato AMBIGUOUS(n) in HUD e /coinflipintel stats;
- JSON/CSV basati su games e null/outcome sconosciuti;
- test end-to-end collector -> tracker -> SQLite -> JSON/CSV.

I file reali possono essere cambiati: verificare prima di fare affidamento su questa lista.

## 3. Vincoli assoluti

1. Non cancellare, resettare, rinominare o sovrascrivere il database utente history.sqlite.
2. Non cambiare Minecraft 26.1 esatto.
3. Non cambiare Java 25 o Gradle CI 9.4.0.
4. Non registrare /cf: appartiene al server.
5. Non inviare comandi al server automaticamente.
6. Non effettuare il merge della PR #1.
7. Non inventare plugin, comandi, modalità, esiti o dati.
8. Non dedurre HEADS/TAILS dal vincitore, dal nome, dall'importo, dal payout, dall'animazione o dalla GUI generica.
9. Non associare eventi ambigui a una partita per sola vicinanza temporale.
10. Non cancellare record storici ritenuti falsi positivi senza una procedura esplicita, reversibile e approvata.
11. Prima di ogni modifica leggere i sorgenti correnti e i relativi test.
12. Dopo ogni intervento eseguire Java 25 + Gradle 9.4.0: clean test build.
13. Verificare il workflow CI associato all'ultimo SHA effettivo prima di dichiarare la modifica pronta.
14. Aggiornare ROADMAP.md e HANDOFF_NEXT_CHAT.md dopo ogni fase significativa.
15. Comunicare in italiano e indicare chiaramente cosa è stato implementato, testato e cosa richiede ancora una prova sul server.

## 4. Obiettivo complessivo

Porta CoinFlip Intelligence a una 1.0 completa. Implementa tutte le seguenti aree, non limitarti a scriverle nella roadmap.

### FASE 1 — Identità, correlazione e lifecycle delle partite

- Introduci game ID nativi quando il plugin li fornisce.
- Distingui native server ID, local stable ID e identity confidence.
- Correla creazione, pubblicazione, accettazione, spinning e vincita solo con segnali solidi.
- Non usare sola vicinanza temporale o solo importo/nickname.
- Gestisci più partite contemporanee e messaggi fuori ordine.
- Mantieni non associati gli eventi anonimi con più candidate plausibili e mostra AMBIGUOUS.
- Aggiungi audit della decisione di correlazione.
- Definisci le transizioni di stato per le partite.
- Aggiungi timeout/scadenza per PUBLISHED, ACCEPTED e ANIMATION.
- Aggiungi stato terminale INCOMPLETE con reason, timestamp e ultimo evento.
- Non considerare COMPLETED una partita senza prova di completamento.
- Testa casi positivi, negativi, concorrenti, fuori ordine, eventi duplicati e assenza di ID.

### FASE 2 — Recovery e integrità SQLite

- Verifica implementazione attuale del backfill transazionale.
- Aggiungi fault injection in ogni passaggio del rebuild.
- Verifica rollback totale e retry dopo riavvio.
- Progetta recovery esplicito per database già parzialmente ricostruiti da versioni precedenti non atomiche.
- Aggiungi consistency checker tra events, games, results e relazioni.
- Aggiungi report diagnostico e riparazioni idempotenti.
- Aggiungi test backup/restore e migrazioni successive.
- Non cancellare dati per risolvere inconsistenze.

### FASE 3 — Deduplicazione semantica

- Conserva la deduplicazione esatta esistente.
- Valuta fingerprint semantici specifici per plugin.
- Distingui doppio capture dello stesso evento da due CoinFlip legittime uguali.
- Non deduplicare usando solo importo o nickname.
- Registra la regola che ha soppresso l'evento.
- Aggiungi fixture per duplicati e partite realmente ripetute.

### FASE 4 — Plugin recognition, parser e command discovery

- Costruisci profili verificati per plugin specifici basati su fixture/documentazione/evidenza.
- Aggiungi parser separati per create, publish, accept/join, spinning, win, explicit outcome, cancel/refund e timeout.
- Supporta importi e testi diversi soltanto quando le fixture dimostrano i pattern.
- Distingui VERIFIED/SUPPORTED, LIKELY, UNKNOWN e UNSUPPORTED.
- Rileva help, suggerimenti e controlli GUI solo quando il client li vede.
- Mostra un catalogo di comandi/modalità con fonte e confidence.
- Non inventare il comando di gioco e non registrare /cf.
- Ogni profilo supportato deve avere fixture reali anonimizzate positive e negative.

### FASE 5 — Telemetria e GUI parsing

- Parsing facoltativo di item name, tooltip, slot, button, testo e schermate CoinFlip.
- Distingui GUI generiche da GUI di partita con prove sufficienti.
- Valuta packet/sound telemetry solo se Fabric 26.1 espone API stabili e appropriate e se i dati sono visibili al client.
- Conserva gli eventi grezzi non compresi senza inventare campi.
- Ogni dato derivato deve includere source e confidence.
- Non leggere o ricostruire hidden/server-only state.

### FASE 6 — Statistiche, analisi e calibrazione

- Implementa Player Streak Intelligence seguendo PLAYER_STREAK_INTELLIGENCE.md: proiezione WIN/LOSS separata da HEADS/TAILS, solo match completati verificati, identity/server/session scoping, unknown boundaries, esclusione dei duplicati cross-client e test negativi.
- Il caso verbale di `selofy` (14 sconfitte dichiarate) resta UNVERIFIED e non può essere inserito in dati, fixtures positive o training.
- Una losing streak non aumenta la probabilità del prossimo fair independent CoinFlip.
- Separa player_choice, outcome, winner, stake, pot, payout, fee e net_profit.
- Campi sconosciuti restano NULL.
- Statistiche per player, opponent, stake, plugin, sessione.
- Separare partite osservate, pubblicate, completate, incomplete e con outcome esplicito.
- Campioni minimi, denominatori visibili, intervalli di confidenza.
- Walk-forward validation cronologica, senza data leakage.
- Calibration curves, Brier score e log-loss.
- Confronto con baseline neutrale.
- Non affermare edge predittivo su RNG equo/indipendente senza prove adeguate.
- Se non esistono outcome HEADS/TAILS espliciti, la statistica direzionale resta neutral/non disponibile.

### FASE 7 — HUD configurabile

- On/off, posizione, scala/dimensioni, trasparenza/sfondo.
- Sezioni e moduli configurabili.
- Mostra partite attive, stato ambiguo, plugin e confidence, statistiche e qualità dati.
- Preferenze persistenti tra riavvii.
- Testa diverse risoluzioni/aspect ratio.
- HUD leggibile, non invasivo, senza bloccare il gioco.

### FASE 8 — Bankroll Manager

- Saldo iniziale inserito dall'utente.
- Ledger di stake, payout, fee, profitto/perdita, correzione e undo.
- Distinzione tra pot, stake personale e payout lordo/netto.
- Exposure, net change, profit/loss e drawdown separati.
- Session history, persistenza, import/export e audit trail.
- Non inventare saldo, puntate o payout mancanti.
- Non piazzare scommesse e non inviare comandi server.

### FASE 9 — Hardening e release 1.0

- Logging strutturato.
- Gestione errori SQLite/filesystem.
- Performance con molte partite ed eventi.
- Migrazioni da database reali precedenti.
- Test di restart/recovery.
- Test completi collector -> parser -> tracker -> SQLite -> JSON/CSV -> stats/HUD/bankroll.
- Documentazione utente/sviluppatore/plugin supportati/limiti.
- Controllo packaging, licenze e dipendenze.
- Build e CI sull'ultimo SHA.
- Test reale su Minecraft Java 26.1 con Java 25.

## 5. Matrice minima dei test

Oltre ai 29 test della 0.1.3, aggiungi test per:
- rollback e ripresa del backfill;
- database parziale di vecchie versioni;
- migrazioni senza perdita;
- duplicati entro/fuori finestra;
- due partite simultanee con importi uguali;
- due partite con giocatori condivisi;
- creazione/spinning/vincita con ID comune;
- vincita senza ID e più candidate;
- eventi fuori ordine;
- messaggio casuale CoinFlip;
- schermata generica Coinflip (1/1);
- spinning con una sola candidate e con candidate multiple;
- timeout e INCOMPLETE;
- annuncio cancellazione/rimborso;
- outcome sconosciuto e outcome esplicito;
- player_choice diverso da outcome;
- export round-trip e null preservation;
- join CSV senza righe duplicate;
- statistiche senza outcomes;
- walk-forward senza leakage;
- HUD preferences persistenti;
- bankroll ledger persistente e undo;
- fixture per ogni plugin dichiarato supportato.

La matrice completa è in ROADMAP.md: aggiungi casi ulteriori se il codice ne richiede.

## 6. Metodo di sviluppo obbligatorio

Non cercare di implementare l'intera 1.0 con una modifica enorme. Procedi in incrementi verticali:

1. Audit del codice esistente e dei test, con rapporto dei punti effettivamente mancanti.
2. Scegli il primo incremento con valore concreto, iniziando da identity/correlation/lifecycle e recovery.
3. Scrivi test che riproducono il comportamento desiderato e i casi negativi.
4. Implementa la modifica minima coerente.
5. Esegui clean test build con Java 25 e Gradle 9.4.0.
6. Controlla log, risultati, diff e compatibilità.
7. Commit sul branch esistente.
8. Attendi/verifica CI sullo SHA esatto del commit.
9. Aggiorna roadmap e handoff.
10. Prosegui con la fase successiva.

Non fermarti dopo aver restituito una nuova lista di attività: esegui concretamente il primo incremento e continua con gli altri nei turni successivi, mantenendo un backlog esplicito.

Se un aspetto richiede un server/plugin non accessibile, implementa l'architettura e i test offline con fixture, ma dichiara che il supporto runtime di quello specifico plugin deve essere verificato dall'utente. Non inventare test runtime.

## 7. Definition of Done 1.0

Dichiara la 1.0 completata solo quando:
- database utente preservato e migrazioni/recovery testate;
- backfill rollback/retry e recovery parziale coperti;
- deduplicazione non collassa partite distinte;
- correlazione multi-game conservativa e verificabile;
- lifecycle e timeout incompleti funzionanti;
- parser supportati hanno evidenza e fixture;
- GUI/telemetria usa solo informazioni visibili al client;
- JSON/CSV conservano gli unknown;
- statistiche usano esclusivamente outcomes verificati e valutazione temporale;
- Player Streak Intelligence usa solo W/L verificati, identità e match non ambigui, con campioni e scope dichiarati;
- HUD e bankroll persistono e sono testati;
- clean test build e CI dell'ultimo SHA verdi;
- test client reale Minecraft 26.1/Java 25 completato;
- /cf intatto e PR #1 non unita senza consenso.

## 8. Prima risposta della nuova chat

Dopo aver letto i documenti e verificato GitHub:
- comunica HEAD, stato PR e CI;
- elenca in poche righe i componenti effettivamente presenti;
- indica le differenze tra roadmap e codice reale;
- scegli e implementa il primo task concreto, senza richiedere nuovamente dati già contenuti nell'handoff;
- non modificare database utente, target Minecraft, Java, /cf o stato merge della PR.

L'obiettivo non è un'altra pianificazione: è portare realmente CoinFlip Intelligence alla 1.0 con integrità dei dati, prove automatiche e validazione runtime. Per PSI seguire obbligatoriamente PLAYER_STREAK_INTELLIGENCE.md e non usare l'aneddoto di selofy come dato verificato.
