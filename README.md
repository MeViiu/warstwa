# Warstwa: system pracowni druku 3D

System do obsługi sklepu z wydrukami 3D: magazyn produkcyjny i sprzedażowy, receptury i zlecenia produkcji, zamówienia, pracownicy oraz podgląd drukarek Bambu Lab ze stanem filamentu w AMS.

| Część | Technologia | Folder |
|---|---|---|
| Mikroserwis REST API | Java 21, Spring Boot 3.5, Spring Security (JWT), JPA, PostgreSQL / H2 | [backend/](backend/) |
| Aplikacja dla pracowników | Java 17, Android (Android Studio), MVVM, Room, Retrofit | [android/](android/) |
| Ta sama aplikacja na komputer | Java 21, Spring Boot 4.1, Vaadin 25, JavaFX (zwykły program Windows `Warstwa.exe` we własnym oknie) | [desktop/](desktop/) |
| Sklep internetowy dla klientów | Java 21, Spring Boot, Thymeleaf; PL/EN, tryb jasny/ciemny, responsywny | [shop/](shop/) |
| Projekt i makiety | strona HTML | [projekt-systemu-druk3d.html](projekt-systemu-druk3d.html) |

„Warstwa” to robocza nazwa sklepu.

---

## 1. Uruchomienie na własnym komputerze (bez publikowania)

### Serwer

Wymagany jest tylko JDK 21. Gradle pobierze się sam przy pierwszym uruchomieniu.

```bash
cd backend
./gradlew bootRun --args="--spring.profiles.active=local"
```

Na Windows w PowerShell użyj `.\gradlew.bat` zamiast `./gradlew`.

Profil `local`:
- zapisuje dane w pliku `backend/data/` (baza H2, bez instalowania PostgreSQL),
- przy pierwszym starcie wypełnia bazę przykładowymi danymi: filamenty, akcesoria, produkty, receptura breloka, 3 symulowane drukarki i zamówienie,
- włącza dokumentację API: http://localhost:8080/swagger-ui/index.html.

**Konta testowe** (tylko profil `local`). Hasło wszystkich kont to wartość `warstwa.seed.default-password` z pliku [application-local.yml](backend/src/main/resources/application-local.yml).

| Login | Rola |
|---|---|
| `wlasciciel` | Właściciel: wszystko, w tym trwałe usuwanie i pracownicy |
| `kierownik` | Kierownik: magazyny, receptury, kosz |
| `operator` | Operator druku: podgląd, produkcja |
| `magazyn` | Magazynier: przyjęcia i wydania, bez cen zakupu |
| `sprzedaz` | Sprzedawca: tylko magazyn sprzedażowy i zamówienia |

Po 5 błędnych hasłach konto jest blokowane na 15 minut. Restart serwera zdejmuje blokadę.

Aby zacząć od pustej bazy, zatrzymaj serwer i usuń folder `backend/data/`.

### Sklep internetowy

Uruchom najpierw serwer (wyżej), potem w drugim terminalu sklep:

```bash
cd shop
./gradlew bootRun --args="--spring.profiles.active=local"
```

Sklep działa pod adresem http://localhost:8081. Wersja polska jest pod `/pl/`, angielska pod `/en/`, a sam adres główny wybiera język przeglądarki.

- **Strony:**
  - strona główna (`/pl/`): kategorie, polecane, nowości i „jak to działa”,
  - katalog (`/pl/catalog`): wyszukiwarka, filtry (kategoria, materiał, dostępność, cena), sortowanie, strony po 12 produktów i liczniki przy filtrach,
  - strona produktu (`/pl/p/SKU`): galeria zdjęć, opis, parametry, czas wykonania na zamówienie i podobne produkty.
- **Druk z pliku klienta (`/pl/print`):**
  - klient wgrywa plik STL lub 3MF (do 50 MB, np. projekt z Bambu Studio) i od razu widzi obracający się podgląd 3D;
  - wybiera materiał, jakość, wypełnienie, liczbę sztuk, kolor i skalę modelu (10–400%), a cena przelicza się na żywo, bez przeładowania strony;
  - porównanie materiałów pokazuje cenę tego samego modelu w każdym oferowanym filamencie, z oznaczeniem najtańszego;
  - wycena podaje szacowany termin gotowości do wysyłki (1 dzień na sprawdzenie modelu + dni druku przy liczbie drukarek z cennika);
  - zamówienie wymaga dostawy (paczkomat z kodem, kurier z adresem albo odbiór osobisty), klient dostaje numer i kod do strony „Śledź zlecenie” (`/pl/track`).
- **Jak liczona jest cena wydruku:**
  - gramy = objętość × gęstość materiału × (ścianki 25% + wypełnienie × 75%) × (1 + naddatek),
  - godziny = gramy ÷ (wydajność drukarki × mnożnik jakości) + 0,2 h przygotowania,
  - koszt = (filament + prąd + amortyzacja drukarki) × sztuki + robocizna za zlecenie,
  - cena = koszt × (1 + marża), ale nie mniej niż minimalna wartość zlecenia; do tego dostawa (darmowa od progu).
  Wszystkie stawki zmienia kierownictwo w aplikacji (⋮ → „Cennik druku”). Klient widzi tylko zużycie, czas i cenę; rozbicie kosztów i marżę widzi pracownia.
- **Pliki 3MF:** serwer czyta wiele obiektów na stole, przesunięcia i obroty (macierze), części w osobnych plikach archiwum (rozszerzenie „production” z Bambu Studio) i jednostki (mm, cm, cale…).
- **Projekty Bambu Studio z kilkoma płytami:**
  - serwer odczytuje z `Metadata/model_settings.config`, co leży na której płycie, i liczy każdą płytę osobno (puste płyty pomija);
  - na stronie wyceny klient wybiera „Wszystkie płyty” albo jedną płytę (z nazwą z Bambu Studio, liczbą części i wymiarami), a cena przelicza się na żywo;
  - „Wszystkie płyty” to suma objętości, a jako wymiary liczy się największa płyta (każda drukuje się osobno);
  - pracownia dostaje cały plik projektu oraz informację, którą płytę wydrukować (w aplikacji na telefonie i na komputerze);
  - nazwy płyt z pliku są czyszczone (bez znaczników i znaków sterujących), a projekt może mieć najwyżej 50 płyt;
  - **podglądy płyt:** Bambu Studio zapisuje w projekcie obrazek każdej płyty (`Metadata/plate_N.png`). Sklep pokazuje go przy wyborze płyty, a pracownia w aplikacji na komputer i na telefonie przy zleceniu (wybrana płyta albo wszystkie). Na telefonie podglądy z podpisem „Płyta N” są na górze okna zlecenia, a wycena przewija się pod nimi, więc przyciski („Potwierdź zlecenie”, „Inne działania”, „Zamknij”) są zawsze widoczne. Zlecenia złożone przed dodaniem podglądów nie mają zapisanych obrazków i pokazują same szczegóły;
  - **bezpieczeństwo podglądów:** serwer nie podaje dalej oryginalnego pliku klienta. Przyjmuje tylko PNG do 2 MB i 2048 px na bok (wymiary sprawdzane przed dekodowaniem), rysuje obrazek od nowa jako PNG 320 px bez metadanych i podaje go z `X-Content-Type-Options: nosniff`. Podgląd szkicu zobaczy tylko przeglądarka, która wgrała plik (klucz szkicu w jej sesji), a zamówionego zlecenia tylko pracownia z dostępem do zleceń druku. Uszkodzony obrazek nie blokuje wyceny: płyta jest wtedy bez podglądu.
- **Bezpieczeństwo plików modeli:** format rozpoznawany po zawartości, nie po nazwie. STL: limity rozmiaru, liczby trójkątów i zakresu współrzędnych. 3MF: najwyżej 300 MB po rozpakowaniu (ochrona przed „bombą ZIP”), 2000 plików w archiwum, 8 poziomów zagnieżdżenia części; parser XML bez DTD i encji zewnętrznych (ochrona przed XXE). Plik nie jest wykonywany ani zapisywany na dysku. Wycenę zmienia tylko serwer sklepu z kluczem szkicu trzymanym w sesji, a niezamówione wyceny znikają po 24 godzinach razem z plikiem.
- **Zdjęcia:** pracownik dodaje je w aplikacji na telefonie. Serwer przyjmuje tylko JPG/PNG do 10 MB, sprawdza wymiary przed dekodowaniem i zapisuje własną kopię JPEG bez metadanych (np. GPS). Sklep podaje zdjęcia spod własnego adresu (`/img/products/...`), więc polityka CSP zostaje przy „tylko własna domena”.
- **Wygląd i animacje:**
  - animowana drukarka 3D w nagłówku strony głównej, liczniki, przewijany pasek i sekcje pojawiające się przy przewijaniu;
  - karty produktów przechylają się za kursorem, a przycisk „+” dodaje produkt do koszyka bez wychodzenia ze strony (powiadomienie i animacja licznika koszyka);
  - przy wycenie: pole „upuść plik” i obracający się podgląd 3D modelu STL, liczony w przeglądarce klienta jeszcze przed wysłaniem pliku;
  - płynne przejścia między stronami, powiększenie zdjęcia produktu pod kursorem.
  Animacje wyłączają się same, gdy w systemie włączono „ogranicz ruch”. Wszystkie skrypty i style są z własnej domeny, bez stylów wpisanych w HTML, więc polityka CSP się nie zmieniła.
- **Dane:** sklep nie ma dostępu do bazy. Produkty pobiera z publicznego API serwera (`GET /api/v1/public/products`), a zamówienia wysyła na `POST /api/v1/public/orders` z kluczem `X-Shop-Key`. Klucz zna tylko serwer sklepu, nigdy przeglądarka.
- **Klucz w profilu `local`:** jest ustawiony tak samo w `backend` i `shop`. W produkcji ustaw zmienną `WARSTWA_SHOP_API_KEY` po obu stronach.
- **Koszyk:** trzyma tylko kody produktów i ilości w sesji na serwerze. Ceny i stany są pobierane od nowa przy każdym wyświetleniu. Do koszyka trafiają tylko produkty dostępne od ręki.
- **Zamówienia:** złożone zamówienie zdejmuje towar z magazynu sprzedażowego i pojawia się w systemie jak każde inne (status „NEW”).
- **Płatności online:** opisane niżej, w sekcji „Płatności online”.
- **Bezpieczeństwo:** token CSRF w każdym formularzu i nagłówki CSP, X-Frame-Options i Referrer-Policy. Szablony nie zawierają skryptów inline.

### Płatności online

- **Zamówienie ze sklepu:** po złożeniu zamówienia klient od razu trafia do płatności; po niej wraca na stronę z wynikiem (przyjęta / czeka na potwierdzenie / nieudana z przyciskiem „Spróbuj ponownie”). Opłacenie zmienia status zamówienia na „opłacone” i wysyła maila.
- **Zlecenie druku z pliku:** płatność jest możliwa dopiero po potwierdzeniu przez pracownię. Na stronie „Śledź zlecenie” pojawia się wtedy „Zapłać teraz”, a mail o potwierdzeniu o tym przypomina. W aplikacji zlecenie dostaje oznaczenie „opłacone”.
- **Na własnym komputerze** (profil `local`) zamiast operatora działa wyraźnie oznaczona „Płatność testowa” z przyciskami „Zapłać (test)” i „Odrzuć (test)”: bez pól na dane karty i bez pobierania pieniędzy.
- **Stripe** (BLIK, Przelewy24 i karta na jednej stronie Stripe Checkout) włączasz kluczami z panelu Stripe. Najpierw użyj kluczy testowych (`sk_test_...`):

```bash
WARSTWA_STRIPE_SECRET_KEY=sk_test_... WARSTWA_STRIPE_WEBHOOK_SECRET=whsec_... WARSTWA_SHOP_URL=https://sklep.twojadomena.pl
```

  W panelu Stripe dodaj webhook na adres `https://api.twojadomena.pl/api/v1/public/payments/stripe/webhook` ze zdarzeniami `checkout.session.completed`, `checkout.session.async_payment_succeeded`, `checkout.session.async_payment_failed` i `checkout.session.expired`.
- **Bezpieczeństwo:**
  - kwotę liczy serwer z zamówienia albo zlecenia, nigdy nie przychodzi ona od klienta;
  - płatność ma losowy identyfikator (UUID), a nie kolejny numer;
  - powiadomienia Stripe są przyjmowane tylko z poprawnym podpisem HMAC i nie starsze niż 5 minut;
  - potwierdzenie z inną kwotą jest odrzucane, a powtórzone potwierdzenie niczego nie zmienia;
  - dane karty wpisuje się wyłącznie u Stripe, więc nie przechodzą przez nasz serwer;
  - polityka CSP sklepu pozwala wysłać formularz tylko do własnej domeny i do `checkout.stripe.com`.

### Kody rabatowe

- **Tworzenie:** w aplikacji (⋮ → „Kody rabatowe”, właściciel i kierownik):
  - rabat procentowy (do 90%) albo kwotowy;
  - zakres: sklep, druk z pliku albo oba;
  - opcjonalnie minimalna wartość zamówienia, limit użyć i daty ważności;
  - lista pokazuje wykorzystanie („Użyto 3 z 50”); kod można wyłączyć albo przenieść do kosza.
- **Sklep:** kod wpisuje się w koszyku (podgląd rabatu przed zamówieniem) albo w formularzu zamówienia wydruku. Rabat liczony jest od wartości towaru, nie od dostawy, i nigdy nie przekracza 90% tej wartości.
- **Bezpieczeństwo:**
  - serwer sprawdza kod ponownie przy składaniu zamówienia, a kod sprawdzany jest, zanim towar zejdzie ze stanu;
  - limit użyć chroni blokada wiersza w bazie, więc dwa równoczesne zamówienia go nie przekroczą;
  - płatność obejmuje kwotę po rabacie;
  - w jednej sesji klient może wpisać kod najwyżej 10 razy (ochrona przed zgadywaniem kodów).

### Zwroty pieniędzy

- **Gdzie:** w aplikacji, w szczegółach zamówienia (karta „Płatność i zwroty”) albo przy zleceniu druku (przycisk „Zwróć pieniądze”). Zwrot wykonuje właściciel albo kierownik.
- **Co można:**
  - zwrot częściowy (np. za jedną pękniętą sztukę) albo całości;
  - powód zwrotu jest wymagany, bo trafia do maila do klienta;
  - razem ze zwrotem można anulować zamówienie: towar wraca na stan, a kod rabatowy odzyskuje użycie.
- **Jak wracają pieniądze:**
  - płatność online wraca przez Stripe (`POST /v1/refunds`), na tę samą metodę płatności;
  - w trybie testowym zwrot jest tylko zapisywany;
  - zamówienie opłacone ręcznie: system zapisuje zwrot ręczny, a pieniądze oddajesz sam (np. przelewem).
- **Klient:** dostaje maila z kwotą i powodem. Strona płatności w sklepie pokazuje „Zwróciliśmy …”, a śledzenie zlecenia druku „Zwrócono …”.
- **Bezpieczeństwo:**
  - nie da się zwrócić więcej, niż klient zapłacił, ani kwoty z ułamkiem grosza;
  - zamówienie jest blokowane w bazie na czas zwrotu, więc dwa równoczesne kliknięcia nie oddadzą pieniędzy dwa razy;
  - wszystkie sprawdzenia odbywają się przed wysłaniem zwrotu do Stripe;
  - Stripe dostaje klucz idempotencji, więc ponowione żądanie nie zrobi drugiego zwrotu;
  - z błędu Stripe pokazywany jest tylko jego komunikat;
  - wpisów o zwrotach nie można zmieniać ani usuwać.
- **Anulowanie bez zwrotu** (zmiana statusu na „Anulowane”) też oddaje użycie kodu rabatowego.

### Raporty sprzedaży

- **Gdzie:** w aplikacji, ⋮ → „Raporty sprzedaży” (właściciel i kierownik). API: `GET /api/v1/reports/sales?from=RRRR-MM-DD&to=RRRR-MM-DD` oraz `/api/v1/reports/sales/csv`.
- **Okresy:** 7 dni, 30 dni, ten miesiąc, poprzedni miesiąc. Raport obejmuje najwyżej rok, a dni liczone są w czasie polskim.
- **Jak liczy:** raport jest „kasowy”. Wpłata liczy się w dniu opłacenia, a zwrot w dniu zwrotu, więc anulowane i zwrócone zamówienie nie zawyża obrotu.
- **Co pokazuje:**
  - kwotę na czysto (wpłaty minus zwroty), wpłaty ze sklepu i z druku z pliku, liczbę zwrotów, średnią wpłatę i sumę rabatów;
  - wykres dzień po dniu: sklep i druk nad osią, zwroty pod osią;
  - 10 najlepiej sprzedających się produktów;
  - skuteczność kodów rabatowych (użycia, koszt rabatu, przychód);
  - podział płatności na online i ręczne.
- **Eksport do CSV:** plik dla polskiego Excela (średnik, przecinek w kwotach, UTF-8 z BOM), z jednym wierszem na każdą wpłatę i każdy zwrot. Aplikacja udostępnia plik przez menu „Wyślij” (mail, Dysk itp.). Tekst wpisany przez klientów nie może wykonać się w arkuszu jako formuła (ochrona przed CSV injection).

### Personalizacja produktów

- **Co to jest:** klient wpisuje napis na produkcie, np. imię na breloku albo napis na doniczce.
- **Ustawienia:** w aplikacji, przy produkcie (Magazyn → produkt → Edytuj → „Napis klienta”):
  - pytanie do klienta po polsku i po angielsku, np. „Imię na breloku”;
  - najdłuższy napis (1–40 znaków);
  - dopłata za sztukę z napisem (puste = 0 zł);
  - czy napis jest wymagany.
- **W sklepie:**
  - karta produktu pokazuje pole napisu z limitem znaków i dopłatą;
  - ten sam produkt z różnymi napisami to osobne pozycje w koszyku (np. trzy breloki z trzema imionami);
  - produkt z wymaganym napisem nie ma szybkiego „Do koszyka” na liście, tylko prowadzi na kartę produktu.
- **W pracowni:** napis widać w szczegółach zamówienia (pomarańczowy „Napis: „Ania””), na liście zamówień i w mailu do klienta.
- **Zasady napisu:** litery (także z ogonkami), cyfry, spacja i znaki `. , ! ? & ' + # @ : ( ) / " -`. Bez emoji i znaków sterujących, bo napis trafia do modelu 3D. Podwójne spacje i spacje na końcach są usuwane.
- **Bezpieczeństwo:** cenę z dopłatą liczy serwer, a napis sprawdza sklep i drugi raz serwer, zanim cokolwiek zejdzie ze stanu magazynu.
- **Dane przykładowe** (profil `local`): „Brelok z imieniem” (imię wymagane, do 12 znaków) i „Doniczka Heksagon S” (napis opcjonalny, +5 zł).

### Maile do klientów

Klient dostaje maile w języku, w którym zamawiał: z `/pl/` po polsku, z `/en/` po angielsku. Dotyczy to też nazw produktów, kwot („PLN 46.00”) i linku do śledzenia (`/en/track`). Treści są w plikach `backend/src/main/resources/mail/texts.properties` (polski) i `texts_en.properties` (angielski). Zamówienia z aplikacji pracowni i starsze zamówienia dostają maile po polsku. W szczegółach zamówienia aplikacja pokazuje, że klient pisze po angielsku, a przycisk „Napisz e-mail” ustawia wtedy angielski temat.

Serwer zapisuje wiadomości w skrzynce nadawczej (tabela `email_outbox`) razem ze zmianą, której dotyczą, i wysyła je w tle co 30 sekund (do 5 prób):
- przyjęcie zamówienia ze sklepu (pozycje z napisami klienta i kwota) i zmiany jego statusu,
- przyjęcie zlecenia druku (cena, dostawa, numer i kod do śledzenia) i każda zmiana jego etapu, z notatką pracowni.

Bez skonfigurowanej poczty (profil `local`) wiadomości trafiają tylko do okna serwera („[e-mail, bez wysyłki]”) i do podglądu w aplikacji (⋮ → „Maile do klientów”, właściciel i kierownik). Prawdziwą wysyłkę włączasz zmiennymi środowiskowymi:

```bash
SPRING_MAIL_HOST=smtp.twojadomena.pl SPRING_MAIL_PORT=587 SPRING_MAIL_USERNAME=sklep@twojadomena.pl SPRING_MAIL_PASSWORD=... SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE=true WARSTWA_MAIL_FROM="Warstwa <sklep@twojadomena.pl>" WARSTWA_SHOP_URL=https://sklep.twojadomena.pl
```

Maile są zwykłym tekstem, a temat nie może zawierać znaków nowej linii, więc dane klienta nie zmienią wyglądu wiadomości ani nie dopiszą nagłówków.

### Aplikacja Android

1. Zainstaluj [Android Studio](https://developer.android.com/studio) (zawiera Android SDK).
2. **File → Open** i wskaż folder `android/`. Poczekaj na synchronizację Gradle.
3. Utwórz emulator (Device Manager), uruchom serwer i kliknij **Run**.

Gradle 8.14 w tym projekcie działa na **JDK 21**. Android Studio ma wbudowaną Javę 25, której ta wersja Gradle nie obsługuje. Jeśli synchronizacja zgłosi „Unsupported class file major version 69”, ustaw JDK 21 w **Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK**.

Emulator widzi Twój komputer pod adresem `10.0.2.2`, więc aplikacja od razu łączy się z lokalnym serwerem.

Zakładki aplikacji zależą od roli pracownika:

| Zakładka | Co robi | Kto widzi |
|---|---|---|
| Pulpit (ekran startowy) | Sprzedaż z dzisiaj, zamówienia do realizacji, pracujące drukarki, braki w magazynie i lista alertów (błąd lub brak łączności drukarki, mało filamentu w AMS, materiał poniżej progu, nowe zamówienia, dostawy w drodze). Odświeża się co 30 s, kafelki zależą od roli | wszyscy |
| Magazyn | Magazyn produkcyjny i sprzedażowy: przyjęcia na stan, dodawanie i edycja materiałów oraz produktów (cena, nazwa angielska, próg, lokalizacja oraz pola sklepu: kategoria, materiał, kolor, opisy PL/EN, czas wykonania, „polecany”, napis klienta), przenoszenie do kosza. Przy produkcie „Zdjęcia do sklepu”: zdjęcie z aparatu lub z galerii, wybór zdjęcia głównego, usuwanie (do 8 zdjęć) | wszyscy; sprzedawca tylko magazyn sprzedażowy; zmiany: właściciel, kierownik, magazynier |
| Zamówienia | Zamówienia, także ze sklepu WWW; filtr „Do realizacji”. Szczegóły: dane klienta, język maili i przycisk e-mail, pozycje z napisami klientów, zwroty (kwota, powód, kto i kiedy; przycisk „Zwróć pieniądze” dla kierownictwa), historia statusów (kto i kiedy), zmiana statusu (anulowanie zwraca towar na stan) | wszyscy poza operatorem druku; zwroty: właściciel, kierownik |
| Raporty sprzedaży (menu ⋮) | Kwota na czysto, wpłaty i zwroty, wykres dzień po dniu, najlepsze produkty, kody rabatowe, płatności online i ręczne; eksport do CSV | właściciel, kierownik |
| Produkcja | Receptury, ile sztuk da się zrobić, zlecenie produkcji | właściciel, kierownik, operator, magazynier |
| Drukarki | Stan drukarek Bambu i sloty AMS, odświeżane co 15 s | jak wyżej |
| Dostawy (menu ⋮ na górze) | Lista materiałów poniżej progu z sugerowaną ilością (do 2× progu). „Zamów braki” tworzy szkic zamówienia u wybranego lub nowego dostawcy; dalej: wysłanie do dostawcy, przyjęcie dostawy (towar sam wchodzi na stan) albo anulowanie. Ceny zakupu widzą tylko właściciel i kierownik | właściciel, kierownik, magazynier |
| Zlecenia druku z plików (menu ⋮) | Zlecenia klientów ze sklepu: plik, płyta projektu Bambu Studio wybrana przez klienta, wymiary, opcje, dostawa, pełne rozbicie kosztów (filament, prąd, amortyzacja, robocizna, marża). Etapy: potwierdzenie (z notatką dla klienta), druk, wysyłka; odrzucenie wymaga podania powodu | wszyscy poza magazynierem |
| Kody rabatowe (menu ⋮) | Kody procentowe i kwotowe z zakresem (sklep, druk z pliku), progiem, limitem użyć i datami ważności; licznik użyć, wyłączanie, kosz | właściciel, kierownik |
| Cennik druku (menu ⋮) | Ceny filamentów za kg, prąd, moc i wydajność drukarki, amortyzacja, stawka i czas pracy, marża, minimum, wymiary stołu, liczba drukarek (do terminu realizacji), ceny dostawy i próg darmowej dostawy | właściciel, kierownik |
| Kosz (ikona na górze) | Przywracanie i trwałe usuwanie | właściciel, kierownik |
| Pracownicy (menu ⋮ na górze) | Lista kont; dodawanie, zmiana roli, blokada logowania, nowe hasło (min. 12 znaków). Serwer nie pozwala odebrać uprawnień ostatniemu aktywnemu właścicielowi | podgląd: kierownik; zmiany: właściciel |

### Aplikacja na komputer (pracownia)

Ta sama aplikacja co na telefonie, na komputerze w pracowni, jako zwykły program Windows we własnym oknie (z ikoną w menu Start i na pulpicie), bez przeglądarki. Łączy się z tym samym serwerem, tym samym kontem i rolą. Na komputerze nie zostają żadne dane: token logowania jest tylko w pamięci programu.

Uruchomienie podczas pracy nad kodem (najpierw serwer z folderu `backend`):

```bash
cd desktop
./gradlew bootRun
```

Otwiera się okno „Warstwa – pracownia” z ekranem logowania. Pierwsze uruchomienie trwa dłużej (około minuty), bo Vaadin przygotowuje pliki interfejsu. Jeśli zainstalowany Node.js jest nowszy niż obsługiwany (Vaadin 25 obsługuje do wersji 24), Vaadin sam pobiera właściwą wersję do `C:\Users\<użytkownik>\.vaadin`.

Program do zainstalowania w pracowni (tryb produkcyjny, razem z własną Javą, więc na komputerze nie trzeba niczego doinstalowywać):

```bash
cd desktop
./gradlew programWindows -Pvaadin.productionMode=true
```

Powstaje folder `desktop/build/program/` z programem `Warstwa/Warstwa.exe` (około 220 MB razem z Javą) oraz skryptami `zainstaluj.ps1` i `odinstaluj.ps1`. Ten folder można skopiować na komputer w pracowni. Instalacja dla bieżącego użytkownika, bez uprawnień administratora:

```powershell
powershell -ExecutionPolicy Bypass -File desktop\build\program\zainstaluj.ps1
```

Instalator:
- kopiuje program do `%LOCALAPPDATA%\Programs\Warstwa`;
- zakłada skróty w menu Start i na pulpicie;
- dodaje „Warstwa – pracownia” do listy **Ustawienia → Aplikacje → Zainstalowane aplikacje**, skąd program można odinstalować.

Odinstalowanie usuwa program, skróty i wpis na liście, a zostawia ustawienia w `%APPDATA%\Warstwa`, żeby po ponownej instalacji nie trzeba było znów wpisywać adresu serwera. Przełącznik `-UsunDane` w `odinstaluj.ps1` usuwa także je. Ponowna instalacja nadpisuje poprzednią wersję; jeśli program jest wtedy otwarty, instalator prosi o zamknięcie okna.

Instalator `.msi` można zbudować tym samym `jpackage` (`--type msi`) po zainstalowaniu WiX Toolset. Bez WiX instalację robią powyższe skrypty.

Adres serwera: domyślnie `http://localhost:8080`. Inny ustawia się w pliku `%APPDATA%\Warstwa\application.yml`:

```yaml
warstwa:
  api:
    url: http://serwer-pracowni:8080
```

albo zmienną środowiskową `WARSTWA_API_URL`.

Jak działa okno: program uruchamia w sobie interfejs Vaadin na losowym porcie, wyłącznie pod adresem `127.0.0.1`, i pokazuje go we wbudowanym oknie JavaFX. Przy każdym starcie losuje 32-bajtowy klucz okna; okno wymienia go na ciasteczko `WARSTWA_OKNO` (`HttpOnly`, `SameSite=Strict`), a każde inne zapytanie (np. z przeglądarki albo innego programu na tym komputerze) dostaje odmowę 403. Z okna wychodzą tylko adresy `mailto:` (program pocztowy), `bambustudio://` (Bambu Studio) i strony `http(s)` (domyślna przeglądarka); „Pobierz plik” i „Pobierz CSV” otwierają systemowe okno „Zapisz jako” (z filtrem typu pliku), a „Dodaj zdjęcie z dysku…” w zdjęciach produktu otwiera systemowe okno „Otwórz” (tylko JPG/PNG, rozmiar sprawdzany przed odczytem). Wbudowany silnik okna (WebView z JavaFX) nie wysyła plików wybranych w polu formularza, dlatego w oknie programu zdjęcia wybiera się przez system, a w przeglądarce zostaje zwykłe pole z przeciąganiem pliku. Zamknięcie okna kończy cały program.

Zachowanie jak w zwykłym programie Windows:
- **jedna kopia naraz:** ponowne kliknięcie skrótu przy otwartym programie nie uruchamia drugiego serwera, tylko przywraca i wysuwa na wierzch okno, które już jest otwarte. Mechanizm to blokada pliku i znak w folderze programu, bez dodatkowych portów;
- **okno pamięta rozmiar, położenie i maksymalizację** (`%APPDATA%\Warstwa\okno.properties`). Jeśli zapisane miejsce jest na odłączonym monitorze albo plik jest uszkodzony, okno otwiera się zmaksymalizowane;
- **dziennik:** program nie ma konsoli, więc zapisy i błędy trafiają do `%APPDATA%\Warstwa\logs\warstwa.log` (do 14 plików po 5 MB). Gdy program nie wystartuje, okno pokazuje przyczynę i ścieżkę do dziennika.

Menu ma trzy grupy i pokazuje tylko to, co widzi rola pracownika (te same zasady co na serwerze i w aplikacji na telefonie):

| Ekran | Co robi | Kto widzi |
|---|---|---|
| Pulpit | Sprzedaż z dzisiaj, zamówienia do realizacji, drukarki, braki i alerty; odświeża się co 30 s | wszyscy |
| Zamówienia | Lista z filtrem „Tylko do realizacji”, pozycje z napisami klientów, język maili, historia, zmiana statusu, zwroty (historia i przycisk „Zwróć pieniądze” z kwotą, powodem i opcjonalnym anulowaniem) | właściciel, kierownik, magazyn, sprzedaż; zwroty: właściciel, kierownik |
| Zlecenia druku | Lista z filtrem „Tylko do zrobienia”. Szczegóły: plik, **płyta wybrana przez klienta**, opcje, wymiary, klient, pełne rozbicie kosztów, zmiana etapu z notatką dla klienta (odrzucenie wymaga powodu), zwroty. Przyciski **„Otwórz w Bambu Studio”** i **„Pobierz plik”** | właściciel, kierownik, operator, sprzedaż |
| Drukarki | Karty drukarek: stan, postęp, warstwy, czas do końca, temperatury i sloty AMS z filamentem z magazynu; co 15 s | właściciel, kierownik, operator, magazyn |
| Produkcja | Receptury, ile sztuk da się zrobić, wąskie gardło i zlecenie produkcji (zdejmuje materiały, dodaje sztuki) | podgląd jak wyżej; produkcja: właściciel, kierownik, operator |
| Magazyn | Produkty i materiały z wyszukiwaniem, braki na czerwono. Dodawanie i edycja (wszystkie pola sklepu, opisy PL/EN, napis klienta), przyjęcie na stan, zdjęcia do sklepu (JPG/PNG do 10 MB, do 8, zdjęcie główne, usuwanie), przeniesienie do kosza | produkty: wszyscy; materiały: bez sprzedawcy; zmiany: właściciel, kierownik, magazyn; ceny zakupu: właściciel, kierownik |
| Dostawy | Braki z sugerowaną ilością, „Zamów braki” u dostawcy z listy albo nowego, wysłanie, przyjęcie dostawy (towar sam wchodzi na stan) i anulowanie | właściciel, kierownik, magazyn |
| Kosz | Produkty, materiały i kody rabatowe z kosza: przywracanie; usuwanie na zawsze z potwierdzeniem | właściciel, kierownik; na zawsze: właściciel |
| Raporty sprzedaży | Okres (7 dni, 30 dni, ten miesiąc albo dowolny do roku), kafelki (na czysto, wpłaty, zwroty, sklep, druk, średnia, rabaty), wykres dzień po dniu, najlepsze produkty, kody rabatowe, płatności, „Pobierz CSV (Excel)” | właściciel, kierownik |
| Kody rabatowe | Kody procentowe i kwotowe, zakres, próg, limit użyć, daty, włączanie, kosz | właściciel, kierownik |
| Cennik druku | Wszystkie stawki wyceny druku z pliku i ceny dostawy | właściciel, kierownik |
| Maile do klientów | Lista wysłanych maili ze stanem i błędami, treść jako zwykły tekst | właściciel, kierownik |
| Pracownicy | Lista kont; dodawanie, rola, blokada logowania i nowe hasło (min. 12 znaków) | podgląd: kierownik; zmiany: właściciel |

Każda zmiana pokazuje potwierdzenie albo komunikat serwera po polsku (przy błędnych polach z ich nazwami). Działania nieodwracalne (zwrot, usunięcie na zawsze, usunięcie zdjęcia, przyjęcie dostawy, anulowanie) wymagają potwierdzenia.

**Otwieranie w Bambu Studio:**
- przycisk prosi serwer o link do pliku ważny 15 minut, podpisany kluczem znanym tylko serwerowi (HMAC-SHA256, bez logowania, bo Bambu Studio pobiera plik samo; po restarcie serwera stare linki przestają działać);
- program przekazuje Windows adres `bambustudio://open?file=…`, który Bambu Studio rejestruje przy instalacji;
- Bambu Studio pyta wtedy „This file is not from a trusted site; do you want to open it anyway?”, bo zaufane są tylko strony Bambu (MakerWorld); trzeba kliknąć **Yes**;
- plik dostaje nazwę z numerem zlecenia i właściwym rozszerzeniem (np. `D-2611-0003-projekt.3mf`);
- gdy klient zamówił jedną płytę, nad przyciskami jest wyraźna informacja, którą płytę pokroić;
- „Pobierz plik” zapisuje model na dysku, a dwuklik otwiera go w Bambu Studio (pliki .3mf są z nim powiązane).

Ustawienia (zmienne środowiskowe):
- `WARSTWA_API_URL`: adres serwera, domyślnie `http://localhost:8080`;
- `WARSTWA_API_PUBLIC_URL`: adres serwera widziany z komputera z Bambu Studio, jeśli inny niż powyżej;
- `WARSTWA_DESKTOP_ADDRESS`, `WARSTWA_DESKTOP_SECURE_COOKIE`: tylko przy uruchomieniu bez okna (`java -jar` z klasą `DesktopApplication`, interfejs w przeglądarce); program `Warstwa.exe` zawsze słucha wyłącznie na `127.0.0.1`.

Bezpieczeństwo: sesja 30 minut (jak token serwera) z własnym ciasteczkiem `WARSTWA_PANEL` (`HttpOnly`, `SameSite=Strict`; inna nazwa niż w sklepie, bo ciasteczka nie rozróżniają portów na tym samym komputerze), nowy identyfikator sesji po zalogowaniu, nagłówki przeciw osadzaniu w ramkach i zgadywaniu typów plików, a każdy ekran sprawdza rolę przed otwarciem. O uprawnieniach i tak decyduje serwer.

Wersje: Vaadin 25.3 (darmowa, wspierana linia) i Spring Boot 4.1 (Jakarta EE 11, Jackson 3, JUnit 6). Motyw Lumo i własne style (`src/main/resources/META-INF/resources/styles.css`) ładuje `@StyleSheet`. Narzędzia trybu deweloperskiego (`vaadin-dev`) są tylko przy `bootRun` i nie trafiają do wersji produkcyjnej. Odczyt danych z serwera jest tolerancyjny: brakujące albo nowe pola nie psują aplikacji, gdy serwer jest w innej wersji. Serwer i sklep zostają na Spring Boot 3.5; aplikacja na komputer rozmawia z serwerem przez REST, więc wersje nie muszą być takie same.

Na prawdziwym telefonie w tej samej sieci Wi-Fi:
1. W [android/gradle.properties](android/gradle.properties) ustaw `warstwa.apiUrl=http://ADRES_KOMPUTERA:8080/`.
2. Dodaj ten adres w [network_security_config.xml](android/app/src/main/res/xml/network_security_config.xml). Domyślnie aplikacja wpuszcza tylko HTTPS.

---

## 2. Testy

```bash
cd backend
./gradlew test
```

```bash
cd backend
./gradlew pitest
```

```bash
cd shop
./gradlew pitest
```

```bash
cd desktop
./gradlew pitest
```

```bash
cd android
./gradlew testDebugUnitTest
```

```bash
cd android
./gradlew pitestDebug
```

```bash
cd shop
./gradlew test
```

```bash
cd desktop
./gradlew test
```

| Rodzaj | Narzędzia | Gdzie |
|---|---|---|
| Jednostkowe | JUnit 5, Mockito, AssertJ | `backend/src/test/.../domain`, `.../application`, `.../infrastructure`; Android: `app/src/test/.../domain`, `.../ui` |
| Integracyjne | Spring Boot Test + MockMvc + H2; Testcontainers (PostgreSQL, gdy jest Docker); Room + Robolectric | `backend/src/test/.../web`, `PostgresContainerIT`; Android: `AppDatabaseIntegrationTest` |
| Mutacyjne | PIT (pitest), próg 70% (pomiar kończy się błędem poniżej progu) | raporty: `backend/`, `shop/`, `desktop/build/reports/pitest/index.html` i `android/app/build/reports/pitest/debug/index.html` |

Stan na 29.12.2026:

| Moduł | Testy | PIT: zabite mutanty | Uwagi |
|---|---|---|---|
| backend | 480 (1 pominięty: PostgreSQL bez Dockera) | 83% (986/1193) | połączenie z drukarkami i część serwisów sprawdzana testami integracyjnymi, których PIT nie uruchamia |
| sklep | 108 | 82% (341/417) | |
| Android | 114, lint bez błędów | 82% (624/764) | w tym baza Room przez Robolectric |
| aplikacja na komputer | 88 | 94% (346/368) | okno, instalator i klucz okna sprawdzone na zbudowanym programie |

Każdy push uruchamia testy i testy mutacyjne wszystkich czterech modułów w GitHub Actions.

---

## 3. Wymagania z zajęć a kod

| Wymaganie | Realizacja |
|---|---|
| Java, Android Studio | `android/` otwierany w Android Studio; backend w Javie 21 |
| Singleton | `AppDatabase.getInstance`, `ApiClient.getInstance`, `SessionManager.getInstance`, `ViewModelFactory.getInstance` (Android); beany Springa |
| MVVM („MVVC” w treści zadania) | `ui/*Fragment` (View) → `ui/*ViewModel` → `data/repository` → Room / Retrofit |
| Relacyjna baza danych | PostgreSQL / H2 (schematy `produkcja` i `sprzedaz`); Room w telefonie. Relacje 1:N: `recipes → recipe_items`, `customer_orders → order_items` |
| Klasy, klasy abstrakcyjne, dziedziczenie | `BaseEntity → SoftDeletableEntity → InventoryItem → ProductionMaterial → Filament / Accessory`; `InventoryItem → Product`; Android: `InventoryItem → MaterialItem / ProductItem`, `BaseRepository`, `BaseViewModel`, `BaseFragment`, `SecureActivity` |
| Wielodziedziczenie (przez interfejsy) | `Filament extends ProductionMaterial implements QrTrackable` + `Consumable` z klasy bazowej; `Product implements Sellable` |
| Polimorfizm | `unit()`, `warehouse()`, `availability()`; `PrinterConnector` (Bambu LAN / symulator); `OrderStatus` z zachowaniem per stała; `MaterialRequest` (JSON z polem `kind`); `Resource` i `UiMessage` na Androidzie |
| CRUD | materiały, produkty, receptury, zamówienia, pracownicy, drukarki |
| Soft delete / Hard delete | `DELETE /{id}` do kosza, `POST /{id}/restore`, `GET /trash`, `DELETE /{id}/permanent` (tylko właściciel, tylko z kosza): `TrashableController`, `SoftDeleteCrudService` |
| Mikroserwis REST API | `backend/`, `/api/v1/**`, OpenAPI / Swagger |
| TDD | testy domeny opisują reguły biznesowe (receptury, stany, statusy zamówień) |
| SOLID, DRY, KISS | wspólne klasy bazowe zamiast kopiowania; zależności przez konstruktor; małe klasy z jedną odpowiedzialnością |
| No Dead Code | `./gradlew lint` w Androidzie przerywa build przy nieużywanych zasobach |

---

## 4. Bezpieczeństwo

- **Logowanie i hasła:** JWT (HS256) ważny 30 minut. Hasła bcrypt, minimum 12 znaków. Blokada po 5 nieudanych logowaniach. Nieistniejący login odpowiada tak samo jak błędne hasło.
- **Role:** sprawdzane na serwerze przy każdym żądaniu (`@PreAuthorize`, `Roles`). Aplikacja tylko ukrywa niedostępne przyciski.
- **Magazyn produkcyjny niewidoczny dla klientów:** osobny schemat bazy. Publiczne `GET /api/v1/public/products` zwraca tylko SKU, nazwę, cenę i dostępność. Cen zakupu nie widzi nikt poza kierownictwem.
- **Kody dostępu do drukarek:** szyfrowane w bazie AES-256-GCM (`SecretValue`), nigdy nie są zwracane przez API. Serwer łączy się tylko z adresami z sieci drukarek (`WARSTWA_PRINTERS_SUBNET`).
- **Android:** token zaszyfrowany kluczem z Android Keystore. `FLAG_SECURE` blokuje zrzuty ekranu. Domyślnie tylko HTTPS. Opcjonalny pin certyfikatu (`warstwa.apiCertPin`). R8 w wersji release.
- **Sekrety:** żadnych sekretów w kodzie produkcyjnym; konfiguracja przez zmienne środowiskowe (patrz `.env.example`). Klucze w `application-local.yml` służą tylko do pracy lokalnej.

---

## 5. Drukarki Bambu Lab

Serwer czyta raport drukarki przez MQTT po TLS (port 8883, tryb LAN): zadanie, postęp, warstwę, temperatury i sloty AMS.
- Dla szpul Bambu z RFID AMS podaje procent pozostałego filamentu.
- Dla innych szpul system pokazuje stan w gramach z magazynu, dopasowany po materiale i kolorze (`FilamentMatcher`).

Dodanie prawdziwej drukarki (konto właściciela, np. w Swaggerze): `POST /api/v1/printers`

```json
{"name": "P-01", "model": "P1S", "connectionType": "BAMBU_LAN",
 "host": "192.168.30.11", "serialNumber": "<numer seryjny>", "accessCode": "<kod LAN z ekranu drukarki>"}
```

Adres drukarki musi należeć do sieci z `warstwa.printers.allowed-subnet`. W profilu `local` jest to `192.168.0.0/16`.

Integracja działa tylko w trybie odczytu. Protokół MQTT Bambu nie jest oficjalnie udokumentowany i aktualizacja firmware może go zmienić.

---

## 6. Wdrożenie na własnym serwerze (później)

Ustaw zmienne z `.env.example` i uruchom bez profilu `local`:

```bash
java -jar backend/build/libs/warstwa-api-0.1.1.jar
```

Zalecany układ sieci (strefa publiczna, VPN do API, VLAN drukarek) jest opisany w projekcie HTML.

## 7. Oddanie projektu

Plik [link.txt](link.txt) jest przygotowany na link do publicznego repozytorium GitHub. Wpisz w nim adres repozytorium i wgraj go do zadania „Oddanie projektu”.
