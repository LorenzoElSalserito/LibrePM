# Rozdział 15: Granty i interesariusze

Strony **Granty** i **Interesariusze** obejmują finansowanie, wymagania, zobowiązania oraz osoby zaangażowane w projekt.

Podobnie jak strona Finanse, obie działają na **aktywnym projekcie** (wybranym w selektorze projektu w widokach Planner, Kanban, Gantt lub Charter albo przez otwarcie projektu z **Projekty**). Bez projektów pokazują komunikat *"Wybierz projekt"*.

To, kto może co zmieniać, zależy od roli w projekcie: osoba z dostępem do odczytu widzi wszystko, a pola, formularze dodawania i przyciski usuwania pojawiają się tylko osobom uprawnionym do zmiany grantów lub interesariuszy. Każde usunięcie najpierw prosi o potwierdzenie. Gdy serwer odrzuca wartość (błędny zakres dat, nieznaną walutę, ujemną kwotę), pole wraca do zapisanej wartości, a komunikat podaje przyczynę.

---

## Strona Granty

Na górze znajdziesz trzy karty: **Nabory**, **Zobowiązania** i **Sprawozdawczość**.

### Nabory

Po lewej jest lista **Nabory grantowe**: każdy nabór pokazuje tytuł, status, grantodawcę i termin. Aby dodać nabór, wpisz tytuł w polu nad listą i kliknij **Dodaj**. Wybierz nabór, aby po prawej otworzyć jego dane.

#### Dane naboru

Formularz **Dane naboru** zawiera:

*   **Tytuł** (wymagany) i **Status**: Zidentyfikowany, W ocenie, W przygotowaniu, Złożony, Przyznany, Odrzucony, Zamknięty.
*   **Grantodawca** i **Kod naboru u grantodawcy**.
*   **Termin** oraz **Data rozpoczęcia** i **Data zakończenia** finansowanej działalności.
*   **Dostępny budżet**, **Przyznana kwota** i **Współfinansowanie**, wraz z **Waluta**.
*   **Strona naboru**, **Opis** i **Notatki**.

Zmień potrzebne pola, a następnie kliknij **Zapisz zmiany**; **Cofnij zmiany** przywraca zapisane wartości. Wyczyszczenie daty lub kwoty usuwa ją. Koniec nie może przypadać przed początkiem.

**Usuń**, w prawym górnym rogu danych, usuwa nabór wraz z jego wymaganiami i wnioskami, po potwierdzeniu.

#### Kwalifikowalność

Lista **Kwalifikowalność** wymienia, czego wymaga nabór. Dodaj wymaganie przyciskiem **Nowe wymaganie**; przy każdym możesz:

*   zaznaczyć je, gdy jest spełnione;
*   zmienić jego treść i typ (Kwalifikowalność, Dokument, Budżet, Partner, Techniczne);
*   oznaczyć je jako **Obowiązkowe** lub opcjonalne;
*   wpisać **Dowód**, który je potwierdza (dokument, odnośnik);
*   usunąć je.

Etykieta obok tytułu podaje werdykt: **Kwalifikuje się**, gdy wszystkie wymagania obowiązkowe są spełnione, w przeciwnym razie liczbę brakujących wymagań obowiązkowych. Wymagania opcjonalne nigdy nie blokują wniosku.

#### Wnioski

Wniosek zaczyna jako **wersja robocza**: wpisz notatkę w **Notatki do nowej wersji roboczej** i kliknij **Nowa wersja robocza**. Wersję roboczą można usunąć albo wysłać przyciskiem **Wyślij**, gdy nabór się kwalifikuje. Wysłanie zapisuje, kto i kiedy wysłał, oraz zmienia status naboru na *Złożony*, jeśli był jeszcze identyfikowany, oceniany lub przygotowywany.

Wysłany wniosek pozostaje w rejestrze: można go tylko **wycofać**, po potwierdzeniu, a wycofany wniosek już się nie zmienia.

#### Projekt naboru

Gdy nabór jest **Przyznany**, pojawia się panel **Projekt naboru**. Wpisz **Nazwa projektu**, w razie potrzeby wybierz **Szablon** i kliknij **Uruchom projekt**. Nowy projekt otrzymuje:

*   nabór, już przyznany, wraz z jego wymaganiami;
*   przyznaną kwotę jako dotację w swoim finansowaniu oraz współfinansowanie, jeśli jest.

Nabór uruchamia tylko jeden projekt: potem panel pokazuje **Otwórz projekt**, który prowadzi do pulpitu tego projektu. Ponowne uruchomienie, także z innego urządzenia, otwiera ten sam projekt zamiast tworzyć drugi.

Gdy nabór pochodzi z AssociaGo, notatka pod tytułem wskazuje wniosek, z którego pochodzi.

### Zobowiązania

Tutaj zapisujesz to, co projekt jest winien grantodawcom: sprawozdania, promocję, kontrole. Wpisz tytuł w **Nowe zobowiązanie**, wybierz **Termin**, jeśli jest, i kliknij **Dodaj**. W tabeli możesz zmienić:

*   **Tytuł** i **Typ**: Umowne, Grantowe, Regulacyjne, Sprawozdawcze.
*   **Termin**: wyczyszczenie usuwa termin.
*   **Dni przypomnienia przed**: ile dni wcześniej przychodzi przypomnienie (od 0 do 365).
*   **Odpowiedzialny**: osoba z projektu; gdy nikt nie jest wybrany, odpowiada **Właściciel projektu**.
*   **Status**: Oczekujące, W toku, Ukończone.

Zobowiązanie po terminie i nieukończone samo pokazuje etykietę **Po terminie**: nie ustawiasz jej ręcznie.

#### Przypomnienia

Od podanej liczby dni przed terminem osoba odpowiedzialna (lub właściciel projektu) otrzymuje przypomnienie raz dla każdego terminu: komunikat w aplikacji, powiadomienie systemowe, jeśli jest włączone w preferencjach powiadomień, oraz wpis pod dzwonkiem. **Otwórz** w dzwonku prowadzi wprost do zobowiązań projektu. Zmiana terminu lub dni przypomnienia ponownie uzbraja przypomnienie.

### Sprawozdawczość

Tabela **Okresy sprawozdawcze** pokazuje okresy, z których składasz sprawozdania. Wypełnij **Nowy okres**, **Od**, **Do** oraz, jeśli go znasz, **Termin sprawozdania**, i kliknij **Dodaj**. Każde pole okresu pozostaje edytowalne w jego wierszu: nazwa, daty, termin sprawozdania (który można wyczyścić) i **Status**: Nadchodzący, Otwarty, Złożony, Zaakceptowany.

---

## Strona Interesariusze

Na górze znajdziesz cztery karty: **Mapa interesariuszy**, **Sponsorzy**, **Darczyńcy** i **Partnerzy**. Pola zapisują się po ich opuszczeniu, listy i pola wyboru od razu po zmianie.

### Mapa interesariuszy

#### Macierz

**Macierz wpływu / zainteresowania** jest tabelą: wiersze to poziomy wpływu (Krytyczny, Wysoki, Średni, Niski), kolumny to poziomy zainteresowania (Niskie, Średnie, Wysokie). Każda komórka wymienia z nazwy interesariuszy, którzy się w niej znajdują. Wybranie nazwy, myszą lub klawiszami Tab i Enter, przenosi do wiersza tej osoby w rejestrze.

Kolory komórek odpowiadają czterem typowym podejściom, opisanym w legendzie pod macierzą i w kolumnie **Podejście** rejestru:

*   **Zarządzaj ściśle**: wpływ wysoki lub krytyczny, zainteresowanie wysokie.
*   **Utrzymuj zadowolenie**: wpływ wysoki lub krytyczny, zainteresowanie niższe.
*   **Informuj na bieżąco**: wpływ niższy, zainteresowanie wysokie.
*   **Monitoruj**: wszyscy pozostali.

#### Rejestr

Wpisz nazwę w **Nowy interesariusz** i kliknij **Dodaj**. Kolumny: **Nazwa**, **Organizacja**, **Rola**, **Wpływ**, **Zainteresowanie**, **Podejście** i **Kanał** (E-mail, Telefon, Spotkanie, Portal). Zmiana wpływu lub zainteresowania przesuwa osobę w macierzy. Strzałka na końcu wiersza otwiera **Strategia zaangażowania** i **Notatki**.

### Sponsorzy

Wpisz nazwę w **Nowy sponsor** i kliknij **Dodaj**. Każdy sponsor ma kartę z polami **Nazwa**, **Typ** (Firma, Osoba prywatna, Fundacja, Administracja publiczna, Inny), **Organizacja**, **Kontakt**, **E-mail** i **Notatki**.

W sekcji **Zobowiązania** przycisk **Dodaj zobowiązanie** zapisuje, co sponsor obiecał: **Opis**, **Kwota**, **Waluta**, **Status** (Zaproponowane, Uzgodnione, Aktywne, Zrealizowane, Wycofane) i **Data zawarcia umowy**. Usunięcie sponsora usuwa także jego zobowiązania.

### Darczyńcy

Wpisz nazwę w **Nowy darczyńca** i kliknij **Dodaj**. Każdy darczyńca ma kartę z polami **Nazwa**, **Typ**, **Organizacja**, **Telefon**, **E-mail** i **Notatki**.

W sekcji **Darowizny** przycisk **Dodaj darowiznę** zapisuje dar: **Data**, **Kwota**, **Waluta**, **Ograniczone** dla środków o określonym przeznaczeniu, samo **Ograniczenie** i **Notatki**. Usunięcie darczyńcy usuwa także jego darowizny.

#### Wspierający wspólni z innymi projektami

Sponsor lub darczyńca zarejestrowany przez inny projekt, ale powiązany z tym projektem zobowiązaniem lub darowizną, pojawia się z notatką: tutaj jego karta jest tylko do odczytu, a jego zobowiązania lub darowizny na rzecz tego projektu można nadal zmieniać. Usunąć go można tylko w projekcie, który go zarejestrował, i tylko gdy nie ma już nic w innych projektach.

### Partnerzy

Tabela **Organizacje partnerskie** służy projektom realizowanym w konsorcjum. Wpisz nazwę w **Nowy partner** i kliknij **Dodaj**. Kolumny: **Nazwa**, **Kraj**, **Rola** (Koordynator, Partner, Partner stowarzyszony, Podwykonawca), **Kontakt**, **E-mail**, **Udział w budżecie** i **Notatki**.

---

## Na pulpicie

Panel **Pokrycie finansowaniem** na pulpicie pokazuje, jaką część budżetu pokrywa aktywne finansowanie, w walucie budżetu, wraz z pozostałą luką. Finansowanie w innych walutach nie jest przeliczane: panel podaje, ile źródeł pominął. **Otwórz finansowanie** prowadzi do karty Finansowanie na stronie Finanse. Panel widzą tylko osoby uprawnione do odczytu budżetu.

## W eksporcie

Nabory z wymaganiami i wnioskami, zobowiązania, okresy sprawozdawcze, interesariusze, partnerzy, sponsorzy z ich zobowiązaniami oraz darczyńcy z ich darowiznami przenoszą się z projektem w eksporcie obszaru roboczego i wracają przy imporcie. Zobowiązania wracają bez osoby odpowiedzialnej i powiązań, które należą do pierwotnego obszaru roboczego.

---

## Następny rozdział

Zobacz rozdział 16: **Kontrola zmian i gałęzie**.
