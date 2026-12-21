# Rozdział 18: Prywatność i kontrola danych

LibrePM przechowuje dane w lokalnej bazie danych lub we współdzielonej bazie danych skonfigurowanej przez administratora. Ten rozdział opisuje dostępne mechanizmy kontroli danych osobowych i ich ograniczenia.

---

## Twoje dane (Ustawienia)

Przejdź do **Ustawień** i przewiń do karty **„Twoje dane”** na dole strony. Znajdziesz tam dwa przyciski:

*   **„Eksportuj moje dane”**: rejestruje wniosek o eksport Twoich danych osobowych. Zobaczysz komunikat *„Zlecono eksport danych”*.
*   **„Poproś o usunięcie danych”**: po potwierdzeniu (*„Czy na pewno złożyć wniosek o usunięcie danych? Tej operacji nie można cofnąć.”*) rejestruje wniosek o usunięcie. Zobaczysz komunikat *„Złożono wniosek o usunięcie danych”*.

> **Ważne:** te przyciski **rejestrują wniosek** (w stanie „oczekujący”), który następnie musi obsłużyć osoba administrująca instalacją: nie tworzą pliku i niczego natychmiast nie usuwają. Aby od razu uzyskać kopię swoich danych, użyj zamiast tego eksportu bazy danych opisanego w rozdziałach 5, 12 i 13.

---

## Kategorie danych i okres przechowywania

Baza danych LibrePM zawiera już pięć predefiniowanych kategorii danych, z których każda ma poziom wrażliwości i sugerowany okres przechowywania:

| Kategoria | Wrażliwość | Sugerowany okres przechowywania |
|----------|-------------|---------------------|
| Dane osobowe | Wrażliwe | 3 lata |
| Dane finansowe | Zastrzeżone | 10 lat |
| Dane projektów | Zwykłe | bez wygasania |
| Dowody | Wrażliwe | 10 lat |
| Dzienniki audytu | Zwykłe | 2 lata |

> **Uwaga:** kategorie i zasady przechowywania należą do konfiguracji backendu: obecnie nie są ani widoczne, ani edytowalne w interfejsie, a LibrePM nie usuwa automatycznie danych po upływie tych okresów.

---

## Dostępność

Niektóre rozwiązania już obecne w interfejsie:
*   **Ograniczenie ruchu**: jeśli w systemie operacyjnym włączono ograniczenie ruchu (`prefers-reduced-motion`), LibrePM ogranicza animacje i przejścia do minimum.
*   **Dostępna nawigacja boczna**: pozycje paska bocznego to opisane przyciski dostępne klawiszem Tab; aktywna strona jest także ogłaszana czytnikom ekranu. Gdy pasek boczny jest zwinięty, nazwa strony pojawia się jako podpowiedź po najechaniu kursorem.
*   **Skróty klawiaturowe**: paleta poleceń (**Ctrl+K**) i inne skróty opisane w rozdziale 1 pozwalają poruszać się bez myszy.
*   **Jasny i ciemny motyw**: wybierz ten, który jest dla Ciebie najczytelniejszy, w **Ustawieniach** (rozdział 13).

---

## Następny rozdział

Zobacz rozdział 19: **Wiadomości projektu**.
