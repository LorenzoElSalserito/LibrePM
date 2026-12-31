# Rozdział 6: Zespół i współpraca

**Zespół** łączy osoby i role z projektami. Członkowie wirtualni reprezentują zasoby bez konta; uprawnienia określają działania dostępne dla każdego członka.

> **Prawdziwa współpraca:** użytkownicy LibrePM, których możesz znaleźć i dodać, to ci, którzy korzystają z **tej samej bazy danych**: inne profile utworzone na tym komputerze lub, jeśli administrator skonfigurował współdzieloną bazę MariaDB, współpracownicy korzystający z tego samego serwera. Zobacz rozdział 21.

---

## Strona Zespół

Kliknij **„Zespół”** na pasku bocznym (tytuł strony to **„Zarządzanie zespołem”**). Tutaj decydujesz, kto ma dostęp do Twoich projektów i z jaką rolą.

### Tabela zespołu
Główny widok to tabela z członkami wszystkich Twoich aktywnych projektów (jeden wiersz na parę członek–projekt):

| Kolumna | Co pokazuje |
|--------|---------------|
| **Członek** | Awatar (kółko z inicjałami), nazwa wyświetlana i @nazwa_użytkownika |
| **Typ konta** | Plakietka **„LibrePM”** (rzeczywisty użytkownik) lub **„Lokalny”** (użytkownik wirtualny) |
| **Projekt** | Projekt, którego dotyczy to członkostwo |
| **Rola** | Plakietka **„Właściciel”** dla właściciela; dla pozostałych lista rozwijana z rolami **Administrator**, **Edytor**, **Obserwator** |
| **Rola systemowa** | Opcjonalna lista rozwijana (**„Brak”** lub rola systemowa); niedostępna dla właściciela |
| **Działania** |  **„Edytuj członka”** (tylko użytkownicy lokalni) i  **„Usuń z projektu”** (niedostępne dla właściciela) |

### Filtrowanie według projektu
Użyj **selektora projektu** w lewym górnym rogu, aby wyświetlić tylko członków jednego projektu, lub wybierz **„Wszystkie projekty”**, aby zobaczyć wszystkich.

---

## Role i uprawnienia

Każdy członek projektu ma **rolę w projekcie**:

| Rola | Co może robić |
|------|------------------|
| **Właściciel** (OWNER) | Wszystko. Osoba, która utworzyła projekt; jej roli nie można zmienić i nie można jej usunąć. Tylko właściciel może **dodawać** i **usuwać** członków. |
| **Administrator** (ADMIN) | Wszystkie uprawnienia do treści projektu, a także możliwość **zmiany ról** innych członków. |
| **Edytor** (EDITOR) | Może czytać i modyfikować treści projektu (zadania, notatki, wiadomości...). Jest to domyślna rola nowych członków. |
| **Obserwator** (VIEWER) | Dostęp tylko do odczytu: widzi treści, ale nie może ich modyfikować ani pisać. |

### Zmiana roli
W kolumnie **Rola** wybierz nową wartość z listy rozwijanej. Zmiana następuje natychmiast (pojawia się komunikat „Zaktualizowano rolę”). Role może zmieniać tylko **Właściciel** projektu lub **Administrator**: w przypadku innych osób operacja zostaje odrzucona z błędem.

### Rola systemowa (opcjonalna)
Kolumna **Rola systemowa** przypisuje członkowi rolę z katalogu (na przykład **Menedżer finansowy** lub **Planer**). Jeśli jest ustawiona, członkowie, którzy nie są Właścicielem ani Administratorem, otrzymują uprawnienia z tej roli zamiast z roli projektowej. Pozostaw **„Brak”**, aby po prostu używać roli projektowej. Ról dostarczonych z LibrePM nie można zmieniać ani usuwać.

### Raport uprawnień
Pod tabelą zespołu sekcja **Role i uprawnienia** pokazuje, co może robić rola projektowa, rola z katalogu lub pojedynczy członek wybranego projektu: dla każdego obszaru (zadania, notatki, budżety, Gantt...) podaje, czy dozwolony jest odczyt i edycja. Zadania, notatki i wpisy czasu nie mają własnego uprawnienia do odczytu: czyta je każdy, kto może czytać projekt. Dla członka pokazuje rzeczywiste uprawnienia, te same, które LibrePM stosuje przy zapisie. **Eksportuj CSV** pobiera pełną tabelę wszystkich ról do otwarcia w arkuszu kalkulacyjnym; **Drukuj** drukuje tylko raport.

Osoby z rolą **Obserwator** widzą zadania, ale nie polecenia, które je zmieniają: w Plannerze i na tablicy Kanban brakuje przycisku nowego zadania, przeciągania i menu akcji, a komunikat przypomina, że dostęp jest tylko do odczytu.

Jeśli Twoja rola nie obejmuje jakiegoś obszaru projektu (na przykład Finansów lub Grantów), strona o tym informuje. Jeśli Twoja rola nie pozwala otworzyć projektu, informuje o tym jego karta na stronie **Projekty**.

---

## Dodawanie członków zespołu

Kliknij przycisk **„+ Nowy członek”** w prawym górnym rogu. Otworzy się okno **„Dodaj członka do zespołu”**:

### 1. Wybierz projekt
Najpierw w polu **„Projekt \*”** wybierz projekt, do którego chcesz dodać członka (wymagane).

### 2. Wybierz typ członka
Przełącznik pozwala wybrać jeden z dwóch trybów:

#### Połącz użytkownika LibrePM (znajomego)
Użyj tego trybu, aby dodać kogoś, kto już istnieje:
*   Lista rozwijana **„Wybierz kontakt \*”** pokazuje dwie grupy: **„Kontakty”** (Twoje połączone kontakty LibrePM) i **„Członkowie wirtualni”** (już utworzeni przez Ciebie użytkownicy lokalni).
*   Osoby, które są już członkami wybranego projektu, są wyświetlane jako nieaktywne.
*   Kliknij **„Dodaj do zespołu”**. Członek zostaje dodany z rolą **Edytor**; możesz ją od razu zmienić w tabeli.

> **Uwaga:** rzeczywisty użytkownik LibrePM musi najpierw znaleźć się wśród Twoich **Kontaktów** (zobacz niżej). Jeśli nie masz jeszcze żadnych połączeń, okno dialogowe Cię o tym poinformuje.

#### Utwórz lokalnego użytkownika (wirtualnego)
Użyj tego trybu, aby dodać **członka zastępczego**: kogoś, kto nie korzysta z LibrePM, ale musi występować w projekcie:
*   Wpisz **„Nazwa wyświetlana \*”** (np. „Jan Kowalski (zewnętrzny)”).
*   Wpisz **„Identyfikator użytkownika \*”** (np. „jan.kowalski.ext”); musi być unikatowy w systemie.
*   Kliknij **„Utwórz lokalnego”**. Użytkownik zostaje utworzony i dodany do projektu jako **Edytor**.

Użytkownicy lokalni nie mogą się logować. Przydają się w przypadku:
*   Zewnętrznych interesariuszy lub dostawców, którzy nie korzystają z aplikacji.
*   Przydzielania zadań osobom, które jeszcze nie korzystają z LibrePM.
*   Planowania i przydzielania zasobów, zanim zespół zostanie w pełni skompletowany.

> **Uprawnienia:** tylko **Właściciel** projektu może dodawać członków.

### Zrozumienie typów
**Prawy panel** strony („Zarządzanie członkami”) wyjaśnia różnicę:
*   **LibrePM — Rzeczywisty użytkownik**: jeden z Twoich kontaktów LibrePM z własnym kontem.
*   **Lokalny — Wirtualny użytkownik**: członek zastępczy bez logowania, służący do przydzielania zadań zasobom zewnętrznym.

---

## Edytowanie użytkownika lokalnego

W przypadku użytkowników lokalnych przycisk  **„Edytuj członka”** otwiera okno, w którym możesz:
*   Zmienić pola **„Nazwa wyświetlana \*”** i **„Identyfikator użytkownika \*”**.
*   Zaznaczyć lub odznaczyć **Projekty**, do których należy użytkownik (nowo zaznaczone projekty dodają go jako Edytora, odznaczone go usuwają).

Kliknij **„Zapisz zmiany”**, aby potwierdzić.

---

## Usuwanie członków
Aby usunąć członka z projektu:
1. Znajdź go w tabeli.
2. Kliknij **ikonę kosza** w kolumnie Działania.
3. Potwierdź usunięcie.

> **Uwaga:** tylko **Właściciel** może usuwać członków, a samego Właściciela nie można usunąć.

---

## Współpracownicy zewnętrzni

Pod tabelą członków znajduje się sekcja **„Współpracownicy zewnętrzni”**: rejestr osób z zewnątrz (konsultantów, recenzentów, partnerów), które uczestniczą w pracy, nie będąc członkami projektu.

1. Kliknij **„+ Dodaj zewnętrznego”**.
2. Wypełnij pola **„Nazwa wyświetlana \*”**, **E-mail**, **Organizacja**.
3. Opcjonalnie wybierz **Rolę systemową**.
4. Wybierz **Zakres**: **Projekt**, **Produkt** lub **Do przeglądu**, oraz **Powiązany podmiot** (dla zakresu Projekt jest to projekt lub **„Wszystkie”**; dla pozostałych identyfikator elementu).
5. Kliknij **„Dodaj zewnętrznego”**.

Tabela pokazuje nazwę, e-mail, organizację, rolę systemową i zakres. Przycisk **„Odbierz dostęp”** usuwa współpracownika z rejestru (z potwierdzeniem).

> **Uwaga:** współpracownicy zewnętrzni stanowią rejestr informacyjny: nie otrzymują konta ani dostępu do aplikacji.

---

## Kontakty: Twoja sieć zawodowa

Przejdź do strony **„Kontakty”** na pasku bocznym. Tutaj zarządzasz swoją siecią użytkowników LibrePM i członkami wirtualnymi.

### Lewa kolumna: Twoja sieć

#### Otrzymane zaproszenia
Jeśli ktoś wysłał Ci zaproszenie do kontaktu, zobaczysz kartę **„Otrzymane zaproszenia”** zawierającą:
*   Imię i nazwisko oraz nazwę użytkownika tej osoby.
*   Przycisk **„Akceptuj”**: dodaje ją do Twojej sieci.
*   Przycisk **„Odrzuć”**: odrzuca zaproszenie.

Nowe zaproszenia i zaakceptowane połączenia trafiają także jako powiadomienia do dzwonka (rozdział 1).

#### Twoje kontakty
Lista połączonych kontaktów, każdy z awatarem, nazwą wyświetlaną i nazwą użytkownika oraz przyciskiem **„Usuń”** (czerwona ikona osoby), który zrywa połączenie.

#### Członkowie wirtualni
Karta **„Członkowie wirtualni”** wyświetla utworzonych przez Ciebie użytkowników lokalnych (plakietka **„Wirtualny”**):
*    **Edytuj**: zmiana nazwy wyświetlanej i nazwy użytkownika.
*    **Usuń**: usunięcie członka wirtualnego (z potwierdzeniem).
*   Na dole karty możesz utworzyć nowego członka, wpisując **Nazwę wyświetlaną** i **Nazwę użytkownika** i klikając **„Utwórz”**. Jeśli masz aktywne projekty, od razu otworzy się okno **„Przypisz do projektów”**: zaznacz projekty i kliknij **„Przypisz”** (członek zostanie dodany jako Edytor) albo kliknij **„Pomiń”**.

### Prawa kolumna: wyszukiwanie i nawiązywanie kontaktu

#### Wyszukiwanie kontaktów
*   Wpisz co najmniej 2 znaki **nazwy użytkownika, imienia i nazwiska lub adresu e-mail** w polu **„Nazwa użytkownika lub e-mail...”**.
*   Kliknij **„Szukaj...”** (lub naciśnij Enter).
*   W wynikach (z wyłączeniem Ciebie, istniejących kontaktów i oczekujących zaproszeń) kliknij **„Wyślij zaproszenie”**, aby wysłać zaproszenie.

#### Wysłane zaproszenia
Pod wynikami widzisz oczekujące **„Wysłane zaproszenia”** („Do: nazwa”) z plakietką **„Oczekujące”**.

---

## Następny rozdział

Zobacz rozdział 7: **Kalendarz**.


## Informacja o prywatności

Przed otwarciem danych osób na stronach Zespół, Kontakty lub Interesariusze wybierz **Otwórz rejestr osób**, przeczytaj informację i zaznacz wymagane pole wyboru potwierdzenia. Wcześniej rekordy nie są wyświetlane. Klawisz Esc, kliknięcia poza oknem i skróty nawigacyjne nie zamykają informacji; aby kontynuować, wymagane jest potwierdzenie.

Potwierdzenie dotyczy profilu właściciela rejestru na tym urządzeniu i zapisuje datę w formacie ISO. Inny profil potwierdza osobno. **Informacja o prywatności** w każdym rejestrze ponownie otwiera informację i udostępnia szablon ODT. Aplikacja nie przekazuje informacji osobom ani nie zbiera za Ciebie ich podpisów.
