# Rozdział 12: Import, eksport i integracje

Strona **Integracje**, zatytułowana **Integracje i dane**, służy do zarządzania kanałami kalendarza, repozytoriami kodu, importem, eksportem i profilami mapowania.

Przycisk **Odśwież** w nagłówku ponownie wczytuje profile mapowania.

---

## Kalendarz zewnętrzny (iCal)

LibrePM tworzy osobisty **kanał iCal** (standard ICS): link, który aplikacja kalendarza, na przykład Microsoft Outlook lub Kalendarz Apple, odczytuje, aby pokazać Twoje zadania i kamienie milowe Twoich projektów.

Karta **„Kalendarz zewnętrzny (iCal)”** jest ta sama co w **Ustawieniach** (Rozdział 13): to, co zmienisz tutaj, obowiązuje także tam.
*   Pole tylko do odczytu z linkiem i przycisk **Kopiuj**.
*   **Wygeneruj token ponownie**: po potwierdzeniu tworzy nowy link. Poprzedni link natychmiast przestaje działać i trzeba go zmienić w każdym kalendarzu, do którego go dodano.
*   **Wyłącz kanał**: po potwierdzeniu wyłącza kanał. Żaden link nie działa, dopóki nie wybierzesz **Włącz z nowym linkiem**.

---

## Webhooki wychodzące

Na karcie **Webhooki wychodzące** wybierasz program, który ma się dowiadywać, co dzieje się w twoich projektach: czat zespołu, arkusz, skrypt. Dla każdego miejsca docelowego podajesz nazwę, adres i zdarzenia: utworzono projekt, utworzono zadanie, zadanie ukończone, ukończono produkt, wysłano sprawozdanie z grantu. Wysyłane są tylko zdarzenia z projektów, które twój profil może czytać.

*   Adresy publiczne muszą używać `https://`. Adres na tym komputerze lub w sieci prywatnej jest przyjmowany tylko wtedy, gdy zaznaczysz **Zezwól na ten komputer i sieć prywatną**.
*   Po dodaniu miejsca docelowego LibrePM pokazuje **sekret podpisu** **tylko raz**: skopiuj go do programu odbierającego.
*   Każde żądanie zawiera nagłówek `X-LibrePM-Signature`: `sha256=`, a po nim HMAC-SHA256, obliczony sekretem, z wartości `X-LibrePM-Timestamp`, kropki i treści żądania. Program ponownie oblicza podpis i odrzuca żądania, które się nie zgadzają. Nagłówek `X-LibrePM-Event` mówi, o jakie zdarzenie chodzi.
*   Przesyłane są tylko kod, nazwa i stan projektu oraz zadania, nigdy opisy, osoby ani kwoty.
*   **Wyślij test** od razu sprawdza miejsce docelowe. W sekcji **Ostatnie dostarczenia** widzisz wynik każdej wysyłki: nieudana jest ponawiana sama, z oczekiwaniem od minuty do sześciu godzin, i zatrzymuje się po dziesięciu próbach. **Ponów teraz** wysyła ją od razu ponownie.

---

## Repozytoria kodu

Karta **Repozytoria kodu** łączy wybrany projekt z folderem Git na tym komputerze, repozytorium GitHub lub projektem GitLab. Potrzebne jest uprawnienie do zmiany projektu; kto czyta projekt, widzi listę i kod powiązany z zadaniami.

### Łączenie repozytorium

1. Naciśnij **Dodaj repozytorium** i wybierz **Folder lokalny**, **GitHub** lub **GitLab**.
2. Dla folderu lokalnego podaj ścieżkę albo naciśnij **Wybierz…**: LibrePM tylko go czyta, poleceniem `git` zainstalowanym na komputerze, i nigdy go nie zmienia. W instalacji serwerowej można łączyć tylko foldery dozwolone przez administratora.
3. Dla GitHub wpisz `właściciel/repozytorium`, dla GitLab adres instancji (https) i `grupa/projekt`. **Token dostępu** jest opcjonalny i potrzebny dla repozytoriów prywatnych: jest przechowywany w postaci zaszyfrowanej i nigdy nie jest ponownie pokazywany.

### Wymienianie zadania w kodzie

Każde zadanie ma numer w rejestrze. Wpisz `#12`, `LP#12` lub `LP-12` w opisie commita, w tytule lub opisie prośby o scalenie albo użyj gałęzi proponowanej przez LibrePM: karta **Rozwój** zadania pokazuje **nazwę gałęzi** (na przykład `lp-12-przygotowac-sale`) do skopiowania. **Analizuj** czyta najnowsze commity i gałęzie folderu lokalnego; **Aktualizuj** pyta GitHub lub GitLab o najnowsze prośby o scalenie. Każde nowe powiązanie pojawia się w **Historii** zadania.

### Podpisane webhooki

W instalacji osiągalnej dla GitHub lub GitLab możesz włączyć **Odbieraj webhooki**. LibrePM pokazuje tylko raz adres i sekret do skopiowania w ustawieniach webhooków repozytorium; każde wywołanie musi być podpisane tym sekretem, inaczej zostaje odrzucone. Jeśli sekret zginie, wygeneruj nowy podczas edycji repozytorium. Tokeny i sekrety wymagają systemowego pęku kluczy.

### Gdy prośba zostanie scalona

Gdy powiązana prośba o scalenie zostanie scalona, historia zadania to odnotowuje, a osoba prowadząca zadanie dostaje powiadomienie **Kod**: karta **Rozwój** proponuje **Oznacz jako ukończone**. Stan nigdy nie zmienia się sam.

## Eksportowanie danych

Karta **„Import / eksport danych”** ma dwie grupy przycisków. W aplikacji komputerowej każdy przycisk otwiera systemowe okno wyboru pliku; w trakcie operacji wyświetlany jest wskaźnik postępu, a po niej komunikat z wynikiem i ścieżką pliku.

### Obszar roboczy (JSON) → Eksportuj JSON
Przycisk **„Eksportuj JSON”** (niebieski) zapisuje plik `LibrePM-export-….json` zawierający **wszystkie projekty bieżącego profilu**, w tym zadania, podzadania, statusy, priorytety, daty, tagi i listy kontrolne. Działa zarówno z lokalną bazą danych, jak i ze **współdzieloną bazą danych** (MariaDB). Ten sam eksport jest dostępny w menu profilu jako **„Eksportuj dane (JSON)”**.

### Zadania projektu (CSV) → Eksportuj CSV (projekt)
Przycisk **„Eksportuj CSV (projekt)”** (szary, z ikoną arkusza kalkulacyjnego) eksportuje zadania **bieżącego projektu** do pliku CSV, który możesz otworzyć w programie Excel, LibreOffice lub Arkuszach Google.
*   Przycisk jest **nieaktywny**, gdy nie wybrano projektu.
*   Opisy wielowierszowe są ujmowane w cudzysłów, dzięki czemu plik można ponownie zaimportować bez strat.

---

## Importowanie danych

### Importuj JSON
Przycisk **„Importuj JSON”** otwiera plik utworzony za pomocą **„Eksportuj JSON”** i **dodaje** zawarte w nim projekty jako **nowe projekty** bieżącego profilu (z ich zadaniami, podzadaniami, tagami i listami kontrolnymi). Istniejące dane **nie są zmieniane ani usuwane**: dwukrotny import tego samego pliku tworzy dwie kopie. Jeśli plik jest nieprawidłowy, nic nie zostaje zaimportowane. Po zakończeniu strona wczytuje się ponownie, aby pokazać nowe projekty.
*   Tagi są wykorzystywane ponownie, jeśli masz już tag o tej samej nazwie. Jeśli nazwa jest już używana przez **inny profil**, tag nie zostaje zastosowany i pojawia się ostrzeżenie.
*   **Zaszyfrowanej kopii zapasowej** (`.enc.json`) nie można zaimportować w tym miejscu: użyj **„Importuj zaszyfrowaną kopię zapasową”** w Ustawieniach (rozdział 13).

### Importuj CSV (projekt)
Przycisk **„Importuj CSV (projekt)”** dodaje do **bieżącego projektu** zadania z pliku CSV, na przykład utworzonego za pomocą **„Eksportuj CSV (projekt)”**. Rozpoznawane kolumny: `title` (wymagana), `description`, `status`, `priority`, `deadline` (YYYY-MM-DD), `estimatedEffort`. Wiersze bez tytułu są pomijane i zgłaszane.

---

### Użytkownicy z arkusza ODS lub XLSX

Karta **Użytkownicy z arkusza kalkulacyjnego** tworzy za jednym razem profile członków stowarzyszenia lub grupy roboczej. ODS jest formatem głównym i otwiera się w LibreOffice; XLSX to alternatywa dla innych programów; przyjmowany jest też plik CSV z tymi samymi kolumnami. Przyciski **Importuj CSV** i **Importuj JSON** karty «Import / eksport danych» nie wczytują tego formatu użytkowników: użyj tej karty.

1. Pobierz **Szablon ODS** lub **Szablon XLSX**.
2. Wpisz w arkuszu **members** jedną osobę w wierszu, od trzeciego wiersza. Pierwszy wiersz zawiera nazwy techniczne, drugi czytelne etykiety, które nie są importowane. Arkusz **examples** zawiera fikcyjne przykłady i nigdy nie jest importowany; **instructions** zawiera instrukcje i słownik pól (na razie tylko po włosku).
3. **Prześlij wypełniony plik**: LibrePM odczytuje go bez zapisywania czegokolwiek i pokazuje każdy wiersz z jego problemami. Możesz poprawić wartości w tabeli, pominąć wiersz albo pokazać tylko wiersze do poprawy; po zmianie naciśnij **Sprawdź wiersze ponownie**.
4. Gdy wszystkie wiersze są poprawne, przycisk **Importuj** tworzy wszystkie profile razem. Jeśli w międzyczasie wiersz przestanie być poprawny, na przykład dlatego, że ktoś właśnie zajął nazwę użytkownika, nie powstaje żaden profil, a wiersze do poprawy zostają wskazane.

| username | displayName | email | active | accountType |
| --- | --- | --- | --- | --- |
| socio.demo01 | Przykładowy członek 01 | socio.01@example.org | SI | PLACEHOLDER |
| volontario.demo02 | Przykładowy wolontariusz 02 | | SI | PLACEHOLDER |

Przykłady są fikcyjne. `username` wymaga od 3 do 50 znaków bez spacji; `displayName` najwyżej 100; adres e-mail jest opcjonalny, najwyżej 100. `active` przyjmuje SI lub NO (puste oznacza SI). `PLACEHOLDER` tworzy zastępczy profil bez danych logowania, który można przypisać do zespołów; `UTENTE_DA_ATTIVARE` tworzy profil, który nie może się zalogować, dopóki nie zostanie aktywowany. Aktywacja nie jest jeszcze dostępna w aplikacji. W pliku nigdy nie umieszczaj haseł, tokenów ani kodów odzyskiwania. Nazwy użytkowników i adresy e-mail już używane są zgłaszane: import nie aktualizuje ani nie scala istniejących profili.

### Zadania z OpenProject lub Jira

Karta **Z OpenProject lub Jira** przenosi do wybranego projektu pakiety prac wyeksportowane z OpenProject lub zgłoszenia wyeksportowane z Jira, w formacie CSV lub XLSX. Źródło jest rozpoznawane po nagłówkach kolumn. Potrzebne jest uprawnienie do zmiany zadań projektu.

*   Przesłanie pliku to **próba bez zapisu**: dla każdego wiersza widzisz typ, stan, priorytet, daty, szacowane godziny, osobę przypisaną i zadanie nadrzędne, wraz z ostrzeżeniami (nieznany stan lub typ, nieprawidłowa data, osoba przypisana, która nie jest członkiem projektu, brakujące zadanie nadrzędne).
*   Wiersze bez tytułu lub z powtórzonym identyfikatorem są pomijane; zadania nadrzędne powstają przed podrzędnymi, a pętla między zadaniami nadrzędnymi zostaje przerwana.
*   **Importuj** tworzy wszystkie zadania razem; ponowne wysłanie tej samej prośby nie tworzy ich drugi raz.

### Strony wiki z Markdown

Karta **Strony wiki z Markdown** przenosi do wiki projektu jeden plik `.md` lub archiwum `.zip` z folderami i plikami Markdown. Potrzebne jest uprawnienie do zmiany wiedzy projektu.

*   Foldery stają się drzewem stron; `README.md` lub `index.md` folderu jest stroną folderu; pierwszy nagłówek `#` nadaje stronie nazwę.
*   Pliki, które nie są w formacie Markdown, pliki ukryte, pliki nie w UTF-8, pliki większe niż 1 MB i ścieżki wychodzące poza archiwum są pomijane i zgłaszane.
*   Również tutaj przesłanie pliku niczego nie zapisuje; **Importuj** tworzy wszystkie strony razem. Odnośniki między plikami Markdown pozostają bez zmian i nie są przepisywane.

### Pakiet obszaru roboczego

Karta **Pakiet obszaru roboczego** zapisuje wszystkie projekty profilu w pliku `LibrePM-workspace-….zip`, który zawiera dane (`workspace.json`) i listę kontrolną (`manifest.json`): format, wersję LibrePM, liczbę projektów i zadań oraz odcisk SHA-256 każdego pliku.

*   **Eksportuj pakiet** pobiera plik.
*   **Importuj pakiet** sprawdza go w całości, zanim cokolwiek zostanie zapisane. Jeśli brakuje listy kontrolnej, plik zmieniono po eksporcie, pliki dodano lub usunięto albo liczby się nie zgadzają, pakiet zostaje odrzucony i nic się nie zmienia. Jeśli jest poprawny, projekty są dodawane jako nowe, tak jak przy **Importuj JSON**. Ponowne wysłanie tej samej prośby, na przykład po przerwie w sieci, nie importuje pakietu drugi raz.

Na koniec LibrePM ponownie odczytuje to, co zapisał, i porównuje z plikiem; to samo porównanie następuje po **Importuj JSON**. Różnice pojawiają się w ramce opisanej poniżej.

### Prowadzone odzyskiwanie po imporcie (wyłącznie awaryjnie)

Prowadzone odzyskiwanie służy **wyłącznie awaryjnie**, gdy porównanie po imporcie znajdzie różnice między plikiem a zapisanymi danymi: na przykład nazwę skróconą, bo była dłuższa niż dozwolone, albo tag nieprzypisany, bo inny profil używa już tej nazwy. Plik pozostaje bez zmian. Sama zmiana między SQLite a MariaDB nie jest migracją i nie uruchamia tego odzyskiwania.

W ramce **Do sprawdzenia po imporcie** różnice pojawiają się **pojedynczo**:

1. LibrePM pokazuje wartość **w pliku** i wartość **zapisaną teraz**, a pole jest już wypełnione wartością z pliku.
2. Popraw wartość (licznik pokazuje limit znaków) i naciśnij **Potwierdź i sprawdź ponownie**. Poprawka zostaje zastosowana tylko wtedy, gdy nikt w międzyczasie nie zmienił wartości; potem LibrePM odczytuje ją ponownie, a różnica zamyka się tylko wtedy, gdy nowe sprawdzenie się powiedzie.
3. **Później** przechodzi do następnej różnicy i zostawia bieżącą otwartą: pominięcie jej nie oznacza rozwiązania. Otwarte różnice pozostają w ramce, także przy następnym otwarciu strony.

Żadne inne pole nie zostaje nadpisane. Jeśli projekt lub zadanie zostanie usunięte, różnica zamyka się sama. Inne przypadki odzyskiwania, takie jak użytkownik brakujący po migracji bazy danych, utracone członkostwo w projekcie lub adres e-mail zajęty już przez inny profil, nie są jeszcze dostępne.

---

## Profile mapowania importu

Ostatnia karta, **„Profile mapowania importu”**, wyświetla zapisane profile mapowania kolumn dla importów CSV, z **Nazwą**, **Typem encji** i datą utworzenia (**Utworzono**). Profil możesz usunąć ikoną kosza (po potwierdzeniu).

Jeśli nie ma profili, zobaczysz komunikat *„Brak zapisanych profili mapowania.”* Aplikacja nie oferuje obecnie możliwości tworzenia nowych profili na tej stronie.

---

## Dostępne także w Ustawieniach

Kanał kalendarza, eksport i import pliku bazy danych (.db) oraz **zaszyfrowana kopia zapasowa** (eksport i import) znajdują się w **Ustawienia → Kopia zapasowa i synchronizacja** (rozdział 13). Jeśli korzystasz ze **współdzielonej bazy danych** (MariaDB), zobacz rozdział 21.

---

## Następny rozdział

Zobacz rozdział 13: **Ustawienia i preferencje**.
