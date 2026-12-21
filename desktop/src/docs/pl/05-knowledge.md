# Rozdział 5: Notatki, wskaźniki i zarządzanie danymi

**Notatki** przechowują dokumenty i informacje powiązane z projektami lub zadaniami. Ten rozdział omawia także wskaźniki, Markdown i narzędzia eksportu.


---

## Notatki

**Notatki** to strony, na których możesz pisać, co tylko chcesz, w formacie Markdown.
Przykład: „Pomysły na nowe logo”, „Protokół ze spotkania”, „Dlaczego wybraliśmy tego dostawcę”.

Przejdź do strony **„Notatki”** na pasku bocznym: tytuł strony to **„Notatki i aktualności”**.

> **Wymagany jest projekt:** strona Notatki zawsze działa w kontekście **bieżącego projektu**. Jeśli nie masz jeszcze projektu, zobaczysz komunikat *„Wybierz lub utwórz projekt, aby zarządzać notatkami.”*
Wyszukiwanie na stronie Notatki obejmuje udostępnione notatki projektu zgodnie z uprawnieniami dostępu. Wyszukiwanie osobiste zwraca wyłącznie Twoje własne, nieusunięte notatki według tytułu lub treści; `%`, `_` i `!` są traktowane jako zwykłe znaki i nie poszerzają wyników.


### Jak utworzyć notatkę
1. Kliknij **„Nowa notatka”** w prawym górnym rogu.
2. Okno dialogowe prosi o podanie:
    *   **Tytuł** (wymagany): nadaj notatce nazwę (np. „Pomysły na logo”).
    *   **Typ notatki**: jakiego rodzaju jest to notatka? Wybierz spośród: *Memo* (domyślny), *Uzasadnienie*, *Notatka ze spotkania*, *Notatka o ryzyku*, *Notatka grantowa*, *Notatka dla sponsora*, *Notatka audytowa*, *Decyzja* i *Brief*.
    *   **Powiąż z**: powiąż notatkę z **Bieżącym projektem** lub z **Konkretnym zadaniem**.
    *   Jeśli wybierzesz „Konkretne zadanie”, pojawi się lista rozwijana z zadaniami projektu.
3. Kliknij **„Utwórz notatkę”**.

> **Wskazówka:** jeśli pasek boczny jest już przefiltrowany według zadania, okno dialogowe wstępnie wybiera to zadanie.

Notatki możesz tworzyć także w innych miejscach aplikacji: na karcie notatek w **edytorze zadań** (rozdział 3) oraz w sekcji **„Notatki projektu”** na Pulpicie (zobacz niżej).

### Powiązania notatek
Notatki nie istnieją w próżni: zawsze są powiązane z **projektem** lub **zadaniem**.
Przykład: notatka „Pomysły na logo” należy do projektu „Strona internetowa”.

### Notatki udostępniane zespołowi
Notatki są udostępniane wszystkim **członkom projektu** (rozdział 6):
*   Każdy członek (Właściciel, Edytor lub Obserwator) może **czytać** notatki projektu i jego zadań.
*   Tylko **autor** notatki może ją edytować lub usunąć.
*   Gdy ktoś utworzy notatkę, pozostali członkowie projektu otrzymują **powiadomienie** w dzwonku.

> **Notatki to nie wiadomości:** notatki są dokumentami dołączonymi do projektu lub zadania. Do swobodnej rozmowy z zespołem używaj strony **Wiadomości** (rozdział 19).

### Zakresy notatek (aktualności)
Strona Notatki ma po lewej stronie pasek boczny z trzema **przyciskami zakresu**:
*   **Wszystkie**: wszystkie notatki w projektach, których jesteś członkiem.
*   **Skrzynka odbiorcza**: notatki napisane przez **innych** członków w Twoich projektach.
*   **Wysłano**: notatki napisane przez **Ciebie**.

> **Uwaga:** aktualności obejmują notatki ze **wszystkich** projektów, do których należysz, a nie tylko z bieżącego. Zmiana zakresu resetuje filtr kontekstu.

### Filtry
Pod przyciskami zakresu możesz dodatkowo zawęzić listę:
*   **Wszystkie konteksty**: aktualności wybranego zakresu.
*   **Projekt**: tylko notatki dołączone bezpośrednio do bieżącego projektu.
*   **Zadanie**: tylko notatki jednego zadania (pojawia się lista rozwijana **„Wybierz zadanie...”**, aby je wskazać).
*   **Wszystkie typy**: menu do wyświetlania tylko jednego typu notatek (np. tylko *Decyzji*).
*   **Tylko dowody** (ikona tarczy): pokazuje tylko notatki oznaczone jako dowody.

W prawym górnym rogu znajduje się również pole **„Szukaj w notatkach...”**, które filtruje notatki według tytułu i treści.

### Lista notatek
Każda notatka na liście pokazuje tytuł, podgląd treści i datę ostatniej modyfikacji. Ponadto:
*   **Zielona lewa krawędź** oznacza Twoje notatki, a **szara** notatki innych osób (przy nich wyświetla się także nazwisko autora).
*   Ikona tarczy oznacza notatkę będącą **Dowodem**, a kłódka notatkę **Zamrożoną**.

### Edytor
Gdy wybierzesz notatkę, w głównym obszarze pojawia się edytor Markdown. Masz do dyspozycji **trzy tryby** (przyciski w prawym górnym rogu):
*   **Edytor**: pisanie i edytowanie źródła Markdown.
*   **Edytor + podgląd**: edytor i podgląd na żywo obok siebie.
*   **Podgląd**: tylko wyrenderowany wynik.

Obok tytułu możesz zmienić **typ** notatki. Przycisk **„Zapisz”** zmienia kolor na **zielony**, gdy są niezapisane zmiany, i pokazuje **„Zapisano”**, gdy wszystko jest aktualne.

> **Tylko do odczytu**: jeśli notatkę napisał ktoś inny, możesz ją czytać, ale nie edytować. Obok tytułu pojawia się plakietka **„Tylko do odczytu”**, a edytor pokazuje wyłącznie podgląd.

### Dowody, zamrażanie i wersje
Przy własnych notatkach masz do dyspozycji kilka narzędzi nadzoru:
*   **Oznacz jako dowód** (ikona tarczy): oznacza notatkę jako dowód w dokumentacji (np. protokół, który trzeba przechowywać). Kliknij ponownie, aby wybrać **„Usuń oznaczenie dowodu”**.
*   **Zamroź notatkę** (ikona kłódki): blokuje notatkę. Notatki **Zamrożonej** nie można edytować, dopóki jej nie odblokujesz przyciskiem **„Odmroź notatkę”**.
*   **Wersje** (ikona zegara, dostępna dla wszystkich): otwiera panel historii. Za każdym razem, gdy zapisujesz zmianę treści, LibrePM zapisuje ponumerowaną wersję. Kliknij wersję, aby wczytać ją z powrotem do edytora, a następnie kliknij **„Zapisz”**, aby ją przywrócić.

### Usuwanie notatek
Notatki, których jesteś autorem, możesz usunąć, klikając **ikonę kosza** przy notatce na liście. Zostaniesz poproszony o potwierdzenie.

### Kto czyta notatkę
Przycisk obok typu notatki pokazuje, kto może ją czytać; autor zmienia to w każdej chwili:
*   **Wszyscy w projekcie**: każdy, kto czyta projekt, jak dotąd.
*   **Zespół projektu**: tylko członkowie, którzy mogą pisać notatki.
*   **Wybrane role**: tylko zaznaczone role (właściciel, administrator, edytor, czytelnik i role z katalogu).

Autor zawsze czyta swoje notatki. Kto nie może czytać notatki, nie widzi jej na listach, w wyszukiwaniu, w kanale ani w powiadomieniach.

---

## Wiki, dokumenty i archiwum plików

U góry strony Notatki, przy otwartym projekcie, cztery przyciski zmieniają widok: **Notatki**, **Wiki**, **Dokumenty** i **Pliki**. Widoki zależą od roli w projekcie: kto nie ma dostępu do wiki i dokumentów, widzi wyjaśniający komunikat.

### Wiki projektu
Strony tworzą drzewo: **Nowa strona** tworzy stronę na górze, **Nowa podstrona** stronę pod otwartą. Tekst jest w Markdown, z podglądem.
*   `[[Tytuł]]` łączy inną stronę projektu; jeśli strona nie istnieje, podgląd o tym informuje.
*   `{{tasks}}` wstawia tabelę zadań projektu. Filtry: `status`, `type`, `priority`, `tag`, `assignee` (nazwa lub `me`), `due=overdue`, `limit`. Przykład: `{{tasks status="W toku" assignee=me}}`. Tabela aktualizuje się sama i nie wykonuje kodu.
*   Każdy zapis to nowa **wersja**. W **Historii** porównujesz dwie wersje wiersz po wierszu i **przywracasz** wcześniejszą wersję, która staje się najnowsza: nic nie ginie.
*   Jeśli ktoś zapisze stronę, gdy piszesz, Twój zapis zostanie odrzucony, a tekst zostanie na ekranie: skopiuj, czego potrzebujesz, i wczytaj stronę ponownie.

### Rejestr dokumentów
Rejestr zbiera dokumenty robocze projektu: typ (plan, raport, umowa, produkt, polityka, protokół, inne), stan (szkic, w recenzji, zatwierdzony, zastąpiony), wersję, osobę odpowiedzialną, termin i załączony plik.
Dokument może spełniać **wymóg naboru** (rozdział 15): gdy otrzyma stan **Zatwierdzony**, wymóg zostaje odhaczony. Powiązanie wymogu należy do osoby, która może zmieniać nabory.

### Archiwum plików
Widok **Pliki** pokazuje wszystkie pliki projektu i jego zadań, z rozmiarem, autorem i datą.
*   **Sprawdź wszystkie pliki** ponownie odczytuje każdy plik i porównuje go z odciskiem zapisanym przy przesłaniu: *Nienaruszony*, *Zmieniony od przesłania* lub *Brak na tym komputerze*.
*   **Nowa wersja** zastępuje zawartość, którą wszyscy pobierają; wcześniejsze wersje zostają w historii, na komputerze, który je otrzymał.
*   Pliki zostają na tym komputerze i w bazie danych projektu.

---

## Pisanie ze stylem (Markdown)

LibrePM obsługuje formatowanie **Markdown**.

Zamiast klikać przyciski pogrubienia czy list, używasz symboli z klawiatury.

Oto najważniejsze sztuczki:

*   **Nagłówki**: umieść `#` przed tekstem.
    *   `# Big Title` -> **Duży tytuł**
    *   `## Medium Title` -> **Średni tytuł**
*   **Pogrubienie**: otocz słowo dwiema gwiazdkami `**`.
    *   `**Important**` -> **Ważne**
*   **Kursywa**: otocz słowo jedną gwiazdką `*`.
    *   `*Italic*` -> *Kursywa*
*   **Listy wypunktowane**: wstaw myślnik `-` i spację.
    *   `- Bread`
    *   `- Milk`
*   **Listy numerowane**: wstaw liczbę i kropkę.
    *   `1. First`
    *   `2. Second`
*   **Linki**: umieść tekst w nawiasach kwadratowych `[]`, a adres w nawiasach okrągłych `()`.
    *   `[Google](https://google.com)`

Użyj **Podglądu**, aby sprawdzić, jak notatka będzie wyglądać.

---

## Wskaźniki na Pulpicie

**Pulpit** to podsumowanie całej Twojej pracy. Przy pierwszym uruchomieniu LibrePM zaczyna tutaj; później otwiera ostatnio używaną stronę. Jego liczby LibrePM wylicza wszędzie według tych samych zasad, więc pulpit, raporty Analytics i powiadomienia zawsze się zgadzają.

*   **Wybrany projekt**: menu u góry wybiera projekt kafelków wskaźników oraz paneli budżetu, pokrycia finansowania, zobowiązań, odchylenia nakładu pracy i notatek.
*   **Kafelki wskaźników**: ukończenie, zaległe zadania, opóźnione kamienie milowe i ich poślizg w dniach, wysokie ryzyka, wykorzystany budżet, pokrycie finansowania, zarejestrowane godziny, zobowiązania z bliskim i minionym terminem, zaległe sprawozdania. Każdy kafelek pokazuje wartość i stan (**Zgodnie z planem**, **Wymaga uwagi**, **Krytyczny**) słowami i ikoną, nigdy samym kolorem. Liczby budżetu i grantów pojawiają się tylko, gdy Twoja rola może je czytać i moduły są włączone; kafelek bez danych wyjaśnia dlaczego.
*   **Kondycja projektów**: każdy aktywny projekt, który możesz czytać, według nazwy, z najgorszym stanem spośród zaległych zadań, opóźnionych kamieni milowych i wysokich ryzyk. Bez rankingu. Wybierz nazwę, aby ustawić projekt jako wybrany.
*   **Zaległe zadania** i **Opóźnione kamienie milowe**: dziesięć najstarszych z każdej listy, z sumą.
*   **Budżet**, **Pokrycie finansowania**, **Zobowiązania grantowe**: liczby wybranego projektu, z powodem, gdy nie można ich pokazać.
*   **Oczekujące zatwierdzenia**, **Notatki projektu**, **Czas skupienia**, **Szacunki** i **Odchylenie nakładu pracy**, jak dotąd.
*   **Pliki projektu** i **Projekty ukończone / zarchiwizowane** pozostają pod panelami.

### Dostosowanie pulpitu
**Dostosuj pulpit** u góry otwiera panel edycji: **Dodaj widżet** proponuje kafelki i panele, **Przywróć układ domyślny** wraca do pierwotnego wyboru, a **Gotowe** zamyka panel. Każdy widżet pokazuje wtedy **Przesuń wcześniej**, **Przesuń później** i **Usuń**. Wszystko działa z klawiatury, każda zmiana jest ogłaszana i od razu zapisywana w Twoim profilu, tylko dla Ciebie. Przy wspólnej bazie danych układ jest taki sam na każdym komputerze, który z niej korzysta.

Przycisk **Odśwież** u góry wczytuje ponownie wszystkie dane. Jeśli nie masz jeszcze projektów, okno **„Brak projektów”** zaprasza do utworzenia projektu przyciskiem **„Przejdź do projektów”**.

> **Powiązana strona:** bardziej rozbudowany pulpit z OKR, punktami odniesienia, ryzykami, produktami i kartą projektu znajdziesz na stronie **Charter** (Rozdział 8).

---

## Zapisywanie i eksportowanie (kopia zapasowa)

LibrePM automatycznie zapisuje wszystko w swojej bazie danych: nigdy nie musisz naciskać „zapisz” w przypadku projektów.
Jeśli chcesz mieć kopię bezpieczeństwa, narzędzia znajdziesz w dwóch miejscach:

*   **Ustawienia → Kopia zapasowa i synchronizacja**: eksport i import pliku bazy danych (.db) oraz **zaszyfrowana kopia zapasowa** z przywracaniem (rozdział 13).
*   **Integracje → Import / eksport danych**: eksport i import projektów w formacie JSON oraz eksport i import zadań projektu w formacie CSV (rozdział 12).

W menu profilu (w prawym górnym rogu) jest także pozycja **„Eksportuj dane (JSON)”**.

> **Wskazówka:** do pełnej kopii bezpieczeństwa używaj **pełnej kopii zapasowej** (baza danych i załączniki, każdy plik sprawdzany przy przywracaniu); eksport bazy danych (.db) i zaszyfrowana kopia zapisują tylko bazę danych; eksport JSON jest wygodny do przenoszenia projektów między profilami lub komputerami. We **współdzielonej bazie danych** (MariaDB) pełne kopie zapasowe należą do administratora serwera (rozdział 21), ale eksport i import JSON pozostają dostępne.

Informacje o **kanale kalendarza (iCal)** znajdziesz w rozdziale 13.

---

## Następny rozdział

Zobacz rozdział 6: **Zespół i współpraca**.
