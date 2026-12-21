# Capitolo 19: Messaggi di progetto

La pagina **Messaggi** offre una conversazione testuale per progetto, accessibile ai membri. Le **note** restano documenti Markdown distinti dalla conversazione.

> **Messaggi e Note sono due cose diverse.** Un messaggio è testo semplice in una chat di progetto; una nota è un documento Markdown collegato a un progetto o a un task, con titolo e anteprima. I messaggi non generano notifiche nella campanella: le note sì.

---

## Aprire i messaggi

Nella barra laterale apri il gruppo **Collaborazione** e seleziona **Messaggi**.

In alto trovi il titolo **"Messaggi"** con la scritta *"Conversazioni condivise nel progetto."* e, a destra, un **selettore progetto**.
*   Scegli il progetto di cui vuoi vedere la conversazione.
*   Attenzione: il selettore cambia il **progetto attivo** di tutta l'app, quindi anche Planner, Kanban e le altre pagine passeranno a quel progetto.
*   Se non hai ancora nessun progetto, vedrai *"Seleziona o crea un progetto per iniziare."*

---

## Leggere la conversazione

La card centrale mostra i messaggi del progetto, dal **più vecchio in alto al più recente in basso**. Ogni messaggio mostra:
*   **Chi l'ha scritto**: **"Tu"** per i tuoi messaggi; per quelli degli altri il nome dell'autore (o "Ex membro" se quell'utente non esiste più).
*   **Data e ora** di invio.
*   Il **testo**, con gli a capo che hai inserito.

Se la conversazione è vuota leggerai *"Nessun messaggio. Inizia la conversazione."*

### Aggiornamento automatico
La pagina controlla da sola se ci sono messaggi nuovi **ogni 10 secondi**. Se non vuoi aspettare, clicca **"Aggiorna"**.

### Messaggi più vecchi
La conversazione si vede a pagine di **50 messaggi** alla volta:
*   **"Precedenti"**: carica i 50 messaggi più vecchi (attivo solo quando la pagina corrente è piena).
*   **"Recenti"**: torna verso i messaggi più nuovi.

---

## Scrivere un messaggio

In fondo alla pagina c'è il riquadro **"Nuovo messaggio"**:
1. Scrivi il testo (massimo **4000 caratteri**; il contatore in basso a sinistra mostra quanti ne hai usati, es. "120/4000").
2. Clicca **"Invia messaggio"**. Durante l'invio il riquadro si svuota, testo e selettore progetto sono disabilitati e il pulsante mostra "Invio…".
3. Dopo la conferma del backend, il messaggio compare nella conversazione e la vista torna ai messaggi più recenti.
4. Se l'invio fallisce e sei ancora sullo stesso progetto, la bozza originale viene ripristinata e compare un avviso. Correggi il problema e clicca nuovamente **"Invia messaggio"**.

Il pulsante resta disattivato quando il testo è vuoto. I messaggi sono **testo semplice**: niente Markdown, allegati o reazioni, e una volta inviati **non si possono modificare né eliminare**.

---

## Chi può leggere e scrivere

I messaggi seguono il ruolo che hai nel progetto (Capitolo 6):

| Ruolo | Leggere | Scrivere |
|-------|---------|----------|
| **OWNER** | Sì | Sì |
| **ADMIN** | Sì | Sì |
| **EDITOR** | Sì | Sì |
| **VIEWER** | Sì | No |
| Non membro | No | No |

Se provi a fare qualcosa che il tuo ruolo non permette, in cima alla pagina compare un avviso rosso con il pulsante **"Riprova"**.

Con lo **stesso database condiviso** (Capitolo 21), i membri del progetto vedono la stessa conversazione dai rispettivi computer.

---

## Capitolo successivo

Vedi il Capitolo 20: **Registrazione tempo**.
