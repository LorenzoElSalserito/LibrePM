# Capitolo 20: Registrazione tempo

La pagina **Registrazione tempo** raccoglie il tempo speso sulle attività del progetto: con un timer mentre lavori, oppure a mano dopo.

Ogni registrazione è collegata a un'**attività**. La somma delle registrazioni di un'attività è il suo tempo speso: compila le **Ore effettive** dell'attività, che non si possono più scrivere a mano una volta registrato del tempo (Capitolo 3), e alimenta il confronto con la stima in Analisi (Capitolo 11).

---

## Aprire la pagina

Clicca **"Registrazione tempo"** nella barra laterale.

La pagina lavora sul **progetto attivo**. Se nessun progetto è selezionato vedrai il messaggio *"Seleziona un progetto per registrare il tempo"*.

In alto trovi due pannelli, **Timer** e **Inserimento manuale**; sotto, i totali e l'elenco delle registrazioni.

---

## Il timer

Ogni persona ha **un solo timer alla volta**. Resta in corso quando cambi pagina e quando chiudi e riapri l'app, perché è conservato sul server.

1. Nel pannello **Timer** scegli l'**Attività** su cui lavori.
2. Clicca **"Avvia timer"**.

Mentre è in corso, il pannello mostra l'attività e il tempo trascorso, e la **barra in alto** mostra un pulsante con l'orologio e il nome dell'attività, visibile da ogni pagina.

Puoi avviarlo anche dalla board **Kanban**: il pulsante **Avvia timer** di una card avvia il timer su quell'attività e la porta *In corso* (Capitolo 3). Se c'è già un timer in corso su un'altra attività, LibrePM ti chiede di fermarlo prima.

Per avviare il timer serve il permesso di registrare tempo sul progetto. Chi può solo leggere il progetto vede il timer spento.

---

## Fermare il timer

Clicca **"Ferma il timer"** nel pannello, il pulsante nella barra in alto o il pulsante della card sulla board. Si apre una finestra e **nulla viene registrato finché non scegli**:

*   **Minuti**: il tempo misurato, arrotondato al minuto (almeno 1). Puoi correggerlo, da 1 minuto a 24 ore.
*   **Giorno**: il giorno su cui conta il tempo, oggi per impostazione predefinita.
*   **Tipo di lavoro**: Lavoro, Riunione, Revisione, Trasferta, Formazione, Supporto o Altro.
*   **Descrizione (opzionale)**.

Poi scegli:

*   **"Salva il tempo"** registra la voce e lo conferma con *"Tempo salvato"*.
*   **"Scarta il tempo"** ferma il timer senza registrare nulla.
*   **"Lascia in corso"** chiude la finestra e il timer continua.

Se il timer è in corso da **più di 12 ore** la finestra lo segnala: spesso è un timer dimenticato. Controlla i minuti prima di salvare.

---

## Inserimento manuale

Hai dimenticato il timer? Compila il pannello **Inserimento manuale**:

1. Scegli l'**Attività**.
2. Imposta il **Giorno** (oggi per impostazione predefinita).
3. Scrivi i **Minuti** (da 1 a 1.440, cioè 24 ore).
4. Scegli il **Tipo di lavoro**.
5. Se vuoi, aggiungi una **Descrizione (opzionale)**.
6. Clicca **"Aggiungi"**.

Se manca l'attività o la durata non è valida, un avviso te lo dice.

---

## Totali ed elenco

*   **Totale**: il tempo registrato sul progetto, in ore e minuti, seguito dal totale per ogni tipo di lavoro.
*   Filtro **Tipo di lavoro**: mostra solo le registrazioni di un tipo; il totale segue il filtro. **Tutti** mostra di nuovo ogni registrazione.

L'elenco raggruppa le registrazioni **per giorno**, dalla più recente, con il totale del giorno. Ogni riga mostra l'attività, il tipo di lavoro, chi l'ha registrata, la descrizione e la durata; un'icona distingue le registrazioni del timer da quelle manuali.

### Modificare ed eliminare

*   La **matita** apre la registrazione sul posto: cambia giorno, minuti, tipo o descrizione e clicca **"Salva modifiche"** (oppure **"Annulla"**).
*   Il **cestino** chiede conferma (*"Eliminare questa registrazione?"*) prima di eliminare: il tempo non conta più nel tempo speso dell'attività.

Puoi modificare o eliminare **le tue registrazioni**. Il **proprietario** del progetto, e chi lo amministra con il ruolo Amministratore, può correggere anche quelle degli altri. Per tutti gli altri i pulsanti non compaiono.

---

## Capitolo successivo

Vedi il Capitolo 21: **Database condiviso e collaborazione**.
