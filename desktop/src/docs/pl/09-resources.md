# Rozdział 9: Zasoby i obciążenie

Strona **Zasoby**, zatytułowana **Zasoby i obciążenie**, pokazuje obciążenie pracą w projekcie i porównuje szacunki z zarejestrowanymi godzinami.

---

## Siatka zasobów

Główny widok to **tabela w formie siatki** zawierająca:
*   **Wiersze**: jeden wiersz na członka projektu, z awatarem (kółko z inicjałami) i nazwą, przypięte po lewej stronie. Jeśli w danym okresie są zadania bez osoby przypisanej, pojawia się także wiersz **„Non assegnato”** (nieprzypisane).
*   **Kolumny**: jedna kolumna na każdy dzień wybranego zakresu, ze skrótem dnia tygodnia i numerem dnia.
*   **Komórki**: szacowane godziny pracy danego członka w danym dniu (np. „2.5h”). Komórki bez obciążenia pozostają puste.
*   **Ostatnia kolumna (Szac. / Rzecz.)**: dla każdego członka łączna liczba godzin **szacowanych**, a pod nią godzin **rzeczywistych** dla zadań z danego okresu. Wartość rzeczywista jest czerwona, jeśli przekracza szacunek,  a w przeciwnym razie zielona.

### Skąd pochodzą godziny
Obciążenie opiera się na **szacowanym nakładzie pracy** zadań przypisanych do członka (rozdział 3):
*   Jeśli zadanie ma **planowany początek i koniec**, nakład pracy jest rozkładany równomiernie na wszystkie dni tego zakresu.
*   Jeśli ma tylko **termin**, cały nakład pracy jest liczony w dniu terminu.
*   Zadania bez dat, bez szacowanego nakładu pracy lub zarchiwizowane nie są uwzględniane.

### Kody kolorów
Komórki są kolorowane, aby od razu pokazać poziom obciążenia:
*    **Optymalne (≤ 4h)** (zielony): zdrowe obciążenie.
*    **Pełne (4h - 8h)** (żółty): pełne wykorzystanie możliwości.
*    **Przeciążenie (> 8h)** (czerwony): obciążenie przekraczające dostępne możliwości.

**Legenda** pod tabelą przypomina znaczenie kolorów. Po najechaniu na komórkę pojawia się podpowiedź z wartością „szac. godz.”.

Kolory i legendę widzą tylko osoby zarządzające zespołem projektu. Pozostali widzą zaplanowane godziny bez oceny obciążenia.

---

## Elementy sterujące

*   **Selektor projektu** (na górnym pasku i na pasku narzędzi strony): wybierz projekt, którego zasoby chcesz zobaczyć. Na liście są projekty niezarchiwizowane; po otwarciu strony wybrany jest pierwszy z nich.
*    **Odśwież** (górny pasek): ponownie wczytuje dane.
*   **Data rozpoczęcia**: wybierz pierwszy dzień wyświetlanego zakresu.
*   **Długość zakresu**: wybierz, ile dni ma być wyświetlanych:
    *   **7 dni**: skupienie na tygodniu.
    *   **14 dni**: widok dwutygodniowy.
    *   **21 dni**: perspektywa trzytygodniowa.
    *   **30 dni**: przegląd miesięczny.

---

## Szczegóły zadań w komórce

Kliknij dowolną komórkę siatki, aby zobaczyć, które zadania obciążają danego członka w danym dniu.

Otworzy się okno **„Zadanie: nazwa członka”**, które pokazuje:
*   Wybrany dzień (**„Dzień:”**).
*   Listę zadań, każde z następującymi elementami:
    *   Tytuł zadania.
    *   Szacowany nakład pracy w minutach (lub **„Nie ustawiono”**).
    *   Przycisk **„Usuń przypisanie”** (ikona osoby z X): usuwa osobę przypisaną do zadania.
*   Jeśli nie ma zadań: „Brak zadań przypisanych na ten dzień.”

---

## Zarządzanie członkami

Kliknij **nazwę członka** w lewej kolumnie, aby otworzyć okno **„Zarządzanie członkami: nazwa”**:
*   **Szczegóły**: identyfikator członka.
*   Przycisk **„Usuń z projektu”**: usuwa członka z projektu (z potwierdzeniem). Tak jak na stronie Zespół, może to zrobić tylko **Właściciel** projektu.

> **Wskazówka:** aby dodać członków do projektu lub zmienić ich rolę, użyj strony **Zespół** (rozdział 6).

---

## Następny rozdział

Zobacz rozdział 10: **Szablony i galeria**.
