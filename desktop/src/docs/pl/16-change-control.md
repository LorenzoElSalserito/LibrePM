# Rozdział 16: Kontrola zmian i gałęzie

Strona **Kontrola zmian** zawiera wnioski o zmianę, gałęzie scenariuszy i rejestr decyzji.

Działa na **aktywnym projekcie** (wybranym selektorem projektu w Planerze, na tablicy Kanban, na wykresie Gantta lub w Karcie projektu albo otwartym ze strony **Projekty**). Gdy nie ma projektów, wyświetla komunikat *„Wybierz projekt”*.

U góry znajdziesz trzy karty: **Wnioski o zmianę**, **Gałęzie** i **Rejestr decyzji**.

> **Uwaga:** usuwanie edytowalnych wniosków i decyzji następuje natychmiast. Usuwanie propozycji i gałęzi wymaga potwierdzenia. Zapisy scaleń są chronione.

---

## Wnioski o zmianę

Po lewej jest lista wniosków, po prawej formularz wybranego wniosku.

### Tworzenie wniosku
1. Kliknij **"Nowy"**.
2. LibrePM tworzy „Nowy wniosek o zmianę” jako **Wersja robocza** w Twoim imieniu i otwiera go po prawej.
3. Uzupełnij tytuł, priorytet, zakres, opis, uzasadnienie i oczekiwany wpływ. Pola tekstowe zapisują się po ich opuszczeniu, priorytet i zakres od razu po wyborze.

### Droga wniosku

Menu **Status** pokazuje tylko kroki możliwe z danego miejsca:

*   **Wersja robocza** → **Złożony**: osoba, która pisze wniosek, wysyła go. Ze stanu **Złożony** może przywrócić go do **Wersja robocza**, aby go wycofać.
*   O stanach **W przeglądzie**, **Zatwierdzony** i **Odrzucony** decyduje osoba zarządzająca projektem, czyli właściciel lub administrator. Zatwierdzenie otwiera się ponownie, przywracając stan **W przeglądzie**. Także wyprowadzenie wniosku ze stanu **W przeglądzie** lub **Zatwierdzony** należy wyłącznie do osoby zarządzającej projektem.
*   Stanu **Wdrożony** nie wybiera się ręcznie: pojawia się po scaleniu gałęzi powiązanej z wnioskiem.

Wniosek zatwierdzony, odrzucony lub wdrożony jest zapisem: jego treść jest tylko do odczytu. Usunąć można tylko wersje robocze i odrzucone wnioski bez powiązanych gałęzi i decyzji.

Pod formularzem znajdziesz **Powiązane gałęzie** i **Powiązane decyzje**: kliknij gałąź, aby otworzyć jej podgląd.

---

## Gałęzie

Gałąź zbiera propozycje bez kopiowania zadań. **Nowa gałąź** tworzy aktywny scenariusz. Do wyboru są stany Aktywna, Zatwierdzona, Odrzucona i Zarchiwizowana: **Scalona** nadaje tylko udane scalenie. Karta gałęzi pokazuje powiązany wniosek i jego stan.

### Proponowanie zmian

1. Otwórz **Podgląd i scalanie** w gałęzi.
2. Dla zadania: wybierz je i zmień tytuł, opis, planowany początek i koniec, termin lub szacunek w godzinach, a potem naciśnij **Zapisz propozycję**. Pusty opis oznacza propozycję jego usunięcia. Pierwotne zadanie pozostaje bez zmian.
3. Dla budżetu, jeśli możesz go widzieć: w części **Zaproponuj zmiany budżetu** wybierz pozycję i wpisz nową planowaną kwotę. Pozycje liczone z ilości i kosztu jednostkowego zmienia się w rewizji budżetu, nie tutaj.
4. Sprawdź tabelę **Wartość początkowa**, **Proponowana wartość**, **Bieżąca wartość**. **Odśwież podgląd** ponownie odczytuje bieżące dane.
5. Jeśli pojawi się konflikt, usuń propozycję po potwierdzeniu i utwórz ją ponownie na aktualnych wartościach. Żadne dane nie są nadpisywane, aby rozwiązać konflikt.
6. Dla pozycji obowiązującego budżetu z trwającą rewizją wartością początkową jest wartość z rewizji, do której trafi kwota. Jeśli budżet zostanie zastąpiony albo pozycja zniknie z rewizji lub stanie się w niej wyliczana, propozycja jest oznaczona, a gałęzi nie da się scalić, dopóki ona pozostaje.

### Wpływ i plan bazowy

Część **Wpływ** pokazuje, co by się zmieniło: koniec projektu (najpóźniejszy planowany koniec lub termin), szacowane godziny oraz, dla osób widzących budżet, planowaną sumę każdego budżetu, którego dotyczy zmiana. Dzięki opcji **Porównaj z planem bazowym** widzisz dla każdego proponowanego zadania koniec w planie bazowym, proponowany koniec i odchylenie w dniach. Porównanie niczego nie zapisuje.

### Proponowanie scalenia

**Zaproponuj scalenie** tworzy powiązany wniosek, jeśli gałąź go nie ma, z już opisanym wpływem na harmonogram, i go wysyła. Każdy wniosek obejmuje jedną gałąź. Sumy budżetu nie trafiają do tego tekstu, bo wniosek mogą czytać wszyscy członkowie projektu. Od tej chwili propozycje są zablokowane: aby je zmienić, wniosek musi wrócić do stanu **Wersja robocza**. Dzięki temu osoba zatwierdzająca widzi dokładnie to, co zostanie zastosowane.

### Scalanie zmian

Jako właściciel lub administrator naciśnij **Scal zmiany** w aktywnej lub zatwierdzonej gałęzi i potwierdź. Najpierw zapisz lub odrzuć otwarte wersje robocze.

*   Jeśli gałąź ma powiązany wniosek, musi on mieć stan **Zatwierdzony**; po scaleniu przechodzi w stan **Wdrożony**.
*   Pozycje budżetu wymagają też uprawnienia do zmiany budżetu. Budżet roboczy od razu przyjmuje nową kwotę. Obowiązujący budżet się nie zmienia: kwota trafia do jego roboczej rewizji, którą LibrePM w razie potrzeby tworzy i którą następnie zatwierdza się w module Finanse. Zastąpiony budżet nie przyjmuje propozycji.
*   Jeśli zmieniają się daty lub szacunki, LibrePM przelicza plan projektu.

Serwer ponownie sprawdza wszystkie propozycje: jeśli jedna się nie powiedzie, żadna nie zostanie zastosowana. Tworzenie i usuwanie zadań, załączniki i pozostałe pola są poza scalaniem.

Po powodzeniu gałąź i jej decyzje stają się tylko do odczytu. **Zweryfikowane scalenie** oznacza scalenie zapisane przez serwer; **Niezweryfikowana historia** oznacza dawny stan, który nie dowodzi zastosowania zmian. Nieobsługiwane propozycje pozostają widoczne. Gałęzi z propozycjami lub decyzjami nie można usunąć.

---

## Rejestr decyzji

Przechowuje decyzje podjęte w projekcie wraz z datą.

1. Kliknij **"Dodaj"**: LibrePM tworzy „Nową decyzję” w Twoim imieniu z dzisiejszą datą.
2. W każdym wpisie możesz podać **tytuł** (pierwszy wiersz), **Decyzję** i **Uzasadnienie**.
3. Teksty zapisują się po opuszczeniu pola.

Po prawej stronie każdego wpisu widzisz wniosek i gałąź, z którymi powiązana jest decyzja, datę oraz **ikonę kosza** do jej usunięcia.

Decyzje powiązane ze scaloną gałęzią i zapis scalenia na serwerze są tylko do odczytu; wartości początkowe i końcowe zostają zachowane.

---

## Następny rozdział

Zobacz rozdział 17: **Portfel i programy**.
