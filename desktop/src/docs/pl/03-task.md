# Rozdział 3: Zadania, planer i Kanban

**Zadania** opisują pracę do wykonania. Planer i Kanban oferują różne sposoby ich wyświetlania i aktualizowania.

Każde zadanie może zawierać:
*   **Status**: na jakim etapie jesteśmy? (Do zrobienia, W toku, Do przeglądu, Gotowe, Zablokowane, Anulowane)
*   **Priorytet**: jak pilne jest zadanie? (Widoczny na pierwszy rzut oka).
*   **Czas**: terminy, planowanie i śledzenie czasu na bieżąco (licznik czasu skupienia).
*   **Podzadania**: szczegółowe listy kontrolne.
*   **Kontekst**: notatki, załączniki i dyskusje.

LibrePM oferuje trzy główne punkty dostępu do zadań:
1.  **Skrzynka odbiorcza**: aby szybko zapisać pomysł, nie decydując jeszcze, do którego projektu należy.
2.  **Planer (lista)**: uporządkowany przegląd z możliwością sortowania.
3.  **Kanban (tablica)**: wizualny i dynamiczny przepływ pracy.

Planer, Kanban, Gantt i Kalendarz zawsze działają na **bieżącym projekcie**, który możesz zmienić za pomocą selektora u góry każdej strony.

---

## Skrzynka odbiorcza: szybkie zapisywanie

Strona **„Skrzynka odbiorcza”** na pasku bocznym rejestruje zadania, zanim zostaną przydzielone do projektu: *„Szybko zapisane zadania — przenieś je do projektu, gdy będą gotowe.”*

### Dodawanie zadania
1. Wpisz tytuł w polu **„Szybko dodaj zadanie...”** u góry.
2. Naciśnij Enter lub kliknij **„Dodaj”**.

Zadanie trafia do Twojej osobistej skrzynki odbiorczej bez konieczności wybierania projektu. Plakietka w prawym górnym rogu pokazuje, ile zadań jest w skrzynce.

### Co widać przy każdym zadaniu
*   Tytuł i ewentualny opis.
*   Kolorowe plakietki **statusu** i **priorytetu**.
*   **Termin**, jeśli został ustawiony.

### Przenoszenie zadania do projektu
1. Kliknij **„Przenieś”** obok zadania.
2. Wybierz projekt z menu **„Wybierz projekt”**.
3. Potwierdź zielonym przyciskiem z symbolem zaznaczenia lub anuluj przyciskiem **X**.

Zadanie opuszcza skrzynkę odbiorczą i pojawia się w wybranym projekcie (Planer, Kanban itd.).

Gdy skrzynka jest pusta, zobaczysz komunikat: *„Skrzynka odbiorcza jest pusta. Dodaj zadanie, aby zacząć.”*

---

## Zaawansowane tworzenie zadań

W Planerze i na tablicy Kanban przycisk **„+ Zadanie”** u góry otwiera pełny edytor (wykres Gantta ma również przycisk **„Dodaj zadanie”**; w Kalendarzu wystarczy kliknąć dzień).

### Edytor zadań
Edytor zawiera szczegóły zadania i dostępne działania. Dla nowego zadania tytuł okna to **„Nowe zadanie”**; dla istniejącego zadania jest to **„Edytuj zadanie”** i pojawiają się **trzy karty**: **Szczegóły**, **Notatki i dyskusja** oraz **Historia**.

#### Karta 1: Szczegóły
1.  **Tytuł** (wymagany): co trzeba zrobić? (np. „Napisać e-mail”). Maksymalnie 500 znaków.
2.  **Krótki opis**: objaśnienie zadania, do 5000 znaków.
3.  **Status**: wybierz z listy rozwijanej statusów przepływu pracy wczytanych z systemu (Do zrobienia, W toku, Do przeglądu, Gotowe, Zablokowane, Anulowane). Domyślny status nowych zadań to Do zrobienia.
4.  **Priorytet**: jak pilne jest zadanie? Wybierz jeden z priorytetów systemowych; każdy ma własny kolor, co ułatwia szybką identyfikację:
    *    **Niski**: może poczekać (szary).
    *    **Średni**: zwykły (niebieski, domyślny).
    *    **Wysoki**: ważny (pomarańczowy).
    *    **Krytyczny**: priorytet krytyczny (czerwony).
5.  **Termin**: do kiedy? Wybierz datę w selektorze. Możesz ją wyczyścić, jeśli zadanie nie ma terminu.
6.  **Właściciel**: kto odpowiada za zadanie? Wybierz spośród członków zespołu projektu.
7.  **Planowanie i Gantt** (osobna sekcja):
    *   **Typ**: wybierz typ zadania: Zadanie, Kamień milowy, Spotkanie, Rozmowa, Umówione spotkanie, Termin ostateczny, Przypomnienie, Blok zadań, Zadanie sumaryczne, Zadanie produktowe, Zadanie przeglądu, Zadanie finansowe, Błąd, Funkcja. Wybranie **Kamienia milowego** ustawia koniec równy początkowi, a nakład pracy wynosi wtedy „0 min”.
    *   **Planowany początek**: kiedy zadanie ma się rozpocząć? Wybierz datę i godzinę.
    *   **Planowany koniec**: kiedy zadanie ma się zakończyć? Jeśli pole jest puste w chwili wyboru początku, zostaje automatycznie ustawione na początek + 1 dzień. Nie może być wcześniejsze niż początek.
    *   **Szacowany nakład pracy**: potrzebny czas w minutach. Ikona kalkulatora pojawia się, gdy nakład pracy jest **obliczany automatycznie na podstawie dat**: LibrePM liczy dni robocze (pon.–pt.) między początkiem a końcem (co najmniej 1) i mnoży je przez 8 godzin (480 min/dzień). Zawsze możesz wpisać wartość ręcznie. Od 480 minut wzwyż etykieta pokazuje odpowiednik w dniach (np. „≈ 5.0 dni”).
    *   **Iteracja** i **Wersja**: iteracja (zob. Backlog i iteracje, dalej) i wersja (Rozdział 7), do których należy zadanie. Zarchiwizowane wersje nie są proponowane.
    *   **Przypomnienie**: wybierz datę i godzinę; puste pole oznacza brak przypomnienia. O tej godzinie LibrePM pokaże jeden raz powiadomienie systemowe i komunikat w oknie oraz zachowa je wśród powiadomień dzwonka; po dostarczeniu pole znów jest puste. Przypomnienie trafia do osoby przypisanej albo, gdy zadanie nie jest przypisane, do właściciela projektu; jeśli LibrePM jest wtedy zamknięty, przypomnienie pojawi się przy następnym uruchomieniu.
8.  **Planowanie zaawansowane** (sekcja zwijana, kliknij jej tytuł, aby ją rozwinąć): **Faktyczny początek**, **Faktyczny koniec**, **Szac. godziny**, **Rzeczywiste godziny** oraz pola **Produkt** i **Interesariusz**, w których wpisujesz identyfikator powiązanego produktu lub interesariusza. Gdy dla zadania zarejestrowano czas (rozdział 20), **Rzeczywiste godziny** są jego sumą i nie można ich już wpisać. **Postęp (%)** mówi, na jakim etapie jest zadanie, od 0 do 100; przy szacunku pole pokazuje pozostałe godziny. Pokazuje go pasek na wykresie Gantta (rozdział 4); zadanie w stanie zakończonym liczy się jako 100%.
9.  **Kontekst finansowy** (sekcja zwijana): pole **Kontekst finansowania** do zapisania, skąd pochodzą środki (np. „Grant XYZ, pozycja budżetu 42”).
10. **Lista kontrolna**: podziel złożone zadanie na mniejsze kroki, do 1000 znaków na pozycję.
    *   *Przykład*: zadanie „Przygotować wydanie” → lista kontrolna: „Zaktualizować wersję”, „Napisać listę zmian”, „Przesłać kompilację”.
    *   Wpisz pozycję i naciśnij Enter (lub kliknij przycisk **+**), aby ją dodać.
    *   Odhaczaj pozycje w miarę postępów. Wskaźnik procentowy pokazuje postęp (np. „Ukończono 67%”).
    *   Kliknij przycisk **X**, aby usunąć pozycję.
11. **Tagi**: dodawaj etykiety, aby kategoryzować zadania.
    *   Wpisz nazwę tagu i naciśnij Enter (lub kliknij **+**), aby go dodać.
    *   Tagi są wyświetlane jako plakietki. Kliknij **X** na tagu, aby go usunąć.
    *   Przydatne do grupowania zadań według tematu (np. „frontend”, „pilne”, „design”).
W udostępnionym zadaniu możesz zachować lub usunąć istniejące tagi; nie usuwa to tagów z profilu ich autora. Nowe tagi należą do Twojego profilu.

12. **Notatki Markdown (osobiste)**: edytor tekstu do formatowanych notatek ze stylami, linkami i kodem. Włącz przełącznik **Podgląd**, aby zobaczyć, jak notatka będzie wyglądać.
13. **Relacje** (tylko istniejące zadania): powiąż zadanie z innym zadaniem tego samego projektu.
    *   **Powiązane z**: oba zadania dotyczą tego samego tematu; relacja jest widoczna w obu.
    *   **Duplikuje**: to zadanie powtarza inne; drugie zadanie pokazuje je jako **Zduplikowane przez**.
    *   Wybierz typ i zadanie, a następnie kliknij **Dodaj relację**. **X** obok relacji ją usuwa. Tej samej relacji nie można dodać dwa razy.
    *   Podzadania i blokady mają własne pola: relacje nie zmieniają harmonogramu.
14. **Załączniki**: przeciągnij pliki (przeciągnij i upuść) bezpośrednio na obszar przesyłania lub kliknij, aby je wybrać.
    *   **Nowe zadanie**: pliki są przesyłane podczas zapisywania zadania.
    *   **Istniejące zadanie**: sekcja **Załączniki** wyświetla pliki, które już się w niej znajdują, z rozmiarem, osobą przesyłającą i datą. Kliknij **Prześlij plik** (lub upuść pliki na sekcję), aby przesłać je od razu, bez zapisywania zadania.
    *   Kliknij ikonę **Pobierz**, aby otworzyć lub zapisać plik. Działa to także w przypadku plików przesłanych przez współpracownika z innego komputera: zawartość przemieszcza się razem z bazą danych (rozdział 21).
    *   Ikonę kosza widzi tylko **osoba, która przesłała plik**: po potwierdzeniu **„Usunąć dla wszystkich?”** plik znika dla wszystkich członków projektu.
    *   Maksymalnie **50 MB** na plik. Akceptowane formaty: obrazy (png, jpg, jpeg, webp, gif), pdf, tekst (txt, md, json, csv), dokumenty Office i OpenDocument (doc, docx, xls, xlsx, ppt, pptx, odt, ods, odp, rtf) oraz zip.
    *   Załącznikami projektu (niezwiązanymi z zadaniem) zarządza się w sekcji **Pliki projektu** na Pulpicie.

W panelu Załączniki istniejącego zadania plik, którego nie udało się przesłać, pozostaje w kolejce z przyciskiem **Ponów**. Jeśli plik zostanie trwale odrzucony, **Odrzuć przesyłanie** usuwa lokalną próbę i pozwala zapisać pozostałe zmiany w zadaniu. Nie usuwa to pliku, który serwer już otrzymał; lista zostaje ponownie wczytana, aby go pokazać.

#### Karta 2: Notatki i dyskusja (tylko istniejące zadania)
**Interfejs czatu** wbudowany w zadanie do komunikacji z zespołem. Każda wiadomość jest **notatką dołączoną do zadania**, więc znajdziesz ją także na stronie Notatki (rozdział 5):
*   U góry sekcja **Powiązane notatki** wyświetla notatki odwołujące się do tego zadania; kliknięcie notatki otwiera ją na stronie Notatki.
*   Twoje wiadomości są wyświetlane po prawej (na niebiesko), wiadomości innych członków po lewej (na szaro) z ich inicjałami.
*   Każda wiadomość pokazuje autora, datę i godzinę oraz treść.
*   Pisz w polu **„Napisz notatkę...”** i naciśnij Enter lub przycisk wysyłania.
*   Przy **Twoich** wiadomościach znajdziesz ołówek (otwiera notatkę na stronie Notatki do edycji) i kosz (usuwanie z potwierdzeniem). Wiadomości innych osób są tylko do odczytu.
*   Pozostali członkowie projektu otrzymują powiadomienie o nowej notatce.

> **Uwaga:** ta dyskusja dotyczy jednego zadania. Do ogólnego czatu projektu używaj strony **Wiadomości** (rozdział 19).

#### Karta 3: Historia (tylko istniejące zadania)
Pokazuje **aktywność** zadania, od najnowszej: utworzenie, zmiany tytułu, typu, statusu, priorytetu, osoby przypisanej, dat, szacowanego nakładu pracy i zadania nadrzędnego (ze starą i nową wartością), edycje opisu, dodane notatki oraz dodane lub usunięte relacje i blokady. Każdy wpis informuje, kto i kiedy go dokonał. Jeśli nie ma jeszcze żadnej aktywności, zobaczysz komunikat *„Brak historii”*.

### Zapisywanie zadania

Kliknij **Utwórz zadanie** lub **Aktualizuj**. Podczas zapisywania elementy sterujące pozostają nieaktywne. Edytor zamyka się po potwierdzeniu zadania, listy kontrolnej i żądanych plików.

Jeśli któryś krok się nie powiedzie, edytor pozostaje otwarty z komunikatem o błędzie i Twoim szkicem. Usuń problem i spróbuj ponownie w tym samym edytorze: potwierdzone wyniki zostają zachowane, bez tworzenia duplikatów zadań, pozycji listy kontrolnej ani załączników. Te kroki są osobnymi operacjami: zadanie może już istnieć, podczas gdy plik nadal czeka na przesłanie. Celowe zamknięcie edytora odrzuca niezapisane zmiany i oczekujące pliki; potwierdzone elementy pozostają zapisane.

Tagi i pozycje listy kontrolnej zostają zachowane po ponownym otwarciu. Daty zachowują wybrany lokalny dzień i godzinę. Pola opcjonalne można wyczyścić; jeśli uniemożliwiają to ograniczenia harmonogramu, komunikat o błędzie pozwala poprawić powiązane pola. Otwarcie zadania z wykresu Gantta wczytuje pełny rekord: daty wywnioskowane wyłącznie w celu narysowania paska nie stają się datami planowanymi.

**Zamknij** odrzuca niezapisane zmiany. **Poproś o przegląd**, dostępne dla istniejących zadań, powiadamia wybranego członka zespołu.

---

## Planer: porządek i precyzja

Przejdź do strony **„Planer”** (lub w Szczegółach projektu kliknij **„Przejdź do planera”**).

Widok **Planer** jest idealny do planowania i porządkowania pracy.

### Elementy sterujące w nagłówku
*   **Selektor projektu**: lista rozwijana do przełączania między projektami. Wybranie pozycji **„Wybierz projekt...”** przenosi na stronę Projekty.
*   **Wyszukiwanie** (**„Szukaj...”**): filtruje zadania, wyszukując tekst w tytule lub opisie.
*   **+ Zadanie**: niebieski przycisk tworzenia nowego zadania (nieaktywny, jeśli nie wybrano projektu).

### Lista zadań
Tutaj widzisz zadania jedno pod drugim, każde z następującymi elementami:

*   **Uchwyt przeciągania** (⋮⋮): chwyć wiersz, aby **zmienić kolejność zadań**, przeciągając je w górę lub w dół. LibrePM automatycznie zapisuje nową kolejność.
*   **Pole wyboru**: kliknij pole, aby przełączyć zadanie między statusami Gotowe i Do zrobienia. Ukończone zadania są przekreślone i szare.
*   **Tytuł**: kliknij go, aby otworzyć pełny edytor zadań.
*   **Wskaźniki wizualne**:
    *    **Plakietka zaległości**: jeśli termin minął, a zadanie nie ma statusu Gotowe, pojawia się czerwona plakietka „PO TERMINIE”, a wiersz otrzymuje czerwoną krawędź.
    *    **Plakietka priorytetu**: kolorowa plakietka z nazwą priorytetu.
    *    **Termin**: data wykonania z ikoną kalendarza.
    *    **Właściciel** i  **Osoba przypisana**: kto odpowiada za zadanie.
    *    **Postęp listy kontrolnej**: ile pozycji podrzędnych ukończono (np. „3/5”).

### Szybkie działania
*   **Przycisk notatek**: przycisk przy każdym zadaniu, który przenosi bezpośrednio na stronę Notatki przefiltrowaną według tego zadania, bez otwierania pełnego edytora.
*   **Menu z trzema kropkami** (⋮):
    *   **Oznacz jako ukończone** / **Otwórz ponownie**: zmienia status zadania.
    *   **Usuń zadanie**: usuwa zadanie (z potwierdzeniem).

### Stan pusty
Jeśli nie ma żadnych zadań, zobaczysz komunikat: *Nie znaleziono zadań. Kliknij „+ Zadanie”, aby utworzyć zadanie.*

### Widok tabeli
Przycisk **Tabela**, obok przycisku **Lista** u góry, pokazuje zadania projektu w tabeli. LibrePM zapamiętuje ten wybór na tym komputerze dla twojego profilu.

*   **Kolumny i sortowanie**: kliknij nagłówek kolumny, aby sortować rosnąco, i kliknij ponownie, aby sortować malejąco. Priorytety są sortowane według poziomu, a puste wartości zostają na końcu. Za pomocą **Kolumny** wybierasz, które kolumny są widoczne; tytuł jest zawsze widoczny.
*   **Filtry**: **Tekst** przeszukuje tytuł i opis; **Typ**, **Status**, **Priorytet** i **Osoba przypisana** pokazują tylko wybraną wartość (**Dowolny** je wyłącza); **Tylko po terminie** pokazuje zadania, których termin minął i które nie są ukończone. Nad tabelą widać liczbę wyświetlanych zadań i aktywne filtry: kliknij filtr, aby go usunąć, albo użyj **Wyczyść filtry**.
*   **Grupuj według**: zbiera zadania według statusu, typu, priorytetu lub osoby przypisanej, z liczbą zadań w każdej grupie.
*   **Zapisane widoki**: **Zapisz jako widok** zachowuje filtry, sortowanie, grupowanie i kolumny pod nazwą. Widoki są prywatne, należą do projektu, w którym je zapisano, i otwiera się je ponownie z menu widoków; **Usuń widok** usuwa widok po potwierdzeniu.
*   **Szczegóły**: kliknij tytuł zadania, aby otworzyć je po prawej stronie tabeli. Tam zmienisz status i priorytet bez opuszczania tabeli albo otworzysz pełny edytor przyciskiem **Otwórz edytor**.
*   **Szerokość**: przeciągnij linię między tabelą a szczegółami, aby zmienić proporcje. Z klawiatury ustaw fokus na linii i użyj strzałek w lewo i w prawo, Home lub End. LibrePM zapamiętuje szerokość. W wąskich oknach szczegóły pojawiają się pod tabelą.

Przykład: aby śledzić opóźnione kamienie milowe, wybierz **Typ** → **Kamień milowy**, włącz **Tylko po terminie** i zapisz wynik jako widok o nazwie „Opóźnione kamienie milowe”.

---

## Tablica Kanban: przepływ pracy

Otwórz **Kanban**, aby zobaczyć zadania pogrupowane według statusu.

### 1. Dynamiczne kolumny
Kolumny są wczytywane ze statusów systemowych: **Do zrobienia**, **W toku**, **Do przeglądu**, **Gotowe**, **Zablokowane** i **Anulowane**. Nagłówek każdej kolumny pokazuje:
*   **Ikonę statusu** i **nazwę** na kolorowym tle.
*   **Plakietkę z liczbą** zadań w danej kolumnie.

### 2. Inteligentne przeciąganie i upuszczanie
*   **Chwyć i przenieś**: kliknij kartę, przytrzymaj ją i przeciągnij do innej kolumny.
*   Zwolnij przycisk myszy. Status zadania zmienia się **automatycznie i natychmiast** (komunikat potwierdza „Przeniesiono zadanie do...”).
*   Przeciągana karta lekko się przechyla i rzuca cień.
*   Przerywana niebieska krawędź wyróżnia kolumnę docelową.

Status zmienia się bezpośrednio na tablicy, bez otwierania edytora.

### 3. Rozbudowana karta
Każda karta udostępnia następujące działania i szczegóły:
*   **Kolorowa krawędź**: lewa strona karty ma kolor **Priorytetu** (czerwony Krytyczny, pomarańczowy Wysoki, niebieski Średni, szary Niski).
*   **Tytuł**: wyróżniona nazwa zadania.
*   **Opis**: skrócony (2 wiersze) podgląd opisu zadania.
*   **Plakietka priorytetu**: kolorowa etykieta z nazwą priorytetu.
*   **Plakietka listy kontrolnej**: postęp podzadań na pierwszy rzut oka (np. `2/4`).
*   **Termin**: dzień i miesiąc terminu. Jeśli minął, zmienia kolor na **czerwony** i ma ikonę ostrzeżenia.
*   **Licznik czasu**:
    *   Każda karta ma przycisk **Start (▶)** („Uruchom licznik czasu”). Kliknij go, aby uruchomić licznik dla tego zadania: to ten sam jedyny licznik co na stronie **Ewidencja czasu** (rozdział 20) i działa dalej po zmianie strony. Przycisk widzą osoby, które mogą rejestrować czas w projekcie.
    *   **Automatyzacja**: gdy uruchomisz licznik, zadanie, które nie ma jeszcze statusu „W toku”, samo do niego przechodzi, jeśli możesz edytować zadania, a jego przepływ pracy na to pozwala.
    *   Prawa krawędź karty zadania z działającym licznikiem zmienia kolor na **zielony**, a jej przycisk zmienia się w **Stop (■)** („Zatrzymaj licznik czasu”). Górny pasek pokazuje działający licznik na każdej stronie. Naraz działa tylko jeden licznik: jeśli działa dla innego zadania, LibrePM poprosi, by najpierw go zatrzymać.
    *   Kliknięcie **Stop (■)** otwiera okno, w którym decydujesz, czy zapisać czas, z minutami, dniem i rodzajem pracy, czy go odrzucić. Bez twojej decyzji nic nie zostaje zapisane.
    *   Zapisany czas dolicza się do Rzeczywistych godzin zadania i zasila mapę cieplną czasu w Analityce (rozdział 11).
*   **Szybkie menu** (⋮): trzy kropki w prawym górnym rogu oferują **Edytuj** (otwiera edytor) i **Usuń** (z potwierdzeniem).

### 4. Filtry i elementy sterujące
*   **Selektor projektu**: zmienia projekt wyświetlany na tablicy.
*   **„Szukaj zadań...”**: natychmiast filtruje tablicę według tytułu.
*   **+ Zadanie**: tworzy nowe zadanie.
*   **Odśwież**: ponownie wczytuje z serwera zadania i działające liczniki.

### 5. Kolumny, wiersze i iteracja
Nad tablicą znajdują się opcje tablicy:
*   **Kolumny**: grupuje karty według **Statusu** (domyślnie), **Osoby przypisanej**, **Priorytetu**, **Iteracji** lub **Typu**. Przeciągnięcie karty do innej kolumny zmienia to pole zadania: na przykład przy kolumnach według osoby przypisanej karta trafia do osoby z kolumny docelowej. Do wyboru jest też **Wersja**: każda kolumna to wersja projektu, a do tego **Bez wersji**; zarchiwizowane wersje nie są już proponowane. W Kanbanie kolumna zarchiwizowanej wersji nadal pokazuje swoje zadania, ale nie przyjmuje nowych.
*   **Wiersze**: dzieli tablicę na wiersze według osoby przypisanej, priorytetu lub typu. Upuszczenie karty w innym wierszu zmienia również to pole.
*   **Iteracja**: pokazuje wszystkie zadania, tylko zadania aktywnej iteracji, tylko backlog albo jedną iterację.

Tablica odczytuje zadania projektu i nie przechowuje kopii: to, co tu przesuwasz, jest tym samym zadaniem, które widzisz w Planerze i na wykresie Gantta. Zamiast przeciągać, możesz użyć menu **⋮ → Przenieś do**.

Jeśli dla typu zadania ustawiono przepływ pracy (Rozdział 13), tablica proponuje tylko dozwolone statusy; przeciągnięcie do niedozwolonego statusu zostaje odrzucone z ostrzeżeniem.

### 6. Limity WIP
Przy kolumnach według statusu przycisk **Limity WIP** otwiera pola, w których podajesz największą liczbę zadań, jaką chcesz mieć jednocześnie w każdym statusie (puste = bez limitu), a potem **Zapisz limity**.
*   Nagłówek pokazuje liczbę i limit, na przykład `3 / 2`.
*   Kolumna na granicy limitu ma żółtą ramkę; ponad limitem ma czerwoną ramkę i napis **Ponad limitem WIP**.
*   Limit jest ostrzeżeniem: żadne przeniesienie nie jest blokowane.

## Backlog i iteracje

Przycisk **Backlog i iteracje**, obok **Tablica**, otwiera planowanie w krótkich okresach pracy.

### Backlog
Po prawej stronie jest **backlog**: otwarte zadania, które nie należą do żadnej iteracji. Menu **Dodaj do iteracji…** w każdym wierszu przenosi zadanie do otwartej iteracji.

### Tworzenie iteracji
**Nowa iteracja** prosi o **Nazwę**, **Cel**, **Początek**, **Koniec** i **Pojemność w godzinach** (czas, który zespół może łącznie poświęcić). Po **Utwórz iterację** karta pokazuje:
*   szacowane zaplanowane godziny w stosunku do pojemności, z paskiem; gdy pracy jest więcej niż pojemności, pojawia się **Więcej pracy niż pojemności**;
*   ile zadań jest ukończonych z całości;
*   listę zadań, każde z przyciskiem, który odsyła je do backlogu.

Edytor zadania ma także pola **Iteracja** i **Wersja**, w części dotyczącej planowania.

### Rozpoczęcie i zamknięcie
*   **Rozpocznij iterację** czyni ją aktywną. Projekt ma jednocześnie tylko jedną aktywną iterację.
*   **Zamknij iterację** prosi o potwierdzenie, odsyła nieukończone zadania do backlogu i zachowuje podsumowanie: zadania zaplanowane, ukończone, odesłane do backlogu i ukończone godziny. Podsumowanie zawiera tylko sumy, nigdy danych o poszczególnych osobach.
*   Zamknięte iteracje pozostają w **Zamknięte iteracje**, z podsumowaniem; nie przyjmują nowych zadań.
*   W polu **Retrospektywa** zapisujesz, co poszło dobrze i co zmienić, a potem **Zapisz retrospektywę**.

Osoby, które mogą tylko czytać projekt, widzą backlog, iteracje i limity bez przycisków do ich zmiany.

---

## Lista kontrolna

Użyj listy kontrolnej, aby podzielić zadanie, na przykład „Przygotować wydanie”, na sprawdzalne kroki.

1. Otwórz zadanie w Planerze lub wybierz **Edytuj** na jego karcie Kanban.
2. W sekcji Lista kontrolna dodaj klawiszem Enter pozycje „Zaktualizować listę zmian” i „Sprawdzić artefakty”.
3. Wybierz **Aktualizuj**, aby zapisać.
4. Przy kolejnej edycji zaznacz ukończone kroki i zapisz. Gdy cała praca zostanie wykonana, przenieś zadanie do statusu Gotowe.

---

## Kolejność pracy

1.  **Zapisuj napływające zadania**: w ciągu dnia wrzucaj każdy pomysł do **Skrzynki odbiorczej**; przenieś go do projektu, gdy znajdziesz czas.
2.  **Rozpocznij dzień**: otwórz Kanban i spójrz na kolumnę „W toku”.
3.  **Skup się**: kliknij „Start” przy najważniejszym zadaniu. Licznik się uruchamia, a status się aktualizuje.
4.  **Realizacja**: pracuj. Jeśli potrzebujesz informacji, otwórz zadanie i sprawdź Załączniki lub Listę kontrolną.
5.  **Zakończenie**: gdy skończysz, przeciągnij kartę do kolumny „Gotowe”. Zatrzymaj licznik, jeśli jeszcze tego nie zrobiłeś.
6.  **Przegląd**: na koniec dnia spójrz na kolumnę „Gotowe”, aby przejrzeć wykonaną pracę.

---

## Następny rozdział

Zobacz rozdział 4: **Planowanie i wykres Gantta**.
