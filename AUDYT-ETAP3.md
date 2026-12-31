# Audyt kodu i dokumentacji po Etapie 3 planu naprawczego

Przegląd z 20.12.2026, po kroku 3.7b2 (commit `1d444b2`), przed zamknięciem Etapu 3.
Zakres: bezpieczeństwo, logika i warstwa danych, warstwa widoku (JSF), testy, budowanie i dokumentacja.

Sposób: cztery niezależne przeglądy, każdy dla jednego obszaru, robione bez znajomości `PLAN.md`,
`AUDYT-ETAP2.md` i dotychczasowych decyzji, na samym kodzie. Każde zgłoszenie sprawdziłem potem
w kodzie. Pomyłki, rzeczy już sprawdzone przez użytkownika i świadomie odłożone są w części E
z uzasadnieniem. Przeglądy tylko czytały kod: niczego nie uruchamiały, więc punkty oznaczone
**do potwierdzenia** wynikają z konfiguracji i trzeba je sprawdzić w Tomcacie albo testem.

Każdy punkt ma pola **Decyzja** i **Status**. Decyzja: *zrobić teraz* (przed zamknięciem Etapu 3),
*do planu* (z numerem kroku), *odrzucone* albo *do dyskusji*. Status: *otwarty*, *w toku*, *zrobione*
(z commitem).

Punkty, które proponuję zrobić przed zamknięciem Etapu 3, mają dopisek **(propozycja: teraz)**.

---

## Wysoki priorytet

### A1. Transakcje w Tomcacie najpewniej nie działają: JTA bez źródła danych XA (propozycja: teraz, do potwierdzenia)

- **Gdzie:** `conf/MainConfiguration.java` (`hibernate.transaction.coordinator_class=jta`, platforma
  Atomikos, `setJtaDataSource`, `JtaTransactionManager`); źródło danych w `server.xml` Tomcata według
  README i w `src/test/tomcat-e2e/server.xml` (zwykły `Resource type="javax.sql.DataSource"`, czyli pula
  DBCP Tomcata). Dla porównania `TestConfiguration` (`JpaTransactionManager` na HSQLDB).
- **Problem:** Atomikos dołącza do transakcji JTA tylko połączenia ze swoich źródeł danych
  (`AtomikosDataSourceBean`, `AtomikosNonXADataSourceBean`); w repozytorium nie ma żadnego. Połączenia
  z puli Tomcata nie są więc dołączane, a Hibernate w trybie JTA sam nie woła `commit` ani `rollback`
  na połączeniu, bo zostawia to menedżerowi JTA. Pula daje połączenia z włączonym autocommit, więc każde
  polecenie SQL zatwierdza się od razu, a wycofanie niczego nie cofa.
- **Dlaczego testy tego nie widzą:** testy jednostkowe działają na `JpaTransactionManager` (zwykła
  transakcja lokalna). `DaneServiceTest.testImportWycofanyPrzyBledzie` i
  `AkademikTest.testKwaterowaniaWJednejTransakcji` są zielone, ale sprawdzają inny stos niż produkcyjny.
  Żaden test E2E nie sprawdza wycofania.
- **Scenariusz:** import pliku poprawnego wobec XSD, którego zapis pada (np. z punktu A3:
  `<pokoj numer="  101  " miejsca="2"/>`). `deleteAllInBatch()` kasuje pokoje i studentów od razu,
  zapis pada, a w bazie zostaje pusto zamiast starych danych. Tak samo `zakwaterujOdNowa()` przerwane
  w połowie zostawia akademik częściowo opróżniony.
- **Jak potwierdzić w Tomcacie:** na bazie z danymi zaimportować plik z pokojem `numer="  101  "`
  (po błędzie strona błędu, zob. A3), potem `SELECT count(*) FROM student;` w psql. Przy działających
  transakcjach liczba się nie zmieni, przy opisanym błędzie będzie 0.
- **Propozycja:** jedna baza nie potrzebuje transakcji rozproszonych. `JpaTransactionManager`
  ze zwykłym `setDataSource`, bez Atomikosa i bez `coordinator_class=jta`, tak jak w testach; wtedy testy
  wycofania sprawdzają ten sam menedżer co produkcja. Do tego test E2E wycofania importu.
- **Związek z planem:** to rozstrzyga decyzję z kroku 4.2 i punktu B6 audytu po Etapie 2 („usuwamy
  Atomikos czy zostawiamy do ćwiczeń”): w obecnej postaci Atomikos nie jest tylko zbędny, ale szkodzi.
- **Decyzja:** Atomikos zostaje, bo projekt ma uczyć transakcji JTA; połączenia przez pulę Atomikosa
  nad źródłem XA, testy na tym samym okablowaniu (21.12.2026).
- **Status:** zrobione, po zmianie sprawdzone w testach i w Tomcacie (22.12.2026). Błąd potwierdzony
  w Tomcacie (plik zgodny z XSD, którego zapis pada, daje „JTA transaction
  unexpectedly rolled back” i pustą bazę) i testem E2E `ImportIT.testNieudanyImportZostawiaDane`
  (czerwona: 1 porażka na 3). Nowa `TransakcjeConfiguration` (beany Atomikosa, `JtaTransactionManager`
  i `AtomikosDataSourceBean` nad beanem `XADataSource`) importowana przez `MainConfiguration`
  (`PGXADataSource` z JNDI) i `TestConfiguration` (`JDBCXADataSource` z HSQLDB, bez
  `JpaTransactionManager`). Test `TransakcjeConfigurationTest` (czerwona: 2 porażki na 188).
  Zasób w `server.xml` typu `PGXADataSource`, `ResourceLink` w `META-INF/context.xml` typu
  `javax.sql.XADataSource`, sterownik w `lib` Tomcata (`provided` w `pom.xml`),
  nowa zależność `transactions-jdbc`; README i krok 4.2 w PLAN.md poprawione. Commit `a759453`.

### A2. Kosz i edycja wiersza mogą trafić w innego studenta lub pokój (propozycja: teraz, do potwierdzenia)

- **Gdzie:** `namedbean/StudentBean.java` (`studenci`, `wybranyStudent` w beanie sesyjnym),
  `namedbean/PokojBean.java` (`pokoje`, `wybranyPokoj`); `akademik.xhtml` (tabela `studentTab` bez
  `rowKey`, kosz z `f:setPropertyActionListener`, okienko „Usunąć wybranego studenta ze spisu?”),
  `pokoj.xhtml`; okienka dodawania w szablonie (`onAddNew` → `wczytaj()`).
- **Problem:** lista i wybrany rekord są wspólne dla wszystkich kart przeglądarki w jednej sesji.
  JSF przy postbacku odnajduje przycisk w wierszu po **numerze wiersza** w liście, która jest w sesji
  w chwili kliknięcia, a nie po tym, co widać na ekranie. Listę zmienia F5 albo dodanie rekordu w innej
  karcie. Okienko potwierdzenia nie mówi, kogo kasuje, więc pomyłki nie widać.
- **Scenariusz:**
  - karta A: wiersz 5 to Kowalski; karta B: dodanie studenta „Abacki”, lista w sesji przesuwa się
    o jeden; karta A: kosz przy Kowalskim i „Tak” usuwa studenta, który teraz stoi na pozycji 5.
    Tak samo edycja wiersza zapisze dane innemu studentowi;
  - karta A: kosz przy X, okienko otwarte; karta B: kosz przy Y, okienko otwarte; karta A: „Tak”
    usuwa Y, bo `wybranyStudent` jest jeden na sesję.
- **Jak potwierdzić w Tomcacie:** drugi scenariusz da się sprawdzić w dwóch kartach w minutę.
- **Propozycja:** stan strony w zakresie widoku (`@ViewScoped`) zamiast sesji albo przekazywanie ID
  rekordu i czytanie go z bazy w akcji. W okienku potwierdzenia imię i nazwisko albo numer pokoju.
  Test E2E z dwiema kartami (dwa `Page` w jednym kontekście Playwrighta, czyli jedna sesja).
- **Decyzja:** zrobić teraz: zakres widoku i nazwisko albo numer pokoju w pytaniu.
- **Status:** zrobione, po zmianie sprawdzone w testach i w Tomcacie (22.12.2026, commit `36eeaf5`).
  Błąd potwierdzony testami E2E (czerwona: 8 porażek na 30 w `StudenciIT` i `PokojeIT`,
  4 na 192 w testach jednostkowych). Nowa klasa `ZakresWidoku` (zakres Springa `view` na mapie widoku JSF,
  bo `@ViewScoped` działa tylko dla beanów CDI), rejestrowana w `MainConfiguration`; `StudentBean`
  i `PokojBean` są w tym zakresie. W testach jednostkowych, gdzie nie ma JSF, zastępuje go zakres sesji.
  Kosz odświeża okienko, które pyta np. „Usunąć ze spisu: Janina Kaptur?”. Równoczesna zmiana tego
  samego rekordu to osobny punkt B1.

### A3. Białe znaki: formularz, schemat XSD i encja liczą je inaczej (propozycja: teraz)

- **Gdzie:** `plik/PokojXml.java`, `plik/StudentXml.java` (pola `String` bez
  `@XmlJavaTypeAdapter(CollapsedStringAdapter.class)`); `xsd/akademik.xsd` (typ `xs:token`,
  `xs:unique` numeru); `service/DaneService.importuj` (brak walidacji encji przed kasowaniem);
  `namedbean/ImportBean` (łapie tylko `NieprawidlowyPlikException`); `service/PokojService`
  i `StudentService` (`strip()` obcina tylko brzegi); `namedbean/EksportBean`.
- **Problem:** XSD zwija białe znaki (`xs:token`) i dopiero wtedy sprawdza długość i unikalność.
  JAXB oddaje do encji surowy tekst, a encja sprawdza `@Size` na surowym tekście. W drugą stronę
  formularz uznaje „1 A” i „1  A” za różne numery, a schemat za ten sam.
- **Scenariusz:**
  - import `<pokoj numer="  101  " miejsca="2"/>`: XSD widzi „101”, encja 7 znaków, `@Size(max=5)`
    odrzuca dopiero przy zapisie, już po skasowaniu starych danych; użytkownik dostaje stronę błędu
    zamiast komunikatu o złym pliku (a z A1 traci dane);
  - plik sformatowany z wcięciami (`<imie>\n      Anna\n    </imie>`) przechodzi, a w bazie zostaje
    imię ze znakami nowego wiersza;
  - pokoje „1 A” i „1  A” dodane formularzem: eksport pada na `xs:unique`, cały plik jest odrzucany
    i użytkownik trafia na stronę błędu, dopóki ktoś nie poprawi numeru.
- **Propozycja:** jedna normalizacja jak w `xs:token` (obcięcie brzegów i zwinięcie ciągów białych
  znaków do jednej spacji) w usługach i w JAXB (`CollapsedStringAdapter`); unikalność sprawdzana
  na znormalizowanym numerze; w `DaneService.importuj` walidacja wszystkich encji przez
  `WalidatorEncji` przed kasowaniem, a błędy jako `NieprawidlowyPlikException`, czyli komunikat.
- **Decyzja:** zrobić teraz: jedna reguła jak w `xs:token` w formularzach i przy wczytywaniu pliku.
  Bez walidacji encji przed kasowaniem: po zwinięciu białych znaków schemat i encja sprawdzają to samo
  (długość też liczą tak samo, próba z emoji to potwierdziła), więc nie wykryłaby niczego nowego.
- **Status:** zrobione, po zmianie sprawdzone w testach i w Tomcacie (23.12.2026, commit `ac94c1d`).
  Błąd potwierdzony testami (czerwona: 5 porażek na 198 w testach jednostkowych, 2 na 20 w `ImportIT`
  i `PokojeIT`). Nowa klasa `BialeZnaki` zastąpiła `strip()` w `PokojService` i `StudentService`,
  a pola `PokojXml` i `StudentXml` mają `CollapsedStringAdapter`. Test wycofania nieudanego importu
  korzystał z tego błędu, więc teraz używa numeru `BLAD`, który odrzuca ograniczenie w bazie
  `akademik_e2e` (`ograniczenie_e2e.sql`). Danych zapisanych wcześniej poprawka nie zmienia.

### A4. Hasło roli `postgres` w historii publicznego repozytorium (decyzja użytkownika)

- **Gdzie:** historia gita: `akademik/src/main/resources/data-access.properties` (usunięty w commicie
  `18987a3`, 2017) i dawny `META-INF/persistence.xml` w kilku commitach z tamtego okresu.
- **Problem:** usunięcie pliku nie usuwa go z historii, a repozytorium jest publiczne. Hasła nie
  powtarzam w tym pliku.
- **Propozycja:** jeśli to hasło jest gdziekolwiek nadal używane (rola `postgres`, inne usługi),
  zmienić je. Przepisywanie historii (`git filter-repo`) niewiele daje, bo kopie mogły już powstać.
- **Decyzja:** historii nie przepisywać. Hasło jest dawno zmienione i nigdzie nieużywane, a nowa historia
  zmieniłaby hashe commitów, także te wpisane w audytach i w planie.
- **Status:** zamknięte bez zmian w kodzie (23.12.2026).

---

## Średni priorytet

### B1. Brak wersjonowania rekordów: utracone zmiany i przepełniony pokój przy równoczesnej pracy

- **Gdzie:** `entity/Pokoj.java`, `entity/Student.java` (brak `@Version`); `core/Akademik.zakwateruj`;
  `service/PokojService.zmien`, `service/StudentService.zmien`.
- **Problem:** kwaterowanie czyta pokoje i studentów bez blokady, a Hibernate zapisuje wszystkie kolumny
  wiersza. Sprawdzenia w usługach widzą tylko zatwierdzone dane. Przy READ COMMITTED w PostgreSQL
  równoległe transakcje nie kolidują, bo zmieniają różne wiersze.
- **Scenariusz:**
  - kierownik A kwateruje (transakcja wczytuje pokój 101 z 4 miejscami), kierownik B zmienia pokój 101
    na 1 miejsce (pusty, więc wolno), A kwateruje 4 osoby do 101: w raporcie `wolne = -3`, a plik raportu
    łamie `raport.xsd` (`xs:nonNegativeInteger`);
  - A kwateruje, B poprawia nazwisko studenta, kwaterowanie przy zatwierdzeniu zapisuje stare nazwisko;
  - B ma starą listę studentów, A importuje (nowe ID), B edytuje wiersz: usługa nie znajduje rekordu
    w bazie, więc `zmien` robi `save`, czyli `merge` nieistniejącego rekordu (Hibernate może wstawić
    kopię albo rzucić wyjątek; do sprawdzenia testem).
- **Propozycja:** `@Version` w obu encjach (zderzenie kończy się komunikatem „ktoś w międzyczasie zmienił
  dane”); w `zmien` wczytanie rekordu z bazy i przepisanie pól, a przy braku rekordu komunikat. Osobny
  krok z testami współbieżności na poziomie usług.
- **Decyzja:** zrobić teraz, w dwóch częściach: B1a edycja i kasowanie, B1b kwaterowanie. Samo `@Version`
  nie wystarczy przy kwaterowaniu, bo zmienia ono studentów, a nie pokój, więc wersję pokoi podniesie
  jawna blokada. Bez wczytywania rekordu i przepisywania pól: `merge` sam porównuje wersje, a brak rekordu
  zgłasza tym samym wyjątkiem.
- **Status:** B1a: zrobione, po zmianie sprawdzone w testach i w Tomcacie (23.12.2026, commit `7162633`). Błąd potwierdzony testami
  (czerwona: 8 porażek na 210 w testach jednostkowych, 5 na 38 w `StudenciIT` i `PokojeIT`). Pole `wersja`
  w obu encjach i kolumna w bazie (istniejące bazy przerabia `wersje.sql`). Usługi wysyłają zmianę do bazy
  od razu, bo konflikt wykryty przy zatwierdzaniu JTA daje ogólny `UnexpectedRollbackException`.
  Na ekranie komunikat i odświeżenie strony. B1b: zrobione, po zmianie
  sprawdzone w testach i w Tomcacie (24.12.2026, commit `e441a0b`). Błąd potwierdzony testami (czerwona: 6 porażek na 216 testów
  jednostkowych). Kwaterowanie blokuje pokoje i podnosi ich wersje, a kwaterowanie i opróżnianie wysyłają
  zmiany do bazy przed końcem metody. Na ekranie komunikat i odświeżenie strony, bez automatycznego
  powtarzania.
  Uzupełnienie: wersję podnosi też trigger w bazie (`trigger_wersji.sql`), żeby aplikacja zauważyła zmiany
  zrobione ręcznie w SQL; sprawdzony w bazie i w testach E2E (26.12.2026, commit `1ff0797`).

### B2. Strona błędu pokazuje treść wyjątku, także z SQL, każdemu zalogowanemu

- **Gdzie:** `errors.xhtml` (`Błąd: #{pfExceptionHandler.message}`, stos w trybie `Development`);
  `web.xml` (`PROJECT_STAGE=Development`).
- **Problem:** decyzja z punktu A1 audytu po Etapie 2 (tryb `Development` do czasu wersji produkcyjnej)
  zostaje, ale jest druga część: komunikat wyjątku jest na stronie także w `Production`. Wyjątki Springa
  i Hibernate'a (`DataIntegrityViolationException`, `JDBCException`) mają w treści zapytanie SQL i nazwy
  ograniczeń. Komentarz w `errors.xhtml` („w Production nie zdradzamy … SQL”) jest więc nieprawdziwy.
  Od kroku 3.7b2 stronę błędu widzi też rola PODGLAD.
- **Scenariusz:** dwóch kierowników jednocześnie dodaje pokój o tym samym numerze → strona błędu z „could
  not execute statement … insert into pokoj …” i nazwą ograniczenia.
- **Propozycja:** na stronie stały tekst po polsku i znacznik czasu, a treść wyjątku tylko w logu
  (z identyfikatorem do odszukania). Nagłówek „Błędny błąd” zamienić na rzeczowy.
- **Decyzja:** (27.12.2026) nagłówek „Niespodziewany błąd”, stały tekst z numerem błędu, a pełny błąd pod tym samym numerem w `akademik.log`
  (dotąd był tylko w `catalina.*.log`). Stos wywołań na stronie w trybie `Development` zostaje. Strona wygasłego
  widoku po polsku. B2a: strony i log. B2b, osobny commit: ten sam numer pokoju dodany równocześnie to błąd
  w danych, więc komunikat zamiast strony błędu.
- **Status:** zrobione, w dwóch częściach. B2a: zrobione, po zmianie sprawdzone w testach i w Tomcacie (27.12.2026, commit `28d50fc`).
  B2b (`ZajetyNumerException`): zrobione, po zmianie sprawdzone w testach i w Tomcacie (27.12.2026,
  commit `3ea37ab`). Nazwę ograniczenia usługa czyta z osobnego pola błędu PostgreSQL, bo Hibernate wycina ją z angielskiej treści
  komunikatu i przy serwerze odpowiadającym po polsku zwraca `null`.

### B3. `.gitignore` ignoruje sam siebie, więc w repozytorium go nie ma (propozycja: teraz)

- **Gdzie:** `.gitignore` (pierwszy wpis to `.gitignore`), `akademik/.gitignore`; commit `8e48703`
  „USUWAM .gitignore”. `git ls-files` nie zawiera żadnego `.gitignore`.
- **Problem:** ochrona działa tylko na tym komputerze. W świeżym klonie `akademik/target/` nie jest
  ignorowany, a są w nim `tomcat-e2e-conf/server.xml` z hasłem roli `tomcat` do bazy E2E
  i `failsafe-reports` z loginami i hasłami użytkowników testowych. README twierdzi, że Git je ignoruje.
- **Propozycja:** usunąć wpis `.gitignore` z samego pliku i dodać oba pliki do repozytorium; przy okazji
  usunąć martwe wpisy (`pokoje_test.xml`, `studenci_test.xml`) i dodać `.idea/`, `*.iml`.
- **Decyzja:** zrobić teraz, jeden wspólny plik w katalogu głównym (20.12.2026).
- **Status:** zrobione: `.gitignore` w katalogu głównym bez wpisu o sobie samym i bez martwych wpisów,
  z `.idea/`, `*.iml` i `.metadata/` przeniesionym z `akademik/.gitignore`, który zniknął.
  `git status --ignored` pokazuje te same ignorowane pliki co przed zmianą. Commit `e9ad4e1`.

### B4. Dependabot skonfigurowany dla Rubiego (propozycja: teraz)

- **Gdzie:** `.github/dependabot.yml` (`package-ecosystem: "bundler"`, niezmieniony szablon GitHuba).
- **Problem:** w `/akademik` jest tylko `pom.xml`, więc Dependabot nic nie znajduje i nie proponuje
  aktualizacji. Krok 4.1 pokazał, że poprawki bezpieczeństwa w Springu się zdarzają.
- **Propozycja:** `package-ecosystem: "maven"`, `directory: "/akademik"`.
- **Decyzja:** zrobić teraz, z grupowaniem drobnych aktualizacji; automatyczne testy w GitHub Actions
  jako następny, osobny punkt (20.12.2026).
- **Status:** zrobione: `package-ecosystem: "maven"` dla `/akademik`, co tydzień. Wydania minor i patch
  przychodzą razem w jednym pull requeście (grupa `drobne-aktualizacje`), każde wydanie major osobno.
  Do sprawdzenia po wypchnięciu na `master`: Insights → Dependency graph → Dependabot. Commit `fd1b860`.
  Pierwsze uruchomienie zaproponowało Welda 7 (CDI 5, Jakarta EE 12), więc wydania major Welda są
  ignorowane (`ignore` w `dependabot.yml`). Commit `f06e4ea`. Pierwszy pull request grupy (26 aktualizacji,
  w tym Weld 6.0.5) scalony po `mvn clean verify` z testami E2E.

### B5. Testy zakładają kolejność wyników zapytań bez `ORDER BY`

- **Gdzie:** `core/AkademikTest`, `service/DaneServiceTest` (`testPelnegoKolaPrzykladu`: eksport
  „w tej samej kolejności, pole po polu”), `namedbean/EksportBeanTest`; `DaneService.eksportuj`
  (`findAll()` bez sortowania).
- **Problem:** HSQLDB w pamięci zwraca wiersze w kolejności klucza, PostgreSQL po aktualizacjach
  już niekoniecznie. Testy utrwalają kontrakt (eksport w kolejności importu), którego kod nie daje.
- **Propozycja:** jeśli kolejność eksportu ma być kontraktem, sortować w usłudze (`Sort.by("id")` albo
  numer pokoju i `PolskaKolejnosc`); w pozostałych testach porównywać zbiory albo sortować w asercji.
- **Decyzja:** zrobić teraz, przed B6, bo PostgreSQL po zmianach zwraca wiersze w innej kolejności niż HSQLDB
  (26.12.2026).
- **Status:** zrobione, po zmianie sprawdzone w testach i w Tomcacie (26.12.2026, commit `5dd94a5`). Eksport sortuje według ID, więc zaraz
  po imporcie ma kolejność pliku (czerwona: 1 porażka na 225 testów). W trzech testach (`AkademikTest`,
  `DaneServiceTest`) asercje nie zależą już od kolejności wierszy. Ekrany, raport i kwaterowanie sortowały
  dane już wcześniej.

### B6. Ograniczenia bazy testowane na schemacie z encji, a nie na skryptach PostgreSQL

- **Gdzie:** `TestConfiguration` (`setGenerateDdl(true)`); testy repozytoriów; `src/main/sql/create_*.sql`.
- **Problem:** produkcyjny schemat to ręczne skrypty, których żaden test nie wykonuje. Już są różnice:
  `id integer` w skryptach wobec `long` (BIGINT) w encjach, klucz obcy `NOT VALID`. Zmiana limitu
  w encji bez zmiany skryptu przejdzie wszystkie testy.
- **Propozycja:** to cel kroku 4.4 (Testcontainers); do tego czasu przynajmniej `hbm2ddl.auto=validate`
  w Tomcacie E2E albo test ładujący skrypty. Ujednolicić `integer` → `bigint`.
- **Decyzja:** zrezygnować z HSQLDB: testy jednostkowe na osobnej bazie `akademik_test` w PostgreSQL, z tabelami
  zakładanymi skryptami z `src/main/sql` (26.12.2026). Testcontainers (krok 4.4) odłożone, bo wymagają Dockera.
  GitHub Actions uruchamia PostgreSQL jako usługę (`services: postgres`), z hasłem tylko do testów wpisanym
  w `testy.yml`; ta zmiana musi być w tym samym commicie co przejście testów. Po B5.
- **Status:** zrobione, w trzech częściach. B6a (typy zgodne z encjami): zrobione, po zmianie sprawdzone w testach
  i w Tomcacie (26.12.2026, commit `117efd8`). Tryb `validate` Hibernate'a znalazł dwie różnice: `id` i `zakwaterowani` typu `integer` zamiast
  `bigint` (istniejące bazy przerabia `id_bigint.sql`, razem z kontrolą klucza obcego, który był `NOT VALID`)
  oraz opis kolumny `plec` w encji. B6b (testy na `akademik_test`, z `validate`, PostgreSQL w Actions, bez
  HSQLDB): zrobione, testy lokalne i przebieg w GitHub Actions przechodzą (26.12.2026,
  commit `e511cef`). B6c (testy triggera i limitu czekania na blokadę,
  `WersjeIBlokadyTest`): zrobione, testy przechodzą (26.12.2026, commit `4ac1e9b`).

### B7. Test XXE przechodzi także bez ochrony

- **Gdzie:** `core/PlikowanieTest` (test z encją `file:///c:/Windows/win.ini`).
- **Problem:** test sprawdza tylko, że leci `NieprawidlowyPlikException`. Na Linuksie pliku nie ma, więc
  parser bez ochrony też rzuci ten wyjątek (błąd odczytu). Na Windows test zauważy brak obu zabezpieczeń
  w `Plikowanie.wczytajDane` (treść `win.ini` przechodzi przez schemat), ale nie brak samego
  `SUPPORT_DTD = false`: parser wstawia wtedy pusty tekst, a puste imię odrzuca schemat.
- **Propozycja:** encja wskazuje plik tymczasowy (`@TempDir`) z treścią poprawną wobec schematu, a przed nią
  stoi zwykły tekst; test sprawdza, że komunikat dotyczy encji i nie zawiera treści pliku. Drugi test:
  encja zdefiniowana w osobnym pliku DTD, czego samo wyłączenie encji zewnętrznych nie blokuje.
- **Decyzja:** według propozycji (31.12.2026). Kod aplikacji bez zmian, ochrona działa.
- **Status:** zrobione, testy przechodzą (31.12.2026, commit `e0e73a4`). Sprawdzone na kopii `Plikowanie`: bez
  `SUPPORT_DTD = false` oba testy są czerwone. Braku samego `IS_SUPPORTING_EXTERNAL_ENTITIES = false`
  nie wykrywają, bo przy wyłączonym DTD nic on nie zmienia; to ustawienie zostaje jako druga warstwa.

### B8. `mvn verify` i reguła pokrycia wymagają pełnego środowiska E2E

- **Gdzie:** `pom.xml` (Cargo i Failsafe bez profilu, `jacoco:check` w fazie `verify`); README.
- **Problem:** bez Tomcata, bazy `akademik_e2e`, dwóch użytkowników, `settings.xml` i Chromium nie da się
  sprawdzić pokrycia ani zrobić `mvn install`. `-DskipITs` nie wyłącza Cargo. Brak `akademik.e2e.haslo`
  nie jest wykrywany: do `server.xml` trafia dosłowny `${akademik.e2e.haslo}`, a testy padają dopiero
  na logowaniu z mylącym błędem.
- **Propozycja:** Cargo i Failsafe w profilu `e2e` (albo opis w README, jak je pominąć); sprawdzenie
  właściwości przed startem (maven-enforcer `requireProperty`).
- **Uwaga (B9):** GitHub Actions uruchamia na razie tylko `mvn test`; E2E w Actions (PostgreSQL jako
  kontener, sekrety, przeglądarki Playwrighta) można dołożyć razem z tym punktem.
- **Decyzja:** (31.12.2026) zamiast profilu właściwość `e2e.pomin`, domyślnie `false`: zwykłe `mvn verify`
  nadal sprawdza wszystko, a `-De2e.pomin=true` pomija testy E2E z Tomcatem. Ustawienia sprawdza
  maven-enforcer tuż przed startem Tomcata. GitHub Actions uruchamia `mvn verify` bez E2E, więc pilnuje też
  WAR-a i pokrycia. B8b, odłożone: testy E2E w GitHub Actions (Tomcat, przeglądarka, baza z użytkownikami;
  raportów Failsafe nie publikować, bo zawierają hasła testowe).
- **Status:** zrobione, `mvn verify` z E2E i bez nich przechodzi (31.12.2026, commit `9d70c98`). Do sprawdzenia po pushu:
  przebieg w GitHub Actions. B8b (E2E w GitHub Actions): odłożone

### B9. Testy nie uruchamiają się automatycznie (dopisane 20.12.2026)

- **Gdzie:** brak `.github/workflows`.
- **Problem:** pull requesty, także od Dependabota (B4), nie dostają wyniku testów; każdy trzeba
  sprawdzać ręcznie.
- **Propozycja:** workflow GitHub Actions z `mvn test` (HSQLDB, bez PostgreSQL i Tomcata).
- **Decyzja:** zrobić teraz, tylko `mvn test`; E2E w Actions razem z B8 (20.12.2026).
- **Status:** zrobione: `.github/workflows/testy.yml` uruchamia `mvn -B test` na Ubuntu z JDK 21
  (Temurin) przy każdym pull requeście, pushu na `master` i ręcznie; tylko odczyt repozytorium,
  limit 15 minut. Dependabot pilnuje też wersji akcji (`github-actions`). README ma znaczek
  z wynikiem i opis. Do sprawdzenia przy pull requeście: `Tests run: 186, Failures: 0, Errors: 0`. Commit `6c339c9`.

---

### B10. Limit czasu transakcji to 10 sekund zamiast 300, a czekanie na blokadę nie ma limitu (dopisane 24.12.2026)

- **Gdzie:** `conf/TransakcjeConfiguration.java` (`userTransaction()`), połączenia z PostgreSQL.
- **Problem:** `UserTransaction.setTransactionTimeout(300)` ustawia limit tylko w wątku, który je wywołał,
  czyli w wątku startowym. W wątkach obsługujących strony działa domyślne 10 sekund Atomikosa.
  Potwierdzone próbą: transakcja trwająca 14 sekund w wątku startowym się zatwierdza, a w innym jest
  wycofywana. Atomikos nie przerywa przy tym pracy, tylko nie pozwala jej zatwierdzić. Osobno: operacja,
  która trafi na wiersz zablokowany przez inną sesję, czeka bez końca.
- **Scenariusz:** import dużego pliku trwa ponad 10 sekund i się wycofuje; ktoś zostawia w `psql` otwartą
  transakcję ze zmienionym studentem i strona kwaterowania wisi, aż tamta transakcja się skończy.
- **Propozycja:** limit transakcji w menedżerze Springa (`setDefaultTimeout(300)`), z testem w innym wątku;
  `lock_timeout` 5 sekund w PostgreSQL. Sprawdzić, czy jego przekroczenie daje `ConcurrencyFailureException`,
  czyli komunikat w `ZakwaterujBean`, i co widać przy edycji, kasowaniu i imporcie.
- **Decyzja:** zrobić obie rzeczy w jednym kroku, po commicie B1b (24.12.2026).
- **Status:** zrobione, po zmianie sprawdzone w testach i w Tomcacie (26.12.2026, commit `b787ab0`). Błąd potwierdzony testami (czerwona:
  8 porażek na 224 testy jednostkowe). Limit transakcji podaje menedżer Springa, `lock_timeout` ustawia
  w bazie `limit_czekania.sql`, a edycja, kasowanie, kwaterowanie, opróżnianie i import pokazują
  przy cudzej blokadzie osobny komunikat, dobierany w jednym miejscu (`Messagesy.opisKonfliktu`).

### B11. Raport Sonara: 10 zgłoszeń poważnych i 4 średnie (dopisane 27.12.2026)

Analiza z 27.12.2026, commit `3ea37ab`, wersja 0.94. Wszystkie zgłoszenia dotyczą niezawodności, żadne
bezpieczeństwa. Pokrycie testami 90%, powtórzony kod 0,7%.

**a) Powtórzone `id` w szablonie (10 poważnych, reguła `Web:S7930`): fałszywy alarm**

- **Gdzie:** `template.xhtml`: `nowyStudent`, `nowyPokoj`, `kwaterowanie`, `oproznienie`, `zapisz`, `anuluj`,
  `tak`, `nie` i dwa razy `bledy`.
- **Problem:** Sonar czyta plik `.xhtml` jak gotowy HTML, a to szablon JSF. Formularz (`h:form`) dopisuje swoje
  `id` przed `id` elementów w środku, więc w przeglądarce są różne: `nowyStudent:zapisz` i `nowyPokoj:zapisz`,
  `menu:kwaterowanie` i `kwaterowanie`. Tych pełnych nazw używają testy E2E (`IdentyfikatoryIT`). Prawdziwe
  powtórzenie w jednym formularzu JSF sam zgłasza jako błąd.
- **Propozycja:** kodu nie zmieniać; wyłączyć tę regułę dla plików `.xhtml` w `pom.xml`
  (`sonar.issue.ignore.multicriteria`), z komentarzem dlaczego. Oznaczenie w samym Sonarze zostałoby tylko
  w jego lokalnej bazie i nie objęłoby nowych okienek.

**b) Wolne wyrażenia regularne w teście (3 średnie, reguła `java:S8786`): słuszne, ale niegroźne**

- **Gdzie:** `LogowanieIT`, wiersze 43, 61 i 89: `.*/pokoj\.xhtml(\?.*)?$` i dwa razy to samo z `akademik`.
- **Problem:** przy długim tekście, który nie pasuje, czas dopasowania rośnie z kwadratem długości. Tu to krótki
  adres strony w teście, więc nic nie zwalnia, ale początkowe `.*` jest zbędne.
- **Propozycja:** uprościć do `/pokoj\.xhtml(\?|$)`; sprawdza to samo.

**c) `autofocus` na stronie logowania (1 średnie, reguła `Web:S9379`): świadomy wybór**

- **Gdzie:** `login.xhtml`, wiersz 32, pole loginu.
- **Problem:** kursor od razu w polu utrudnia pracę z czytnikiem ekranu: czytnik pomija to, co jest wyżej, także
  komunikat „Zły login lub hasło”. Dla pozostałych to wygoda, bo na tej stronie robi się tylko jedno.
- **Propozycja:** zostawić i zaakceptować zgłoszenie w Sonarze z tym uzasadnieniem.

- **Decyzja:** według propozycji (27.12.2026).
- **Status:** zrobione, testy przechodzą, a analiza wersji 0.95 nie ma otwartych zgłoszeń (27.12.2026, commit `ce5447a`)

## Niski priorytet

### C1. Publiczne `Akademik.zakwateruj()` zostawia studentów bez miejsca w starym pokoju

- **Gdzie:** `core/Akademik.java` (`zakwaterujGrupe`: studenci ponad liczbę miejsc nie dostają
  `setPokoj(null)`).
- **Problem i scenariusz:** pokój A (2 miejsca) z K1 i K2, pokój C (1 miejsce) z M1, nowy M2 bez pokoju;
  samo `zakwateruj()` daje 3 osoby w A, w tym kobietę z mężczyznami. Ekran woła `zakwaterujOdNowa()`
  (najpierw opróżnia), więc dotyczy to tylko API i testów.
- **Propozycja:** zerować pokój studentom bez miejsca albo zostawić publiczną tylko `zakwaterujOdNowa`.
- **Aktualność (31.12.2026):** aktualny, ale z ekranu nieosiągalny; zachowanie jest opisane w Javadoc `zakwateruj()`.
- **Decyzja:**
- **Status:** otwarty

### C2. Raport z dwóch zapytań bez wspólnej migawki

- **Gdzie:** `service/RaportService.utworzRaport` (`studentRepo.findAll()` i `pokojRepo.findAll()`).
- **Problem:** przy READ COMMITTED import zatwierdzony między zapytaniami daje raport niespójny; student,
  którego pokoju nie ma na liście pokoi, znika z raportu po cichu.
- **Propozycja:** `@Transactional(readOnly = true, isolation = REPEATABLE_READ)`; student z nieznanym
  pokojem jako błąd albo na liście niezakwaterowanych.
- **Aktualność (31.12.2026):** aktualny.
- **Decyzja:**
- **Status:** otwarty

### C3. Znaki sterujące w imieniu lub nazwisku dają niepoprawny XML

- **Gdzie:** `entity/Student.java` (brak reguły na znaki); `RaportService`, `Plikowanie` (zapis XML).
- **Problem:** imię z wklejonym znakiem sterującym (np. U+0007) przechodzi walidację, a XML 1.0 takich
  znaków nie dopuszcza: plik raportu jest niepoprawny, a eksportu nie da się wczytać z powrotem
  (do potwierdzenia testem).
- **Propozycja:** `@Pattern` odrzucający `\p{Cntrl}` w imieniu, nazwisku i numerze pokoju.
- **Aktualność (31.12.2026):** aktualny, potwierdzony próbą: imię z U+0007 przechodzi walidację, eksport kończy się bez
  błędu, a powstałego pliku nie da się wczytać; raport XML też jest niepoprawny. Sam `\p{Cntrl}` nie wystarczy,
  bo nie obejmuje np. U+FFFE: reguła ma dopuszczać tylko znaki dozwolone w XML 1.0.
- **Decyzja:**
- **Status:** otwarty

### C4. Zdarzenie `rowEdit` aktywne dla roli PODGLAD; opis `Uprawnienia` przesadza

- **Gdzie:** `akademik.xhtml`, `pokoj.xhtml` (`p:ajax event="rowEdit"` bez warunku); Javadoc
  `namedbean/Uprawnienia.java` i komentarz w szablonie („nie wywoła … nawet podrobionym żądaniem”).
- **Problem:** ukryte są kolumny i `editable`, ale podrobione żądanie `rowEdit` wpisze wartości do obiektu
  w liście w sesji i wywoła `onRowEdit`; zatrzymuje je dopiero `@PreAuthorize`, czyli strona błędu.
  Druga zapora działa, ale opis pierwszej jest za mocny.
- **Propozycja:** `disabled="#{not uprawnienia.mozeZmieniac}"` na obu `p:ajax` i poprawiony opis.
- **Aktualność (31.12.2026):** aktualny.
- **Decyzja:**
- **Status:** otwarty

### C5. Drobne błędy stron i okienek

- **Okno importu zamknięte krzyżykiem** nie czyści wyboru pliku, więc tego samego pliku nie da się
  wybrać drugi raz (`p:confirmDialog` ma krzyżyk, pole czyści tylko „Nie”). Propozycja: czyszczenie
  w `onHide` albo `closable="false"`.
- **Raport nie odświeża się po dodaniu studenta lub pokoju z okienka** na stronie raportu (`update`
  wskazuje tabele, których tam nie ma). Propozycja: przekierowanie po udanym zapisie albo dopisanie
  elementów raportu do `update`.
- **Strona błędu jako „bieżąca strona”:** kwaterowanie, opróżnienie i import wracają przez PRG na bieżący
  widok, więc ze strony błędu wracają na nią, z komunikatem sukcesu obok starego błędu. Propozycja:
  dla `errors.xhtml` i `viewerror.xhtml` przekierowanie na stronę główną.
- **Plik importu ponad 10 MB** daje gołe 403 (Tomcat nie rozbiera części, brak tokenu CSRF). Propozycja:
  sprawdzenie rozmiaru w skrypcie przed okienkiem, `accept=".xml"`; zob. też C10.
- **Aktualność (31.12.2026):** aktualny w całości (sprawdzone w kodzie, nie w przeglądarce).
- **Decyzja:**
- **Status:** otwarty

### C6. Komunikaty po angielsku albo techniczne

- **Gdzie:** brak `message-bundle` w `faces-config.xml`; `pokoj.xhtml` (pole liczby miejsc w wierszu bez
  etykiety); tabele bez `emptyMessage`; `viewerror.xhtml` („Message:”); `StudentBean`, `PokojBean`
  (komunikat sukcesu to `toString()` encji, anulowanie pokazuje samo ID); okienka kasowania
  z `severity="info"`.
- **Scenariusz:** w liczbie miejsc „dwa” → „form:pokojTab:3:miejscaEdycja: 'dwa' must be a number…”;
  pusta tabela → „No records found.”; po dodaniu „Nowy student Student [id=12, imie=Jan, …]”.
- **Propozycja:** `converterMessage` albo własny pakiet komunikatów, `emptyMessage` po polsku, komunikaty
  dla ludzi („Dodano studenta Jan Kowalski”), `severity="warn"` przy kasowaniu.
- **Aktualność (31.12.2026):** częściowo. Zrobione: tekst `viewerror.xhtml` (B2a) i `emptyMessage` w tabeli raportu.
  Zostają: konwersja liczby, `emptyMessage` na dwóch stronach, `toString()` i samo ID w komunikatach,
  `severity="info"` przy kasowaniu.
- **Decyzja:**
- **Status:** otwarty

### C7. Zakresy beanów niedopasowane do stanu

- **Gdzie:** `EksportBean` (sesyjny, bez stanu), `ImportBean` (sesyjny, trzyma `UploadedFile` po żądaniu),
  `ZakwaterujBean` (zakres żądania, a `Serializable` z polami `transient`; `getAkademik()` nieużywane,
  a wystawia usługę do EL).
- **Propozycja:** `EksportBean` i `ImportBean` w zakresie żądania; w `ZakwaterujBean` bez `Serializable`
  i bez `getAkademik()`.
- **Aktualność (31.12.2026):** aktualny.
- **Decyzja:**
- **Status:** otwarty

### C8. Logi i ślad działań

- **Dane osobowe w logu przy błędnym imporcie:** `ImportBean` loguje na WARN komunikat walidatora XSD,
  a komunikaty typu `cvc-maxLength-valid` zawierają wartość pola (np. nazwisko). Propozycja: do logu
  numer wiersza i kod błędu, pełny komunikat tylko dla użytkownika.
- **Brak śladu, kto wykonał import, kwaterowanie czy opróżnienie:** logi mają tylko liczby. Propozycja:
  ID użytkownika z `SecurityContextHolder` w tych wpisach INFO; wpis o udanym logowaniu (ID).
- **Wyłączenie konta albo zmiana hasła nie kończy trwającej sesji** (role i stan konta są czytane przy
  logowaniu). Do opisania w README albo do 3.7c (zarządzanie użytkownikami).
- **Odrzucony wiersz w treści wyjątku (dopisane 27.12.2026):** PostgreSQL dołącza do błędu ograniczenia szczegóły
  („Failing row contains (12, Jan, Kowalski, …)”), więc nazwisko może trafić do logu razem ze stosem. Dziś mało
  prawdopodobne, bo złe dane wcześniej odrzuca walidator. Do sprawdzenia: ustawienie sterownika
  `logServerErrorDetail=false`.
- **Aktualność (31.12.2026):** aktualny. Wartość pola w komunikacie walidatora potwierdzona próbą. Błędy ograniczeń
  z PostgreSQL też mają wartości w treści, a od B2a stos błędu trafia do `akademik.log`.
- **Decyzja:**
- **Status:** otwarty

### C9. Logowanie bez ograniczenia liczby prób

- **Gdzie:** `conf/BezpieczenstwoConfiguration.java`.
- **Problem:** formularz przyjmuje dowolnie wiele prób; zgadywanie haseł widać w logu (krok 3.7a2), ale
  nic go nie spowalnia. Adres IP w logu był świadomie pominięty w 3.7a2.
- **Propozycja:** licznik nieudanych prób na login z czasową blokadą (w nasłuchu zdarzeń
  i `UzytkownicyService`) albo ograniczenie po stronie Tomcata lub proxy. Do 3.7c.
- **Aktualność (31.12.2026):** aktualny.
- **Decyzja:** nie poprawiamy (31.12.2026).
- **Status:** zamknięty bez zmian

### C10. Duży upload rozbierany przed logowaniem

- **Gdzie:** `web.xml` (`multipart-config` na całym `FacesServlet`: 10 MB na plik, 20 MB na żądanie,
  bez `file-size-threshold`).
- **Problem:** `CsrfFilter` czyta parametry przed sprawdzeniem zalogowania, więc Tomcat odbiera i zapisuje
  na dysk całe żądanie multipart także od anonima (np. na `login.xhtml`). Plik `akademik.xml` ma kilobajty.
- **Propozycja:** limity rzędu 1 MB i 2 MB, `file-size-threshold`.
- **Aktualność (31.12.2026):** aktualny.
- **Decyzja:**
- **Status:** otwarty

### C11. Skrypty użytkowników i uprawnienia w bazie

- **Hasło jawnym tekstem w logu PostgreSQL przy błędzie:** w `dodaj_uzytkownika.sql` i `zmien_haslo.sql`
  skrót liczy serwer, więc hasło jest w treści polecenia; przy błędzie (literówka w roli, zajęty login)
  PostgreSQL zapisuje polecenie w swoim logu. Propozycja: `SET log_min_error_statement = panic;` przed
  poleceniem i sprawdzenie roli przez `\if` przed wysłaniem.
- **Puste hasło dozwolone:** skrypt nie sprawdza długości. Propozycja: minimalna długość w `\if`.
- **Rola `tomcat` jest właścicielem wszystkich tabel**, także `uzytkownik`, choć aplikacja tylko z niej
  czyta. Propozycja: osobny właściciel tabel, a `tomcat` z `SELECT` na `uzytkownik`. Raczej do 3.7c.
- **Wstrzyknięcia SQL nie ma:** zmienne psql są cytowane przez `:'…'`.
- **Aktualność (31.12.2026):** aktualny.
- **Decyzja:**
- **Status:** otwarty

### C12. Słabe asercje i luki w testach

- `StudentBeanTest.testKolejnosciPoDodaniu`: porównuje dwie listy z tej samej metody (tautologia), nie
  sprawdza nawet dodania; wzorem jest `PokojBeanTest.testKolejnosciPoDodaniu`.
- `OchronaUslugTest`: baza jest pusta przed każdym testem, więc „w bazie nic się nie zmieniło” nic nie
  sprawdza przy `usun`, `oproznij` i `importuj`; brak przypadku bez zalogowania.
- `AkademikTest.przedTest`: pętla usuwająca z listy w trakcie jej przeglądania (działa tylko dlatego,
  że listy są puste); `assertNotEquals(findAll(), studenci)` zawsze prawdziwe (encje bez `equals`).
- `AkademikTest.testKwaterowaniaWJednejTransakcji`: awaria wstrzyknięta jeszcze w opróżnianiu, nie
  w kwaterowaniu.
- `RaportBeanTest`: czyści bazę tylko w `@AfterEach`.
- `KwaterowanieTest`: przypadki z permutacjami ID są dziś równoważne (pokoje są sortowane); brak testu
  deterministyczności i przypadków pustych i jednopłciowych; opis nieaktualny.
- Testy repozytoriów: `assertNotNull(findAll())`; `PlikiIT`: `contains("101")` może trafić w datę.
- Łańcuch zdarzeń nieudanych logowań (publikator → zdarzenie → `NieudaneLogowania`) nie jest sprawdzany:
  test woła metody wprost, a `LogowanieIT` logu nie czyta.
- Luki: `PokojService.zmien` i `StudentService.zmien` z błędem walidacji; strona błędu w E2E.
- **Aktualność (31.12.2026):** częściowo: strona błędu ma już test E2E (`StronyBledowIT`, B2a), reszta bez zmian.
- **Decyzja:**
- **Status:** otwarty

### C13. Martwy kod, pliki i zależności

- Kod: `PokojRepository.deleteByNumber` (omija usługę i `@PreAuthorize`), `StudentRepository.findByName`,
  `PokojBean.pobierzPokoje()` (tylko w teście), przeciążenie `Messagesy.addMessage` z `clientId`.
- Strony i zasoby: nieużywane klasy CSS (`.otoczkaBut`, `.wolnewokolo`, `.prawymargines`,
  `.gornymargines`), `template/header.xhtml` i `contents.xhtml` (zawsze nadpisywane),
  `WEB-INF/.faces-config.xml.jsfdia` (plik IDE), `src/test/resources/dane/raport-przyklad.xml`.
- Skrypty SQL niezgodne z encjami: `pokoj_ddl.sql`, `student_ddl.sql`, `kwaterunek_ddl.sql`,
  `grants.sql`, `select_studenci.sql`, `*_ora.sql`, `create_user_oracle.sql`.
- `pom.xml`: `jakarta.jms-api` (nieużywane, trafia do WAR-a), martwe wykluczenia `javassist`
  i `antlr4-runtime`, wpisy `clean` dla nieistniejących plików.
- **Aktualność (31.12.2026):** aktualny. `jakarta.jms-api`: w Atomikosie odwołuje się do niego jedna klasa,
  `JmsTransactionalResource` (kolejki komunikatów, u nas nieużywane); po usunięciu biblioteki uruchomić pełne
  testy i sprawdzić start w Tomcacie. Wykluczenie
  `antlr4-runtime` nie jest całkiem martwe: Hibernate dostaje dziś tę bibliotekę tylko przez Spring Data,
  więc wykluczenie tym bardziej usunąć. `findByName` jest używane tylko w testach.
- **Decyzja:**
- **Status:** otwarty

### C14. Konfiguracja JSF, HTML i dostępność

- `jakarta.faces.FACELETS_SKIP_COMMENTS` nie jest ustawione: kilkadziesiąt komentarzy programisty idzie
  do przeglądarki przy każdej stronie (także o CSRF i rolach).
- Trzy mapowania `FacesServlet` (`*.xhtml`, `/faces/*`, `*.faces`), a po zalogowaniu przejście na adres
  z `/faces/`; szablony dostępne pod własnym adresem (`/template/template.xhtml`); `web.xml` deklaruje
  Servlet 6.0, a stos to 6.1.
- Każda strona ma ten sam tytuł, poziomy nagłówków są różne na różnych stronach, pola edycji w wierszu
  nie mają etykiet dla czytnika ekranu, szablon ma DOCTYPE XHTML 1.0 Transitional.
- **Aktualność (31.12.2026):** aktualny.
- **Decyzja:**
- **Status:** otwarty

### C15. Budowanie i drobna kruchość E2E

- `pom.xml`: brak maven-enforcer (README wymaga Maven 3.9+ i JDK 21+), `project.build.outputTimestamp`,
  wersji `exec-maven-plugin` (README go używa).
- `.editorconfig` obejmuje tylko Javę; XML i XHTML mieszają tabulatory ze spacjami.
- E2E: `PRZYKLAD` to ścieżka względna wobec katalogu roboczego; limit 5 s obejmuje też nawigację,
  a pierwszy rysunek strony JSF po starcie Tomcata trafia w pierwszy test.
- Wydajność (przy setkach rekordów bez znaczenia): opróżnianie wiersz po wierszu zamiast jednego
  `UPDATE`, import bez `hibernate.jdbc.batch_size`.
- **Aktualność (31.12.2026):** częściowo: maven-enforcer już jest (B8), ale sprawdza ustawienia E2E, a nie wersje Mavena
  i JDK. Reszta bez zmian.
- **Decyzja:**
- **Status:** otwarty

---

## Dokumentacja

### D1. Historia w Javadoc i komentarzach, wbrew zasadzie projektu (propozycja: teraz)

- **Gdzie:** kilkadziesiąt miejsc z odwołaniami do kroków planu, punktów audytu, dat i zgłoszeń, m.in.
  `MainConfiguration`, `PokojBean`, `ZakwaterujBean`, `Plikowanie`, `PolskaKolejnosc`, `LiczbaRekordow`,
  `AkademikXml`, `raport/package-info.java`, `akademik.xhtml`, `pokoj.xhtml`, `pom.xml`, testy
  (`PokojBeanTest`, `StudentBeanTest`, `KwaterowanieTest`, `AkademikTest`). Lista:
  `grep -rnE "audytu|krok [0-9]|Etap [0-9]|issue #"`.
- **Propozycja:** zostawić samo „dlaczego”, historia jest w commitach i `PLAN.md`.
- **Decyzja:** zgodnie z propozycją; komentarze mówią, jak jest i dlaczego.
  `KwaterowanieTest`: dopisek „(padał)” w nazwach przypadków zmieniony na
  „(prosty algorytm zawodzi)”.
- **Status:** zrobione (31.12.2026), zmienione tylko komentarze i nazwy przypadków; testy jednostkowe przechodzą (commit `fb2ccd9`).

### D2. Nieprawdziwe zdania w komentarzach

- `MainConfiguration`: „Pokój studenta (EAGER)”, a jest LAZY.
- `DaneServiceTest`: „ID nadawane są od nowa, od 1”, a nadaje je sekwencja.
- `raport.xsd`: „Krok 2.5 zamieni ten XML na HTML”; `akademik.xsd` i `raport.xsd`: „(propozycja)”.
- `errors.xhtml`: „w Production nie zdradzamy … SQL” (zob. B2).
- `Uprawnienia` i szablon: „nie wywoła nawet podrobionym żądaniem” (zob. C4).
- **Decyzja:** poprawione. `errors.xhtml` jest zgodny z prawdą od B2a, a w szablonie zdanie
  o podrobionym żądaniu jest prawdziwe (dotyczy okienek z `rendered`), więc zostaje; poprawiony jest opis
  `Uprawnienia`. Poprawione też: opisy `Akademik` i `ZakwaterujBean` (aplikacja woła `zakwaterujOdNowa()`,
  a nie `zakwateruj()`). Po C4 opis `Uprawnienia` trzeba będzie skrócić.
- **Status:** zrobione (31.12.2026); testy jednostkowe przechodzą (commit `fb2ccd9`).

### D3. README

- Brak opisu przejścia starej bazy na obecny schemat: poza `create_uzytkownik.sql` potrzebne są
  `kody_plci.sql`, `limit_miejsc.sql`, `ograniczenia.sql`, `przejscie_na_sekwencje.sql` (w jakiej
  kolejności, od której wersji).
- Lista technologii bez Spring Security; JUnit to wersja 6 (Jupiter), a nie 5.
- Zdanie, że Git ignoruje `target/tomcat-e2e-conf`, było prawdziwe tylko lokalnie; po B3 jest prawdziwe.
- **Decyzja:** poprawić. README ma rozdział „Upgrading an existing database”: dziewięć skryptów
  w kolejności, z datą, od której baza ich nie potrzebuje. Dodane Spring Security i JUnit 6.
  Zdanie o `target/tomcat-e2e-conf` jest prawdziwe, zostaje.
- **Status:** zrobione (31.12.2026). Kolejność sprawdzona na tymczasowym serwerze: baza ze skryptów sprzed
  5.12.2026 po przejściu wszystkich dziewięciu ma te same kolumny, ograniczenia, triggery i sekwencje
  co nowa, a powtórne uruchomienie skryptów niczego nie zmienia.

### D4. `opis.html` nieaktualny

- Opisuje rzeczy, których nie ma (wynik na konsoli, XSLT, tabela przejścia pokój–student), ma literówki,
  BOM UTF-8 i deklarację `ISO-8859-2`.
- **Propozycja:** zaktualizować albo usunąć i odesłać do README.
- **Decyzja:** zrobić teraz: przenieść do katalogu głównego, zaktualizować i dodać opis transakcji XA.
- **Status:** zrobione: `opis.html` leży obok README, w UTF-8 bez BOM. Opisuje obecne funkcje, role, dane
  i kwaterowanie oraz, z rysunkiem, drogę od `@Transactional` przez Atomikosa do bazy i rolę wpisów
  w `server.xml` i `context.xml`. README ma do niego link. Commit `10ad080`.

---

## E. Odrzucone, już sprawdzone albo odłożone

### E1. Wygasła sesja przy POST daje gołe 403 (odrzucone)

Przegląd JSF wywnioskował z konfiguracji, że po wygaśnięciu sesji formularz ze starym tokenem CSRF
dostaje 403, a AJAX nie reaguje. Użytkownik sprawdził to w Tomcacie 20.12.2026 (krok 3.7a, podmieniony
identyfikator sesji): wszystkie działania po wygaśnięciu sesji przenoszą na stronę logowania.

### E2. Po przywróceniu sesji przez Tomcata beany sesyjne mają puste usługi (do potwierdzenia)

Przegląd JSF: domyślny `StandardManager` zapisuje sesje przy zatrzymaniu Tomcata i odtwarza je przy
starcie, a pola `transient` z usługami (`StudentBean`, `PokojBean`, `ImportBean`, `EksportBean`) zostają
wtedy `null`. Mechanizm jest prawdziwy, ale użytkownik widział po restarcie Tomcata stronę logowania,
czyli sesja nie została odtworzona. Do sprawdzenia, czy dzieje się tak zawsze (np. czy sesja przepada
przy wdrożeniu nowej wersji WAR-a, a zostaje przy samym restarcie). Gdyby się potwierdziło: wyłączyć
zapis sesji (`<Manager pathname=""/>` w `context.xml`) albo pobierać usługi bez pól `transient`.

### E3. Aplikacja po zwykłym HTTP (odłożone)

Login, hasło i ciasteczko sesji idą jawnym tekstem. Świadomie odłożone do kroku 3.7c.

### E4. Tryb `Development` w `web.xml` (decyzja z Etapu 2)

Decyzja z punktu A1 audytu po Etapie 2: zostaje do wersji produkcyjnej (krok 4.2). Nowa jest tylko część
o komunikacie wyjątku w trybie `Production` (B2).

---

## Co jest dobrze

- **Dwie zapory dla roli PODGLAD:** każde działanie zmieniające dane przechodzi przez usługę
  z `@PreAuthorize` (żaden bean nie zapisuje przez repozytorium wprost), a strony ukrywają przyciski,
  menu i okienka. Testy usług działają na prawdziwym kontekście z `@EnableMethodSecurity`, więc
  sprawdzają ochronę, a nie jej atrapę.
- **CSRF i logowanie:** token w każdym formularzu, łącznie z wylogowaniem przez POST i formularzem
  z plikiem; BCrypt przez `DelegatingPasswordEncoder`; ten sam komunikat dla złego loginu i złego hasła;
  log nieudanych logowań bez wpisanego loginu.
- **Import plików:** XXE zablokowane (bez DTD i encji zewnętrznych), schemat z zasobów aplikacji,
  cały plik sprawdzany przed kasowaniem; nazwa pliku wstawiana do strony przez `textContent`.
- **XSS:** wszystkie dane z bazy przez `h:outputText` i komponenty z domyślnym escapowaniem; raport XML
  przez `XMLStreamWriter`.
- **Algorytm kwaterowania:** dokładny (programowanie dynamiczne), deterministyczny, z testami, które
  obaliły poprzedni algorytm, i sprawdzeniem niezmienników (brak przepełnienia i mieszania płci).
- **Spójne limity:** numer pokoju, liczba miejsc, długość imienia i nazwiska oraz płeć mają te same
  granice w encjach, skryptach SQL i XSD, a ograniczenia te same nazwy w obu bazach.
- **Testy E2E:** każdy test zmieniający dane zaczyna od importu znanego pliku przez interfejs, selektory
  po stałych `id` pilnowanych przez `IdentyfikatoryIT`; hasła poza repozytorium.
- **Wersje bibliotek** aktualne (Spring 7.0.12, Spring Security 7.0.10, Hibernate 7.4.15, Mojarra 4.1,
  PrimeFaces 15, Log4j 2.25); w WAR-ze nie ma bibliotek testowych ani servlet-api.
