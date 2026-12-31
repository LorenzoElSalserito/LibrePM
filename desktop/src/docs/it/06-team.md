# Capitolo 6: Team e collaborazione

Il **team** associa persone e ruoli ai progetti. I membri virtuali rappresentano risorse prive di un account; i permessi determinano le operazioni consentite.

> **Lavorare davvero insieme:** gli altri utenti LibrePM che puoi trovare e aggiungere sono quelli presenti nello **stesso database**: altri profili creati su questo computer oppure, se l'amministratore ha configurato un database MariaDB condiviso, i colleghi che usano lo stesso server. Vedi il Capitolo 21.

---

## La pagina team

Clicca **"Team"** nella barra laterale (il titolo della pagina è **"Gestione team"**). Qui gestisci chi ha accesso ai tuoi progetti e con quale ruolo.

### La tabella del team
La vista principale è una tabella che mostra i membri di tutti i tuoi progetti attivi (una riga per ogni coppia membro/progetto):

| Colonna | Cosa mostra |
|---------|-------------|
| **Membro** | Avatar (cerchio con iniziali), nome visualizzato e @username |
| **Tipo account** | Badge **"LibrePM"** (utente reale) o **"Locale"** (utente virtuale) |
| **Progetto** | A quale progetto appartiene questa membership |
| **Ruolo** | **"Proprietario"** (badge) per l'owner; per gli altri un menu a tendina con **Amministratore**, **Editore**, **Visualizzatore** |
| **Ruolo di sistema** | Un menu a tendina opzionale (**"Nessuno"** o un ruolo di sistema) — non disponibile per l'owner |
| **Azioni** |  **"Modifica membro"** (solo per utenti locali) e  **"Rimuovi dal progetto"** (non disponibile per l'owner) |

### Filtrare per progetto
Usa il **selettore progetto** in alto a sinistra per mostrare solo i membri di un progetto specifico, o scegli **"Tutti i progetti"** per vederli tutti.

---

## Ruoli e permessi

Ogni membro di un progetto ha un **ruolo di progetto**:

| Ruolo | Cosa può fare |
|-------|---------------|
| **Proprietario** (OWNER) | Tutto. È chi ha creato il progetto; il suo ruolo non può essere cambiato e non può essere rimosso. È l'unico che può **aggiungere** o **rimuovere** membri. |
| **Amministratore** (ADMIN) | Tutti i permessi sui contenuti del progetto e può **cambiare i ruoli** degli altri membri. |
| **Editore** (EDITOR) | Può leggere e modificare i contenuti del progetto (task, note, messaggi...). È il ruolo assegnato di default ai nuovi membri. |
| **Visualizzatore** (VIEWER) | Accesso in sola lettura: vede i contenuti ma non può modificarli né scrivere. |

### Cambiare il ruolo
Nella colonna **Ruolo**, scegli il nuovo valore dal menu a tendina. Il cambiamento è immediato (appare il messaggio "Ruolo aggiornato"). Solo il **Proprietario** o un **Amministratore** del progetto possono cambiare i ruoli: per gli altri l'operazione viene rifiutata con un errore.

### Ruolo di sistema (opzionale)
La colonna **Ruolo di sistema** associa al membro un ruolo del catalogo (per esempio **Responsabile finanziario** o **Planner**). Se lo imposti, per i membri che non sono Proprietario o Amministratore i permessi vengono presi da quel ruolo invece che dal ruolo di progetto. Lascia **"Nessuno"** per usare semplicemente il ruolo di progetto. I ruoli forniti con LibrePM non si possono modificare né eliminare.

### Il report dei permessi
Sotto la tabella del team, la sezione **Ruoli e permessi** mostra cosa può fare un ruolo di progetto, un ruolo del catalogo o un singolo membro del progetto selezionato: per ogni area (attività, note, budget, Gantt...) indica se sono consentite la lettura e la modifica. Attività, note e registrazioni di tempo non hanno un permesso di lettura proprio: le legge chi può leggere il progetto. Per un membro mostra i permessi effettivi, gli stessi che LibrePM applica quando salva. **Esporta CSV** scarica la tabella completa di tutti i ruoli, da aprire in un foglio di calcolo; **Stampa** manda in stampa solo il report.

Chi ha il ruolo **Visualizzatore** vede le attività ma non i comandi per cambiarle: nel Planner e nel Kanban mancano il pulsante per una nuova attività, il trascinamento e il menu delle azioni, e un avviso ricorda che l'accesso è in sola lettura.

Se il tuo ruolo non comprende un'area del progetto (per esempio Finanza o Bandi), la pagina te lo dice. Se il tuo ruolo non ti permette di aprire un progetto, la pagina **Progetti** te lo dice sulla sua scheda.

---

## Aggiungere membri al team

Clicca il pulsante **"+ Nuovo membro"** in alto a destra. Si apre il dialogo **"Aggiungi membro al team"**:

### 1. Seleziona un progetto
Per prima cosa, scegli in **"Progetto \*"** a quale progetto vuoi aggiungere il membro (obbligatorio).

### 2. Scegli il tipo di membro
Un interruttore ti permette di scegliere tra due modalità:

#### Collega utente LibrePM (amico)
Usa questa modalità per aggiungere qualcuno che esiste già:
*   Il menu **"Seleziona contatto \*"** mostra due gruppi: **"Contatti"** (i tuoi contatti LibrePM connessi) e **"Membri virtuali"** (gli utenti locali che hai già creato).
*   Chi è già membro del progetto selezionato appare disabilitato.
*   Clicca **"Aggiungi al team"**. Il membro viene aggiunto con ruolo **Editore**; puoi cambiarlo subito dopo dalla tabella.

> **Nota:** Un utente LibrePM reale deve prima essere tra i tuoi **Contatti** (vedi sotto). Se non hai ancora connessioni, il dialogo te lo segnala.

#### Crea utente locale (virtuale)
Usa questa modalità per un **membro segnaposto** — qualcuno che non usa LibrePM ma deve apparire nel progetto:
*   Inserisci un **"Nome visualizzato \*"** (es. "Mario Rossi (esterno)").
*   Inserisci uno **"Username identificativo \*"** (es. "mario.rossi.ext") — deve essere univoco nel sistema.
*   Clicca **"Crea locale"**. L'utente viene creato e aggiunto al progetto come **Editore**.

Gli utenti locali non hanno login. Sono utili per:
*   Stakeholder o fornitori esterni che non usano l'app.
*   Assegnare task a persone non ancora su LibrePM.
*   Pianificare e allocare risorse prima che il team sia completamente configurato.

> **Permessi:** solo il **Proprietario** del progetto può aggiungere membri.

### Capire i tipi
Il **pannello destro** della pagina ("Gestione membri") spiega la differenza:
*   **LibrePM — Utente reale**: un tuo contatto LibrePM con il proprio account.
*   **Locale — Utente virtuale**: un segnaposto senza login, usato per assegnare task a risorse esterne.

---

## Modificare un utente locale

Per gli utenti locali, il pulsante  **"Modifica membro"** apre un dialogo dove puoi:
*   Cambiare **"Nome visualizzato \*"** e **"Username identificativo \*"**.
*   Spuntare o togliere i **Progetti** di cui fa parte (i nuovi progetti lo aggiungono come Editore, quelli tolti lo rimuovono).

Clicca **"Salva modifiche"** per confermare.

---

## Rimuovere membri
Per rimuovere un membro da un progetto:
1. Trovalo nella tabella.
2. Clicca l'**icona cestino** nella colonna Azioni.
3. Conferma la rimozione.

> **Nota:** Solo il **Proprietario** può rimuovere membri, e il Proprietario stesso non può essere rimosso.

---

## Contributori esterni

Sotto la tabella dei membri c'è la sezione **"Contributori esterni"**: un registro di persone esterne (consulenti, revisori, partner) che collaborano al lavoro senza essere membri del progetto.

1. Clicca **"+ Aggiungi esterno"**.
2. Compila **"Nome visualizzato \*"**, **Email**, **Organizzazione**.
3. Opzionalmente scegli un **Ruolo di sistema**.
4. Scegli l'**Ambito**: **Progetto**, **Deliverable** o **Revisione**, e l'**Entità collegata** (per l'ambito Progetto un progetto o **"Tutti"**; per gli altri l'ID dell'elemento).
5. Clicca **"Aggiungi esterno"**.

La tabella mostra Nome, Email, Organizzazione, Ruolo di Sistema e Ambito. Il pulsante **"Revoca accesso"** rimuove il contributore dal registro (con conferma).

> **Nota:** i contributori esterni sono un registro informativo: non ricevono un account né un accesso all'app.

---

## Contatti: La tua rete professionale

Vai nella pagina **"Contatti"** nella barra laterale. Qui gestisci la tua rete di utenti LibrePM e i tuoi membri virtuali.

### Colonna sinistra: La tua rete

#### Richieste in arrivo
Se qualcuno ti ha inviato una richiesta di connessione, vedrai la card **"Richieste in arrivo"** con:
*   Il nome e lo username della persona.
*   Pulsante **"Accetta"**: aggiungila alla tua rete.
*   Pulsante **"Rifiuta"**: rifiuta la richiesta.

Le nuove richieste e le connessioni accettate arrivano anche come notifiche nella campanella  (Capitolo 1).

#### I tuoi contatti
Una lista dei contatti connessi, ognuno con avatar, nome visualizzato e username, e un pulsante **"Rimuovi"** (icona persona rossa) per disconnetterti.

#### Membri virtuali
La card **"Membri virtuali"** elenca gli utenti locali che hai creato (badge **"Virtuale"**):
*    **Modifica**: cambia nome visualizzato e username.
*    **Rimuovi**: elimina il membro virtuale (con conferma).
*   In fondo alla card puoi crearne uno nuovo inserendo **Nome visualizzato** e **Username** e cliccando **"Crea"**. Se hai progetti attivi, si apre subito il dialogo **"Assegna ai Progetti"**: spunta i progetti e clicca **"Assegna"** (verrà aggiunto come Editore), oppure **"Salta"**.

### Colonna destra: Cerca e connetti

#### Cerca contatti
*   Digita almeno 2 caratteri di **username, nome o email** nel campo **"Username o email..."**.
*   Clicca **"Cerca..."** (o premi Invio).
*   Nei risultati (escluso te stesso, i contatti già connessi e le richieste in sospeso) clicca **"Connetti"** per inviare una richiesta.

#### Richieste inviate
Sotto i risultati vedi le **"Richieste inviate"** in sospeso ("A: nome") con il badge **"In attesa"**.

---

## Capitolo successivo

Vedi il Capitolo 7: **Calendario**.


## Privacy e informativa

Prima di aprire l’anagrafica da Team, Contatti o Stakeholder, premi **Apri anagrafica**, leggi l’avviso e conferma la casella obbligatoria. Fino alla presa d’atto i registri non vengono mostrati. L’avviso resta aperto con Esc, clic esterno e scorciatoie di navigazione; puoi proseguire solo dopo la conferma.

La presa d’atto vale per il profilo titolare su questo dispositivo e registra una data ISO. Un altro profilo deve confermare separatamente. Nei registri, **Privacy e informativa** riapre l’avviso e permette di scaricare il modello ODT. L’app non consegna l’informativa alle persone e non raccoglie le loro firme al posto tuo.
