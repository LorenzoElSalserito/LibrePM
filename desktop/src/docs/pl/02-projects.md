# Rozdział 2: Projekty

**Projekt** grupuje zadania, notatki i powiązane dane wokół jednego celu, na przykład remontu lub kampanii marketingowej.

Zadania i notatki są powiązane ze swoim projektem.

---

## Utwórzmy pierwszy projekt!

### 1. Dokąd przejść?
Kliknij **„Projekty”** w menu po lewej stronie.

### 2. Jak to zrobić?
1. W prawym górnym rogu znajduje się niebieski przycisk **„+ Nowy projekt”**. Kliknij go.
   *   Jeśli nie masz jeszcze żadnego projektu, na środku strony znajdziesz także przycisk **„Utwórz projekt”**.
2. Pojawi się małe okno (tzw. „wyskakujące okienko”) z prośbą o podanie dwóch informacji:
    *   **Tytuł**: wpisz czytelną nazwę (np. „Strona firmowa”). Jest wymagany: dopóki pole jest puste, przycisk „Utwórz” pozostaje nieaktywny.
    *   **Opis**: wyjaśnij, co trzeba zrobić (np. „Przeprojektowanie strony firmowej”). Jest opcjonalny, ale pomaga pamiętać.
    *   **Projekt nadrzędny**: zostaw **„Brak (najwyższy poziom)”** dla samodzielnego projektu albo wybierz aktywny projekt, aby utworzyć podprojekt.
3. Kliknij **„Utwórz”** (lub naciśnij Enter; **„Anuluj”**, aby zrezygnować).

Nowy projekt automatycznie staje się **bieżącym projektem** (tym, który wyświetlają Planer, Kanban, Gantt i Kalendarz).

> **Wskazówka:** projekt możesz również utworzyć z **palety poleceń**: naciśnij **Ctrl+K** i, nie wpisując nic w polu wyszukiwania, wybierz **„Nowy projekt”** z początkowej listy.

> **Kto co może:** osoba, która tworzy projekt, jest jego **Właścicielem** (OWNER). Pozostali członkowie mogą być **Edytorami** (mogą wprowadzać zmiany) lub **Obserwatorami** (tylko odczyt). Zobacz rozdział 6.

---

## Podprojekty, status i etap

Projekt może zawierać **podprojekty** na dowolnej głębokości: na przykład program z pakietami prac.

*   **Tworzenie podprojektu**: w menu z trzema kropkami (⋮) na karcie projektu wybierz **„Nowy podprojekt”**: projekt nadrzędny jest już wybrany. Możesz też wybrać **Projekt nadrzędny** w oknie „Nowy projekt”.
*   **Przenoszenie projektu**: na karcie **Informacje** w Szczegółach projektu zmień **Projekt nadrzędny** lub wybierz **„Brak (najwyższy poziom)”**. Lista nigdy nie proponuje samego projektu ani jego własnych podprojektów, więc nie da się utworzyć cyklu.
*   **Na liście** każdy podprojekt występuje po swoim projekcie nadrzędnym, ma niebieską lewą krawędź i wiersz **„Podprojekt projektu …”**; projekt nadrzędny pokazuje, ile ma podprojektów.
*   **Kto może to zrobić**: tworzenie lub przenoszenie wymaga roli Właściciel, Administrator lub Edytor w nowym projekcie nadrzędnym. Osoba, która edytuje tylko podprojekt, zapisuje go bez uprawnień do projektu nadrzędnego; jeśli nie widzi projektu nadrzędnego, pole pokazuje „Bieżący projekt nadrzędny (nieudostępniony)”.

Na karcie **Informacje** możesz także ustawić:

*   **Status**: Zgodnie z planem, Zagrożony, Poza planem, Wstrzymany, Zamknięty. Jest to Twoja własna ocena, niezależna od koloru kondycji obliczanego na podstawie zadań po terminie.
*   **Etap cyklu życia**: Koncepcja, Inicjowanie, Planowanie, Realizacja, Monitorowanie, Zamykanie.

Oba pojawiają się na karcie jako etykiety z tekstem i ikoną. **„Nie ustawiono”** je usuwa. Archiwizacja pozostaje osobną czynnością (zobacz niżej).

---

## Kolor kondycji

Krawędź karty i pasek postępu pokazują kondycję projektu, obliczaną na podstawie zadań po terminie według poniższych progów. Jest ona niezależna od wybranego przez Ciebie **Statusu**.

*   **Brak kolorowej krawędzi (OK)**: nie ma zadań po terminie.
*   **Żółta krawędź (WARNING)**: jest od 1 do 3 zadań po terminie.
*   **Czerwona krawędź (CRITICAL)**: jest więcej niż 3 zadania po terminie. Pasek postępu również zmienia kolor na czerwony.

Zadanie jest „po terminie”, gdy minął jego termin, a nie ma statusu Gotowe.

### Co pokazuje karta projektu?
Każda karta projektu pokazuje przydatne informacje w skrócie:
*   **Opis**: tekst wpisany podczas tworzenia projektu.
*   **Postęp zadań**: licznik ukończonych zadań na tle wszystkich (np. „3/10 Zadanie”).
*   **Liczba zadań po terminie**: jeśli są zadania po terminie, pojawia się czerwone ostrzeżenie (np. „2 Opóźnione”).
*   **Pasek postępu**: cienki pasek pokazujący, ile zadań zostało ukończonych.
*   **Ikona archiwum**: jeśli projekt jest zarchiwizowany, tytuł jest przekreślony i ma ikonę archiwum, a karta jest szara.

---

## Otwieranie, zamykanie i archiwizacja

### 1. Otwieranie projektu
Aby zobaczyć szczegóły projektu, kliknij przycisk **„Otwórz projekt”** na dole karty (przycisk jest nieaktywny w zarchiwizowanych projektach). Otworzy się okno **Szczegóły projektu**.

#### Okno Szczegóły projektu
Okno zawiera **cztery karty**:

*   **Informacje**: tutaj możesz edytować **Nazwę projektu**, **Opis**, **Projekt nadrzędny**, **Status** i **Etap cyklu życia**. Po zakończeniu kliknij **„Zapisz zmiany”**.
*   **Notatki**: pokazuje najnowsze notatki dołączone do projektu. Przycisk **+** od razu tworzy nową notatkę projektu (otwiera się ona na stronie Notatki); kliknięcie notatki otwiera ją na stronie Notatki. Jeśli notatek jest więcej niż pięć, pojawia się link **„Zobacz wszystkie”**.
*   **Zespół**: przycisk **„Otwórz zarządzanie zespołem”** otwiera okno, w którym widać **Członków** projektu z ich rolami (każdego, kto nie jest Właścicielem, można usunąć ikoną kosza), a na karcie **Dodaj** możesz dodać użytkownika LibrePM (**„Połącz użytkownika LibrePM”**) lub utworzyć użytkownika lokalnego (**„Utwórz lokalnego użytkownika”**), wybierając **Rolę** (Edytor lub Obserwator). Tylko Właściciel może dodawać członków.
*   **Moduły**: przełączniki włączające lub wyłączające moduły funkcjonalne projektu: **Ewidencja czasu**, **Planowanie**, **Finanse** oraz **Granty i interesariusze**. Kliknij **„Zapisz zmiany”**, aby zapisać wybór.
*   **Oferowane typy zadań**: Na tej samej karcie wybierasz, jakie typy zadań oferuje projekt. Zadania i zadania zbiorcze są zawsze dostępne; istniejące zadania zachowują swój typ, nawet gdy go wyłączysz.
*   **Wtyczki**: Na dole karty osoba zarządzająca projektem włącza wtyczki zainstalowane w **Ustawienia → Wtyczki**. Przełącznik działa od razu, bez **„Zapisz zmiany”** (Rozdział 13).

> **Uwaga:** w obecnej wersji ustawienia Modułów są zapisywane w projekcie, ale wszystkie strony pozostają dostępne z paska bocznego.

Na dole okna znajdziesz:
*   **Usuń** (czerwony przycisk, po lewej): trwale usuwa projekt (z potwierdzeniem).
*   **Archiwizuj / Otwórz ponownie** (szary przycisk, po lewej): archiwizuje ukończony projekt lub ponownie otwiera zarchiwizowany.
*   **Przejdź do planera** (zielony przycisk, po prawej): ustawia projekt jako bieżący i przenosi od razu do widoku Planera, aby zacząć pracę nad zadaniami.

### 2. Edytowanie projektu
Błędna nazwa? Kliknij **„Otwórz projekt”**, pozostań na karcie **Informacje**, zmień nazwę lub opis i kliknij **„Zapisz zmiany”**.

Obserwatorzy nie mogą edytować, archiwizować ani ponownie otwierać projektu.

### 3. Szybkie działania z karty
Każda karta projektu ma w prawym górnym rogu **menu z trzema kropkami** (⋮) z szybkimi działaniami:
*   **Archiwizuj** (lub **Otwórz ponownie**, jeśli projekt jest już zarchiwizowany): odkłada projekt do archiwum bez usuwania go.
*   **Usuń**: trwale usuwa projekt (z potwierdzeniem).

### 4. Archiwizacja projektu
Praca skończona? Nie wyrzucaj jej! Możesz odłożyć projekt do archiwum (**Archiwizuj**).
1. Kliknij trzy kropki (⋮).
2. Wybierz **„Archiwizuj”**.
Projekt zniknie z głównej listy, ale nie przepadnie! Jego podprojekty pozostają na swoim miejscu i nadal wskazują zarchiwizowany projekt nadrzędny.

### 5. Przeglądanie dawnych prac
Chcesz zobaczyć ukończone projekty?
1. U góry strony Projekty włącz przełącznik **„Pokaż zarchiwizowane”**.
2. Teraz lista pokazuje **wyłącznie** zarchiwizowane projekty: są szare i mają przekreślony tytuł, aby było widać, że są zamknięte. Wyłącz przełącznik, aby wrócić do aktywnych projektów.
3. Jeśli chcesz któryś z nich ponownie otworzyć, kliknij trzy kropki i wybierz **„Otwórz ponownie”**.

---

## Trwałe usuwanie (ostrożnie!)
Jeśli projekt został utworzony przez pomyłkę i chcesz go trwale usunąć:
1. Kliknij trzy kropki (⋮).
2. Wybierz **„Usuń”**.
3. Pojawi się prośba o potwierdzenie (**„Usunąć projekt?”**) z przyciskiem **„Usuń projekt”**. Jeśli potwierdzisz, projekt **zniknie** razem ze wszystkimi zadaniami i notatkami. Jego **podprojekty pozostaną** i zostaną przeniesione na najwyższy poziom. Używaj ostrożnie!

Projekt możesz też usunąć z okna **Szczegóły projektu** czerwonym przyciskiem **„Usuń”** w lewym dolnym rogu.

> **Uwaga:** tylko **Właściciel** projektu może go usunąć. Jeśli jesteś Edytorem lub Obserwatorem, usunięcie zostanie odrzucone.

---

## Rozpoczynanie od szablonu
Nie chcesz zaczynać od zera? LibrePM oferuje **Galerię** gotowych szablonów projektów! Przejdź do strony **Galeria** na pasku bocznym, aby przeglądać szablony i z nich korzystać. Więcej szczegółów w rozdziale 10.

---

## Następny rozdział

Zobacz rozdział 3: **Zadania, planer i Kanban**.
