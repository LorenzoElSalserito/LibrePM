# Rozdział 21: Współdzielona baza danych i współpraca

Wersja komputerowa domyślnie korzysta z lokalnej bazy danych. Administrator może skonfigurować MariaDB, aby kilka komputerów mogło pracować nad tymi samymi projektami.

W tym rozdziale omawiamy dwa tryby pracy LibrePM i to, co się zmienia, gdy korzystasz ze **współdzielonej bazy danych**.

---

## Tryb lokalny (domyślny)

Domyślnie LibrePM przechowuje wszystko w bazie danych **SQLite** w folderze danych Twojego komputera (ścieżkę znajdziesz w menu profilu → **Otwórz folder danych**).
*   Działa bez internetu i bez serwera.
*   Kilka profili na tym samym komputerze korzysta z tej samej bazy danych: każdy loguje się własnym hasłem.
*   Inne komputery nie widzą Twoich danych: aby je przenieść, użyj eksportu bazy danych lub zaszyfrowanej kopii zapasowej (rozdział 13) albo eksportu i importu JSON (rozdział 12).

---

## Tryb współdzielony (MariaDB)

**Administrator** może połączyć LibrePM ze współdzieloną bazą danych **MariaDB**. Dzięki temu kilka instalacji komputerowych odczytuje i zapisuje te same dane: projekty, zadania, notatki, wiadomości, załączniki, powiadomienia i członków zespołów.

### Konfiguracja i administracja w wersji komputerowej

Otwórz **Ustawienia → Połączenie z bazą danych**, aby wybrać MariaDB, poprawić wszystkie pola połączenia, przetestować dostęp i zastosować połączenie z ponownym uruchomieniem lokalnego backendu. Jeśli uruchomienie się nie powiedzie, w oknie startowym pojawia się **Configura database**, które pozwala odzyskać dostęp przed zalogowaniem. Przy zwykłym uruchomieniu ten przycisk nie jest wyświetlany. **Rozdział 13** omawia hasła, TLS, inicjalizację i powrót do SQLite.

Administrator przygotowuje pustą bazę danych i użytkownika z wymaganymi uprawnieniami. Inicjalizacja z interfejsu wymaga potwierdzenia i tworzy wyłącznie schemat, bez kopiowania danych lokalnych. Każda instalacja łączy się z tą samą bazą danych za pomocą swoich ustawień połączenia. TLS serwera, reguły zapory, kopie zapasowe i odzyskiwanie pozostają w gestii administratora.

Przygotowanie bazy i import istniejącej bazy SQLite pozostają jawnymi operacjami administracyjnymi wykonywanymi z wiersza poleceń przy użyciu `LIBREPM_DB_*`, opisanymi w plikach projektu `README.md` i `deploy/README.md`. Przełączanie połączeń z interfejsu nigdy nie uruchamia tego importu.

---

## Co zmienia się dla Ciebie

Gdy Twój LibrePM jest połączony ze współdzieloną bazą danych:

### Profile
Ekran **„Wybierz profil”** (rozdział 1) pokazuje profile **wszystkich** osób zarejestrowanych we współdzielonej bazie danych. Każda osoba loguje się własnym hasłem. Unikaj automatycznego logowania na komputerach, z których korzysta kilka osób.

### Projekty i role
Widzisz projekty, których jesteś **członkiem**. Właściciel udostępnia je, dodając współpracowników na stronie **Zespół** (rozdział 6) z jedną z następujących ról:
*   **Właściciel** i **Administrator**: mogą w projekcie wszystko.
*   **Edytor**: może czytać i edytować.
*   **Obserwator**: może tylko czytać.

### Co LibrePM chroni, a czego nie
LibrePM sprawdza każde żądanie: kto je wysyła, jaką ma rolę w projekcie i czy element rzeczywiście należy do tego projektu.
*   Osoby, które nie są członkami, nie mogą niczego zobaczyć ani zmienić w projekcie: budżetów, kosztów, grantów, sponsorów, darczyńców, faz, przeglądów statusu, pakietów dowodów, raportów.
*   **Obserwator** może czytać, ale nie może wprowadzać zmian.
*   Do elementu innego projektu nie można dotrzeć za pośrednictwem projektu, którego jesteś członkiem.
*   Sponsorzy i darczyńcy należą do projektu, w którym ich zarejestrowano: nie pojawiają się w innych projektach.

Te kontrole zapobiegają pomyłkom i niezamierzonemu dostępowi z poziomu interfejsu. **Nie stanowią jednak bariery dla kogoś, kto ma dane logowania do bazy danych**: ma je każdy komputer połączony z MariaDB, a klient SQL może bezpośrednio odczytywać i zmieniać dane. Dlatego:
*   łącz ze współdzieloną bazą danych tylko zaufane komputery i osoby, tak jak w przypadku folderu sieciowego;
*   używaj użytkownika MariaDB przeznaczonego wyłącznie dla LibrePM, TLS i chronionej sieci (rozdział 13);
*   jeśli potrzebujesz ściślejszych granic między osobami, administrator może opublikować LibrePM jako serwer dostępny przez HTTPS, z uwierzytelnionym dostępem (`deploy/README.md`): dane logowania do bazy danych pozostają wtedy wyłącznie na serwerze.

### Wspólne notatki
Notatki dołączone do **projektu** lub **zadania** (rozdział 5) są widoczne dla wszystkich członków projektu:
*   Wszyscy członkowie (Właściciel, Edytor, Obserwator…) mogą **czytać** notatki pozostałych osób.
*   Każdy członek, **także Obserwatorzy**, może również **pisać** notatki do zadań i projektów: w przeciwieństwie do Wiadomości notatki nie podlegają ograniczeniu roli tylko do odczytu.
*   Tylko **autor** może edytować lub usunąć własną notatkę; dla wszystkich pozostałych jest ona tylko do odczytu.
*   Sekcja **Powiązane notatki** zadania pokazuje tylko notatki z projektów, których jesteś członkiem, a tylko autor notatki może powiązać ją z innymi elementami.
*   Notatki do zadania lub projektu są wyświetlane w kolejności chronologicznej, nawet gdy dwóch współpracowników pisze w tej samej chwili.
*   Gdy ktoś utworzy notatkę, pozostali członkowie otrzymują w dzwonku powiadomienie **„Nowy komentarz”**.
*   Na stronie Notatki zakresy **Wszystkie / Skrzynka odbiorcza / Wysłano** pomagają oddzielić otrzymane notatki od tych, które napisałeś.

### Wspólne pliki i załączniki
Załączniki **zadań** (rozdział 3) i **Pliki projektu** na Pulpicie są przechowywane **w bazie danych**, a nie tylko na dysku osoby, która je przesłała. Dlatego współpracownik na innym komputerze widzi je na liście i otwiera jednym kliknięciem.
*   Wszyscy członkowie projektu (także Obserwatorzy) mogą **wyświetlać i pobierać** pliki.
*   **Przesyłanie** plików wymaga uprawnień do edycji (Właściciel, Administrator, Edytor); Obserwatorzy nie mogą przesyłać plików.
*   Tylko **osoba, która przesłała plik**, może go usunąć, a usunięcie dotyczy wszystkich.
*   Osoby, które nie są członkami projektu, nie widzą plików i nie mogą ich ani pobierać, ani przesyłać.
*   Gdy ktoś doda plik, pozostali członkowie otrzymują w dzwonku powiadomienie **„Nowy plik”**: przycisk **Otwórz pliki** przenosi do zadania (w Planerze) lub na Pulpit projektu.
*   Maksymalnie **50 MB** na plik. Na Twoim komputerze LibrePM przechowuje w folderze danych (`assets`) kopię już otwartych plików, dzięki czemu kolejne otwarcia są natychmiastowe.
*   Pliki przesłane przed tą wersją znajdowały się tylko na komputerze osoby, która je przesłała: są automatycznie kopiowane do bazy danych przy następnym uruchomieniu LibrePM **na tym komputerze**. Do tego czasu pozostałe osoby widzą plik na liście, ale przy próbie pobrania pojawia się informacja, że jego zawartość nie jest jeszcze dostępna.

> **Uwaga:** także w trybie lokalnym pliki są przechowywane w bazie danych SQLite: jeśli folder `assets` zostanie utracony, LibrePM odtworzy go przy pierwszym otwarciu plików.

### Wiadomości
Strona **Wiadomości** (rozdział 19) pokazuje tę samą rozmowę projektu na każdym komputerze.

### Na ile działa to „w czasie rzeczywistym”?
LibrePM nie korzysta z połączenia na żywo: strony aktualizują się, odczytując bazę danych.
*   **Wiadomości** odświeżają się samoczynnie co 10 sekund.
*   Licznik **dzwonka** odświeża się co 30 sekund.
*   Pozostałe strony pokazują zmiany wprowadzone przez współpracowników po ponownym otwarciu lub po użyciu przycisku odświeżania.

---
Jeśli przesyłanie się nie powiedzie, plik pozostaje w sekcji **Pliki do przesłania:** wraz z przyczyną. **Ponów** wznawia tę samą próbę bez dodawania kolejnej kopii. **Odrzuć przesyłanie** usuwa tylko próbę z lokalnej kolejki: pliki już otrzymane pozostają na serwerze i na odświeżonej liście. Dzięki temu możesz zapisać pozostałe zmiany, nawet gdy plik zostanie trwale odrzucony. Kolejka istnieje do zamknięcia zadania lub ponownego wczytania strony. **Wczytaj ponownie załączniki** odświeża zapisane pliki.


## Konflikty synchronizacji

Strona **Konflikty synchronizacji** (zatytułowana **„Przegląd konfliktów”**) służy do ręcznego rozwiązywania sytuacji, w których ta sama informacja istnieje w dwóch różnych wersjach, **lokalnej** i **zdalnej**, i LibrePM nie potrafi samodzielnie ich scalić.

*   Jeśli wszystko jest w porządku, zobaczysz komunikat *„Brak oczekujących konfliktów”*: to normalna sytuacja.
*   Jeśli są konflikty, żółty znacznik obok tytułu pokazuje ich liczbę. Po lewej jest lista: rodzaj elementu, moment wykrycia konfliktu oraz, w przypadku zadań, tytuł.
*   Kliknij konflikt, aby zobaczyć obie wersje pole po polu, z **„Wersja lokalna”** i **„Wersja zdalna”** obok siebie; różniące się wiersze są wyróżnione.
*   Wybierz:
    *   **„Zachowaj lokalną”**: zapisuje z powrotem wersję lokalną. Działa tylko dla zadań i tylko dla pól, które gałąź może zaproponować: tytułu, opisu, planowanych dat, terminu i szacunku. Jeśli zmieniają się daty lub szacunki, LibrePM przelicza plan.
    *   **„Przyjmij zdalną”**: zachowuje bieżącą wersję i niczego nie zmienia. Dla innych rodzajów elementów to jedyny wybór.
*   Komunikat potwierdza rozwiązanie, a konflikt znika z listy. Potrzebne jest uprawnienie do zmiany elementu.

> **Uwaga:** przy współdzielonej bazie danych wszyscy zapisują bezpośrednio do tych samych danych, więc ta strona zwykle pozostaje pusta.

---
