# Capitolo 15: Bandi e stakeholder

Le pagine **Bandi** e **Stakeholder** raccolgono finanziamenti, requisiti, obblighi e soggetti coinvolti nel progetto.

Come la pagina Finanza, entrambe lavorano sul **progetto attivo** (scelto dal selettore progetto di Planner, Kanban, Gantt o Charter, o aprendo un progetto da **Progetti**). Senza progetti mostrano *"Seleziona un progetto"*.

Chi può cambiare cosa dipende dal ruolo nel progetto: chi osserva legge tutto, mentre campi, moduli di aggiunta e pulsanti di eliminazione compaiono solo a chi può modificare bandi o stakeholder. Ogni eliminazione chiede prima conferma e, quando il server rifiuta un valore (un intervallo di date sbagliato, una valuta sconosciuta, un importo negativo), il campo torna al valore salvato e un messaggio spiega il motivo.

---

## La pagina bandi

In alto trovi tre schede: **Bandi**, **Obblighi** e **Rendicontazione**.

### Bandi

A sinistra c'è l'elenco **Bandi e finanziamenti**: ogni bando mostra titolo, stato, ente finanziatore e scadenza. Per aggiungerne uno scrivi il titolo nel campo sopra l'elenco e premi **Aggiungi**. Scegli un bando per aprirne i dettagli a destra.

#### Dati del bando

Il modulo **Dati del bando** contiene:

*   **Titolo** (obbligatorio) e **Stato**: Identificato, In valutazione, In preparazione, Inviato, Aggiudicato, Respinto, Chiuso.
*   **Ente finanziatore** e **Codice del bando presso l'ente**.
*   **Scadenza**, **Data inizio** e **Data fine** dell'attività finanziata.
*   **Budget disponibile**, **Importo aggiudicato** e **Cofinanziamento**, con la **Valuta**.
*   **Pagina del bando**, **Descrizione** e **Note**.

Cambia i campi che ti servono, poi premi **Salva modifiche**; **Annulla modifiche** riporta i valori salvati. Svuotare una data o un importo lo toglie. La fine non può venire prima dell'inizio.

**Elimina**, in alto a destra nei dettagli, toglie il bando insieme ai suoi requisiti e alle sue candidature, dopo conferma.

#### Ammissibilità

La lista **Ammissibilità** elenca ciò che il bando chiede. Aggiungi un requisito con **Nuovo requisito**; per ciascuno puoi:

*   spuntarlo quando è soddisfatto;
*   cambiarne testo e tipo (Ammissibilità, Documento, Budget, Partner, Tecnico);
*   segnarlo come **Obbligatorio** o facoltativo;
*   scrivere l'**Evidenza** che lo dimostra (un documento, un riferimento);
*   eliminarlo.

L'etichetta accanto al titolo dà il verdetto: **Ammissibile** quando tutti i requisiti obbligatori sono soddisfatti, altrimenti quanti requisiti obbligatori mancano ancora. I requisiti facoltativi non bloccano mai l'invio.

#### Candidature

Una candidatura nasce come **bozza**: scrivi una nota in **Note per una nuova bozza** e premi **Nuova bozza**. Una bozza si può eliminare, oppure inviare con **Invia** quando il bando è ammissibile. L'invio registra chi ha inviato e quando, e porta il bando a *Inviato* se era ancora da identificare, in valutazione o in preparazione.

Una candidatura inviata resta agli atti: si può solo **ritirare**, dopo conferma, e una candidatura ritirata non cambia più.

#### Progetto del bando

Quando un bando è **Aggiudicato** compare il riquadro **Progetto del bando**. Scegli il **Nome del progetto** e, se vuoi, un **Modello**, poi premi **Avvia progetto**. Il nuovo progetto riceve:

*   il bando, già aggiudicato, con i suoi requisiti;
*   l'importo aggiudicato come contributo nei finanziamenti, e il cofinanziamento quando c'è.

Un bando avvia un solo progetto: dopo, il riquadro mostra **Apri progetto**, che porta alla dashboard di quel progetto. Avviarlo di nuovo, anche da un altro dispositivo, apre lo stesso progetto invece di crearne un secondo.

Quando il bando arriva da AssociaGo, una nota sotto il titolo indica la domanda da cui proviene.

### Obblighi

Qui registri ciò che il progetto deve ai finanziatori: relazioni, pubblicità, verifiche. Scrivi un titolo in **Nuovo obbligo**, scegli una **Scadenza** se c'è e premi **Aggiungi**. Nella tabella puoi cambiare:

*   **Titolo** e **Tipo**: Contrattuale, Bando, Regolamentare, Rendicontazione.
*   **Scadenza**: svuotarla toglie la scadenza.
*   **Giorni di preavviso**: quanti giorni prima arriva il promemoria (da 0 a 365).
*   **Responsabile**: una persona del progetto; quando nessuno è scelto risponde il **Titolare del progetto**.
*   **Stato**: In sospeso, In corso, Completato.

Un obbligo oltre la scadenza e non completato mostra da solo l'etichetta **In ritardo**: non si imposta a mano.

#### Promemoria

Dal numero di giorni indicato prima della scadenza, il responsabile (o il titolare del progetto) riceve un promemoria una volta per ogni scadenza: un messaggio nell'app, una notifica del sistema se attiva nelle preferenze di notifica e una voce sotto la campanella. **Apri** nella campanella porta direttamente agli obblighi del progetto. Cambiare la scadenza o i giorni di preavviso riattiva il promemoria.

### Rendicontazione

La tabella **Periodi di rendicontazione** elenca i periodi da rendicontare. Compila **Nuovo periodo**, **Dal**, **Al** e, se la conosci, **Consegna del rendiconto**, poi premi **Aggiungi**. Ogni campo di un periodo resta modificabile nella sua riga: nome, date, consegna del rendiconto (che si può svuotare) e **Stato**: In arrivo, Aperto, Inviato, Accettato.

---

## La pagina stakeholder

In alto trovi quattro schede: **Mappa stakeholder**, **Sponsor**, **Donatori** e **Partner**. I campi si salvano quando li lasci, elenchi e caselle appena li cambi.

### Mappa stakeholder

#### La matrice

La **Matrice influenza / interesse** è una tabella: le righe sono i livelli di influenza (Critico, Alto, Medio, Basso), le colonne i livelli di interesse (Basso, Medio, Alto). Ogni cella elenca per nome gli stakeholder che vi si trovano. Scegliere un nome, con il mouse o con Tab e Invio, porta alla riga di quella persona nel registro.

I colori delle celle seguono i quattro approcci consueti, indicati nella legenda sotto la matrice e nella colonna **Approccio** del registro:

*   **Gestire da vicino**: influenza alta o critica, interesse alto.
*   **Mantenere soddisfatti**: influenza alta o critica, interesse più basso.
*   **Mantenere informati**: influenza più bassa, interesse alto.
*   **Monitorare**: tutti gli altri.

#### Il registro

Scrivi un nome in **Nuovo stakeholder** e premi **Aggiungi**. Colonne: **Nome**, **Organizzazione**, **Ruolo**, **Influenza**, **Interesse**, **Approccio** e **Canale** (Email, Telefono, Riunione, Portale). Cambiare influenza o interesse sposta la persona nella matrice. La freccia in fondo alla riga apre la **Strategia di coinvolgimento** e le **Note**.

### Sponsor

Scrivi un nome in **Nuovo sponsor** e premi **Aggiungi**. Ogni sponsor ha una scheda con **Nome**, **Tipo** (Aziendale, Individuale, Fondazione, Governativo, Altro), **Organizzazione**, **Contatto**, **Email** e **Note**.

Sotto **Impegni**, **Aggiungi impegno** registra ciò che lo sponsor ha promesso: **Descrizione**, **Importo**, **Valuta**, **Stato** (Proposto, Concordato, Attivo, Completato, Ritirato) e **Data accordo**. Eliminare uno sponsor elimina anche i suoi impegni.

### Donatori

Scrivi un nome in **Nuovo donatore** e premi **Aggiungi**. Ogni donatore ha una scheda con **Nome**, **Tipo**, **Organizzazione**, **Telefono**, **Email** e **Note**.

Sotto **Donazioni**, **Aggiungi donazione** registra un dono: **Data**, **Importo**, **Valuta**, **Vincolato** per i fondi con destinazione, il **Vincolo** stesso e **Note**. Eliminare un donatore elimina anche le sue donazioni.

#### Sostenitori condivisi con altri progetti

Uno sponsor o un donatore registrato da un altro progetto, ma legato a questo da un impegno o da una donazione, compare con una nota: qui la sua scheda si legge soltanto, mentre i suoi impegni o le sue donazioni verso questo progetto restano modificabili. Si può eliminare solo dal progetto che lo ha registrato, e solo quando non ha più nulla in altri progetti.

### Partner

La tabella **Organizzazioni partner** serve ai progetti in consorzio. Scrivi un nome in **Nuovo partner** e premi **Aggiungi**. Colonne: **Nome**, **Paese**, **Ruolo** (Coordinatore, Partner, Associato, Subappaltatore), **Contatto**, **Email**, **Quota budget** e **Note**.

---

## Nella dashboard

Il riquadro **Copertura finanziaria** della dashboard mostra quanta parte del budget coprono i finanziamenti attivi, nella valuta del budget, con lo scoperto che resta. I finanziamenti in altre valute non vengono convertiti: il riquadro dice quante fonti ha lasciato fuori. **Apri finanziamenti** porta alla scheda Finanziamenti della pagina Finanza. Il riquadro compare solo a chi può leggere il budget.

## Nelle esportazioni

Bandi con requisiti e candidature, obblighi, periodi di rendicontazione, stakeholder, partner, sponsor con i loro impegni e donatori con le loro donazioni viaggiano con il progetto nell'esportazione dello spazio di lavoro e tornano con l'importazione. Gli obblighi tornano senza responsabile e collegamenti, che appartengono allo spazio di lavoro d'origine.

---

## Capitolo successivo

Vedi il Capitolo 16: **Controllo modifiche e branch**.
