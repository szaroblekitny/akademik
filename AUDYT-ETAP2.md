# Audyt kodu i dokumentacji po Etapie 2 planu naprawczego

Przegląd z 11.11.2026, po kroku 2.7 (commit `d61c690`), przed zamknięciem Etapu 2.
Zakres: bezpieczeństwo, optymalność, zasady dobrego programowania, dokumentacja.
Przejrzane: konfiguracja (`pom.xml`, `web.xml`, `context.xml`, konfiguracja Springa, `log4j2.xml`),
wszystkie klasy z `src/main`, strony XHTML, testy, `PLAN.md` i `README.md`.

Każdy punkt ma pola **Decyzja** i **Status**. Decyzja: *zrobić teraz* (przed zamknięciem Etapu 2),
*do planu* (z numerem kroku), *odrzucone* albo *do dyskusji*. Status: *otwarty*, *w toku*, *zrobione*
(z commitem).

Punkty, które proponuję zrobić przed zamknięciem Etapu 2, mają dopisek **(propozycja: teraz)**.

---

## Wysoki priorytet

### A1. Strona błędu pokazuje każdemu pełny stos wywołań (propozycja: teraz)

- **Gdzie:** `src/main/webapp/errors.xhtml`, `web.xml` (`jakarta.faces.PROJECT_STAGE`).
- **Problem:** strona pokazuje `#{pfExceptionHandler.formattedStackTrace}` w każdym trybie.
  - *Ujawnianie informacji:* każdy widzi nazwy klas, wersje bibliotek, fragmenty SQL. To ułatwia atak.
- **Sprostowanie (13.11.2026):** pierwsza wersja audytu zgłaszała też XSS (Cross-Site Scripting)
  przez `escape="false"`. To był fałszywy alarm: PrimeFaces 15 przed wstawieniem `<br/>` w miejsce
  końców wierszy sam escapuje stos (`EscapeUtils.forXml`, sprawdzone w kodzie biblioteki).
  `escape="false"` jest więc potrzebne (inaczej na stronie byłby napis „`<br/>`”) i bezpieczne.
  Komunikat błędu (`#{pfExceptionHandler.message}`) `h:outputText` escapuje domyślnie.
- **Propozycja:** stos tylko w trybie `Development`, wypisywany jak dotąd:
  ```xml
  <h:panelGroup rendered="#{facesContext.application.projectStage eq 'Development'}">
      <p><h:outputText class="szczegolybledu" value="#{pfExceptionHandler.formattedStackTrace}" escape="false" /></p>
  </h:panelGroup>
  ```
  W `Production` stos zniknie sam, zostanie czas i komunikat błędu.
- **Co robi `PROJECT_STAGE`:** w `Development` JSF odświeża zmienione pliki `.xhtml` bez ponownego
  wdrożenia, dodaje ostrzeżenia o pomyłkach (np. niewyświetlony komunikat, przycisk poza `<h:form>`)
  i jest nieco wolniejszy. `Production` jest szybszy, ale zmiana strony wymaga wdrożenia, a pomyłki
  przechodzą po cichu. Sama zmiana trybu nie naprawia tego punktu, bo stos pokazuje nasza strona.
- **Decyzja:** `PROJECT_STAGE` zostaje `Development`, bo projekt jest w fazie rozwoju (11.11.2026).
  Przejście na `Production` przy wersji produkcyjnej, np. w kroku 4.2. Poprawka samej strony
  błędu: *zrobić teraz* (13.11.2026), według propozycji wyżej.
- **Status:** zrobione: stos w `errors.xhtml` w `h:panelGroup` z warunkiem `rendered` na tryb
  `Development`. Sprawdzone w Tomcacie w obu trybach (w `Production` zostają czas i komunikat). Commit `8528be9`.

### A2. Brak logowania użytkowników

- **Problem:** każdy, kto dotrze do adresu w sieci, może jednym importem skasować wszystkie dane
  albo usuwać pokoje.
- **Propozycja:** bezpieczeństwo zarządzane przez Tomcata: `security-constraint`, logowanie
  formularzem, role `kierownik` i `podglad`, hasła jako skrót, HTTPS.
- **Decyzja:** do planu, nowy krok **3.7 Logowanie użytkowników** (11.11.2026).
- **Status:** dopisane do `PLAN.md` (commit z audytem).

### A3. Ekrany Pokoje i Studenci pokazują nieaktualne dane po imporcie (propozycja: teraz)

- **Gdzie:** `PokojBean.getPokoje()`, `StudentBean.getStudenci()`.
- **Problem:** obie metody wczytują listę raz i trzymają ją w sesji („nie odtwarzamy pokoi z bazy
  za każdym razem”). Po imporcie w tej samej sesji ekrany pokazują stare pokoje i studentów, których
  w bazie już nie ma. Edycja takiego wiersza zapisze „ducha” z powrotem do bazy.
- **Propozycja:** pobierać aktualne dane przy każdym wejściu na stronę albo czyścić listę po imporcie
  i po każdej zmianie. Test: import w tej samej sesji, potem lista ma pokazać nowe dane.
- **Decyzja:** zrobić teraz (11.11.2026).
- **Status:** zrobione: `wczytaj()` w `PokojBean` i `StudentBean`, wołane przez `<f:viewAction>` przy każdym wejściu na stronę (GET), a między kliknięciami AJAX lista zostaje w sesji, bo potrzebuje jej edycja wierszy PrimeFaces. Szablon ma miejsce `<ui:insert name="metadata"/>`. Testy: po jednym w `PokojBeanTest` i `StudentBeanTest` (czerwona 2 porażki na 78, zielona 78/78). Sprawdzone w Tomcacie. Commit `d3f0f07`.

---

## Średni priorytet

### B1. Kwaterowanie i opróżnianie bez transakcji

- **Gdzie:** `Akademik.zakwateruj()`, `Akademik.oproznij()`, `ZakwaterujBean.zakwateruj()`.
- **Problem:** każdy student zapisuje się w osobnej transakcji (w logu z 11.11.2026: 14 transakcji
  na jedno kliknięcie). Błąd w połowie zostawi akademik w połowie zakwaterowany; przy większej
  liczbie studentów będzie też wolno.
- **Propozycja:** kwaterowanie w usłudze z `@Transactional` (np. `KwaterunekService`), razem
  z opróżnieniem przed kwaterowaniem.
- **Sprawdzone w kodzie (15.11.2026):** opis się zgadza. `Akademik` nie ma `@Transactional`,
  a każde `studentRepo.save` (z własnym `@Transactional` Spring Data) zatwierdza się od razu;
  opróżnienie i kwaterowanie są do tego wołane z beana osobno.
- **Decyzja:** zrobić teraz, w małym zakresie (15.11.2026): bez nowej usługi, którą łatwiej
  zaprojektować przy nowym algorytmie w kroku 3.2.
- **Status:** zrobione: `Akademik.zakwaterujOdNowa()` z `@Transactional` (opróżnienie
  i kwaterowanie razem), `@Transactional` też na `oproznij()`; `ZakwaterujBean.zakwateruj()`
  woła nową metodę. Test `AkademikTest.testKwaterowaniaWJednejTransakcji`: atrapa repozytorium
  zawodzi przy trzecim zapisie, a baza ma zostać w stanie sprzed wywołania. Czerwona: 1 porażka
  na 81, zgodnie z przewidywaniem; zielona 81/81. Sprawdzone w Tomcacie. Commit `58c269f`.

### B2. `PokojBean`: brak walidacji i dwa błędy

- **Problem:**
  - dodanie pokoju nie sprawdza numeru (maks. 5 znaków, unikalny) ani liczby miejsc (co najmniej 1);
    za długi numer kończy się błędem bazy i stroną błędu, choć według zasady z kroku 2.6 to błąd
    w danych i powinien dać komunikat;
  - `findLastId() + 1L` w `PokojBean` i `StudentBean` daje `NullPointerException` przy pustej
    tabeli: w pustej bazie nie da się ręcznie dodać pierwszego pokoju ani studenta;
  - `deletePokoj()` łapie `UnexpectedRollbackException`, a pokój z mieszkańcami da
    `DataIntegrityViolationException`, więc zamiast komunikatu „pokój ma mieszkańców” będzie
    strona błędu.
- **Propozycja:** walidacja jak przy studentach (komunikat + `required`), poprawne łapanie błędu
  kasowania, ID z sekwencji.
- **Sprostowanie (15.11.2026):** kasowanie pokoju z mieszkańcami zależy od menedżera transakcji.
  W Tomcacie (JTA, Atomikos) błąd klucza obcego wychodzi przy zatwierdzaniu jako
  `UnexpectedRollbackException`, więc dawny `catch` najpewniej działał, ale pokazywał techniczny
  tekst; w testach (`JpaTransactionManager`) ten sam błąd to `DataIntegrityViolationException`.
  Unikalności numeru pokoju baza nie pilnuje wcale (brak ograniczenia), tylko schemat pliku.
- **Decyzja:** zrobić teraz (15.11.2026): walidacja, pierwszy rekord w pustej bazie, sprawdzenie
  mieszkańców przed kasowaniem; ograniczenia w bazie dopisane do kroku 3.3. Edycja wiersza
  (wykwaterowanie wszystkich przy każdej zmianie) miała zostać do kroku 3.5, ale tego samego dnia
  decyzja się zmieniła: zajętego pokoju w ogóle nie da się edytować (uzupełnienie niżej).
- **Status:** zrobione:
  - `PokojBean`: wspólne sprawdzenie numeru (niepusty, najwyżej 5 znaków, unikalny) i liczby
    miejsc (co najmniej 1) przy dodaniu i edycji wiersza, z komunikatem zamiast zapisu;
  - `PokojBean` i `StudentBean`: przy pustej tabeli pierwszy rekord dostaje ID 1;
  - `deletePokoj()`: pokój z mieszkańcami daje komunikat i zostaje; bez `catch`
    (`UnexpectedRollbackException`) i bez `PrimeFaces.current()`, odświeżanie przez `update`
    przycisku na stronie;
  - `pokoj.xhtml`: `required`, `maxlength="5"`, `f:validateLongRange minimum="1"`, przypis
    o gwiazdkach; „Zapisz” odświeża tabelę zamiast `addRow()`;
  - `PLAN.md`, krok 3.3: `UNIQUE` na numerze pokoju i `CHECK (liczba_miejsc >= 1)`;
  - 8 nowych testów (7 w `PokojBeanTest`, 1 w `StudentBeanTest`): czerwona 4 porażki
    i 4 błędy na 89, zgodnie z przewidywaniem; zielona 89/89. Sprawdzone w Tomcacie.
    Commit `04e28e8`.
- **Uzupełnienie (15.11.2026), zrobione:** zajętego pokoju nie da się edytować, zwłaszcza zmniejszyć
  liczby miejsc. `onRowEdit` sprawdza w bazie mieszkańców i przy zajętym pokoju daje komunikat
  bez zapisu; usunięte dawne wykwaterowywanie wszystkich mieszkańców przy edycji. Na stronie
  ołówek edycji (`p:rowEditor`) tylko przy pustych pokojach. Test
  `PokojBeanTest.testEdycjiZajetegoPokoju`: czerwona 1 porażka na 90, zgodnie z przewidywaniem;
  zielona 90/90. Sprawdzone w Tomcacie. Commit `89e345b`.

### B3. Logi produkcyjne za szczegółowe, z danymi osobowymi (propozycja: teraz)

- **Gdzie:** `log4j2.xml` (`Root level="debug"`), `MainConfiguration.hibernateProperties()`
  (`show_sql`, `format_sql`, `use_sql_comments`).
- **Problem:** logi rosną bardzo szybko i zawierają imiona i nazwiska studentów, czyli dane osobowe
  w rozumieniu RODO.
- **Propozycja:** produkcja na poziomie `info` i bez SQL; szczegółowe logi tylko w testach,
  w osobnym `src/test/resources/log4j2-test.xml` (Log4j sam wybiera go przed `log4j2.xml`).
  Uwaga: dopóki projekt jest w rozwoju, debug może się przydawać; można go włączać ręcznie.
- **Uzupełnienie (13.11.2026):** po przejściu na `info` zostałyby trzy wpisy WARN z imionami
  i nazwiskami: `Akademik.zakwateruj()` (studenci bez płci) oraz `EksportBean` i `RaportBean`
  (treść `NiekompletneDaneException`, przeznaczona dla użytkownika). `show_sql` pisał zapytania
  prosto na `System.out` (z `?` zamiast wartości), z pominięciem Log4j.
- **Decyzja:** zrobić teraz, wariant 1: `info` od razu, debug włączany ręcznie (13.11.2026);
  wpisy WARN bez danych osobowych też teraz.
- **Status:** zrobione:
  - `log4j2.xml`: `Root level="info"`, zakomentowane gotowe loggery `org.wojtekz.akademik`
    (debug) i `org.hibernate.SQL` (zapytania przez Log4j); usunięty martwy logger
    `log4j.test.Log4jTest` i atrybut `package`;
  - nowy `src/test/resources/log4j2-test.xml`: ta sama konfiguracja z `Root level="debug"`;
  - `MainConfiguration`: bez `show_sql`, `format_sql`, `use_sql_comments`;
  - `NiekompletneDaneException.getIdStudentow()`: ID studentów do logu; `Akademik`,
    `EksportBean` i `RaportBean` logują ID zamiast imion i nazwisk (na ekranie bez zmian);
  - test `NiekompletneDaneExceptionTest` (2 testy): czerwona 1 porażka na 80, zgodnie
    z przewidywaniem; zielona 80/80. Sprawdzone w Tomcacie
    (w logu tylko INFO i wyżej, bez SQL w konsoli, ID zamiast nazwiska w wpisie WARN).
    Commit `f7c5aa7`.

### B4. Martwa obsługa błędu JNDI w `MainConfiguration` (propozycja: teraz)

- **Gdzie:** `MainConfiguration.entityManagerFactory()`.
- **Problem:** `try { em.setJtaDataSource(dataSource()); } catch (NamingException ne)` udaje obsługę
  braku zasobu `jdbc/akademik`, ale ten `catch` nigdy się nie wykonuje.
- **Sprostowanie (13.11.2026):** pierwsza wersja punktu twierdziła, że bez zasobu aplikacja tylko
  loguje „Błąd szukania bazy danych” i startuje dalej bez bazy. To nieprawda. `dataSource()` jest
  metodą `@Bean` w klasie `@Configuration`, więc jej wywołanie przechodzi przez proxy CGLIB (Code
  Generation Library): Spring tworzy bean i przy błędzie owija przyczynę w niekontrolowany
  `BeanCreationException`. `NamingException` do `catch` nie dociera, a start aplikacji i tak się
  zatrzymuje.
- **Propozycja:** usunąć martwy `try`/`catch`; `DataSource` jako parametr metody
  `entityManagerFactory(DataSource dataSource)`, Spring sam go wstawia.
- **Decyzja:** zrobić teraz (13.11.2026), według propozycji.
- **Status:** zrobione: `entityManagerFactory` dostaje `DataSource` jako parametr, bez `try`/`catch`,
  z opisem w javadoc. Działanie bez zmian (`MainConfiguration` nie jest ładowana w testach).
  Sprawdzone w Tomcacie z celowo zepsutą nazwą zasobu: aplikacja nie startuje, w logu
  `UnsatisfiedDependencyException` (podklasa `BeanCreationException`: zależność `dataSource`
  się nie utworzyła), a w przyczynach `NameNotFoundException`. Testy: 78/78 zielonych.
  Commit `7668b04`.

### B5. Kod testowy w produkcji (propozycja: teraz)

- **Gdzie:** `src/main/java/.../util/DaneTestowe.java`, bean `daneTestowe` w `AkademikConfiguration`.
- **Problem:** klasa wrzucająca dane testowe do bazy jedzie razem z WAR-em i jest beanem
  w produkcyjnym kontekście Springa.
- **Propozycja:** przenieść `DaneTestowe` do `src/test`, a bean do `TestConfiguration`.
- **Decyzja:** zrobić teraz (13.11.2026), według propozycji.
- **Status:** zrobione: `DaneTestowe` (z `package-info.java` pakietu `util`) przeniesione do
  `src/test` w tym samym pakiecie, więc testy jej używające się nie zmieniają; bean `daneTestowe`
  przeniesiony z `AkademikConfiguration` do `TestConfiguration`. W `src/main` nie ma już pakietu
  `util`. Testy: 78/78 zielonych. Sprawdzone w Tomcacie. Commit `a26a1ef`.

### B6. Atomikos (JTA) przy jednym źródle danych

- **Gdzie:** `MainConfiguration`, zależności `transactions-jta`, `jakarta.jms-api`.
- **Problem:** transakcje rozproszone nie są tu potrzebne; wystarczy `JpaTransactionManager`,
  jak w testach. Atomikos to dodatkowe jary, konfiguracja i szum w logu.
- **Propozycja:** usunąć przy przejściu na Spring Boot.
- **Decyzja:** do planu, krok 4.2 (13.11.2026). Plan ma tam już otwartą decyzję „usuwamy
  Atomikos, czy zostawiamy go do ćwiczenia transakcji rozproszonych?”; zapadnie przy tym kroku.
- **Status:** zamknięte w audycie, sprawa prowadzona w kroku 4.2 planu (z odnośnikiem do B6).

---

## Niski priorytet (porządki)

### C1. Napis „Kwaterowanie udane” porównywany w dwóch klasach

- **Gdzie:** `Akademik`, `ZakwaterujBean`.
- **Propozycja:** stała albo rekord z wynikiem kwaterowania (np. `WynikKwaterowania(boolean udane, String meldunek)`).
- **Decyzja:** do planu, krok 3.2 (15.11.2026). Plan ma tam już rekord `WynikKwaterowania` zamiast
  porównywania napisów.
- **Status:** zamknięte w audycie, sprawa prowadzona w kroku 3.2 planu (z odnośnikiem do C1).

### C2. Pozostałości wersji z wiersza poleceń

- **Gdzie:** `Akademik.akademik()`, `Akademik.podajStanAkademika()`.
- **Problem:** `akademik()` łapie `Exception` i tylko loguje (wbrew zasadzie z kroku 2.6); obie
  metody są używane już tylko przez test.
- **Propozycja:** usunąć razem z testem albo zastąpić raportem z kroku 2.4.
- **Decyzja:** do planu, Etap 3 (15.11.2026), konkretnie krok 3.2, bo on przepisuje `Akademik`.
- **Status:** zamknięte w audycie, sprawa prowadzona w kroku 3.2 planu (nowy punkt z odnośnikiem
  do C2).

### C3. Powtórzony komparator z polskim `Collator`

- **Gdzie:** `RaportService.utworzRaport()`, `ZakwaterujBean.getStudenci()`.
- **Propozycja:** jedna klasa pomocnicza z kolejnością polską.
- **Decyzja:** zrobić teraz, według propozycji (24.11.2026).
- **Status:** zrobione: nowa klasa `core.PolskaKolejnosc` z metodą `napisow()` (polski `Collator`,
  `null` na końcu, nowy komparator przy każdym wywołaniu, bo `Collator` nie jest bezpieczny
  wielowątkowo); używają jej `ZakwaterujBean.getStudenci()` i `RaportService.utworzRaport()`
  (raport dostał przy okazji `nullsLast`). Pakiet `core`, bo `util` to od B5 pakiet testowy.
  Test `PolskaKolejnoscTest` (2 testy): czerwona 1 porażka na 92, zgodnie z przewidywaniem;
  zielona 92/92. Sprawdzone w Tomcacie. Commit `af4ce08`.

### C4. `getStudenci()` wywoływane kilka razy przy jednym rysowaniu strony

- **Gdzie:** `ZakwaterujBean.getStudenci()` (strona główna).
- **Problem:** JSF woła getter tabeli kilka razy, więc zapytanie i sortowanie robią się kilka razy.
  Przy obecnej liczbie danych bez znaczenia.
- **Propozycja:** zostawić; ewentualnie lista liczona raz na żądanie.
- **Pomiar w Tomcacie (1.12.2026):** przy jednym wejściu na stronę główną getter wołany 2 razy.
  Gorsze okazało się co innego: `Student.pokoj` i `Pokoj.zakwaterowani` mają `FetchType.EAGER`,
  a `hibernate.default_batch_fetch_size` wynosiło 2, więc po każdym `select ... from Student`
  Hibernate dociągał pokoje (razem z mieszkańcami) paczkami po dwa, czyli osobnym zapytaniem
  `where p1_0.id = any (?)` na każde dwa pokoje. Przy 11 pokojach wychodziło około 14 zapytań
  na jedno wyświetlenie strony.
- **Decyzja (1.12.2026):** optymalizujemy.
  1. `ZakwaterujBean` w zakresie żądania (`@Scope("request")`; bean nie ma stanu do pamiętania
     między żądaniami) z listą wczytywaną przy pierwszym wywołaniu gettera; `zakwateruj()`
     i `oproznij()` ją zerują.
  2. `hibernate.default_batch_fetch_size = 32`: akademik do 32 pokoi dociąga wszystkie jednym
     zapytaniem; działa w całej aplikacji (strony studentów i pokoi, raport, eksport).
  3. `LAZY` zamiast `EAGER` to większa przebudowa, więc trafia do planu, krok 3.3.

  Testy: `testJednegoPobraniaStudentowNaZadanie` (jedno `findAll()` na dwa wywołania gettera)
  i `testSwiezejListyPoKwaterowaniu` (po kwaterowaniu lista nie jest stara). Po zmianie
  w Tomcacie: jedno wywołanie gettera, jedno zapytanie o studentów i jedno o pokoje.
- **Status:** zrobione (94 testy zielone, sprawdzone w Tomcacie). Commit `7e774fe`.

### C5. Drobiazgi w kodzie

- `Plec.fromCode` rzuca `UnsupportedOperationException`; właściwy byłby `IllegalArgumentException`;
- pola loggerów (`private static Logger logg`) nie są `final`;
- wcięcia mieszają tabulatory i spacje;
- starsze testy mają publiczne klasy i metody w stylu JUnit 4;
- `AkademikTest` zapisuje pliki do katalogu roboczego zamiast do `@TempDir`.
- **Sprawdzenie w kodzie (5.12.2026):** wszystkie pięć się potwierdza. Loggery bez `final`
  w 11 klasach `src/main` i 9 w `src/test`; 6 z 60 plików miesza wcięcia; 9 starszych klas
  testowych ma `public`; pliki w katalogu roboczym zapisują tylko testy metod `akademik()`
  i `podajStanAkademika()`.
- **Decyzja (5.12.2026):**
  1. `Plec.fromCode` rzuca `IllegalArgumentException("Nieznana płeć: ...")` z błędną wartością
     w komunikacie; nowy `PlecTest` (czerwona 1 porażka na 97, zielona 97/97). Przy okazji do
     kroku 3.3 planu: kody `K` i `M` w bazie zamiast „Kobieta” i „Mezczyzna”.
  2. Porządki, bez zmian w działaniu: `private static final Logger` wszędzie; w plikach
     z mieszanymi wcięciami spacje zamienione na tabulatory (bloki tekstowe `"""` w testach
     zostają, bo ich wcięcie to treść); bez `public` przy klasach i metodach testowych
     w starszych testach (JUnit 5 tego nie wymaga; setterów z `@Autowired` nie ruszamy);
     plik `.editorconfig` z wcięciem tabulatorem dla `*.java`.
  3. `@TempDir` przechodzi do kroku 3.2 razem z punktem C2: krok usuwa `akademik()`
     i `podajStanAkademika()` wraz z ich testami, więc nie poprawiamy testów, które znikną.
- **Status:** punkt 1 zrobiony, commit `46c5d11`; punkt 2 zrobiony, commit `2e06583`; punkt 3 załatwiony w kroku 3.2: testy zapisujące pliki usunięte razem z `akademik()` i `podajStanAkademika()`, więc `@TempDir` niepotrzebny; commit `cc5e8e9`.

### C6. Czcionka z Google Fonts

- **Gdzie:** `template/template.xhtml`.
- **Problem:** zapytanie do zewnętrznego serwera przy każdym wejściu (prywatność) i brak czcionki
  bez internetu.
- **Propozycja:** czcionka w `resources` aplikacji albo czcionka systemowa.
- **Decyzja:** do planu, krok 3.5, wygląd ekranów (15.11.2026).
- **Status:** zamknięte w audycie, sprawa prowadzona w kroku 3.5 planu (z odnośnikiem do C6).

### C7. Wersje bibliotek i narzędzi

- Hibernate 6.6.4, Spring Data JPA 3.4.1 i JUnit 5.11.4 mają nowsze wydania poprawkowe.
- Wtyczki sonar 3.6 (2019), spotbugs 3.1.12 (2019) i jxr 2.3 (2013) są bardzo stare; zaktualizować
  albo usunąć, jeśli nie są używane.
- Reguła JaCoCo wymaga zera klas bez pokrycia, a `MainConfiguration` i `FacesCdiActivator` działają
  tylko w Tomcacie (`haltOnFailure=false`, więc tylko ostrzega). Zapisane też w wyniku kroku 2.6.
  - *Reguła JaCoCo, zrobione (15.11.2026):* obie klasy wyłączone tylko z oceny reguł (`excludes`
    w wykonaniu `default-check`), w raporcie zostają; `haltOnFailure=true`, więc spadek poniżej 80%
    instrukcji albo nowa klasa bez testów przerywa `mvn verify`. Przed zmianą: 87,6% instrukcji,
    jedyne niepokryte klasy to te dwie. `mvn verify`: 90/90 testów, „All coverage checks
    have been met”. Pozostałe sprawy C7 (wersje bibliotek, stare wtyczki) otwarte.
- **Uzupełnienie (15.11.2026):** stary jest też `maven-pmd-plugin` 3.13.0 (2020). Serwer użytkownika
  był w wersji SonarQube 9.7 (2022, bez wsparcia), która nie startuje na JDK 25 (Elasticsearch włącza
  Security Manager, usunięty w Javie 24). 24.11.2026 użytkownik przeszedł na SonarQube 26.11, który
  działa na JDK 25 i zna składnię Javy 21+, więc skaner z najnowszej linii 5.
- **Decyzja:** zrobić teraz (15.11.2026): biblioteki do najnowszych wersji zgodnych ze Springiem 6.2
  i Javą 21, wtyczki analizy podbić, jxr usunąć (`mvn site` nieużywany).
- **Status:** zrobione: Hibernate 6.6.59.Final, Spring Data JPA 3.5.13 (zbudowane na Springu 6.2.19),
  JUnit Jupiter 5.14.4, HSQLDB 2.7.4; `sonar-maven-plugin` 5.8.0.7211 (pod SonarQube 26.11, z `sonar.projectKey=Akademik`
  w `pom.xml`, bo taki projekt założono na serwerze), `spotbugs-maven-plugin`
  4.10.5.0 ze SpotBugs 4.10.5, `maven-pmd-plugin` 3.28.0 (z `linkXRef=false`, bo bez jxr);
  `maven-jxr-plugin` usunięty. Kompilacja przechodzi. Sprawdzone (24.11.2026): `mvn verify`
  (90/90, reguły JaCoCo spełnione), `spotbugs:spotbugs`, `pmd:pmd` i `sonar:sonar` z SonarQube 26.11
  (ostrzeżenie o braku „blame” dla niezacommitowanego `pom.xml` zniknie po commicie). Jedyne zgłoszenie
  o wadze Blocker, `java:S1845` (stała `WERSJA` i pole `wersja` w `AkademikXml`), poprawione: stała
  nazywa się `WERSJA_FORMATU`. Ponowna analiza: SonarQube nie zgłasza żadnych uwag. W tym samym
  commicie wersja aplikacji 0.70-SNAPSHOT → 0.80-SNAPSHOT. Sprawdzone w Tomcacie. Commit `0d637cc`.

---

## Dokumentacja

### D1. Nieaktualne fragmenty `PLAN.md` (propozycja: teraz)

- krok 2.1a: pierwszy akapit mówi o adnotacjach JAXB na `Pokoj` i `Student`, a powstały osobne
  klasy `PokojXml` i `StudentXml`;
- krok 3.3: zdanie „pliki XML z importu zawierają własne ID” jest nieaktualne od kroku 2.1a.
- **Decyzja:** zrobić teraz (13.11.2026).
- **Status:** zrobione: krok 2.1a opisuje osobne klasy formatu (`AkademikXml`, `PokojXml`,
  `StudentXml`) i odsyła do uzasadnienia; w kroku 3.3 uwaga mówi, że pliki nie mają ID, a import
  zawsze nadaje nowe. Commit `fac8719`.

### D2. README bez instrukcji uruchomienia (propozycja: teraz)

- `README.md` ma 5 zdań. Brakuje: wymagania (JDK 21+, Maven, Tomcat 11, PostgreSQL 18), zasób
  JNDI `jdbc/akademik` w `server.xml`, skrypt `setup_postgres.sql`, `mvn test` i `mvn package`,
  adres aplikacji.
- **Sprostowanie (13.11.2026):** pierwsza wersja punktu podawała Javę 25 (a `pom.xml` ma
  `<release>21</release>`) i sterownik PostgreSQL w `lib` Tomcata (a sterownik jest w WAR-ze
  i tak działa).
- **Decyzja:** zrobić teraz (13.11.2026), README po angielsku.
- **Status:** zrobione: README opisuje aplikację, wymagania, przygotowanie bazy, zasób JNDI
  (z hasłem `CHANGE_ME`), budowę i wdrożenie (`akademik##<wersja>.war`, adres `/akademik/`
  dzięki równoległemu wdrażaniu w Tomcacie) oraz miejsce logu. Commit `6aa9fa2`.

### D3. Nieaktualne komentarze w kodzie

- opis klasy `Akademik` („pobiera dane z plików konfiguracyjnych”);
- opis klasy `Messagesy` („bardzo sprytne rozwiązanie skądś ściągnięte”).
- **Decyzja:** zrobić teraz (13.11.2026).
- **Status:** zrobione: `Akademik` opisuje `zakwateruj()` i to, że `akademik(...)` z wersji
  z wiersza poleceń używają już tylko testy; `Messagesy` wyjaśnia, po co jest (atrapa w testach
  zamiast `FacesContext`). Commit `fac8719`.

---

## Co jest dobrze

- ochrona przed XXE (XML External Entity) i walidacja schematem przy imporcie;
- bezpieczny `TransformerFactory` (`FEATURE_SECURE_PROCESSING`, bez zewnętrznych DTD i arkuszy);
- escapowanie danych w raporcie HTML, potwierdzone testem;
- import w jednej transakcji z wycofaniem, także kasowania starych danych;
- wstrzykiwanie przez konstruktor w usługach;
- raport HTML pobierany jako plik, a nie otwierany na stronie aplikacji;
- spójna zasada obsługi błędów (krok 2.6).
