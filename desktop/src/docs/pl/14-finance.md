# Rozdział 14: Finanse projektu

Strona **Finanse** pozwala zaplanować, ile projekt wyda, rejestrować, ile wydaje, i pokazuje, na jakim etapie jest: budżety z wersjami, finansowanie, koszty, stawki godzinowe i analizy.

---

## Nad którym projektem pracujesz?

Strona **Finanse** nie ma własnego selektora: zawsze pokazuje **aktywny projekt**, czyli projekt wybrany selektorem projektu w Planerze, na tablicy Kanban, na wykresie Gantta lub w Karcie projektu albo otwarty ze strony **Projekty**. Po uruchomieniu aktywnym projektem jest pierwszy projekt na liście.

Jeśli nie ma żadnego projektu, strona wyświetla komunikat *„Wybierz projekt”*.

U góry znajdziesz pięć kart: **Budżet**, **Finansowanie**, **Koszty**, **Stawki** i **Analityka**.

Kto widzi projekt, czyta wszystkie karty. Zmiana budżetów, finansowania i stawek wymaga uprawnienia do edycji budżetów; rejestrowanie kosztów wymaga uprawnienia do zarządzania kosztami (role i uprawnienia opisuje rozdział 6). Bez nich nic nie można zmienić, a przyciski się nie pojawiają.

---

## Karta Budżet

### Stany budżetu
Budżet przechodzi przez trzy stany, widoczne obok jego nazwy i na liście **Budżet**:

| Stan | Co oznacza |
|------|------------|
| **Wersja robocza** | Wszystko można zmienić: nazwę, pozycje, ilości i kwoty. Wersję roboczą można usunąć. |
| **Zatwierdzony** | Obowiązujący budżet. Kwoty planowane są zablokowane; zaangażowanie i prognoza nadal się zmieniają, a koszty rejestruje się na jego pozycjach. Projekt ma naraz tylko jeden zatwierdzony budżet. |
| **Zastąpiony** | Wcześniejsza wersja, zastąpiona rewizją. Pozostaje do odczytu i już się nie zmienia. |

Krótka notka pod nazwą mówi, na co pozwala wybrany budżet.

### Tworzenie budżetu
1. Kliknij **„Nowy budżet”**.
2. LibrePM tworzy wersję roboczą o nazwie „Budżet” i ją wybiera. Kliknij nazwę, aby ją zmienić.

Lista **Budżet** pokazuje wszystkie budżety projektu jako *nazwa · wersja · stan*. Wybierz jeden, aby zobaczyć jego kwoty i pozycje.

### Podsumowanie
Nad pozycjami cztery kwoty podsumowują wybrany budżet:

*   **Planowane**: suma kwot planowanych.
*   **Zaangażowane**: to, co już zaangażowano (zamówienia, umowy).
*   **Wydane**: koszty zarejestrowane na jego pozycjach.
*   **Dostępne**: planowane minus wydane minus zaangażowane. Poniżej zera zmienia kolor na czerwony.

### Próg ostrzegawczy
Pod podsumowaniem **Próg ostrzegawczy (%)** określa, kiedy ostrzec osobę odpowiedzialną za projekt: 80%, chyba że wybierzesz inną liczbę całkowitą od 1 do 100. Gdy koszty zarejestrowane w budżecie osiągną tę część planu, a potem 100%, właściciel projektu otrzymuje powiadomienie z powodem **Jesteś odpowiedzialny**, raz dla każdego progu; jeśli wydatki spadną poniżej, ostrzeżenie znów jest gotowe. Próg można zmienić w każdym budżecie, który nie został zastąpiony, przechodzi do rewizji i jest eksportowany. Zapisać go mogą tylko role, które mogą zmieniać budżet; powiadomienie można wyłączyć w preferencjach powiadomień.

### Pozycje budżetu
W wersji roboczej kliknij **„Dodaj pozycję”**, aby wstawić wiersz „Nowa pozycja budżetu” w kategorii **Różne**. Komórki edytuje się bezpośrednio:

| Kolumna | Zawartość |
|---------|-----------|
| **Nazwa** | Nazwa pozycji |
| **Kategoria** | Personel, Dostawcy, Oprogramowanie, Podróże, Wydarzenia, Sprzęt, Koszty pośrednie, Różne |
| **Ilość** i **Koszt jednostkowy** | Opcjonalne: na przykład 12 dni po 50,00. Gdy oba są wypełnione, kwota planowana jest ich iloczynem i nie wpisuje się jej ręcznie. |
| **Planowane** | Kwota zabudżetowana |
| **Zaangażowane** | Kwota już zaangażowana |
| **Rzeczywisty** | Suma kosztów zarejestrowanych na karcie **Koszty**, tylko do odczytu |
| **Prognoza** | Twoje szacowanie na zakończenie |

Tekst i kwoty zapisują się po opuszczeniu komórki; kategoria zaraz po wyborze. **Ikona kosza** na końcu wiersza prosi o potwierdzenie (*„Usunąć tę pozycję?”*): pozycja znika wraz z zarejestrowanymi na niej kosztami. Wiersz **Suma** sumuje kolumny kwot.

### Zatwierdzanie budżetu
W wersji roboczej kliknij **„Zatwierdź”** i potwierdź. Budżet zaczyna obowiązywać, a jego kwoty planowane zostają zablokowane. Jeśli obowiązuje już inny budżet, LibrePM odmawia: zmień wtedy obowiązujący budżet przez rewizję.

### Rewizja obowiązującego budżetu
Aby zmienić plan zatwierdzonego budżetu:

1. Wybierz go i kliknij **„Nowa rewizja”**. LibrePM tworzy wersję roboczą z kolejnym numerem wersji i kopią każdej pozycji, bez kosztów.
2. Zmień plan rewizji: kwoty, ilości, nowe pozycje. Pozycji skopiowanych z obowiązującego budżetu nie można usunąć, jeśli mają zarejestrowane koszty lub finansowanie: ustaw zamiast tego ich kwotę planowaną na zero.
3. Kliknij **„Zatwierdź”**. Rewizja zaczyna obowiązywać, poprzednia wersja staje się **Zastąpiony**, a zarejestrowane na niej koszty przechodzą na odpowiadające im pozycje rewizji.

Dla obowiązującego budżetu naraz może być otwarta tylko jedna rewizja. Jeśli w czasie otwartej rewizji zostanie zarejestrowany koszt na pozycji obowiązującego budżetu, której rewizja już nie ma, zatwierdzenie zostanie odrzucone: najpierw przenieś ten koszt na inną pozycję.

### Historia
**„Historia”** otwiera zapis tego, co zmieniło się w wybranym budżecie i w wersjach, które on rewiduje, od najnowszych: dodane i usunięte pozycje, każda zmieniona wartość (z czego na co), zatwierdzenia i zastąpienia, z datą, wersją i autorem.

### Usuwanie budżetu
**„Usuń budżet”** pojawia się tylko przy wersjach roboczych. Prosi o potwierdzenie i usuwa wersję roboczą wraz z pozycjami.

---

## Karta Finansowanie

Kliknij **„Dodaj źródło finansowania”**, aby utworzyć wiersz „Nowe źródło finansowania” typu **Wewnętrzne**. Tu również każdą komórkę edytuje się bezpośrednio:

| Kolumna | Co zawiera |
|--------|---------------|
| **Nazwa** | Nazwa źródła |
| **Typ** | Wewnętrzne, Grant, Sponsor, Darowizna, Współfinansowanie |
| **Kwota łączna** | Udostępniona kwota |
| **Waluta** | Kod waluty (domyślnie EUR) |
| **Status** | Aktywne, Oczekujące, Wyczerpane, Anulowane |
| **Osoba kontaktowa** / **E-mail kontaktowy** | Twoja osoba kontaktowa u finansującego |
| **Ograniczone** | Zaznacz, jeśli środki podlegają ograniczeniu wykorzystania |

Gdy zaznaczysz **Ograniczone**, pod wierszem pojawia się pole *„Opis ograniczenia...”* (z ikoną kłódki), w którym opisujesz ograniczenie.

**Ikona kosza** prosi o potwierdzenie (*„Usunąć to źródło finansowania?”*). Gdy nie ma żadnych źródeł, zobaczysz *„Brak źródeł finansowania”*. Anulowane źródła nie liczą się do pokrycia.

---

## Karta Koszty

Karta **Koszty** to rejestr pojedynczych wydatków.

1. W sekcji **Zarejestruj koszt** wybierz **Pozycję budżetu**, **Datę** (domyślnie dzisiaj), **Kwotę** i **Opis**.
2. Kliknij **„Zarejestruj”**: koszt pojawia się na liście i dolicza się do kwoty rzeczywistej pozycji.

Proponowane są tylko pozycje wersji roboczych i obowiązującego budżetu: zastąpione wersje nie przyjmują nowych kosztów. Koszt przyjmuje walutę swojej pozycji.

*   **Ołówek** otwiera koszt na miejscu: popraw kwotę, datę, opis albo przenieś go na inną pozycję; kwoty rzeczywiste obu pozycji się aktualizują. Kliknij **„Zapisz zmiany”** (lub **„Anuluj”**).
*   **Kosz** prosi o potwierdzenie (*„Usunąć ten koszt?”*) i odejmuje kwotę od kwoty rzeczywistej pozycji.

Koszty wymagają pozycji budżetu: jeśli projekt nie ma żadnej, karta zachęca, by najpierw dodać ją na karcie **Budżet**.

---

## Karta Stawki

Stawki godzinowe zamieniają w koszt czas zarejestrowany w projekcie (rozdział 3 i strona **Ewidencja czasu**).

1. W sekcji **Dodaj stawkę** wybierz w polu **Dotyczy**: **Cały projekt** albo osobę spośród właściciela i członków.
2. Podaj **Stawkę godzinową**, **Obowiązuje od** i, jeśli stawka się kończy, **Obowiązuje do**. Zostaw ostatni dzień pusty dla stawki nadal obowiązującej.
3. Kliknij **„Dodaj”**.

Każdą zarejestrowaną godzinę wycenia się według stawki osoby w danym dniu, a gdy jej nie ma, według stawki projektu. Okresy tej samej stawki nie mogą się nakładać: zamknij starą (podając jej ostatni dzień), zanim dodasz kolejną. **Ołówek** zmienia stawkę, **kosz** usuwa ją po potwierdzeniu.

---

## Karta Analityka

Jeśli projekt nie ma jeszcze budżetu, karta pokazuje *„Utwórz budżet, aby zobaczyć analizy”* i tylko raport według okresu.

W przeciwnym razie analizy opierają się na obowiązującym budżecie, a gdy go nie ma, na wersji roboczej o najwyższym numerze. Znajdziesz tu:

*   **Kwoty budżetu**: planowane, zaangażowane, wydane, dostępne i prognozę, z paskiem **Tempo wydatków** (wydatki w stosunku do planu: zielony poniżej progu ostrzegawczego, żółty od progu, czerwony od 100%).
*   **Koszt zarejestrowanego czasu**: zarejestrowane godziny, ich koszt według stawek projektu i to, co budżet planuje na personel. Godziny bez stawki liczy się osobno, z przypomnieniem, by dodać ją w **Stawkach**.
*   **Pokrycie finansowaniem**: finansowanie projektu, jaką część planowanej sumy pokrywa i **Lukę** na czerwono, gdy czegoś brakuje.
*   **Rzeczywiste według kategorii**: koszty pogrupowane według kategorii.
*   **Koszty według okresu**: wybierz **Od** i **Do** (domyślnie bieżący rok; najwyżej pięć lat) i kliknij **„Pokaż”**. Tabela podaje miesiąc po miesiącu koszty według kategorii, koszt zarejestrowanego czasu i sumę, a na dole sumy okresu.

---

## Eksport i import

Plik z **„Eksportuj JSON”** (rozdział 12) zawiera budżety z wersjami i pozycjami, koszty, finansowanie i stawki godzinowe projektu. Stawki poszczególnych osób nie są eksportowane, bo tych osób może nie być tam, gdzie plik zostanie zaimportowany.

---

## Pierwsze kroki

1. Wybierz aktywny projekt (na przykład selektorem w Planerze).
2. Przejdź na stronę **Finanse** → karta **Budżet** → **„Nowy budżet”**.
3. Dodaj pozycje przyciskiem **„Dodaj pozycję”** i uzupełnij kwoty planowane albo ilość i koszt jednostkowy.
4. Kliknij **„Zatwierdź”**, gdy plan jest uzgodniony.
5. Na karcie **Finansowanie** zapisz, kto finansuje projekt; na karcie **Stawki** ustaw stawkę godzinową.
6. W miarę wydatków rejestruj każdy z nich na karcie **Koszty** i aktualizuj kolumny **Zaangażowane** i **Prognoza**.
7. Gdy plan musi się zmienić, utwórz **rewizję** i ją zatwierdź.
8. Na karcie **Analityka** sprawdzisz tempo wydatków, koszt zarejestrowanego czasu, pokrycie i koszty wybranego okresu.

---

## Następny rozdział

Zobacz rozdział 15: **Granty i interesariusze**.
