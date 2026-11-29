# CoinFlip Intelligence — Roadmap completa verso la versione 1.0

**Aggiornata:** 30 novembre 2026  
**Versione runtime corrente:** 0.1.3  
**Target obbligatorio:** Minecraft Java 26.1 esatto, Java 25, Fabric  
**Branch:** feature/coinflip-intelligence

Questa roadmap distingue ciò che è già implementato e verificato da ciò che deve ancora essere sviluppato, testato o validato su un server reale. È la checklist del lavoro fino alla 1.0.

## 1. Principi non negoziabili

- Il client registra soltanto informazioni che può effettivamente osservare.
- Non inventare plugin, comandi, modalità di gioco, scelte, outcomes, odds o dati bankroll.
- Non dedurre HEADS/TAILS da vincitore, importo, payout, animazione o nickname.
- Non associare eventi ambigui a una partita per sola vicinanza temporale.
- Conservare valori sconosciuti come NULL/unknown.
- Non cancellare o resettare il database dell'utente.
- Non registrare o intercettare /cf.
- Non cambiare Minecraft 26.1 esatto, Java 25 o Fabric senza richiesta esplicita e verifica.
- Non fare merge della PR #1 senza autorizzazione dell'utente.

## 2. Baseline 0.1.3 verificata nel client reale

L'utente ha installato la versione 0.1.3 nella stessa istanza Modrinth Fabric 26.1 e ha testato il database già esistente.

Report del 29 novembre 2026, 23:48:

| Metrica | Risultato |
|---|---:|
| Eventi | 75 |
| Games | 33 |
| Results | 0 |
| Righe dati CSV | 33 |
| game_id distinti | 33 |
| COMPLETED | 15 |
| ANIMATION | 14 |
| PUBLISHED | 2 |
| DISCOVERED | 2 |

Gli ID nel JSON e nel CSV corrispondono. Il CSV include anche partite senza outcome. Sono stati riconosciuti vincitori, avversari e importi nei messaggi di vincita supportati. Le schermate generiche Coinflip (1/1) sono raccolte come eventi ma non generano autonomamente partite.

L'utente ha confermato che il test di riavvio della 0.1.3 funziona e non ha prodotto duplicazioni osservabili. Non è stato incollato un secondo export integrale dopo il riavvio, quindi non dichiarare un secondo conteggio numericamente verificato.

### Interpretazione dei record DISCOVERED

I due record DISCOVERED corrispondono a messaggi ordinari:

- someone coin flip me
- holy i was going to do that coinflip

L'utente ha precisato che entrambi sono stati inviati prima dell'installazione della 0.1.3. Sono dati storici ereditati dal database e non dimostrano un difetto del collector 0.1.3. Non eliminarli automaticamente. La nuova logica deve essere verificata con messaggi casuali nuovi, osservati dopo l'installazione.

### HEADS/TAILS e results=0

Sul server testato non sono stati osservati comandi o interfacce che permettano di scegliere un lato, né messaggi che comunichino un outcome direzionale. Results=0 è quindi corretto per questi dati. Non si deve chiedere all'utente di effettuare un test di selezione che il server non offre.

### Correlazione GUI/spinning

Nel report una sequenza di creazione da $1K e spinning ha prodotto ANIMATION con event_count 2. Una seconda creazione è rimasta PUBLISHED mentre arrivava una schermata anonima in un contesto con possibili candidate multiple. La logica 0.1.3 deve preservare l'ambiguità e non scegliere arbitrariamente. Servono test e fixture specifiche; non trasformare questa osservazione in un bug senza analisi del flusso e del codice.

## 3. Lavoro già consegnato in 0.1.1–0.1.3

Questi elementi sono già presenti nell'implementazione documentata e nella CI 0.1.3; controllare i sorgenti prima di modificarli:

- Ricostruzione delle partite da eventi supportati e persistenza in SQLite.
- Migrazione schema senza cancellare history.sqlite.
- Backfill legacy in transazione SQLite: errore durante la transazione provoca rollback completo, quindi il tentativo può essere ripetuto.
- Export JSON e CSV basato sui giochi, incluse partite con outcome sconosciuto.
- Filtro delle menzioni casuali CoinFlip introdotto in 0.1.2.
- Filtro della schermata generica Coinflip (1/1) dal tracker.
- Tracker multi-candidate.
- Schermate/risultati anonimi non associati quando più partite sono plausibili.
- Stato AMBIGUOUS (n) esposto in HUD e /coinflipintel stats.
- Deduplicazione prudente di eventi esattamente uguali nella stessa sessione/sorgente entro 250 ms.
- TelemetryStore.saveEvent comunica se l'evento è stato realmente inserito.
- Il runtime non inoltra al tracker eventi che lo storage ha scartato come duplicati.
- Test d'integrazione collector -> tracker -> SQLite -> JSON/CSV.
- CI 0.1.3: 29 test passati; clean test build su Java 25 e Gradle 9.4.0.
- Test runtime 0.1.3 nella stessa istanza Modrinth, database preservato e riavvio confermato positivo dall'utente.

Non riscrivere queste funzioni senza aver identificato un difetto riproducibile o una copertura insufficiente.

## 3.1 Incremento lifecycle — implementato nel branch

Commit codice: `1ed3d425f6395570d8e196e2a539979dc4d72bdc` (con la feature introdotta nel commit precedente `1c445a26e78a1ba4d6cb4e8b7d64ef90d09cb161`).

- Il tracker registra le transizioni iniziali e i passaggi osservati tra PUBLISHED, ACCEPTED, ANIMATION e COMPLETED.
- Le partite senza osservazioni supportate per **10 minuti** diventano INCOMPLETE; l'inattività non viene mai interpretata come vittoria, sconfitta o outcome direzionale.
- Il controllo viene eseguito dal tick client ogni 5 secondi.
- La nuova tabella additiva `game_state_transitions` conserva stato precedente, stato successivo, timestamp e motivazione; una chiave univoca rende ripetibile l'inserimento della stessa transizione.
- Le snapshot INCOMPLETE e le relative transizioni vengono persistite nella stessa transazione SQLite.
- Il backfill legacy registra le transizioni nella transazione di ricostruzione; l'export JSON include `game_state_transitions`.
- Test aggiunti per soglia del timeout, motivazione, timeout non valido, audit idempotente ed export/backfill.

**Verifica CI del commit:** push run #53 e PR run #54 success, Java 25, Gradle 9.4.0, 32 test superati, clean test build. Artifact push #53: ID `15333759582`.

**Limiti ancora aperti:** timeout attualmente fisso a 10 minuti (non ancora configurabile); chiusura esplicita a INCOMPLETE in caso di disconnect da implementare/verificare; semantica del timeout da validare con sessioni reali. Il runtime installato dell'utente resta 0.1.3 finché non viene installato e testato un nuovo JAR.

---

# 4. Roadmap implementativa rimanente

## FASE 1 — Identità, correlazione e ciclo di vita delle partite

**Priorità massima.**

**Stato al 30 novembre 2026:** il primo incremento del lifecycle (transizioni auditabili e timeout fisso a 10 minuti verso INCOMPLETE) è presente e verde in CI. Restano da implementare identità nativa, correlazione verificabile, regole temporali configurabili e gestione del disconnect.

### 1.1 Identificatore di partita

- Estendere i parser per conservare un game ID nativo quando il server lo espone.
- Distinguere identificatore del server, identificatore locale e identità inferita.
- Conservare fonte e confidenza dell'identità.
- Non generare una falsa identità server-side.

### 1.2 Correlazione creazione, accettazione, spinning e vincita

- Modellare gli eventi come osservazioni che aggiornano una partita identificata.
- Collegare creazione e annuncio di vincita solo con game ID condiviso oppure evidenza univoca e verificabile.
- Usare giocatori, stake, sessione e timestamp come elementi di supporto, non come prova singola.
- Non correlare sulla sola vicinanza temporale.
- Se esistono più candidate plausibili, mantenere AMBIGUOUS e conservare l'evento non associato.
- Supportare eventi fuori ordine e retry.
- Garantire che lo stesso evento correlato non crei due giochi.
- Conservare audit della decisione di correlazione.

### 1.3 Multi-game e concorrenza

- Gestire più partite contemporanee e interleaved.
- Mantenere una mappa delle candidate attive con ID stabili.
- Definire un matching deterministico e conservativo.
- Non associare una schermata generica a un gioco scelto arbitrariamente.
- Definire comportamento per due partite con stesso importo o stessi giocatori.
- Testare molte sequenze contemporanee, inclusi eventi mancanti e fuori ordine.

### 1.4 Ciclo di vita e partite incomplete

- Definire transizioni consentite fra DISCOVERED, PUBLISHED, ACCEPTED, ANIMATION, COMPLETED, CANCELLED e INCOMPLETE, se gli stati corrispondono al modello effettivo.
- Definire timeout configurabili o motivati per partite senza ulteriori eventi.
- Introdurre stato terminale INCOMPLETE con reason, timestamp e ultimo evento.
- Non trasformare una partita in COMPLETED se manca una prova di completamento.
- Conservare la cronologia delle transizioni per diagnostica.

**Test richiesti:** fixture positive/negative, concorrenza, eventi fuori ordine, assenza di ID, doppio annuncio, timeout, riavvio durante una partita attiva.

## FASE 2 — Integrità del database, backfill e deduplicazione

### 2.1 Recovery dei database preesistenti

- La transazione unica del backfill 0.1.2 è già presente.
- Aggiungere fault injection che interrompa il processo in più punti e verifichi il rollback.
- Testare restart dopo rollback e retry.
- Progettare un recovery/checkpoint esplicito per database che fossero già stati ricostruiti parzialmente da versioni precedenti non atomiche.
- Aggiungere controlli tra eventi grezzi, games, results e relazioni.
- Fornire un report diagnostico di anomalie.
- Rendere ogni riparazione idempotente.
- Non eliminare record o ricreare l'intero database automaticamente.
- Valutare backup sicuro e restore testato prima di ogni migrazione distruttiva; preferire comunque migrazioni additive.

### 2.2 Deduplicazione semantica prudente

- Mantenere la deduplicazione esatta esistente entro 250 ms, per stessa sessione e sorgente.
- Analizzare fingerprint specifici per il plugin quando disponibili.
- Distinguere doppia acquisizione dello stesso evento da due partite legittime con testo identico.
- Non accorpare per semplice uguaglianza di importo/nickname.
- Registrare quale regola ha scartato un evento.
- Aggiungere metriche diagnostiche dei duplicati soppressi.

### 2.3 Integrità export

- JSON e CSV devono conservare null, unknown, stati incompleti e campi non disponibili.
- Round-trip test dell'export e import di fixture.
- Ogni partita deve avere ID stabile.
- Le relazioni game/result non devono duplicare righe.
- Definire schema e versione export per compatibilità futura.

**Test richiesti:** rollback, retry, database parziali, migrazioni sequenziali, idempotenza, duplicate legittime ripetute, export round-trip e database integrity checks.

## FASE 3 — Plugin fingerprinting, parser e comandi

### 3.1 Profili plugin verificati

- Creare profili per plugin specifici solo dopo aver raccolto evidenza.
- Ogni profilo deve contenere nome, firme, formati messaggi, stati supportati, fonti e livello di confidenza.
- Distinguere SUPPORTED/VERIFIED, LIKELY, UNKNOWN e UNSUPPORTED.
- Non presentare profili placeholder come plugin riconosciuti.

### 3.2 Parser dedicati

Per ciascun plugin effettivamente supportato, implementare parser separati per:

- creazione;
- pubblicazione/listing;
- accettazione/join;
- spinning/animazione;
- annuncio vincita;
- annuncio esito direzionale;
- annullamento/rimborso;
- timeout/chiusura;
- importi e formati numerici.

Non condividere pattern troppo permissivi che possano classificare conversazioni normali come partite.

### 3.3 Catalogo comandi e modalità

- Analizzare help e suggerimenti di completamento solo quando il server li espone al client.
- Rilevare comandi e opzioni da testo server/GUI visibile.
- Presentare comando, descrizione, sorgente e livello di confidenza.
- Distinguere rilevato da ipotizzato.
- Non registrare /cf.
- Non inviare comandi al server automaticamente.
- Non inventare una scelta HEADS/TAILS.

### 3.4 Fixture e prove

- Conservare esempi reali anonimizzati per ogni plugin.
- Ogni nuovo profilo richiede fixture positiva e negativa.
- Documentare versione del plugin/server quando conosciuta.
- Non dichiarare compatibilità universale a partire da un solo formato osservato.

## FASE 4 — Telemetria e parsing GUI avanzato

- Analizzare testo visibile, titoli, pulsanti, slot, item name e tooltip quando accessibili attraverso API client Fabric 26.1 stabili.
- Distinguere contenuto della GUI da inventario generico.
- Riconoscere la schermata Coinflip (1/1) come contesto non sufficiente da sola a creare una partita.
- Valutare packet telemetry soltanto per dati effettivamente visibili al client e tramite API documentate/appropriate.
- Valutare sound telemetry solo se offre un segnale discriminante testabile.
- Non accedere a stato server-only, segreti o dati nascosti.
- Ogni campo deve indicare source e confidence.
- Aggiungere fallback che conservi eventi grezzi quando il parser non capisce la GUI.

## FASE 5 — Modello statistico e analisi avanzata

### 5.1 Modello dati

Separare rigorosamente:
- player_choice: lato scelto dal giocatore.
- outcome: lato effettivamente uscito.
- winner: vincitore dichiarato.
- creator/challenger/opponent: ruoli dei partecipanti quando noti.
- stake: puntata.
- pot: piatto, se distinto e osservato.
- payout: importo pagato.
- fee: commissione.
- net_profit: profitto netto, calcolabile solo quando gli input necessari sono verificati.

Non derivare un campo dall'altro senza una regola documentata e testata.

### 5.2 Statistiche descrittive

- Partite osservate/pubblicate/completate/incomplete.
- Risultati espliciti e sconosciuti.
- Frequenze per giocatore, avversario, stake, plugin e sessione.
- Campioni minimi.
- Intervalli di confidenza e indicatori di qualità.
- Mostrare il denominatore di ogni percentuale.
- Non includere partite incomplete o outcome sconosciuti nei conteggi direzionali.

### 5.3 Valutazione e calibrazione

- Walk-forward validation cronologica.
- Prevenire data leakage.
- Calibration curves.
- Brier score.
- Log-loss.
- Confronto con baseline neutrale.
- Intervalli di incertezza e soglie minime.
- Se il server non comunica outcome HEADS/TAILS, le analisi direzionali rimangono non disponibili/neutral.
- Non affermare di prevedere un RNG indipendente ed equo senza evidenza statistica robusta.

### 5.4 Player Streak Intelligence

**Implementazione iniziale presente nel branch (in attesa di CI e test client reale):** comandi locali `/coinflipintel players` e `/coinflipintel player <nickname>`, proiezione session-scoped dai soli match COMPLETED con winner/opponent e source `game`, analyzer W/L, serie corrente/massime, avversari distinti e avviso su timestamp coincidenti. Non aggrega le tre finestre/client. La copertura non sostituisce la validazione runtime del messaggio BoxPvP.

Specifiche complete: [PLAYER_STREAK_INTELLIGENCE.md](PLAYER_STREAK_INTELLIGENCE.md).

- Analizzare streak WIN/LOSS separatamente dagli outcome HEADS/TAILS.
- Contare solo partite COMPLETED con vincitore e due partecipanti espliciti, parser/provenienza verificati e identità non ambigua.
- Escludere chat non verificata, dichiarazioni verbali, partite incomplete, duplicati e osservazioni cross-sessione non riconciliate.
- Normalizzare nickname per server; non unire lo stesso nickname su server differenti.
- Produrre current/longest streak, W/L, avversari distinti, sample size, unknown boundaries e copertura delle evidenze.
- Un risultato UNKNOWN di un partecipante noto interrompe la sequenza; non è una sconfitta e non può essere saltato per creare una serie artificiale.
- Il report di 14 sconfitte attribuito a `selofy` nella stessa sessione contro 14 avversari è un aneddoto verbale UNVERIFIED: non entra in games/results/players, training, fixture positiva o previsioni.
- La probabilità `2^-14 = 1/16.384 = 0,0061035%` è soltanto il riferimento per una sequenza prefissata di 14 lanci equi e indipendenti; non è un p-value post-hoc né un vantaggio sul prossimo lancio.
- Prima della UI: validare il messaggio di vittoria BoxPvP, realizzare il modello derivato `PlayerGameResult` e un analyzer puro con test negativi.

## FASE 6 — HUD configurabile e dashboard

- Toggle HUD.
- Posizione X/Y e ancoraggi.
- Scala/dimensioni.
- Trasparenza e sfondo.
- Sezioni attivabili separatamente.
- Stato partita e lista partite attive.
- Indicatore AMBIGUOUS e motivo.
- Statistiche con campione/qualità.
- Plugin rilevato e confidenza.
- Messaggi di stato non invasivi.
- Preferenze persistenti e migrazione config.
- Layout testato su risoluzioni/aspect ratio diversi.
- Non bloccare l'interazione di gioco e non sovraccaricare lo schermo.

## FASE 7 — Bankroll Manager

### Dati e ledger

- Saldo iniziale inserito dall'utente.
- Registrazione di stake personale.
- Payout lordo e commissioni quando osservati o inseriti.
- Profitto/perdita netta.
- Saldo per sessione e saldo totale.
- Correzione e undo con audit trail.
- Session history e filtri temporali.
- Persistenza e migrazioni.
- Import/export del ledger.

### Metriche

- Exposure: ammontare attualmente impegnato.
- Net change: variazione netta.
- Profit/loss: profitto/perdita realizzato.
- Drawdown: riduzione dal precedente massimo.
- Non confondere pot totale con stake del giocatore.
- Non inventare il saldo iniziale o i valori non osservati.
- Nessun betting automatico, nessun invio di comandi server.

## FASE 8 — Qualità, hardening e release 1.0

- Logging strutturato e livelli corretti.
- Diagnostica esportabile senza divulgare dati sensibili.
- Gestione errori SQLite e filesystem.
- Test restart, recovery, migrazioni e compatibilità.
- Test performance con molte partite/eventi.
- Test di GUI e HUD.
- Test di preferenze e bankroll persistenti.
- Documentazione utente, sviluppatore, plugin supportati e limiti.
- Pulizia dipendenze e licenze.
- Packaging e verifica del JAR.
- CI verde sull'ultimo commit.
- Test client reale Minecraft 26.1 / Java 25.

---

# 5. Matrice test obbligatoria

Aggiungere test automatici e fixture per:

1. Backfill completo legacy.
2. Backfill interrotto a ogni fase e rollback.
3. Retry dopo rollback.
4. Database parzialmente ricostruito da versione precedente.
5. Migrazione senza perdita dati.
6. Stessa sessione: evento duplicato identico entro 250 ms.
7. Stesso testo fuori finestra temporale: due eventi distinti se possono rappresentare due partite.
8. Due CoinFlip simultanei con importo uguale.
9. Due CoinFlip simultanei con giocatori condivisi.
10. Eventi fuori ordine.
11. Creazione senza spinning.
12. Spinning senza creazione.
13. Creazione + spinning + vincita con ID condiviso.
14. Vincita senza ID e più candidate: non associare.
15. Annuncio vincita duplicato.
16. Chat casuale con parola CoinFlip: non creare partita.
17. Messaggio reale di creazione: creare partita.
18. Schermata generica Coinflip (1/1): nessuna partita autonoma.
19. GUI spinning con singola candidate.
20. GUI spinning con più candidate: AMBIGUOUS/non associato.
21. Stato PUBLISHED/ANIMATION scaduto -> INCOMPLETE.
22. Annuncio di annullamento/rimborso.
23. Vincitore noto ma outcome sconosciuto.
24. Player choice noto ma outcome non noto.
25. Outcome esplicito associato alla partita corretta.
26. JSON/CSV null-preserving round trip.
27. game_id stabile e univoco.
28. Nessuna riga CSV duplicata da join multipli.
29. Statistiche ignorano outcome NULL.
30. Walk-forward senza leakage.
31. Config HUD persiste al riavvio.
32. Bankroll ledger e correzioni persistono.
33. Importi con K/M/decimali/locale.
34. Più profili plugin e fixture negative.
35. Database grande, performance e chiusura pulita.
36. PSI: 14 risultati WIN/LOSS verificati e ordinati nello stesso observer session.
37. PSI: win/loss interrompono correttamente la serie opposta.
38. PSI: UNKNOWN di partecipante noto interrompe la serie senza contarlo come loss.
39. PSI: evidenza verbale/chat non verificata esclusa.
40. PSI: annunci server ammessi solo da profilo/provenienza verificati.
41. PSI: nickname case-insensitive e identità separate per server fingerprint.
42. PSI: stessa partita osservata da tre client non viene triplicata.
43. PSI: sessioni diverse non vengono unite senza canonical match identity.
44. PSI: timestamp insufficienti non creano un ordine inventato.
45. PSI: HEADS/TAILS NULL non impedisce W/L espliciti, ma resta NULL.
46. PSI: incomplete/cancelled/non-terminal non diventano win/loss.
47. PSI: denominatori, unknown boundary e distinti avversari corretti.
48. PSI: calcolo di 2^-14 e spiegazione del selection bias.
49. PSI: nessuna influenza sulla baseline del prossimo fair independent flip.

Aggiungere test ulteriori quando il codice lo richiede. I 29 test CI della 0.1.3 sono il punto di partenza, non il traguardo.

---

# 6. Definition of Done per ogni fase

Una fase è completata solo quando:
- i sorgenti sono stati esaminati prima della modifica;
- le nuove regole sono documentate;
- esistono test unitari e d'integrazione pertinenti;
- i test negativi impediscono false associazioni;
- clean test build passa con Java 25 e Gradle 9.4.0;
- CI dell'ultimo SHA è success;
- la compatibilità Minecraft 26.1 è verificata;
- la migrazione preserva history.sqlite;
- la documentazione riflette il codice effettivo;
- le limitazioni runtime non dimostrate sono esplicitamente indicate.

## 7. Ordine operativo consigliato

1. Audit del codice 0.1.3 e dei 29 test.
2. Modello dati e ciclo di vita con game identity/correlation.
3. Recupero database parziali e hardening backfill.
4. Correlazione multi-game e deduplicazione semantica.
5. Stati incompleti e audit trail.
6. Parser plugin verificati e catalogo comandi.
7. Telemetria GUI avanzata.
8. Player Streak Intelligence: proiezione W/L verificata e analyzer puro.
9. Modello statistico, walk-forward e calibrazione.
10. HUD configurabile.
11. Bankroll Manager.
12. Hardening, documentazione e release 1.0.

Le fasi possono avere piccoli sotto-rilasci. Non comprimere tutto in un unico cambiamento difficile da validare.

## 8. Criteri finali 1.0

La 1.0 è pronta solo se:
- nessun dato utente viene perso;
- backfill e recovery sono testati con interruzioni;
- la deduplicazione non collassa partite reali distinte;
- multi-game e correlazione sono conservative e verificabili;
- casual chat e GUI generiche non creano partite;
- ogni plugin supportato ha profilo e fixture verificata;
- risultati sconosciuti rimangono sconosciuti;
- statistiche e calibrazione sono corrette e riproducibili;
- HUD e bankroll persistono;
- test, build e CI sono verdi sull'ultimo SHA;
- un test client reale su Minecraft 26.1/Java 25 è positivo;
- /cf resta intatto e la PR non è stata unita senza richiesta esplicita.

Documenti operativi: HANDOFF_NEXT_CHAT.md e PROMPT_NEXT_CHAT.md.
