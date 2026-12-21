# Rozdział 19: Wiadomości projektu

Strona **Wiadomości** udostępnia rozmowę tekstową dla każdego projektu, dostępną dla jego członków. **Notatki** pozostają osobnymi dokumentami Markdown.

> **Wiadomości i notatki to dwie różne rzeczy.** Wiadomość jest zwykłym tekstem w czacie projektu; notatka jest dokumentem Markdown dołączonym do projektu lub zadania, z tytułem i podglądem. Wiadomości nie generują powiadomień w dzwonku: notatki tak.

---

## Otwieranie Wiadomości

Na pasku bocznym otwórz grupę **Współpraca** i wybierz **Wiadomości**.

U góry znajdziesz tytuł **„Wiadomości”** z wierszem *„Rozmowy udostępnione w projekcie.”*, a po prawej **selektor projektu**.
*   Wybierz projekt, którego rozmowę chcesz zobaczyć.
*   Uwaga: selektor zmienia **aktywny projekt** dla całej aplikacji, więc Planer, Kanban i pozostałe strony również przełączą się na ten projekt.
*   Jeśli nie masz jeszcze żadnego projektu, zobaczysz komunikat *„Wybierz lub utwórz projekt, aby zacząć.”*

---

## Czytanie rozmowy

Centralna karta pokazuje wiadomości projektu, od **najstarszej u góry do najnowszej na dole**. Każda wiadomość pokazuje:
*   **Kto ją napisał**: **„Ty”** w przypadku Twoich wiadomości; w przypadku wiadomości innych osób nazwę wyświetlaną autora (lub „Były członek”, jeśli ten użytkownik już nie istnieje).
*   **Datę i godzinę** wysłania.
*   **Tekst** z wpisanymi przez autora podziałami wierszy.

Jeśli rozmowa jest pusta, zobaczysz komunikat *„Brak wiadomości. Rozpocznij rozmowę.”*

### Automatyczne odświeżanie
Strona samodzielnie sprawdza nowe wiadomości **co 10 sekund**. Jeśli nie chcesz czekać, kliknij **„Odśwież”**.

### Starsze wiadomości
Rozmowa jest wyświetlana w stronach po **50 wiadomości**:
*   **„Starsze”**: wczytuje poprzednie 50 wiadomości (aktywny tylko wtedy, gdy bieżąca strona jest pełna).
*   **„Nowsze”**: wraca w stronę najnowszych wiadomości.

---

## Pisanie wiadomości

Na dole strony znajduje się pole **„Nowa wiadomość”**:
1. Wpisz tekst (do **4000 znaków**; licznik w lewym dolnym rogu pokazuje, ile znaków wykorzystano, np. „120/4000”).
2. Kliknij **„Wyślij wiadomość”**. Podczas wysyłania pole tworzenia wiadomości zostaje wyczyszczone, pole tekstowe i selektor projektu stają się nieaktywne, a przycisk pokazuje napis „Wysyłanie…”.
3. Gdy backend potwierdzi żądanie, wiadomość pojawia się w rozmowie, a widok wraca do najnowszych wiadomości.
4. Jeśli wysłanie się nie powiedzie, a nadal jesteś w tym samym projekcie, pierwotny szkic zostaje przywrócony i pojawia się komunikat o błędzie. Usuń problem i ponownie kliknij **„Wyślij wiadomość”**.

Przycisk pozostaje nieaktywny, dopóki tekst jest pusty. Wiadomości są **zwykłym tekstem**: bez Markdown, załączników ani reakcji, a po wysłaniu **nie można ich edytować ani usuwać**.

---

## Kto może czytać i pisać

Wiadomości są zależne od Twojej roli w projekcie (rozdział 6):

| Rola | Odczyt | Zapis |
|------|------|-------|
| **Właściciel** | Tak | Tak |
| **Administrator** | Tak | Tak |
| **Edytor** | Tak | Tak |
| **Obserwator** | Tak | Nie |
| Osoba spoza projektu | Nie | Nie |

Jeśli spróbujesz wykonać czynność niedozwoloną dla Twojej roli, u góry strony pojawi się czerwony komunikat z przyciskiem **„Ponów”**.

Przy **tej samej współdzielonej bazie danych** (rozdział 21) członkowie projektu widzą tę samą rozmowę na swoich komputerach.

---

## Następny rozdział

Zobacz rozdział 20: **Ewidencja czasu**.
