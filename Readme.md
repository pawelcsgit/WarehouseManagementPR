# WMS - Warehouse Management System
System Zarządzania Magazynem składający się z  backendu opartego na architekturze modularnej w technologii Spring Boot oraz responsywnego i dynamicznego frontendu w technologii Angular.
Projekt umożliwia pełną kontrolę stanów magazynowych, śledzenie partii towaru (zasada FIFO), zarządzanie terminami przydatności, automatyczne generowanie alertów oraz analizę finansową i operacyjną magazynu.
---
## Technologie
### Backend
*   **Java 17**
*   **Spring Boot 4.0.6**
    *   **Spring Web** (REST API)
    *   **Spring Security** & **JWT (JSON Web Token)** (Autoryzacja i Uwierzytelnianie)
    *   **Spring Data JPA** (Warstwa dostępu do danych)
    *   **Spring Boot Actuator** (Monitoring kondycji aplikacji)
    *   **Spring Boot Validation** (Walidacja danych wejściowych)
*   **Hibernate**
*   **MS SQL Server** 
*   **Apache POI** (Obsługa importu dostaw z plików Excel)
*   **Maven** (Zarządzanie zależnościami i budowanie projektu)
*   **JUnit** & **Mockito** (Testy jednostkowe i integracyjne)
*   **Springdoc OpenAPI / Swagger UI** (Interaktywna dokumentacja API)
### Frontend
*   **Angular 21**
*   **TypeScript**
*   **HTML5 **

---
##  Funkcje Systemu
### 1. Autoryzacja i Zarządzanie Kontami
*   **Rejestracja i logowanie użytkowników** z bezpiecznym haszowaniem haseł.
*   **Uwierzytelnianie bezstanowe** oparte na tokenach **JWT** (wraz z obsługą ciasteczek Refresh Token).
*   **System ról użytkowników**:
    *   `ADMIN` – Pełny dostęp konfiguracyjny i administracyjny.
    *   `WAREHOUSE_MANAGER` – Zarządzanie strukturą magazynu, raportami i dostawcami.
    *   `WAREHOUSE_SPECIALIST` – Kontrola produktów, stanów magazynowych, wydań towarów i alertów.
    *   `WAREHOUSE_WORKER` – Operacje fizyczne (przyjmowanie dostaw, zadania rozmieszczenia i kompletacji).
    *   `CLIENT` – Dostęp do modułu zakupowego (sklepu).
*   **Zabezpieczenie endpointów** na poziomie kontrolerów w oparciu o przypisane role.
*   **Zabezpieczenia przed atakami brute-force** (limitowanie prób logowania).
### 2. Produkty i Kategorie (Katalog)
*   **Zarządzanie produktami i kategoriami** (tworzenie, edycja, kategoryzacja).
*   **Obsługa jednostek miary**: `kg` (kilogramy), `szt.` (sztuki), `l` (litry).
*   **Minimalny poziom stanu magazynowego** – definiowany indywidualnie dla każdego produktu w celu zapobiegania brakom.
*   **Wydajne przeglądanie produktów** z wbudowaną paginacją, sortowaniem i filtrowaniem.
### 3. Magazyn i Logistyka
*   **Ewidencja dostaw jako osobnych partii towaru** (Batch Management).
*   **Szczegółowe dane partii**: numer partii, ilość, cena zakupu, dostawca oraz data ważności.
*   **Wydawanie towaru metodą FIFO** (First-In, First-Out) – automatyczny dobór najstarszych partii o najkrótszej dacie ważności przy wydawaniu towaru.
*   **Zarządzanie strukturą magazynu**: lokacje magazynowe o różnych typach (np. strefa przyjęć, półki wysokiego składowania).
*   **Historia ruchów magazynowych** (karta produktu, przepływy między lokacjami).
*   **Idempotencja operacji wydania towaru** gwarantująca odporność na podwójne wysłanie formularza.
*   **Import dostaw** bezpośrednio z plików Excel (`.xlsx`).
### 4. Inteligentne Alerty
*   **Wykrywanie produktów przeterminowanych**.
*   **Wczesne ostrzeganie** o partiach wygasających w najbliższym czasie (konfigurowalny próg, np. 7 dni).
*   **Alerty niskiego stanu magazynowego** (poniżej zdefiniowanego minimum) lub całkowitego braku produktu.
*   **Potwierdzanie (akceptowanie) alertów** przez personel.
*   **Automatyczne ukrywanie/archiwizacja** potwierdzonych alertów w panelu użytkownika.
### 5. Raporty i Analityka
*   **Wycena magazynu** w podziale na poszczególne kategorie produktowe.
*   **Raport partii zagrożonych przeterminowaniem** (lista partii z krótkim terminem ważności).
*   **Statystyki dat ważności** (analiza struktury wiekowej zapasów).
*   **Wskaźnik rotacji produktów** (identyfikacja towarów wolnorotujących i szybko zbywalnych).
### 6. Panel Użytkownika (Dashboard & Views)
*   **Główny Dashboard**: Podsumowanie kluczowych wskaźników (KPI) – łączna wartość zapasów, liczba alertów, aktywne zadania magazynowe.
*   **Szybki podgląd terminów**: Lista partii wygasających w ciągu najbliższych 7 dni.
*   **Widok stanu magazynu**: Tabela stanów z zaawansowanym filtrowaniem według kategorii, nazwy, statusu czy lokacji.
*   **Panel przyjęcia dostaw (Receive)**: Widok dedykowany dla pracowników przyjmujących towar.
*   **Panel wydania towarów (Issue)**: Formularze do kompletacji i wydawania towarów.
*   **Centrum Alertów**: Czytelny panel powiadomień o awariach stanu oraz terminach ważności.
*   **Moduł Raportów**: Wizualizacja danych finansowych i operacyjnych.
### 7. Administracja i Testowanie
*   **Automatyczny Data Seeder**: Inicjalizacja bazy danych przykładowymi kategoriami, produktami, dostawcami, lokacjami, dokumentami oraz kompletem kont użytkowników testowych.
*   **Endpointy dla czasu testowego**: Możliwość manipulowania wirtualnym czasem systemowym (Time Travel) w celu weryfikacji mechanizmu wygasania produktów.
*   **Ręczne wyzwalanie skanowania**: Natychmiastowe uruchomienie procesu weryfikacji dat ważności towarów i generowania alertów.
### 8. Dokumentacja API
*   **Swagger / OpenAPI UI**: Interaktywny interfejs pod adresem `/swagger-ui.html` ułatwiający testowanie i integrację.
*   **Słowniki systemowe**: Dedykowane endpointy zwracające wartości słownikowe dla enumów (jednostki miar, statusy zadań, typy dokumentów).


