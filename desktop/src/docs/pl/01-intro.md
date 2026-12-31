# Rozdział 1: Wprowadzenie i logowanie

LibrePM służy do zarządzania projektami, zadaniami, dokumentami i danymi planistycznymi. Ten rozdział omawia logowanie, profile i nawigację.

Profil komputerowy domyślnie korzysta z lokalnej bazy SQLite. Funkcje lokalne nie wymagają dostępu do internetu; współdzielona baza danych wymaga dostępu do skonfigurowanej sieci.

## Instalacja i aktualizacja

Pobieraj LibrePM wyłącznie z [oficjalnej strony wydań](https://github.com/LorenzoElSalserito/LibrePM/releases). Pakiety dla systemów Windows i macOS nie są jeszcze podpisane cyfrowo, dlatego przy pierwszym otwarciu system ostrzega, że wydawca jest nieznany. To ostrzeżenie jest oczekiwane.

**Windows**
1. Otwórz plik `librepm_v<version>.exe`.
2. W oknie **System Windows ochronił Twój komputer** wybierz **Więcej informacji**.
3. Wybierz **Uruchom mimo to** i dokończ instalację.

**macOS**
1. Otwórz plik `.dmg`, przeciągnij LibrePM do folderu **Programy**, a następnie otwórz aplikację.
2. Gdy macOS poinformuje, że nie może zweryfikować dewelopera, zamknij komunikat i otwórz **Ustawienia systemowe › Prywatność i ochrona**.
3. Obok komunikatu dotyczącego LibrePM wybierz **Otwórz mimo to** i potwierdź hasłem.

Wystarczy to zrobić raz; po aktualizacji ostrzeżenie może pojawić się jeszcze jeden raz. W systemie macOS 15 i nowszych kliknięcie prawym przyciskiem (Control-kliknięcie) › Otwórz już nie działa: użyj **Otwórz mimo to**. Plik `.dmg` jest przeznaczony dla komputerów Mac z układem Apple silicon (M1 lub nowszym); komputery Mac z procesorem Intel nie są obsługiwane. Jeśli macOS informuje, że aplikacja „jest uszkodzona i nie można jej otworzyć”, otwórz **Terminal**, wykonaj `xattr -cr /Applications/LibrePM.app` i ponownie otwórz aplikację.

**Linux**
- AppImage: nadaj plikowi prawo do wykonywania (`chmod +x librepm_v<version>.AppImage`) i otwórz go.
- Debian i Ubuntu: `sudo apt install ./librepm_v<version>.deb`.
- Fedora do wersji 44: `sudo dnf install ./librepm_v<version>.rpm`; openSUSE: `sudo zypper install --allow-unsigned-rpm ./librepm_v<version>.rpm` (pakiet nie jest podpisany, więc bez tej opcji zypper zatrzymuje się i zadaje pytanie). Od Fedory 45 system odrzuca niepodpisany pakiet: zainstaluj LibrePM z [podpisanego repozytorium](https://lorenzoelsalserito.github.io/AppRelease/), które dostarcza też aktualizacje.

**Aktualizacja.** Zainstaluj nową wersję na istniejącej: Twoje dane i ustawienia zostaną zachowane.

## Uruchamianie aplikacji

Otwórz LibrePM za pomocą zainstalowanego skrótu. Aplikacja uruchamia swój backend Java i czeka, aż będzie dostępny, zanim wyświetli interfejs. W konfiguracji komputerowej nie trzeba uruchamiać osobnego serwera. Zamknięcie aplikacji zatrzymuje uruchomiony przez nią backend.

Jeśli uruchomienie się nie powiedzie, przeczytaj komunikat na ekranie startowym. **Configura database** otwiera odzyskiwanie przed zalogowaniem: popraw host, port i dane logowania MariaDB albo wybierz SQLite. Przetestuj połączenie i po potwierdzeniu zastosuj wybór, aby ponownie uruchomić backend. Natywny ekran startowy używa włoskich etykiet; **Riprova** ponawia uruchomienie. Rozdział 21 opisuje konfigurację administracyjną współdzielonej bazy danych.

> **Pracujesz w zespole?** Administrator może połączyć kilka komputerów z tą samą współdzieloną bazą danych (MariaDB), dzięki czemu Ty i Twoi współpracownicy widzicie te same projekty, notatki i wiadomości. Wszystko wyjaśnia rozdział 21.

---

## Krok 1: Kim jesteś? (Profil)

Każda osoba korzystająca z LibrePM ma **Profil** chroniony hasłem.
Profil identyfikuje użytkownika w rejestrowanych działaniach i przechowuje jego preferencje.

### Wybierz język od razu
W prawym górnym rogu ekranu startowego znajduje się przycisk języka z globusem i kodem bieżącego języka (np. **IT**). Kliknij go, aby otworzyć listę języków, każdy pod własną nazwą, i wybierz jeden jeszcze przed zalogowaniem. Z klawiatury: Enter otwiera listę, strzałki przesuwają zaznaczenie, litera przenosi do języka zaczynającego się na tę literę, Esc zamyka.

### Tworzenie profilu
Przy pierwszym uruchomieniu nie ma jeszcze żadnych profili, dlatego LibrePM od razu wyświetla formularz **„Utwórz swój profil”**. (Jeśli istnieją już inne profile, kliknij **„Utwórz nowy profil”** pod listą).

1. **Nazwa użytkownika** *(wymagane)*: unikatowy identyfikator złożony z co najmniej 3 znaków (np. „mario.rossi”).
2. **Nazwa wyświetlana** *(wymagane)*: jak chcesz być nazywany (np. „Mario Rossi”).
3. **E-mail** *(opcjonalne)*: jeśli go podasz, musi to być prawidłowy adres.
4. **Hasło** *(wymagane)*: co najmniej 8 znaków, w tym co najmniej jedna wielka litera, jedna mała litera, jedna cyfra i jeden znak specjalny (np. `!@#`). Przycisk z okiem pokazuje lub ukrywa wpisywany tekst.
5. Opcjonalnie zaznacz **„Loguj automatycznie przy następnym uruchomieniu”**.
6. Kliknij **„Utwórz profil i zacznij”**.

Jeśli nazwa użytkownika jest już zajęta, LibrePM poinformuje o tym pod polem.

#### Wybierz obszar roboczy (opcjonalnie)
Zaraz po utworzeniu profilu, jeśli dostępny jest więcej niż jeden profil obszaru roboczego, pojawia się ekran **„Wybierz obszar roboczy”**: kliknij profil, który najlepiej odpowiada Twojemu sposobowi pracy, albo **„Pomiń na razie”**. Możesz go później zmienić w **Ustawienia** → **Profil obszaru roboczego** (rozdział 13).

 **Gotowe!** Jesteś zalogowany.

### Logowanie do istniejącego profilu
Jeśli profile już istnieją, zobaczysz ekran **„Wybierz profil”**:
1. Kliknij kartę swojego profilu (ostatnio używany ma plakietkę **„Ostatnio używany”**).
2. Wpisz **Hasło** i kliknij **„Zaloguj się”** (lub naciśnij Enter). **„Anuluj”** zamyka okno.

### Nie pamiętasz hasła?
1. Wybierz swój profil i kliknij **„Nie pamiętasz hasła?”**.
2. W polu **„Potwierdź nazwę użytkownika”** wpisz ponownie nazwę użytkownika profilu (musi się zgadzać).
3. Wpisz **„Nowe hasło”** i **„Potwierdź nowe hasło”** (obowiązują te same zasady co przy tworzeniu profilu).
4. Kliknij **„Resetuj hasło”**: hasło zostanie zmienione, a Ty zostaniesz od razu zalogowany.

### Automatyczne logowanie
Pod listą profili znajduje się pole wyboru **„Loguj automatycznie ostatnio używanym profilem”**. Jeśli jest zaznaczone podczas logowania, przy następnym uruchomieniu LibrePM samodzielnie zaloguje Cię tym profilem, **bez pytania o hasło**: używaj tej opcji tylko na komputerze osobistym. Automatyczne logowanie wyłącza się, gdy użyjesz **Zmień profil** lub **Wyjdź**.

### Usuwanie profilu
Każda karta ma **ikonę kosza** (**„Usuń profil”**). Po potwierdzeniu profil zostaje usunięty: tej operacji nie można cofnąć.

> **Oddzielne profile:** utwórz kilka profili na tym samym komputerze, aby oddzielić działania zawodowe od prywatnych.

---

## Układ interfejsu

Interfejs składa się z czterech obszarów.

### 1. Pasek boczny (po lewej)
Pasek boczny służy do otwierania stron aplikacji, uporządkowanych w grupy Przegląd, Projekty, Planowanie, Współpraca, Nadzór, Narzędzia i Pomoc. Strony pojawiają się w następującej kolejności:
*   **Pulpit**: przegląd Twojej pracy (rozdział 5).
*   **Skrzynka odbiorcza**: szybkie zapisywanie zadań, które później przydzielisz do projektów (rozdział 3).
*   **Projekty**: lista projektów i dostęp do powiązanych danych (rozdział 2).
*   **Karta projektu**: pulpit kierownictwa z kartą projektu, OKR, ryzykami, produktami i planami bazowymi (rozdział 8).
*   **Galeria**: gotowe szablony do szybkiego rozpoczynania nowych projektów (rozdział 10).
*   **Planer**: lista zadań projektu (rozdział 3).
*   **Gantt**: oś czasu z zależnościami i kamieniami milowymi (rozdział 4).
*   **Kanban**: karty przesuwane między kolumnami (rozdział 3).
*   **Kalendarz**: widok kalendarza Twoich zadań i wydarzeń (rozdział 7).
*   **Zasoby**: obciążenie pracą i przydział osób (rozdział 9).
*   **Ewidencja czasu**: stoper i ręczne rejestrowanie przepracowanego czasu (rozdział 20).
*   **Wiadomości**: wspólne rozmowy projektu (rozdział 19).
*   **Notatki**: dokumenty Markdown udostępniane członkom projektu (rozdział 5).
*   **Zespół**: członkowie Twoich projektów i ich role (rozdział 6).
*   **Kontakty**: Twoja sieć innych użytkowników LibrePM (rozdział 6).
*   **Finanse**: budżety, finansowanie i koszty (rozdział 14).
*   **Granty**: konkursy grantowe i związane z nimi zobowiązania (rozdział 15).
*   **Interesariusze**: rejestr i mapa interesariuszy (rozdział 15).
*   **Kontrola zmian**: wnioski o zmianę, gałęzie i decyzje (rozdział 16).
*   **Portfel**: programy grupujące kilka projektów (rozdział 17).
*   **Analityka**: wykresy i statystyki Twojej produktywności (rozdział 11).
*   **Integracje**: kanał kalendarza, import i eksport danych (rozdział 12).
*   **Konflikty synchronizacji**: przegląd ewentualnych konfliktów synchronizacji (rozdział 21).
*   **Ustawienia**: wygląd, bezpieczeństwo, kopia zapasowa i preferencje (rozdział 13).
*   **Przewodniki**: podręcznik użytkownika w języku interfejsu.

Wszystkie pozycje są zawsze widoczne, niezależnie od wybranego profilu obszaru roboczego. Pasek boczny można **zwinąć**, klikając przycisk ze strzałką na dole: pozostają wtedy tylko ikony (najedź na ikonę, aby odczytać jej nazwę).

> **Ostatnia strona:** LibrePM zapamiętuje ostatnio otwartą stronę i wyświetla ją ponownie przy następnym logowaniu.

### 2. Górny pasek (u góry)
Po lewej stronie widać tytuł bieżącej strony. Po prawej:

*   **Działania na stronie**: przyciski, które zmieniają się w zależności od strony (np. „+ Nowy projekt”, wyszukiwanie, filtry).
*   **Dzwonek powiadomień**: czerwona plakietka pokazuje liczbę nieprzeczytanych powiadomień (liczba odświeża się co 30 sekund). Kliknij dzwonek, aby zobaczyć **nieprzeczytane** powiadomienia, każde z powodem, zdaniem mówiącym, kto co zrobił, oraz datą i godziną:
    *   **Wzmianka**: ktoś wspomniał o Tobie, wpisując **@** i Twoją nazwę użytkownika w notatce, komentarzu do zadania lub na stronie wiki.
    *   **Przypisanie**, **Przypomnienie**, **Nowy plik**, **Nowy komentarz**, **Przeglądy i zatwierdzenia**, **Kontakty**: pozostałe powiadomienia pracy zespołowej.
    *   **Obserwowany element**: ktoś inny zmienił obserwowane przez Ciebie zadanie, stronę wiki, dokument, budżet lub nabór.
    *   **Jesteś odpowiedzialny**: wydatki projektu, za który odpowiadasz, osiągnęły próg ostrzegawczy budżetu lub cały plan.
    *   **Otwórz** prowadzi do tego, czego dotyczy powiadomienie, w jego projekcie (dla plików: **Otwórz pliki**). **Oznacz jako przeczytane** i **Oznacz wszystkie jako przeczytane** usuwają je z listy; **Wszystkie powiadomienia** otwiera centrum powiadomień.
*   **Centrum powiadomień**: zbiera wszystkie Twoje powiadomienia, także przeczytane, od najnowszego. Możesz filtrować je według **powodu**, **projektu** i **tylko nieprzeczytanych**, ponownie oznaczać jako nieprzeczytane lub usuwać (po potwierdzeniu). Powiadomienia z projektów, których nie możesz już czytać, nie są wyświetlane.
*   **Obserwuj**: przycisk z okiem przy zadaniach, stronach wiki, dokumentach, budżetach i naborach. Kto obserwuje element, dostaje powiadomienie, gdy inni go zmieniają, dopóki może go czytać; liczba obok mówi, ile osób go obserwuje.
*   **Wspomnij**: w edytorach notatek i wiki otwiera listę osób projektu i dodaje do tekstu **@nazwaużytkownika**. Przy zapisie powiadomienie dostają tylko osoby wspomniane po raz pierwszy, które mogą czytać ten tekst.
*   **Panel ▸ / Panel ◂**: pokazuje lub ukrywa panel informacyjny po prawej stronie.
*   **Menu profilu**: Twoje inicjały w kółku. Kliknij je, aby otworzyć menu zawierające:
    *   Twoje imię i nazwisko oraz nazwę użytkownika u góry.
    *   **Ustawienia**: otwiera stronę Ustawienia.
    *   **Informacje o LibrePM**: okno z wersją, witryną internetową, prawami autorskimi, licencją i przyciskiem **„Darowizny”**.
    *   **Otwórz folder danych**: wyświetla w komunikacie ścieżkę folderu, w którym LibrePM przechowuje Twoje dane.
    *   **Eksportuj dane (JSON)**: szybko eksportuje wszystkie projekty profilu do pliku JSON, podobnie jak **„Eksportuj JSON”** w Integracjach (rozdział 12). Pełną kopię zapasową bazy danych wykonasz w Ustawieniach (rozdział 13).
    *   **Zmień profil**: wraca do ekranu wyboru profilu (z potwierdzeniem).
    *   **Wyjdź**: kończy sesję (z potwierdzeniem) i wyłącza automatyczne logowanie.

### 3. Obszar roboczy (pośrodku)
Główny obszar wyświetla wybraną stronę, na przykład karty projektów lub listę Planera.

### 4. Prawy panel (po prawej stronie)
**Wesprzyj LibrePM** pozostaje na górze prawego panelu i otwiera wewnętrzne okno wsparcia. Informacje kontekstowe przewijają się pod przyciskiem, nie zasłaniając go. Gdy panel jest ukryty, polecenie pozostaje dostępne na dole lewego paska bocznego.

Po prawej stronie ekranu znajduje się **panel informacyjny**, który dostosowuje się do otwartej strony. Może pokazywać szczegóły wybranego elementu, statystyki i wskazówki. Na dole podaje, czy baza danych, usługa i sieć są dostępne. W wąskim oknie jest początkowo zamknięty i otwiera się nad stroną.

Możesz go w każdej chwili pokazać lub ukryć przyciskiem **„Panel”** na górnym pasku albo zamknąć klawiszem **Esc**.

---

## Paleta poleceń

LibrePM ma **paletę poleceń**: pasek szybkiego wyszukiwania, który pozwala błyskawicznie przechodzić między stronami i znajdować elementy.

### Jak ją otworzyć:
Naciśnij **Ctrl+K** (lub **Cmd+K** na Macu). Naciśnij ponownie **Ctrl+K** lub **Esc**, aby ją zamknąć.

### Co można zrobić:
*   **Przy pustym polu** widzisz **Działania** (**Nowy projekt**, **Nowe spotkanie** w aktywnym projekcie, **Zarejestruj czas**, **Eksportuj dane**), **ostatnie** elementy otwarte z palety oraz **Przejdź do:** dla każdej strony, którą masz, w tym **Powiadomienia** (strony wyłączonych modułów się nie pojawiają).
*   **Pisząc**, filtrujesz działania i strony; pierwsze działanie zmienia się w **Utwórz zadanie „tekst”**: po naciśnięciu **Enter** zadanie powstaje w aktywnym projekcie i otwiera się w Plannerze. Od 2 znaków LibrePM przeszukuje także **zadania, notatki, strony wiki, dokumenty, spotkania, nabory i interesariuszy**, tylko tam, gdzie Twoja rola może je czytać; wybierz wynik, aby otworzyć go w jego projekcie.
*   Gdy wyszukiwanie znajdzie zadania, pierwsze trzy pojawiają się też wśród akcji jako **Przypisz do mnie: …**: wybierz, aby przejąć zadanie (jeśli Twoja rola może je zmieniać).
*   **Strzałkami** poruszasz się po liście, **Enter** wybiera; **Tab** przechodzi między polem a listą wyników, **Esc** zamyka i przywraca fokus tam, gdzie był.

---

## Skróty klawiaturowe

| Skrót | Działanie |
|----------|--------------|
| **Ctrl+K** | Otwiera i zamyka paletę poleceń |
| **Ctrl+N** | Przechodzi do **Planera** |
| **Ctrl+Shift+N** | Przechodzi do **Notatek** |
| **Ctrl+L** | Blokuje sesję: od razu wraca do wyboru profilu (bez potwierdzenia) i wyłącza automatyczne logowanie |
| **Esc** | Zamyka prawy panel, paletę poleceń lub otwarte okno dialogowe |

Na Macu używaj **Cmd** zamiast **Ctrl**.

---

## Krok 4: Jasny i ciemny (motywy)

LibrePM obsługuje dwa motywy wizualne:
*   **Jasny**: przejrzysty i jasny, idealny do pracy w ciągu dnia.
*   **Ciemny**: łagodny dla oczu, doskonały do pracy późnym wieczorem (jest to motyw domyślny).

Motyw zmienisz w **Ustawienia** → **Wygląd** → **Motyw**. Podgląd działa natychmiast; pamiętaj o zapisaniu zmian (rozdział 13).

---

## Krok 5: Twój język

LibrePM jest dostępny w języku włoskim, angielskim, niemieckim, hiszpańskim, francuskim, niderlandzkim, polskim i portugalskim. Język wybierzesz w **Ustawienia** → **Wygląd** → **Język**; na ekranie startowym użyj przycisku języka w prawym górnym rogu.

> **Uwaga:** na stronie **Przewodniki** możesz wybrać język podręcznika w osobnym selektorze, niezależnie od języka interfejsu.

---

## Wspieranie LibrePM

Przy pierwszym otwarciu aplikacji po zalogowaniu w każdym miesiącu kalendarzowym wyświetla się prośba o wsparcie projektu. Dotyczy to również automatycznego logowania i jest liczone osobno dla każdego profilu na tym urządzeniu. Zamknij prośbę przyciskiem **Kontynuuj pracę**, przyciskiem zamykania, klawiszem **Esc** lub kliknięciem poza oknem. Nie ma ustawienia, które wyłączałoby kolejne comiesięczne prośby.

Przycisk **Wesprzyj LibrePM** na pasku bocznym otwiera okno w dowolnym momencie, także gdy nawigacja jest zwinięta. Rozdział 13 opisuje kwoty i sposób płatności. Wpłaty są dobrowolne i potwierdzane w serwisie PayPal; aplikacja nie inicjuje automatycznych płatności.

## Następny rozdział

Zobacz rozdział 2: **Projekty**.
