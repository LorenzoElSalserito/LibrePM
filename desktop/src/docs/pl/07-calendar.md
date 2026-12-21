# Rozdział 7: Kalendarz

Strona **Kalendarz** pokazuje zadania, kamienie milowe i wydania wersji w widokach dnia, tygodnia, miesiąca i agendy. Przycisk **Mapa drogowa** przełącza tę samą stronę na listę wersji, kamieni milowych i iteracji według miesięcy.

Nad kalendarzem wybierasz, które projekty widzisz:
*   **Ten projekt**: tylko bieżący projekt (domyślnie). Aby go zmienić, użyj wyboru w Planerze, Kanbanie lub na wykresie Gantta albo otwórz projekt ze strony Projekty.
*   **Wszystkie projekty**: wszystkie projekty, które możesz czytać. Każdy element zaczyna się od nazwy swojego projektu.

---

## Co pojawia się w Kalendarzu

Kalendarz odczytuje zadania tam, gdzie są, i nie tworzy kopii (zadania zarchiwizowane są pomijane).
*   Jeśli zadanie ma **planowany początek** i **planowany koniec**, pojawia się jako pasek obejmujący wszystkie dni od początku do końca.
*   Jeśli ma tylko **termin**, pojawia się jako element jednego dnia w tej dacie.
*   **Kamień milowy** (zadanie typu Kamień milowy) pojawia się w swoim dniu ze znakiem **◆** przed tytułem i pełną ramką.
*   **Wersja** pojawia się w planowanym dniu wydania albo w dniu, w którym została wydana, jako **Wersja** i jej nazwa, z przerywaną ramką.
*   Zadania bez planowanych dat i bez terminu się nie pojawiają.

Gdy w danym dniu jest zbyt wiele elementów, pojawia się link „+ N więcej”: kliknij go, aby zobaczyć wszystkie.

---

## Widoki kalendarza

Kalendarz oferuje cztery różne widoki:
*   **Miesiąc**: cały miesiąc w jednym spojrzeniu.
*   **Tydzień**: jeden tydzień z większą liczbą szczegółów dla każdego dnia.
*   **Dzień**: szczegółowy widok jednego dnia.
*   **Agenda**: prosta lista elementów uporządkowana chronologicznie.

Przełączaj widoki przyciskami na pasku narzędzi kalendarza. Na tym samym pasku znajdują się przyciski **Wstecz**, **Dzisiaj** i **Dalej** do poruszania się po wyświetlanym okresie.

---

## Nawigacja

Nagłówek u góry zapewnia precyzyjną kontrolę nad nawigacją:

*   **Selektor miesiąca**: lista rozwijana ze wszystkimi miesiącami (w Twoim języku). Wybierz dowolny miesiąc, aby od razu do niego przejść.
*   **Selektor roku**: lista rozwijana z latami (bieżący rok ± 10). Natychmiast przełączaj się między latami.
*   **Przycisk Dzisiaj**: kliknij, aby od razu wrócić do dzisiejszej daty.
*   **Przycisk Odśwież**: ponownie wczytuje zadania z serwera.

---

## Jak odróżnić elementy

Każdy element ma jasne tło i kolorowy pasek po lewej; **Legenda** w prawym panelu podsumowuje oznaczenia.
*   **Czerwony pasek**: zadania po terminie, wciąż otwarte. Zadanie z terminem na dziś nie jest jeszcze spóźnione; zadania **Zrobione** lub **Anulowane** nigdy nie są.
*   **Zielony pasek**: zadania **Zrobione**.
*   **Niebieski pasek**: zadania **W toku**.
*   **Szary pasek**: wszystkie pozostałe zadania.
*   **◆ i pełna ramka**: kamień milowy. **Przerywana ramka**: wydanie wersji.

Kolor nigdy nie jest jedynym oznaczeniem: symbol, ramka i tekst już mówią, czym jest element. Kliknięcie zadania pokazuje w panelu bocznym jego **status** i **priorytet**.

---

## Tworzenie zadania z Kalendarza

Kliknij dzień (lub zaznacz zakres) w kalendarzu, aby utworzyć nowe zadanie:

1. Otworzy się **edytor zadań** („Nowe zadanie”, zobacz rozdział 3) z już wypełnionymi datami: **Planowany początek** w klikniętym dniu, **Planowany koniec** i **Termin** w dniu następnym.
2. Wpisz co najmniej **Tytuł**. Jeśli chcesz, w polu **Typ** wybierz na przykład **Spotkanie**, **Rozmowa**, **Umówione spotkanie** lub **Blok zadań**.
3. Kliknij **„Utwórz zadanie”**.

Zadanie pojawi się w kalendarzu (a także w Planerze, na tablicy Kanban i na wykresie Gantta).

Przy **Wszystkich projektach** kliknięcie dnia nie tworzy zadania: pokaż tylko bieżący projekt, aby je dodać.

---

## Wyświetlanie szczegółów

Kliknij element w kalendarzu, aby zobaczyć jego **tytuł** i **datę** w **prawym panelu**.

Aby edytować zadanie, otwórz je z Planera lub z tablicy Kanban.

---

## Statystyki kalendarza

Prawy panel (**Kalendarz zadań**) pokazuje także sekcję **Statystyki**:
*   **Wydarzenia w kalendarzu**: ile zadań projektu pojawia się w kalendarzu.
*   **Zadania z terminem**: łączna liczba zadań z ustawionym terminem.
*   **Ten miesiąc**: ile zadań przypada na wyświetlany miesiąc (na podstawie planowanego początku lub, jeśli go brak, terminu).
*   **Po terminie**: ile zadań przekroczyło termin.

---

## Mapa drogowa i wersje

Przycisk **Mapa drogowa**, obok **Kalendarza**, pokazuje według miesięcy:
*   **wersje** z planowaną datą wydania (lub datą wydania) i liczbą ukończonych zadań;
*   **kamienie milowe** ze stanem **Otwarty** lub **Osiągnięty**;
*   **iteracje** z ich okresem (Rozdział 3).

Elementy bez daty są na końcu, pod **Bez daty**. Przy **Wszystkich projektach** mapa drogowa pokazuje też projekt każdego elementu.

### Wersje projektu
Przy **Tym projekcie** po prawej pojawia się panel **Wersje**. Wersja grupuje zadania, które ukażą się razem, na przykład ponowne otwarcie punktu obsługi albo wydanie strony internetowej.
*   **Nowa wersja** prosi o **Nazwę**, **Planowane wydanie** i **Opis**; **Utwórz wersję** dodaje ją jako **Zaplanowaną**.
*   **Edytuj** zmienia nazwę, planowane wydanie i opis, także po wydaniu; pole pozostawione puste zostaje wyczyszczone. Zarchiwizowanej wersji nie można już zmienić.
*   Zadania przypisujesz do wersji polem **Wersja** w edytorze zadania albo w Kanbanie z kolumnami według wersji (Rozdział 3).
*   **Wydaj** oznacza wersję jako **Wydaną** z dzisiejszą datą; **Archiwizuj** usuwa ją z wyborów edytora i Kanbanu, a zostaje ona na mapie drogowej i w zadaniach, które ją wskazują.
*   **Usuń** jest możliwe tylko dla wersji jeszcze zaplanowanej: jej zadania zostają, bez wersji.

Osoby, które mogą tylko czytać projekt, widzą mapę drogową i wersje bez przycisków do ich zmiany.

---

## Spotkania

Przycisk **Spotkania** obok **Mapa drogowa** zbiera spotkania robocze bieżącego projektu: po lewej spotkania **Nadchodzące** i **Minione**, po prawej wybrane spotkanie. Spotkania widać też w kalendarzu o ich godzinie, z pełną ramką; odwołane spotkanie pozostaje widoczne, przekreślone. Po kliknięciu spotkania prawy panel pokazuje, kiedy i gdzie się odbywa, oraz przycisk **Otwórz spotkanie**.

### Tworzenie spotkania lub serii
**Nowe spotkanie** prosi o **Tytuł**, **Data**, **Początek**, **Koniec** oraz **Miejsce lub link**. W polu **Powtarzaj** wybierz **Co tydzień**, **Co dwa tygodnie** lub **Co miesiąc**; w sekcji **Kończy się** podaj, po ilu spotkaniach (od 2 do 104) albo którego dnia, najpóźniej za dwa lata. Każde spotkanie serii jest osobnym spotkaniem, z własną agendą i notatkami. Seria miesięczna rozpoczęta 31. dnia wraca do 31. w miesiącach, które go mają.

W sekcji **Szczegóły** spotkania z serii wybierasz, czy zmiany i usunięcie dotyczą opcji **Tylko to spotkanie**, czy **To i następne z serii**: tytuł, miejsce, cel i przesunięcie w czasie obejmują też późniejsze spotkania, a status i notatki zawsze zostają przy tym jednym spotkaniu.

### Agenda, uczestnicy i notatki
*   **Agenda** składa się z sekcji (na przykład „Aktualności”) z punktami w kolejności; strzałki przesuwają sekcje i punkty. **Edytuj** otwiera pola punktu: **Planowane minuty**, **Prezentuje**, **Sekcja**, **Powiązane zadanie**, **Notatki przygotowawcze** i **Co powiedziano**. W prawym górnym rogu widać, ile minut przewiduje agenda w porównaniu z czasem spotkania, z ostrzeżeniem przy przekroczeniu.
*   **Uczestnicy** wymienia osoby z projektu (każdą raz) i gości wraz z obecnością: **Zaproszony**, **Obecny**, **Nieobecny** lub **Usprawiedliwiony**. Nikt nie dostaje zaproszeń ani wiadomości.
*   **Notatki ogólne** zawierają to, co powiedziano poza punktami agendy; zapisuje się je przyciskiem **Zapisz notatki**.

### Decyzje i działania
*   **Zapisz decyzję** wpisuje decyzję do rejestru decyzji w **Kontrola zmian** (rozdział 16), powiązaną ze spotkaniem i, jeśli chcesz, z punktem agendy. **Otwórz wniosek o zmianę** otwiera roboczy wniosek o zmianę z tym samym tytułem, decyzją jako opisem i uzasadnieniem.
*   Każde **działanie** jest zadaniem projektu: **Utwórz zadanie** tworzy je z osobą przypisaną i terminem, a śledzisz je w module Planer jak każde inne. Odłączenie działania od spotkania nie usuwa zadania.

Usunięcie spotkania usuwa jego agendę i notatki; decyzje zostają w rejestrze, a zadania w projekcie.

### Notatki w PDF
**Notatki ze spotkania (PDF)** pobiera notatki ze spotkania w języku interfejsu: kiedy i gdzie, uczestników, agendę z tym, co powiedziano, decyzje i działania. To notatki robocze projektu; do protokołów organów stowarzyszenia użyj przeznaczonego do tego narzędzia.

Osoby, które mogą tylko czytać projekt, widzą spotkania, agendy i notatki oraz pobierają PDF, bez poleceń do ich zmiany.

---

## Następny rozdział

Zobacz rozdział 8: **Karta projektu i pulpit kierownictwa**.
