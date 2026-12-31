# Rozdział 13: Ustawienia i preferencje

Strona **Ustawienia** zawiera preferencje, opcje profilu, kopie zapasowe, kanały kalendarza, powiadomienia i zgłaszanie problemów. Otwórz ją z paska bocznego lub z menu profilu.

---

## Zapisywanie preferencji

W prawym górnym rogu strony znajdują się dwa przyciski:
*   **„Zapisz zmiany”**: zmienia kolor na **zielony**, gdy są niezapisane zmiany (motyw, język, automatyczna kopia zapasowa), i jest nieaktywny, gdy wszystko jest zapisane.
*   **„Przywróć domyślne”**: przywraca pierwotne wartości ustawień (po potwierdzeniu).

Pozostałe sekcje (profil obszaru roboczego, hasło, powiadomienia, eksporty) działają **natychmiast**, bez użycia przycisku „Zapisz zmiany”.

---

## Wygląd

### Motyw
Wybierz jeden z dwóch motywów wizualnych:
*   **Jasny**: przejrzysty, jasny interfejs.
*   **Ciemny**: ciemniejszy interfejs, łagodniejszy dla oczu przy słabym oświetleniu.

Zmiana jest widoczna **natychmiast** jako podgląd; kliknij **„Zapisz zmiany”**, aby ją utrwalić.

### Powiększenie interfejsu
Powiększa lub pomniejsza cały interfejs w zakresie od 25% do 200%. Zmiana działa od razu i obowiązuje na tym komputerze. Z klawiatury: **Ctrl +** i **Ctrl −** (**Cmd** w systemie macOS) przechodzą do następnego poziomu, **Ctrl 0** przywraca 100%.

### Gęstość
**Kompaktowa** (domyślna) wyświetla więcej wierszy w tabelach i na wykresie Gantta; **Wygodna** zostawia więcej miejsca między elementami. Zmiana działa od razu i obowiązuje na tym komputerze.

### Język
Wybierz jeden z dostępnych języków, z których każdy jest wyświetlany pod własną nazwą (na przykład **Deutsch** lub **Français**). Interfejs, daty i kwoty aktualizują się od razu, a Przewodniki otwierają się w tym samym języku; zapisz, aby zachować wybór przy następnym uruchomieniu.

> **Uwaga:** język tego **Przewodnika** wybiera się osobno, za pomocą selektora u góry strony Przewodniki.

---

## Profil obszaru roboczego

Zestaw kart z dostępnymi profilami (np. **Osobisty**, **Operacje zespołowe**, **PM / PMO light**, **Organizacje non-profit i darowizny**, **Granty i nabory**, **Agencja / doradztwo**, **Konsorcjum B+R**). Każda karta zawiera opis i powiązane moduły; aktywna ma niebieską krawędź i znacznik wyboru. Kliknij kartę, aby ją aktywować: wybór zostaje zapisany natychmiast.

### Moduły
Pod profilami przełączniki **Moduły** włączają lub wyłączają **Planowanie** (strony Gantt i Zasoby), **Finanse**, **Granty** i **Portfel**. Wyłączony moduł znika z menu; Finanse i Granty dodatkowo zamykają swoje dane, dopóki ich ponownie nie włączysz. Nic nie jest usuwane: po ponownym włączeniu modułu wszystko wraca do poprzedniego stanu. Wybór profilu ustawia jego moduły; dopóki nie wybierzesz profilu ani nie użyjesz przełącznika, wszystkie moduły pozostają włączone. Profil możesz też wybrać podczas tworzenia profilu użytkownika (Rozdział 1).

---

## Przepływ pracy

Karta **Przepływ pracy** określa dla całego obszaru roboczego, na jakie zmiany statusu pozwala każdy typ zadania.
*   Wybierz **Typ zadania**: tabela ma wiersz dla statusu początkowego i kolumnę dla statusu docelowego.
*   Zaznacz dozwolone zmiany i naciśnij **Zapisz przepływ pracy**. Na przykład dla błędów możesz pozwolić tylko na „Do zrobienia → W toku” i „W toku → Zrobione”.
*   Typ bez żadnego zaznaczenia pozostaje **swobodny**: może przejść do każdego statusu. **Pozwól na każdą zmianę** przywraca ten stan.

Gdy przepływ jest ustawiony, Kanban i edytor proponują tylko dozwolone statusy, a LibrePM odrzuca inne zmiany niezależnie od miejsca.

## Bezpieczeństwo

### Zmiana hasła
Wypełnij pola **Obecne hasło**, **Nowe hasło** i **Potwierdź hasło** (każde pole ma przycisk z okiem, który pokazuje lub ukrywa tekst), a następnie kliknij **„Zmień hasło”**.
*   Nowe hasło musi mieć co najmniej **4 znaki**, a oba pola muszą być zgodne.
*   Jeśli Twój profil nie ma jeszcze hasła, pozostaw pole „Obecne hasło” puste.

### Usuwanie hasła
Przycisk **„Usuń hasło”** usuwa hasło z Twojego profilu; wymaga podania **Obecnego hasła**. Bez hasła każdy, kto korzysta z komputera, może otworzyć Twój profil.

> **Nie pamiętasz hasła?** Możesz je zresetować na ekranie logowania, potwierdzając nazwę użytkownika (rozdział 1).

---

## Kalendarz zewnętrzny (iCal)

LibrePM udostępnia osobisty **kanał iCal** z:
*   niezarchiwizowanymi zadaniami **przypisanymi do Ciebie**, które mają termin lub planowany początek;
*   **kamieniami milowymi** projektów, które możesz czytać, ze znakiem ◆ przed tytułem.

Na karcie znajdziesz:
*   **Link**: Twój osobisty adres, tylko do odczytu, z przyciskiem **Kopiuj**. Pod nim widać, kiedy kalendarz ostatnio go odczytał.
*   **Wygeneruj token ponownie**: po potwierdzeniu tworzy nowy link; poprzedni przestaje działać.
*   **Wyłącz kanał**: po potwierdzeniu link natychmiast przestaje działać, a karta to pokazuje. **Włącz z nowym linkiem** włącza kanał ponownie z nowym adresem.

> **Dostępność:** link wskazuje backend działający na Twoim komputerze (`localhost`). Działa z aplikacjami kalendarza zainstalowanymi na tym samym komputerze, gdy LibrePM jest otwarty; usługi internetowe, takie jak Kalendarz Google, nie mają do niego dostępu.

Strona Integracje pokazuje tę samą kartę (Rozdział 12).

---

## Połączenie z bazą danych

W aplikacji komputerowej wybierz lokalną bazę **SQLite** lub współdzieloną bazę **MariaDB**. **Aktywna baza danych** wskazuje silnik faktycznie używany; formularz opisuje konfigurację do zastosowania.

1. Wybierz **Typ bazy danych**. W przypadku MariaDB wpisz **Host**, **Port**, **Nazwę bazy danych**, **Nazwę użytkownika bazy danych** i **Hasło bazy danych**. Wszystkie pola można edytować, aby poprawić błędy.
2. Pozostaw włączoną opcję **TLS z weryfikacją certyfikatu i nazwy hosta**, aby połączenie było chronione. Wyłączaj ją tylko w kontrolowanej sieci testowej.
3. Kliknij **Testuj połączenie**: sprawdza dostęp i zgodność bez zmieniania schematu zdalnego. Niepowiązane lub niezgodne bazy danych są odrzucane.
4. W przypadku pustej bazy danych dostępna jest opcja **Zainicjuj pusty schemat**. Potwierdzenie systemowe tworzy wyłącznie schemat LibrePM: żadne dane z SQLite nie są kopiowane. Inicjalizacja pozostaje nawet wtedy, gdy późniejsze przełączenie połączenia się nie powiedzie.
5. Kliknij **Zastosuj i uruchom ponownie** i potwierdź. Aplikacja ponownie uruchamia lokalny backend i wymaga ponownego zalogowania do wybranej bazy danych. Konfiguracja jest zapisywana po weryfikacji backendu. W razie niepowodzenia aplikacja próbuje przywrócić poprzednie połączenie; popraw ustawienia i spróbuj ponownie.

Opcja **Zapamiętaj hasło w systemowym magazynie kluczy** jest dostępna tylko wtedy, gdy system operacyjny zapewnia chroniony magazyn. W przeciwnym razie hasło pozostaje w pamięci na czas sesji: otwórz ponownie **Configura database** w oknie startowym i wpisz je jeszcze raz. Hasła nigdy nie są zapisywane jako zwykły tekst; pozostawienie pustego pola zachowuje dostępne hasło tylko dla tego samego miejsca docelowego. Zmiana hosta, portu, bazy danych, nazwy użytkownika lub TLS wymaga ponownego wpisania hasła.

**Odzyskiwanie:** gdy serwer jest nieosiągalny lub ustawienia są błędne, **Configura database** pozostaje dostępne przed zalogowaniem. Popraw pola lub wybierz SQLite i zastosuj zmiany. Powrót do SQLite otwiera zachowaną lokalną bazę danych; dane zdalne pozostają na serwerze. Przełączenie nie scala ani nie przenosi baz danych.

W przeglądarce lub przy backendzie zarządzanym zewnętrznie konfiguracja należy do administratora. Informacje o pracy zespołowej i kopiach zapasowych znajdziesz w **rozdziale 21**.

---

## Kopia zapasowa i synchronizacja

### Automatyczna kopia zapasowa
Przełącznik, który zapisuje Twoją preferencję (domyślnie włączony). Zapisuje się go przyciskiem **„Zapisz zmiany”**.

> **Stan obecny:** w tej wersji żaden proces nie wykonuje zaplanowanych kopii zapasowych na podstawie tego przełącznika: nie traktuj go jako kopii bezpieczeństwa.

### Pełna kopia zapasowa (baza danych i załączniki)
*   **„Zapisz pełną kopię zapasową (.zip)”** (niebieska ramka): zapisuje w jednym pliku `LibrePM-backup-….zip` lokalną bazę danych (wszystkie profile), **wszystkie załączniki** i listę z rozmiarem i odciskiem SHA-256 każdego pliku.
*   **„Przywróć pełną kopię zapasową”** (czerwona ramka): po potwierdzeniu LibrePM **sprawdza każdy plik** kopii z jego odciskiem, zanim zmieni jakiekolwiek dane. Jeśli plik został zmieniony, brakuje go lub jest nadmiarowy, przywracanie zatrzymuje się z komunikatem, co się nie zgadza, i **niczego nie przywraca**. Gdy sprawdzenie się powiedzie, LibrePM uruchamia ponownie backend: bieżąca baza danych i załączniki zostają odłożone do `config/backup` (obok pliku `.db`, w folderze danych) i zastąpione plik po pliku danymi z kopii.
*   Na dysku musi być co najmniej tyle wolnego miejsca, ile zajmuje kopia, plus zapas: w przeciwnym razie sprawdzanie się nie rozpocznie, a dane pozostaną bez zmian.

### Plik bazy danych (.db)
*   **„Eksportuj bazę danych (.db)”** (niebieski kontur): zapisuje pełną, spójną kopię lokalnej bazy danych (wszystkich profili) w pliku `LibrePM-db-….db` wybranym w oknie systemowym.
*   **„Importuj bazę danych (.db)”** (czerwony kontur): przywraca wcześniej wyeksportowany plik `.db`, **zastępując wszystkie bieżące dane**. Po potwierdzeniu LibrePM:
    1.  sprawdza, czy plik jest rzeczywiście nienaruszoną bazą danych LibrePM, która nie została utworzona przez nowszą wersję (w przeciwnym razie plik zostaje odrzucony i nic się nie zmienia);
    2.  zapisuje **kopię zapasową** bieżącej bazy danych w `config/backup/librepm-before-import-….db` w folderze danych (znajdziesz go za pomocą **„Otwórz folder danych”** w menu profilu);
    3.  ponownie uruchamia backend, stosuje plik i ponownie wczytuje aplikację.

Podczas przywracania wyświetlany jest wskaźnik postępu; nie zamykaj aplikacji, dopóki nie wczyta się ponownie.

> **Współdzielona baza danych (MariaDB):** gdy administrator skonfigurował współdzieloną bazę danych, przyciski `.db` i zaszyfrowanej kopii zapasowej są **nieaktywne** i towarzyszy im komunikat: na współdzielonym serwerze kopie zapasowe należą do administratora (rozdział 21). Eksport i import **JSON** w Integracjach (rozdział 12) nadal działają.

### Zaszyfrowana kopia zapasowa

Hasło szyfrowania pozostaje w swoim polu, gdy przełączasz jego widoczność lub zmieniasz inne ustawienia. Po opuszczeniu strony lub ponownym wczytaniu aplikacji wpisz je jeszcze raz.
Wpisz **Hasło szyfrowania** (co najmniej 4 znaki) i kliknij **„Eksportuj zaszyfrowane”**: LibrePM zapisuje plik `LibrePM-encrypted-….enc.json` zawierający bazę danych zaszyfrowaną algorytmem **AES-256-GCM**. Przechowuj hasło szyfrowania w bezpiecznym miejscu: bez niego pliku nie da się odszyfrować.

Aby przywrócić kopię, wpisz **to samo hasło szyfrowania**, kliknij **„Importuj zaszyfrowaną kopię zapasową”** i wybierz plik. Przywracanie działa tak samo jak import pliku `.db` (walidacja, kopia zapasowa, ponowne uruchomienie). Przy błędnym haśle szyfrowania wyświetlany jest komunikat o błędzie, a bieżące dane pozostają bez zmian.

---

## Aktualizacje i kopia automatyczna

Po zainstalowaniu nowej wersji LibrePM może wymagać aktualizacji struktury Twoich danych. Zanim to zrobi, samodzielnie zapisuje **kopię bezpieczeństwa** w `backups/pre-migration_v…_….db` w folderze danych (otwórz go za pomocą **„Otwórz folder danych”** w menu profilu). W przypadku współdzielonej bazy MariaDB kopia jest plikiem `.zip` zawierającym wszystkie tabele. Przechowywanych jest pięć ostatnich kopii, a dopóki aktualizacja się nie powiedzie, zachowywana jest także kopia wykonana przed pierwszą próbą. Kopie może odczytać tylko Twoje konto użytkownika. Jeśli wykonanie kopii się nie powiedzie, aktualizacja się nie rozpoczyna, a Twoje dane pozostają bez zmian.

### Jeśli aktualizacja się nie powiedzie

LibrePM wyświetla okno z maksymalnie czterema możliwościami:

*   **„Restore the copy”** (tylko w przypadku lokalnej bazy danych z kopią): przywraca dane do stanu sprzed aktualizacji. Dane, których nie udało się zaktualizować, nie są usuwane: pozostają w `backups/failed-upgrade_….db`. Następnie LibrePM się zamyka: otwórz go ponownie w wersji, której używałeś wcześniej, lub zaczekaj na poprawkę.
*   **„Open the log folder”**: pokazuje pliki dziennika.
*   **„Export diagnostics”**: zapisuje plik tekstowy zawierający tylko wiersze pomocne w wyjaśnieniu problemu. LibrePM usuwa rozpoznawalne dane, które potrafi znaleźć (adresy e-mail, numery identyfikacji podatkowej, numery IBAN, numery telefonów, długie liczby, tekst w cudzysłowie, adres współdzielonej bazy danych, Twoją nazwę użytkownika w ścieżkach plików): mimo to sprawdź plik przed wysłaniem.
*   **„Quit”**.

### Uzupełnij dane

Aktualizacja nigdy nie usuwa danych. Gdy LibrePM nie ma pewności, gdzie należą niektóre z nich, umieszcza je w najbardziej prawdopodobnym miejscu i prosi o potwierdzenie na stronie **„Uzupełnij dane”**. Strona pojawia się w grupie Narzędzia tylko wtedy, gdy są oczekujące przypadki, a obok niej widać ich liczbę.

1.  Baner pokazuje, ile przypadków na Ciebie czeka; kliknij **„Rozpocznij przegląd”**.
2.  Widzisz jeden przypadek naraz: po lewej dane w pierwotnej postaci, po prawej miejsce, do którego trafiają. Zachowaj propozycję i kliknij **„Potwierdź”** albo wybierz inny projekt i kliknij **„Przenieś tutaj”**.
3.  **„Później”** przechodzi do następnego przypadku bez podejmowania decyzji.

Rozwiązane przypadki pozostają na liście wraz z dokonanym wyborem i datą. Przypadki danego projektu mogą rozwiązywać tylko osoby uprawnione do jego edycji; w przypadku sponsorów i darczyńców wymagane jest także uprawnienie do edycji interesariuszy.

Przyjęcie z AssociaGo przynosi też propozycje powiązań: po lewej odniesienie z AssociaGo, po prawej projekt lub osoba w LibrePM, już wybrane, gdy nazwa się zgadza. **Powiąż** je wiąże, **Zachowaj jako odniesienie** zostawia je bez zmian. Te propozycje widzi i rozstrzyga tylko profil, który wykonał parowanie.

---

## Preferencje powiadomień

Tabela z jednym typem zdarzenia w każdym wierszu (np. *Nowa notatka*, *Przypisano zadanie*, *Wzmianka*, *Zaproszenie do kontaktów*, *Zbliża się termin*, *Próg budżetu*, *Poproszono o zatwierdzenie*) i dwiema kolumnami kanałów: **W aplikacji** (dzwonek) i **Systemowe** (powiadomienie systemowe). Zaznacz lub odznacz pole: każda zmiana jest zapisywana natychmiast.

Trzy przyciski stosują ustawienie wstępne do całej tabeli:
*   **Wszystkie**: wszystkie zdarzenia włączone.
*   **Podstawowe**: przypisania zadań, wzmianki, zbliżające się terminy i prośby o zatwierdzenie.
*   **Tylko krytyczne**: tylko zbliżające się terminy i progi budżetu.

---

## Diagnostyka

Przycisk **„Wygeneruj pakiet diagnostyczny”** pobiera plik ZIP przydatny przy rozwiązywaniu problemów. Pakiet **nie** zawiera danych osobowych ani treści projektów.

---

## Zgłoszenie błędu

Aby wysłać zgłoszenie problemu:
*   Kliknij **„Zgłoś błąd”** (żółty przycisk z ikoną koperty).
*   W aplikacji komputerowej otwiera się klient poczty z wstępnie wypełnioną wiadomością zaadresowaną do dewelopera.
*   Opisz problem i wyślij wiadomość.

---

## Informacje

Karta zawierająca:
*   **Wersja**: bieżąca wersja LibrePM.
*   **Prawa autorskie**: © Lorenzo DM 2026.
*   **Licencja**: AGPLv3.
*   **Strona internetowa**: link do https://www.lorenzodm.it
*   **Wsparcie**: zaproszenie do wspierania rozwoju z przyciskiem **„Darowizny”**.
*   **Platforma**: Desktop (Electron) lub Web.

Te same informacje są dostępne w menu profilu → **Informacje o LibrePM**.

---

## Twoje dane

Na dole strony karta **„Twoje dane”** oferuje przyciski **„Eksportuj moje dane”** i **„Poproś o usunięcie danych”**. Opisano je w **rozdziale 18** (Prywatność i kontrola danych).

---

## Magazyn zdalny dokumentów

W **Ustawieniach → Magazyn zdalny** możesz wysyłać kopię zatwierdzonych dokumentów na własny serwer lub do własnej chmury. Dokumenty zostają też na tym komputerze.
*   **Serwer WebDAV** (Nextcloud, ownCloud, pCloud, Koofr, kDrive, NAS…): adres, użytkownik i **hasło aplikacji**, utworzone w ustawieniach bezpieczeństwa serwera. Dla Nextcloud LibrePM podpowiada właściwy adres.
*   **Synchronizowany folder chmury**: folder aplikacji desktopowej Twojej chmury. LibrePM tylko zapisuje w folderze; wysyłką zajmuje się aplikacja chmury.

**Testuj połączenie** sprawdza, czy magazyn odpowiada i pozwala zapisywać. Bez https dozwolone są tylko serwery we własnej sieci. Serwer z własnym certyfikatem potwierdzasz przyciskiem **Zaufaj temu certyfikatowi** po sprawdzeniu odcisku; jeśli certyfikat się zmieni, kopiowanie zatrzyma się z komunikatem.
Hasło zostaje w pęku kluczy systemu i nigdy nie trafia do reszty aplikacji. Kopie trafiają do `Suite/LibrePM/<projekt>/documents/<rok>/`, każda z plikiem `.sha256` do weryfikacji. Z opcją **Kopiuj każdy dokument po zatwierdzeniu** kopia rusza sama; w przeciwnym razie użyj przycisku chmury w rejestrze dokumentów. Nieudana kopia nigdy nie wstrzymuje pracy: ostatni wynik pozostaje tu widoczny.

## Pakiet z AssociaGo

W **Ustawienia → Pakiet z AssociaGo** łączysz LibrePM z AssociaGo zainstalowanym na tym komputerze. Po połączeniu każda aplikacja może wyszukiwać i łączyć rekordy drugiej: projekty, zadania, kamienie milowe i produkty są przesyłane tylko jako odwołanie, czyli kod rejestru, nazwa i stan. Osoby, kwoty, opisy i dane osobowe nigdy nie są przesyłane.
*   **Połącz z poziomu AssociaGo**: kliknij **Pokaż kod połączenia** i wpisz ośmioznakowy kod w AssociaGo, w Ustawienia › Pakiet. Kod jest ważny pięć minut i działa raz; po pięciu błędnych kodach łączenie jest zablokowane na pięć minut.
*   **Połącz kodem wyświetlonym przez AssociaGo**: gdy AssociaGo jest otwarte, adres uzupełnia się sam; w przeciwnym razie wpisz adres wyświetlony przez AssociaGo. Akceptowane są tylko adresy tego komputera.

AssociaGo widzi tylko projekty, które może odczytać profil, który połączył aplikacje. Gdy tworzysz projekt, kończysz produkt lub wysyłasz sprawozdanie z grantu, LibrePM informuje o tym AssociaGo; jeśli AssociaGo jest zamknięte, powiadomienie czeka i jest ponawiane samo, a w **Zdarzenia dla AssociaGo** widać jego stan i można kliknąć **Ponów teraz**. Tylko profil, który połączył aplikacje, może je rozłączyć; otrzymane już odwołania pozostają czytelne.

**Przyjęcie**: jeśli używasz AssociaGo dłużej niż LibrePM albo odwrotnie, profil, który wykonał parowanie, znajdzie sekcję **Przyjęcie**. **Wczytaj odniesienia z AssociaGo** pokazuje, ile odniesień jest każdego rodzaju; dla każdego rodzaju wybierz, czy zaproponować je jako projekty, jako osoby, czy zachować jako odniesienia, a potem naciśnij **Utwórz propozycje**. LibrePM szuka projektu lub osoby o tej samej nazwie, pomijając akcenty, wielkość liter i interpunkcję, i proponuje powiązanie tylko wtedy, gdy znajdzie dokładnie jedno. Nic nie łączy się samo: każda propozycja czeka w **Uzupełnij dane**. Powiązany projekt pokazuje odniesienie z AssociaGo w **Szczegóły projektu → Informacje**.

**Sieć lokalna**: jeśli AssociaGo działa na innym komputerze w tej samej sieci, włącz **Sieć lokalna** na dole karty: wybierz adres tego komputera i port (47812, jeśli go nie zmienisz), przeczytaj ostrzeżenie i je zaznacz. LibrePM odpowiada wtedy tylko pakietowi, przez szyfrowane połączenie z własnym certyfikatem, i tylko adresom sieci lokalnej, nigdy publicznym. Przy parowaniu aplikacja, która pokazuje kod, pokazuje też **odcisk swojego certyfikatu**; w aplikacji, w której wpisujesz kod, naciśnij **Odczytaj odcisk**, sprawdź grupa po grupie, że jest taki sam, i go potwierdź. Od tej chwili każda aplikacja przyjmuje tylko ten certyfikat: jeśli się zmieni, wywołania są odrzucane i trzeba sparować aplikacje ponownie. Certyfikat jest ważny pięć lat; miesiąc przed wygaśnięciem pojawia się ostrzeżenie. **Wygeneruj ponownie** tworzy nowy certyfikat i kończy parowania w sieci lokalnej. **Wyłącz sieć lokalną** od razu zamyka port.

## Lokalne API

W **Ustawieniach → Lokalne API** pozwalasz innym programom na tym komputerze, na przykład skryptowi lub asystentowi, odczytywać i zmieniać Twoje dane za pomocą tokenu osobistego. Lokalne API pozostaje wyłączone, dopóki jakiś profil go nie włączy: najpierw pojawia się ostrzeżenie, które trzeba przeczytać i potwierdzić przyciskiem **Rozumiem**. LibrePM odpowiada tylko programom na tym komputerze; programy na innych komputerach są zawsze odrzucane.
*   **Tokeny osobiste**: w sekcji **Nowy token** wybierasz nazwę, uprawnienia, obszar po obszarze (projekty, zadania, wskaźniki i raporty, spotkania, wiki, rejestr dokumentów, iteracje i wersje, zarejestrowany czas, terminy naborów) oraz ważność, od 7 do 365 dni. Token jest pokazywany tylko raz: skopiuj go od razu, bo LibrePM przechowuje jedynie jego odcisk.
*   **Uprawnienia**: token działa jako Twój profil, w projektach, które możesz otworzyć, i z uprawnieniami, jakie w nich masz. Token tylko do odczytu niczego nie zmienia i żaden token nie wykracza poza uprawnienia profilu.
*   **Limity**: każdy token wysyła najwyżej 120 żądań na minutę, potem program musi poczekać; każdy profil może mieć do 20 tokenów.
*   **Adres**: port zmienia się przy każdym uruchomieniu LibrePM. Program odczytuje bieżący z pliku `config/backend.port` w folderze danych LibrePM (`.librepm` w folderze domowym); konfiguracja dla asystentów AI robi to sama.
*   **Unieważnianie**: **Unieważnij** prosi o potwierdzenie i od razu zatrzymuje token; token, którego ważność minęła, sam przestaje działać. Usunięcie profilu usuwa też jego tokeny.

Gdy API jest włączone, karta pokazuje jego adres oraz adres opisu tras w formacie OpenAPI (`openapi.json`, a dla spotkań, wiki, dokumentów, iteracji, czasu i dotacji `openapi-areas.json`), który program odczytuje swoim tokenem. Po wyłączeniu żaden token nie jest przyjmowany, dopóki nie włączysz go ponownie.

**Asystenci AI (MCP)**: gdy API jest włączone, karta pokazuje konfigurację do skopiowania do asystenta AI na tym komputerze, który obsługuje MCP. Asystent uruchamia LibrePM jako serwer MCP z jednym z twoich tokenów i widzi tylko narzędzia, na które pozwalają uprawnienia tokenu: na przykład z tokenem tylko do odczytu nie może tworzyć ani zmieniać zadań. LibrePM nigdy sam nie uruchamia asystenta ani serwera; unieważnienie tokenu od razu odbiera asystentowi dostęp. To, co czyta asystent, jest wysyłane do firmy, która go prowadzi. Daj mu tylko te uprawnienia, których potrzebuje.

Aby połączyć asystenta, utwórz token, wybierz asystenta na karcie, naciśnij **Kopiuj** i wklej tam, gdzie wskazuje karta. Otwórz LibrePM przed asystentem i zostaw go otwartego, gdy z niego korzystasz: jeśli asystent uruchomił się wcześniej, uruchom go ponownie. W przypadku AppImage konfiguracja zawiera ścieżkę pliku: po aktualizacji nadaj nowemu plikowi nazwę i miejsce starego albo zamień ścieżkę w konfiguracji asystenta. Aby zmienić dodaną już konfigurację, na przykład na nowy token, zastąp starą zamiast dodawać kolejną; w Claude Code uruchom najpierw `claude mcp remove --scope user librepm`. Do znalezienia projektu asystent potrzebuje też uprawnienia **Odczyt projektów**. Przykład dla każdego z nich:

*   **Claude Desktop**: wklej konfigurację do pliku, który otwiera się przez **Settings → Developer → Edit Config**, uruchom Claude Desktop ponownie i zapytaj: „Które terminy naborów przypadają w ciągu najbliższych dwóch miesięcy?”. Uprawnienie: **Odczyt terminów naborów**.
*   **Claude Code**: uruchom polecenie w terminalu, a potem poproś: „Przeczytaj stronę wiki z krokami instalacji i dodaj to, co się dziś zmieniło”. Uprawnienia: **Odczyt wiki** i **Zapis nowych wersji stron wiki**; wcześniejsze wersje strony pozostają.
*   **Codex**: dodaj wiersze na końcu `~/.codex/config.toml`, a potem zapytaj: „Na jakim etapie jest aktywna iteracja i ile moich godzin zarejestrowano w tym tygodniu?”. Uprawnienia: **Odczyt iteracji i wersji** i **Odczyt zarejestrowanego czasu**.
*   **Gemini CLI**: dodaj konfigurację do `~/.gemini/settings.json`, a potem poproś: „Streść protokół ostatniego spotkania i dodaj działanie dla każdego otwartego punktu”. Uprawnienia: **Odczyt spotkań** i **Dodawanie działań do spotkań**; każde działanie staje się zadaniem projektu, nieprzypisanym do nikogo.
*   **Inni asystenci**: dodaj konfigurację do ich pliku MCP, a potem zapytaj: „Które dokumenty są jeszcze w recenzji?”. Uprawnienie: **Odczyt rejestru dokumentów**.

LibrePM nie mówi asystentowi, kto bierze udział w spotkaniu, kto odpowiada za dokument ani kto zarejestrował czas: w przypadku czasu asystent widzi sumy i twoje własne wpisy. Czyta jednak nazwiska zapisane w tekstach, na przykład w protokole.

## Wtyczki

W **Ustawienia → Wtyczki** instalujesz wtyczkę: plik JSON, czyli *manifest*, który dodaje do zadań własne pola, typy zadań oparte na istniejących (na przykład „dyżur wolontariuszy” zbudowany na spotkaniu) oraz zapisane listy zadań. Wtyczka to tylko opis: nie uruchamia żadnego kodu i nie może czytać ani wysyłać twoich danych.

*   **Przed instalacją**: wybierz plik w polu **Manifest wtyczki (JSON)**. Jeśli coś jest nie tak, karta wymienia każdy problem z jego miejscem w pliku. W przeciwnym razie pokazuje nazwę, wersję, autora i to, co wtyczka będzie mogła robić, wraz z jej polami, typami i listami; **Zainstaluj wtyczkę** staje się dostępne dopiero po zaznaczeniu **Wiem, co dodaje wtyczka**.
*   **W projektach**: zainstalowana wtyczka niczego nie zmienia, dopóki projekt jej nie włączy. Osoba zarządzająca projektem włącza ją w **Szczegóły projektu → Moduły → Wtyczki**; po wyłączeniu wartości zostają zachowane na później.
*   **W zadaniach**: gdy wtyczka jest włączona, edytor zadania ma kartę **Wtyczki** z polami, które dodaje wtyczka. Jeśli zadanie jest typu, na którym wtyczka buduje własny typ (na przykład spotkanie), **Typ wtyczki** zmienia je w ten typ i pokazuje jego pola. Każda wartość jest sprawdzana według limitów wtyczki przed zapisaniem, które wykonuje **Zapisz wartości wtyczki**, osobno od pól zadania.
*   **Listy**: zapisane listy wtyczek włączonych w projekcie pojawiają się w **Szczegóły projektu → Listy** jako tabela pasujących zadań, z kolumnami i kolejnością wybranymi przez wtyczkę.
*   **Aktualizacja**: manifest z tym samym identyfikatorem i nowszą wersją zastępuje zainstalowany; wartości usuniętych pól lub takie, które nie mieszczą się już w nowych limitach, są usuwane, a karta mówi o tym wcześniej.
*   **Usuwanie**: **Usuń** wycofuje wtyczkę ze wszystkich projektów i usuwa wszystkie przechowywane przez nią wartości.

## Wsparcie projektu

**Wesprzyj LibrePM** otwiera wewnętrzne okno z poniższymi kwotami. Prośba pojawia się po zalogowaniu raz w każdym lokalnym miesiącu kalendarzowym dla każdego profilu na tym urządzeniu; jej zamknięcie nie wyłącza kolejnych comiesięcznych próśb. Nie jest wyświetlana nad innym oknem dialogowym aplikacji.

| Kwota | Proponowane wsparcie |
| --- | --- |
| 5 € | wieczór poprawek |
| 10 € — Sugerowane | krok bliżej do nowej funkcji |
| 25 € | miesiąc utrzymania w trzech systemach |
| 50 € | cały tydzień rozwoju |
| Inna kwota | dowolna kwota w serwisie PayPal |

Każda stała kwota otwiera istniejącego odbiorcę PayPal projektu LibrePM z wstępnie wypełnioną kwotą i walutą EUR. **Inna kwota** otwiera tę samą stronę bez kwoty. Wybierz i potwierdź w serwisie PayPal; prośba nie potwierdza, że płatność została dokonana. PayPal wymaga dostępu do internetu; okno wsparcia i funkcje lokalne pozostają dostępne w trybie offline.

Przycisk **Wesprzyj LibrePM** pozostaje na górze prawego panelu, nad informacjami kontekstowymi, które przewijają się osobno. Jeśli zamkniesz panel, przycisk pojawi się na dole lewego paska bocznego. Wróć do pracy przyciskiem **Kontynuuj pracę**, przyciskiem zamykania, klawiszem **Esc** lub kliknięciem poza oknem. Zamknięcie prośby otwartej z dowolnego panelu przywraca fokus na jej przycisk.

## Następny rozdział

Zobacz rozdział 14: **Finanse projektu**.


## Informacja o prywatności

Każde zapisanie połączenia z MariaDB najpierw otwiera informację o prywatności: zapoznaj się z obowiązkami właściciela rejestru, pobierz szablon ODT i zaznacz pole wyboru potwierdzenia, aby kontynuować. Powtarza się to przy każdym zapisie zdalnym, także podczas odzyskiwania przed zalogowaniem. Informacja dotyczy dostawcy serwera, jego lokalizacji i obowiązków związanych z przetwarzaniem danych.

Potwierdzenie nie dowodzi, że zarejestrowane osoby otrzymały lub podpisały swoją informację. Przekazanie dostosowanego dokumentu i przechowywanie podpisanych kopii należą do właściciela rejestru. Wspólny szablon pakietu jest włoskim punktem wyjścia, który przed użyciem należy uzupełnić i zweryfikować.
