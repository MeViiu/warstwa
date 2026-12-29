# Warstwa: system pracowni druku 3D

System do obsługi sklepu z wydrukami 3D: magazyn produkcyjny i sprzedażowy, receptury i zlecenia produkcji, zamówienia, pracownicy oraz podgląd drukarek Bambu Lab ze stanem filamentu w AMS.

| Część | Technologia | Folder |
|---|---|---|
| Mikroserwis REST API | Java 21, Spring Boot 3.5, Spring Security (JWT), JPA, PostgreSQL / H2 | `backend/` |
| Aplikacja dla pracowników | Java 17, Android, MVVM, Room, Retrofit | `android/` |
| Ta sama aplikacja na komputer | Java 21, Spring Boot, Vaadin | `desktop/` |
| Sklep internetowy dla klientów | Java 21, Spring Boot, Thymeleaf; PL/EN, tryb jasny/ciemny | `shop/` |
| Projekt i makiety | strona HTML | [projekt-systemu-druk3d.html](projekt-systemu-druk3d.html) |

„Warstwa” to robocza nazwa sklepu.

**Stan: w budowie.** Moduły są dodawane etapami, każda zmiana trafia do repozytorium jako osobny commit.

## Uruchomienie backendu

Wymagany jest tylko JDK 21; Gradle pobierze się sam.

```bash
cd backend
./gradlew bootRun --args="--spring.profiles.active=local"
```

W PowerShell użyj `.\gradlew.bat` zamiast `./gradlew`. Serwer startuje na porcie 8080 z bazą H2 w pliku.
Profil `local` tworzy konta testowe (`wlasciciel`, `kierownik`, `operator`, `magazyn`, `sprzedaz`); hasło jest
w `backend/src/main/resources/application-local.yml`. Klucze w tym pliku służą wyłącznie do pracy lokalnej.

Testy i testy mutacyjne (próg 70%):

```bash
./gradlew test
./gradlew pitest
```

## Uruchomienie aplikacji na komputer

Przy działającym serwerze:

```bash
cd desktop
./gradlew bootRun
```

Aplikacja działa w przeglądarce pod adresem http://127.0.0.1:8083 i jest dostępna tylko z tego komputera.
Loguje się tymi samymi kontami co aplikacja na telefonie. Testy: `./gradlew test pitest`.

## Zakres backendu

- logowanie JWT, role, blokada po 5 błędnych próbach, szyfrowanie sekretów AES-256-GCM,
- magazyn produkcyjny (filamenty, akcesoria) i sprzedażowy (produkty, zdjęcia), kosz,
- publiczny katalog i zamówienia ze sklepu (klucz `X-Shop-Key`),
- receptury i zlecenia produkcji z planowaniem wąskiego gardła,
- zamówienia klientów ze statusami i historią,
- drukarki Bambu Lab (MQTT, tylko odczyt) i symulator,
- dostawcy i zamówienia u dostawców, pulpit z alertami.
