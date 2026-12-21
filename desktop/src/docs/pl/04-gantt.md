# Rozdział 4: Planowanie i wykres Gantta

Wykres **Gantta** przedstawia zadania projektu, ich daty i zależności na osi czasu.

---

## Czym jest wykres Gantta?

Wykres pokazuje daty u góry, a zadania na osi pionowej.
Każde zadanie jest kolorowym paskiem od daty początku do daty końca.

Im dłuższy pasek, tym więcej czasu zajmuje zadanie.

Przejdź do strony **„Gantt”** na pasku bocznym: wykres pokazuje zadania **bieżącego projektu**, który możesz zmienić za pomocą selektora u góry.

### Skąd pochodzą daty?
Paski wykorzystują **Planowany początek** i **Planowany koniec** zadania (sekcja „Planowanie i Gantt” w edytorze zadań, rozdział 3). Jeśli zadanie ich nie ma, LibrePM je szacuje, aby mimo to móc je narysować:
*   **Początek**: termin minus szacowany czas trwania (nakład pracy), dzień przed terminem albo data utworzenia.
*   **Koniec**: termin, początek + nakład pracy albo początek + 1 dzień.

Te szacunki służą wyłącznie do wyświetlania: aby planować precyzyjnie, ustaw daty w edytorze.

---

## Zależności

W złożonym projekcie nie da się zrobić wszystkiego naraz.
Przykład: „Najpierw muszę kupić farbę (zadanie A), potem mogę pomalować ścianę (zadanie B)”.


Zależność oznacza: **„Zadanie B zależy od zadania A”**.
Na wykresie Gantta jest przedstawiana jako **strzałka** łącząca A z B.

Silnik planowania obsługuje cztery typy zależności:
*   **FS (koniec-początek)**: najczęstszy. B zaczyna się po zakończeniu A.
*   **SS (początek-początek)**: B zaczyna się, gdy zaczyna się A.
*   **FF (koniec-koniec)**: B kończy się, gdy kończy się A.
*   **SF (początek-koniec)**: B kończy się, gdy zaczyna się A.

### Skąd się biorą?
Zależnościami zadania zarządzasz w edytorze zadań, w polu **Poprzedniki** sekcji „Planowanie i Gantt” (widocznym dla zadań już zapisanych):
1.  Wybierz **Poprzednik**, czyli zadanie, które musi być wcześniej.
2.  Wybierz **Rodzaj powiązania**: Koniec-początek, Początek-początek, Koniec-koniec lub Początek-koniec.
3.  W razie potrzeby wpisz **Opóźnienie w dniach roboczych** (liczba ujemna sprawia, że zadania się nakładają).
4.  Kliknij **Dodaj poprzednik**. X obok poprzednika usuwa go.

Powiązanie, przy którym dwa zadania czekałyby na siebie nawzajem (A po B i B po A, także przez inne zadania), zostaje odrzucone z komunikatem. Zależności powstają też, gdy zakładasz projekt z **szablonu z galerii** (rozdział 10), który je zawiera.

### Co się dzieje, gdy zadanie się zmienia?
Każde zadanie ma **Tryb planowania** w sekcji „Planowanie i Gantt” edytora zadań:
*   **Automatyczny** (domyślny): gdy poprzednik przesunie się poza początek zadania, zadanie zostaje przesunięte na **pierwszy dozwolony dzień roboczy**, z pominięciem weekendów i świąt kalendarza pracy, i zachowuje swoją długość w dniach roboczych. Zadanie nigdy nie jest cofane: jeśli poprzednik przesunie się wcześniej, zostaje na miejscu.
*   **Ręczny**: zadanie zachowuje ustawione przez ciebie daty, nawet gdy poprzednik się przesunie.

Jeśli zadanie ma początek i szacowany nakład pracy, ale nie ma końca, planowany koniec wylicza się z nakładu pracy, licząc tylko czas pracy. Kamienie milowe mają zerowy czas trwania (koniec = początek).

---

## Kamienie milowe

**Kamienie milowe** oznaczają punkty kontrolne projektu.
Nie są czynnościami do wykonania (trwają zero minut), lecz **ważnymi celami**.
Przykład: „Przekazanie projektu”, „Akceptacja klienta”, „Uruchomienie witryny”.

Na wykresie Gantta kamienie milowe są wyróżnione kolorem **pomarańczowym** (w legendzie oznaczają je romby).
Pomagają od razu dostrzec kluczowe daty.

### Jak je utworzyć?
W edytorze zadań w polu **„Typ”** wybierz **„Kamień milowy”**.
Planowany koniec automatycznie zrównuje się z początkiem, a nakład pracy wynosi „0 min”.

---

## Poruszanie się w czasie

### Tryby widoku
W prawym górnym rogu znajdują się trzy **przyciski widoku** do zmiany skali czasu:
*   **Dzień**: każdy pojedynczy dzień, idealny do planowania krótkoterminowego.
*   **Tydzień**: projekt w podziale na tygodnie; jest to widok domyślny.
*   **Miesiąc**: szeroka perspektywa, idealna dla projektów długoterminowych.

Wybrany tryb jest wyróżniony pogrubieniem.

Pływający przycisk **„Dzisiaj”** w rogu wykresu przywraca widok do dzisiejszej daty (wykres Gantta również wyśrodkowuje się na dzisiejszym dniu po otwarciu).

### Funkcje interaktywne
*   **Przeciągnięcie paska** przesuwa zadanie w czasie; uchwyty na końcach paska (widoczne po najechaniu) zmieniają jego początek lub koniec. Po puszczeniu LibrePM zapisuje nowe daty, zachowując godzinę, którą zadanie miało, i ponownie wczytuje wykres: zadania automatyczne, które po nim następują, przesuwają się. Jeśli zapis się nie uda, pojawia się komunikat, a pasek wraca na miejsce. Zadań sumarycznych nie można przeciągać: ich daty wynikają z podzadań.
*   **Kliknięcie** pokazuje podsumowanie (tytuł, ewentualne oznaczenie ścieżki krytycznej, typ, początek, koniec, postęp, status, a po wybraniu planu bazowego także zatwierdzone daty i odchylenie).
*   **Dwukrotne kliknięcie** otwiera edytor zadań, w którym zmienisz szczegóły, daty, nakład pracy, tryb planowania i poprzedniki. Po zamknięciu wykres się odświeża.
*   **Postęp**: procent ustawiony w edytorze zadania (**Postęp (%)**, rozdział 3) albo przez przeciągnięcie małego uchwytu na końcu kolorowej części paska; zmiana zapisuje się od razu. Dopóki zadanie nie ma ustawionego postępu, wykres szacuje go z listy kontrolnej, a w przeciwnym razie ze stosunku nakładu rzeczywistego do szacowanego. Zadania w statusie ukończonym zawsze liczą się jako 100%.

Osoby, które mogą tylko czytać projekt, widzą wykres z informacją o trybie tylko do odczytu: paski się nie przesuwają, a przyciski dodawania zadań się nie pojawiają.

### Przyciski paska narzędzi
*   **Selektor projektu** i **+ Zadanie** w nagłówku strony.
*   **Porównaj z planem bazowym**: wybiera plan bazowy projektu, który pojawi się pod paskami (zob. niżej).
*   **Dzień**, **Tydzień**, **Miesiąc**: skala czasu.
*   **PNG** i **PDF**: eksportują wykres (zob. niżej).
*   **Odśwież**: ponownie wczytuje z serwera wszystkie dane wykresu Gantta.
*   **+ Dodaj zadanie**: tworzy nowe zadanie bezpośrednio z widoku Gantta (otwiera edytor zadań).

Jeśli projekt nie ma zadań, zobaczysz komunikat zachęcający do dodania zadań z datami początku i końca.

---

## Legenda

Gdy projekt ma zadania, obok tytułu „| Timeline” pojawia się **legenda**:
*    **Krytyczny** (czerwony): zadania na ścieżce krytycznej.
*    **Kamień milowy** (pomarańczowy): punkty kontrolne o zerowym czasie trwania.
*    **Zadanie** (niebieski): zwykłe zadania.
*    **Dzień wolny od pracy** (zacienione kolumny w widokach Dzień i Tydzień): weekendy i święta kalendarza pracy.
*    **Plan bazowy** (cienka linia pod paskiem): zatwierdzone daty, gdy wybierzesz plan bazowy.

**Zadania sumaryczne** (typ „Zadanie sumaryczne”) są rysowane na **ciemnoszaro**.

---

## Porównanie z planem bazowym

**Plan bazowy** to zdjęcie zatwierdzonego planu, tworzone na stronie **Karta projektu** (rozdział 8, „Plany bazowe i odchylenia”). Na wykresie Gantta menu **Porównaj z planem bazowym** wybiera jeden z nich: pod każdym paskiem pojawia się cienka linia z zatwierdzonymi datami, a podsumowanie każdego zadania pokazuje daty planu bazowego i **odchylenie w dniach** jego końca (dodatnie, gdy zadanie kończy się później niż planowano). Wybierz **Bez planu bazowego**, aby go ukryć.

---

## Eksport wykresu

Przyciski **PNG** i **PDF** zapisują wykres tak, jak go widzisz, z wybranym widokiem i planem bazowym: PNG jako obraz, PDF jako jedną stronę A4 w poziomie. Nazwa pliku zawiera nazwę projektu i dzisiejszą datę. Eksport odbywa się na twoim komputerze: nic nie jest nigdzie wysyłane.

---

## Kody WBS

Gdy zadanie należy do struktury WBS (Work Breakdown Structure, struktury podziału prac), jego **kod WBS** (np. „1.1”, „1.2.3”) pojawia się przed tytułem na pasku i w podsumowaniu. Pomaga określić położenie każdego zadania w strukturze projektu.

> **Uwaga:** w obecnej wersji interfejs nie ma edytora struktury WBS: kody pojawiają się wyłącznie przy zadaniach, które mają już przypisany węzeł WBS. Jeśli żadne zadanie go nie ma, paski pokazują po prostu tytuł.

---

## Ścieżka krytyczna

Niektóre zadania są ważniejsze od innych, jeśli chodzi o terminowe zakończenie.
Jeśli opóźnisz „Zakup krzeseł”, być może nic się nie stanie.
Jeśli jednak opóźnisz „Budowę dachu”, opóźnisz cały dom!

Zadania, których nie można opóźnić bez opóźnienia całego projektu, tworzą **ścieżkę krytyczną**.
LibrePM oznacza je na wykresie Gantta kolorem **czerwonym** i wyświetla w podsumowaniu plakietkę **Ścieżka krytyczna**.

Ścieżka krytyczna jest obliczana automatycznie przez **silnik planowania** LibrePM algorytmem CPM (Critical Path Method, metoda ścieżki krytycznej), na podstawie planowanych dat i zależności między zadaniami.

---

## Następny rozdział

Zobacz rozdział 5: **Notatki, wskaźniki i zarządzanie danymi**.
