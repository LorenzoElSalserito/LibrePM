# Rozdział 8: Karta projektu i pulpit kierownictwa

Strona **Karta projektu**, zatytułowana **Pulpit kierownictwa**, gromadzi cele, ryzyka, produkty i wskaźniki **bieżącego projektu**.

---

## Wybór projektu

Na górnym pasku znajdziesz:
*   **Selektor projektu**: wybierz projekt do analizy. Pozycja **„Wybierz projekt...”** przenosi na stronę Projekty.
*   Przycisk  **Odśwież** do ponownego wczytania danych.

Jeśli nie wybrano projektu, strona wyświetla tylko komunikat **„Wybierz projekt”**.

U góry strony widać **nazwę projektu**, podpis „Pulpit kierownictwa i karta projektu”, **plakietkę statusu** i przycisk **„Odśwież”**.

---

## Wiersz statystyk

Cztery karty podsumowujące dają natychmiastowy przegląd:

| Karta | Co pokazuje |
|------|---------------|
| **Postęp realizacji** | Procent ukończonych zadań w projekcie |
| **Po terminie** | Liczba zadań, które przekroczyły termin |
| **Produkty** | Ukończone produkty (postęp 100%) w stosunku do wszystkich (np. „3/7”) |
| **Wysokie ryzyka** | Liczba ryzyk o **wpływie** Wysokim lub Krytycznym |

### Plakietka statusu
Obok nazwy projektu widać ogólny status:
*    **Zgodnie z planem** (zielony): wszystko przebiega zgodnie z planem.
*    **Zagrożone** (żółty): najnowszy plan bazowy wykazuje niewielkie odchylenie.
*    **Opóźnione** (czerwony): najnowszy plan bazowy wykazuje znaczne odchylenie.
*    **Zablokowane**: co najmniej jedno ryzyko ma wpływ **Krytyczny**.

Sposób obliczania: jeśli którekolwiek ryzyko ma wpływ Krytyczny, status zawsze brzmi **Zablokowane**; w przeciwnym razie wynika z porównania z najnowszym planem bazowym (zobacz „Plany bazowe i odchylenia”). Bez planów bazowych projekt ma status **Zgodnie z planem**.

---

## Karta projektu

Karta projektu jest dokumentem założycielskim Twojego projektu.

### Sekcja „Karta projektu”
*   **Sponsor**: kto sponsoruje lub finansuje projekt (pole tekstowe).
*   **Kierownik projektu**: kto kieruje projektem (pole tekstowe).
*   **Cele**: co projekt ma osiągnąć (obszar tekstowy).
*   Kliknij **„Edytuj”** w nagłówku sekcji, aby zmodyfikować pola, a następnie **„Zapisz”**, aby je zapisać.

### Sekcje Markdown
Pod tą sekcją znajdziesz dwie sekcje z edytorem Markdown:
*   **Cele / opis problemu**: jaki problem rozwiązuje ten projekt?
*   **Uzasadnienie biznesowe**: dlaczego warto realizować ten projekt?

Każda sekcja ma przycisk **„Edytuj”** / **„Zapisz”**. W trybie edycji pojawia się edytor Markdown; po zapisaniu wyświetlana jest sformatowana treść. Pusta sekcja zawiera tekst „Brak treści. Kliknij Edytuj, aby dodać.”

---

## OKR (cele i kluczowe rezultaty)

OKR pomagają śledzić cele strategiczne i mierzalne rezultaty.

### Tworzenie OKR
1. Kliknij przycisk **„+”** w nagłówku sekcji **OKR**.
2. Wpisz cel w polu **„Cel...”** (np. „Zwiększyć zaangażowanie użytkowników”).
3. Kliknij **„Dodaj”** (lub naciśnij Enter).

### Dodawanie kluczowych rezultatów
Każdy OKR może mieć kilka kluczowych rezultatów:
1. Kliknij ikonę **⊕** („Dodaj kluczowy rezultat”) obok OKR.
2. Wypełnij pola:
    *   **Nazwa kluczowego rezultatu** (np. „Osiągnąć 1000 aktywnych użytkowników dziennie”).
    *   **Wartość docelowa**: wartość, którą chcesz osiągnąć (np. 1000).
    *   **Jednostka** (np. „użytkownicy”, „%”, „€”).
3. Kliknij **„Dodaj”**.

### Śledzenie postępów
*   Kliknij OKR, aby **rozwinąć** jego kluczowe rezultaty.
*   Każdy kluczowy rezultat pokazuje pole z **bieżącą wartością** (edytuj je: wartość zostaje zapisana po opuszczeniu pola), wartość docelową z jednostką („/ 1000 użytkownicy”) i mały pasek postępu.
*   **Ogólny postęp** OKR jest średnią jego kluczowych rezultatów. Pasek jest zielony (≥100%),  niebieski (≥50%) lub żółty (<50%).

### Usuwanie
*   Kliknij **ikonę kosza** obok OKR, aby go usunąć (z potwierdzeniem).
*   Kliknij ikonę **ⓧ** obok kluczowego rezultatu, aby go usunąć (bez potwierdzenia).

---

## Rejestr ryzyk

Śledź ryzyka projektu i zarządzaj nimi, oceniając prawdopodobieństwo i wpływ. Czerwona plakietka w nagłówku pokazuje łączną liczbę ryzyk.

### Dodawanie ryzyka
1. Kliknij przycisk **„+”** w nagłówku sekcji **Ryzyka**.
2. Wypełnij pola:
    *   **„Opis ryzyka...”** (np. „Kluczowy programista może odejść w trakcie projektu”).
    *   **Prawdopodobieństwo**: Niski, Średni, Wysoki lub Krytyczny (domyślnie: Średni).
    *   **Wpływ**: Niski, Średni, Wysoki lub Krytyczny (domyślnie: Średni).
    *   **„Strategia zaradcza...”** (np. „Przeszkolić zespół krzyżowo, wszystko dokumentować”).
3. Kliknij **„Dodaj”**.

### Przeglądanie ryzyk
*   Każde ryzyko pokazuje opis i dwie plakietki: **P:** (prawdopodobieństwo) i **W:** (wpływ).
*   Kliknij ryzyko, aby je **rozwinąć** i przeczytać **Działania zaradcze**.
*   Kliknij **ikonę kosza**, aby je usunąć (z potwierdzeniem).

> **Pamiętaj:** ryzyko o wpływie **Krytycznym** ustawia status projektu na **Zablokowane**, a ryzyka o wpływie Wysokim lub Krytycznym są liczone w **Wysokich ryzykach**.

---

## Kluczowe produkty

Śledź, co projekt ma wytworzyć, wraz z postępem i statusem ryzyka.

### Dodawanie produktu
1. Kliknij przycisk **„+”** w nagłówku sekcji **Kluczowe produkty**.
2. Wypełnij pola:
    *   **„Nazwa produktu...”** (np. „Makiety interfejsu użytkownika”).
    *   **Termin** (opcjonalnie).
3. Kliknij **„Dodaj”**. Produkt zaczyna od 0% ze statusem OK.

### Śledzenie produktów
Każdy produkt pokazuje:
*   **Nazwę** (przekreśloną, gdy postęp osiągnie 100%) i termin.
*   **Listę rozwijaną statusu ryzyka**: OK, Zagrożone lub Zablokowane.
*   **Pasek postępu** i pole liczbowe (0–100) do aktualizacji procentu.
*   **Przycisk**: usuwa produkt (z potwierdzeniem).

---

## Plany bazowe i odchylenia

Plan bazowy to „migawka” planu projektu w określonym momencie: pozwala zmierzyć, jak bardzo rzeczywistość odbiega od planu.

### Tworzenie planu bazowego
1. Kliknij przycisk **„+”** w nagłówku sekcji **Plany bazowe**.
2. Wpisz nazwę w polu **„Nazwa planu bazowego...”** (np. „Plan początkowy”, „Pierwotny harmonogram”).
3. Kliknij **„Utwórz”**.

LibrePM zapisuje dla każdego zadania **planowane daty początku i końca** oraz **szacowany nakład pracy**.

### Przeglądanie odchyleń
U góry sekcji pole **„Ostatnie odchylenie”** porównuje bieżący plan z najnowszym planem bazowym:
*   **Nazwa planu bazowego** i **plakietka statusu** (Zgodnie z planem, Zagrożone, Opóźnione).
*   **Odchylenie harmonogramu**: o ile dni przesunął się planowany koniec projektu w porównaniu z planem bazowym.  Czerwony (wartość dodatnia) = opóźnienie,  zielony (wartość ujemna) = wyprzedzenie.
*   **Odchylenie nakładu pracy**: różnica w godzinach między bieżącym szacowanym nakładem pracy a nakładem z planu bazowego.

Status brzmi **Zgodnie z planem**, jeśli ani harmonogram, ani nakład pracy nie wzrosły, **Zagrożone**, jeśli poślizg wynosi najwyżej 3 dni lub nakład pracy wzrósł najwyżej o 10%, a w przeciwnym razie **Opóźnione**.

### Lista planów bazowych
*   Każdy plan bazowy pokazuje nazwę, datę i liczbę zapisanych zadań.
*   Kliknij plan bazowy, aby zobaczyć jego odchylenie (**Harmonogram** i **Nakład pracy**); kliknij ponownie, aby je zamknąć.
*   Kliknij **ikonę kosza**, aby go usunąć (z potwierdzeniem).

---

## Sekcja zespołu

Szybka sekcja pokazująca:
*   **Sponsora** i **Kierownika projektu** (z Karty projektu).
*   Jeśli którykolwiek członek jest przeciążony od dziś do końca miesiąca, plakietkę **„N przeciążonych”**.
*   Jeśli Sponsor i Kierownik projektu nie są ustawieni: „Pełny skład znajdziesz na stronie Zespół”.
*   Przycisk **„Zarządzaj”**: otwiera stronę Zespół.

---

## Szybkie linki

Na dole prawej kolumny:
*   **„Przejdź do wykresu Gantta”**: otwiera widok Gantta.
*   **„Zasoby i obciążenie”**: otwiera stronę Zasoby.

---

## Następny rozdział

Zobacz rozdział 9: **Zasoby i obciążenie**.
