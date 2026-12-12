# Warstwa: system pracowni druku 3D

System do obsługi sklepu z wydrukami 3D: magazyn produkcyjny i sprzedażowy, receptury i zlecenia produkcji, zamówienia, pracownicy oraz podgląd drukarek Bambu Lab ze stanem filamentu w AMS.

| Część | Technologia | Folder |
|---|---|---|
| Mikroserwis REST API | Java 21, Spring Boot 3.5, Spring Security (JWT), JPA, PostgreSQL / H2 | `backend/` |
| Aplikacja dla pracowników | Java 17, Android, MVVM, Room, Retrofit | `android/` |
| Ta sama aplikacja na komputer | Java 21, Spring Boot, Vaadin, JavaFX | `desktop/` |
| Sklep internetowy dla klientów | Java 21, Spring Boot, Thymeleaf; PL/EN, tryb jasny/ciemny | `shop/` |
| Projekt i makiety | strona HTML | [projekt-systemu-druk3d.html](projekt-systemu-druk3d.html) |

„Warstwa” to robocza nazwa sklepu.

**Stan: w budowie.** Moduły są dodawane etapami, każda zmiana trafia do repozytorium jako osobny commit.
