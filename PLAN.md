# Akademik – plan dokończenia projektu

Utworzony 2026-11-07. Ten plik jest główną wersją planu; postęp odhaczamy tutaj, w dzienniku na końcu.

## Jak korzystać z tego planu

Plan ma cztery etapy, od najprostszego do najbardziej ambitnego. Realizujemy je po jednym kroku: krok to jedna mała, sprawdzalna zmiana zakończona osobnym commitem.

Zasady pracy:

1. **Najpierw objaśnienie, potem kod.** Przed każdym krokiem opisuję, co zmieniam i dlaczego. Szczególnie zaznaczam rzeczy, które w Javie i Springu pojawiły się po Javie 8.
2. **Testy uruchamiasz Ty.** Po każdej zmianie podaję komendę (zwykle `mvn test`) i piszę, czego się spodziewać: ile testów, jaki komunikat, co oznaczałby błąd. Sam uruchamiasz, sprawdzasz i mówisz mi, co wyszło. Krok jest skończony dopiero, gdy potwierdzisz, że testy są zielone.
3. **Jeden krok = jeden commit na osobnej gałęzi.** Dzięki temu w historii Gita widać dokładnie, co się zmieniło, i łatwo cofnąć pomyłkę.
4. **Ty decydujesz o tempie.** Po każdym kroku zatrzymuję się, a Ty możesz dopytać, zmienić kierunek albo napisać coś samodzielnie.
5. **Dziennik na końcu dokumentu** pokazuje, co już zrobione.
6. **Issues z GitHuba.** Przy krokach, które rozwiązują issue, jest dopisek *Issues:*. Commit kończącego kroku ma w opisie `closes #N`, a commit, który rozwiązuje issue tylko częściowo, ma `refs #N`. GitHub zamknie issue sam, gdy commit trafi na gałąź `master`. Na gałęzi roboczej issue zostaje otwarte.

Kroki oznaczone numerami (np. 1.2) służą do odwołań w rozmowie: wystarczy napisać „robimy 1.2”.

## Stan obecny projektu

Projekt (wersja 0.60-SNAPSHOT) kompiluje się, ale 9 z 36 testów pada, a import i eksport są tylko zarysowane. Ostatnia nowa funkcja (opróżnianie akademika) pochodzi z grudnia 2021. Późniejsze commity to głównie podbicia wersji i przejście z `javax` na `jakarta`.

**Technologie:**

- Java 21 (kompilacja), Spring 6.2 (bez Spring Boota),
- Spring Data JPA (Jakarta Persistence API, standard mapowania obiektów na tabele bazy) z Hibernate 6.6 jako implementacją,
- JSF 4.1 (Jakarta Faces, dawniej JavaServer Faces, czyli strony WWW budowane z komponentów) w implementacji Mojarra + biblioteka komponentów PrimeFaces 15,
- XStream do zapisu i odczytu XML,
- Atomikos jako menedżer JTA (Jakarta Transactions API, transakcje obejmujące kilka zasobów naraz),
- PostgreSQL pobierany przez JNDI (Java Naming and Directory Interface, katalog zasobów serwera, z którego aplikacja bierze połączenie do bazy skonfigurowane w Tomcacie),
- HSQLDB (baza danych w pamięci) w testach.

**Warstwy aplikacji:**

| Pakiet | Rola | Najważniejsze klasy |
| --- | --- | --- |
| `conf` | konfiguracja Springa w Javie (bez XML) | `MainConfiguration`, `AkademikConfiguration`, `AkademikXStream` |
| `entity` | encje JPA, czyli tabele bazy | `Pokoj`, `Student`, `Plec` + `KonwerterPlci` |
| `repo` | dostęp do bazy przez Spring Data | `PokojRepository`, `StudentRepository` |
| `core` | logika biznesowa | `Akademik` (kwaterowanie), `Plikowanie` (XML) |
| `namedbean` | beany dla ekranów JSF | `ZakwaterujBean`, `StudentBean`, `PokojBean`, `ImportBean`, `EksportBean` |
| `webapp` | strony XHTML | `akademik.xhtml`, `student.xhtml`, `pokoj.xhtml`, `kwateruj.xhtml`, `import.xhtml`, `eksport.xhtml` |

**Znane problemy:**

| # | Problem | Gdzie | Etap |
| --- | --- | --- | --- |
| P1 | 9 testów pada: Mockito 5.13 nie obsługuje Javy 25, którą masz zainstalowaną | `pom.xml` | 1 |
| P2 | Stare wtyczki Maven (surefire 2.22.2, war 3.2.3, clean 3.1.0); 31 z 36 testów nadal w JUnit 4 (przez `junit-vintage-engine`) | `pom.xml`, `src/test` | 1 |
| P3 | `compareTo` sortuje malejąco i może przepełnić `int` | `Pokoj`, `Student` | 1 |
| P4 | Przestarzały dialekt `PostgreSQL10Dialect` | `MainConfiguration` | 1 |
| P5 | Import zapisuje plik do `h:/TEMP/` i nie ładuje go do bazy | `ImportBean` | 2 |
| P6 | Eksport pobiera obrazek żyrafy zamiast danych | `EksportBean` | 2 |
| P7 | Brak raportu XML/HTML zapowiedzianego w `opis.html` | `Akademik` | 2 |
| P8 | ID nadawane przez `findLastId() + 1`, co daje wyścig przy dwóch użytkownikach | `StudentBean`, `PokojBean` | 3 |
| P9 | Algorytm marnuje miejsca: jedna kobieta blokuje duży pokój | `Akademik.kwaterowanie` | 3 |
| P10 | Stare przestrzenie nazw `java.sun.com/jsf` w XHTML i nagłówek `web.xml` 3.1 | `webapp` | 1 |

**Otwarte issues na GitHubie** (stan na 8.11.2026, [lista](https://github.com/szaroblekitny/akademik/issues)):

| Issue | Temat | Krok planu |
| --- | --- | --- |
| [#3](https://github.com/szaroblekitny/akademik/issues/3) | Niepotrzebne identyfikatory w plikach wejściowych | 2.3 (częściowo), 3.3 |
| [#7](https://github.com/szaroblekitny/akademik/issues/7) | Obsługa plików XML nie powinna używać XStream | 2.1a |
| [#8](https://github.com/szaroblekitny/akademik/issues/8) | Eksport pliku z danymi | 2.2 (częściowo), 2.4 |
| [#12](https://github.com/szaroblekitny/akademik/issues/12) | Ręczne wprowadzanie, edycja i kasowanie rekordów | 3.5 |
| [#14](https://github.com/szaroblekitny/akademik/issues/14) | Techniczna: moduły z Javy 9 | bez kroku, decyzja odłożona |
| [#16](https://github.com/szaroblekitny/akademik/issues/16) | Sortowanie wyniku działania | 2.7 |
| [#17](https://github.com/szaroblekitny/akademik/issues/17) | Plik logu ląduje w złym miejscu w Tomcacie | 1.7 |
| [#21](https://github.com/szaroblekitny/akademik/issues/21) | Generator danych | 3.6 |
| [#22](https://github.com/szaroblekitny/akademik/issues/22) | Przenieść konfigurację do pliku | 4.2 |
| [#23](https://github.com/szaroblekitny/akademik/issues/23) | Nazwy tabel | 4.3 |

[#14](https://github.com/szaroblekitny/akademik/issues/14) zostaje na razie bez działań. Uwaga do późniejszej decyzji: aplikacja WAR w Tomcacie nie korzysta z modułów JPMS (Java Platform Module System), bo Tomcat ładuje klasy po staremu, z classpath. Spring i Hibernate też modułów nie wymagają.

## Etap 1: zielone testy i porządki

Cel: `mvn test` przechodzi w całości na Javie 25, a drobne błędy znikają. Funkcje aplikacji się nie zmieniają. To fundament pod resztę.

**1.1 Podbicie Mockito (P1).** Z 5.13.0 na 5.24.0.

- *Dlaczego pada:* Mockito tworzy atrapy klas, generując w locie bajtkod przez bibliotekę ByteBuddy. Każda nowa Java zmienia format plików `.class` (numer wersji), a stary ByteBuddy nie zna formatu Javy 25. Stąd komunikat „Mockito cannot mock this class”.
- *Pułapka znaleziona przy realizacji:* ByteBuddy przychodził do projektu dwiema drogami: z Mockito i z Hibernate'a (1.14.18). Przy dwóch wersjach na tej samej głębokości drzewa Maven wybiera tę z zależności zadeklarowanej wcześniej w `pom.xml`, czyli z Hibernate'a. Dlatego samo podbicie Mockito by nie pomogło. Rozwiązanie: sekcja `<dependencyManagement>` ustala wersję ByteBuddy na 1.17.7.
- *Druga pułapka:* po naprawie Mockito JaCoCo 0.8.11 zgłaszał `IllegalClassFormatException` przy klasach `...$MockitoMock$...`. Mocki są generowane w trakcie testów w formacie Javy 25 (bo na niej działa JVM), a JaCoCo 0.8.11 tego formatu nie zna. Wcześniej błąd się nie pojawiał, bo Mockito w ogóle nie tworzył mocków. Rozwiązanie: JaCoCo 0.8.16.
- *Nowość:* plik `mockito-extensions/...MockMaker` z `mock-maker-inline` jest od Mockito 5 zbędny, bo to już domyślne ustawienie. Usuniemy go.
- *Nowość w Javie 21+:* przy agencie ładowanym dynamicznie JVM wypisuje ostrzeżenie. Rozwiążemy to, dodając Mockito jako `-javaagent` w surefire.

**1.2 Wtyczki Maven i kompilator (P2).** Surefire 2.22.2 → 3.6.1, war 3.2.3 → 3.5.1, clean 3.1.0 → 3.5.0. Usunięcie zależności `junit-platform-commons`, która była bez `<scope>test</scope>` i trafiała do WAR-a (Web Application Archive, paczka z aplikacją wdrażana do Tomcata).

- Kompilator dostaje `<release>21</release>` zamiast trójki `source`/`target`/`compilerVersion`. Opcja `--release` (od Javy 9) pilnuje też, żeby w kodzie nie dało się użyć API nowszego niż Java 21.
- Wszystkie trzy wtyczki wymagają Mavena co najmniej 3.6.3 (używany jest Maven 3.10.0).
- *Korekta planu:* pierwotnie w tym kroku miało też zniknąć `junit-vintage-engine`. Okazało się, że w JUnit 5 jest tylko `PokojBeanTest` (5 testów), a 10 pozostałych klas (31 testów) to nadal JUnit 4. Bez Vintage te testy przestałyby się w ogóle uruchamiać. Przenosimy to do kroku 1.2a.

**1.2a Migracja testów na JUnit 5 (P2).** Przepisanie 10 klas testowych z JUnit 4 na JUnit 5 (Jupiter), a na końcu usunięcie `junit-vintage-engine`.

- *Objaśnienie:* JUnit 5 to nie jedna biblioteka, tylko platforma z „silnikami”. Jupiter uruchamia testy JUnit 5, Vintage stare testy JUnit 4. Po migracji Vintage nie będzie potrzebny.
- Główne zamiany: `org.junit.Test` → `org.junit.jupiter.api.Test`, `@Before`/`@After` → `@BeforeEach`/`@AfterEach`, `Assert.assertEquals` → `Assertions.assertEquals`, `@RunWith(SpringJUnit4ClassRunner.class)` + `@ContextConfiguration` → `@SpringJUnitConfig`. Uwaga na kolejność argumentów: w obu wersjach komunikat błędu przy asercjach stoi w innym miejscu (w JUnit 4 pierwszy, w JUnit 5 ostatni).
- Wzorzec jest już w `PokojBeanTest`, przerobionym w grudniu 2025.
- *Kolejność testów:* JUnit 4 i JUnit 5 wybierają kolejność metod testowych inaczej (oba deterministycznie, ale według innego algorytmu). Testy, które zostawiają dane w bazie HSQLDB dla następnych, mogą po migracji zacząć padać. To byłby sygnał, że testy nie są od siebie niezależne, a nie błąd migracji.
- Proponowana kolejność: najpierw proste testy bez Springa (`PokojTest`, `StudentTest`, `AkademikXStreamTest`), potem te z kontekstem Springa. Po każdej klasie liczba testów musi zostać ta sama (36).

**1.2b Ostrzeżenia widoczne przy testach.** Dwa ostrzeżenia zauważone po kroku 1.2.

- *Spring, `BeanPostProcessorChecker`:* metoda `exceptionTranslation()` w `AkademikConfiguration` tworzy `BeanPostProcessor`, ale nie jest `static`. Spring musi więc najpierw utworzyć całą klasę konfiguracyjną, zanim zarejestruje postprocesor, a wtedy ta klasa sama nie przechodzi przez wszystkie postprocesory. Poprawka: `public static PersistenceExceptionTranslationPostProcessor exceptionTranslation()`. Metoda statyczna może zostać wywołana bez tworzenia obiektu klasy.
- *JVM, `sun.misc.Unsafe::objectFieldOffset` wywołane przez XStream:* od Javy 24 (JEP 498; JEP to JDK Enhancement Proposal, numerowana propozycja zmiany w Javie) JVM ostrzega przy użyciu starych metod dostępu do pamięci z `sun.misc.Unsafe`, które mają zostać usunięte. XStream 1.4.21 to najnowsza wersja (listopad 2024), więc podbicie nie pomoże. Poprawka: w `AkademikXStream` tworzymy `new XStream(new PureJavaReflectionProvider())`. Ten wariant tworzy obiekty przez konstruktor bezargumentowy zamiast przez `Unsafe`, a `Pokoj` i `Student` taki konstruktor mają.
- *Wynik:* ostrzeżenie o `Unsafe` zostało. Bajtkod XStreama (`javap -c` na klasie `com.thoughtworks.xstream.core.JVM`) pokazuje, że jej statyczny inicjalizator (`static {}`) przy pierwszym użyciu XStreama sam tworzy `SunUnsafeReflectionProvider` i zapisuje nim pola testowej klasy `JVM$Test`, żeby sprawdzić, co działa na tej JVM. To dzieje się niezależnie od providera, którego używamy. `PureJavaReflectionProvider` zostaje, bo nasze własne wczytywanie XML-a nie korzysta już z `Unsafe`. Samo ostrzeżenie da się tylko wyciszyć opcją JVM `--sun-misc-unsafe-memory-access=allow` albo zaakceptować.
- *Decyzja:* ostrzeżenie zostaje. Jest prawdziwe i przypomina o zamianie XStreama w Etapie 4. Wyciszanie wymagałoby profilu Mavena tylko dla Javy 24+ (Java 21 nie zna tej opcji).
- *Uwaga na przyszłość:* XStream jest rozwijany bardzo powoli. Przy Etapie 4 warto rozważyć zamianę na Jackson XML albo Jakarta XML Binding (JAXB).
- Komunikat `HHH10005002 ... CDI is available` to tylko informacja (`INFO`), nie ostrzeżenie. Pojawia się, bo w testach jest na classpath API CDI (Contexts and Dependency Injection, standard Jakarty do wstrzykiwania zależności, konkurencyjny wobec Springa).

**1.3 Poprawka `compareTo` (P3).** Zamiast `(int)(inny.getId() - this.getId())` użyjemy `Long.compare(this.id, inny.id)`.

- *Dlaczego:* odejmowanie dwóch `long` i rzutowanie na `int` obcina wysokie bity, więc dla dużych ID wynik może mieć zły znak. Obecny kod sortuje też odwrotnie (malejąco). Najpierw napiszemy test, który to pokazuje, potem poprawkę. To jest TDD (Test-Driven Development, programowanie sterowane testami) w cyklu „czerwony, zielony, refaktor”: test najpierw pada, potem kod sprawia, że przechodzi, na końcu porządki bez zmiany działania.
- *Uwaga:* obecne testy `PokojTest.testPorownania` i `StudentTest.testPorownania` sprawdzają dokładne wartości z błędnej implementacji (`1` i `-3`). Kontrakt `compareTo` gwarantuje tylko znak wyniku, więc te testy trzeba będzie poprawić razem z kodem.
- *Wynik:* w każdej klasie trzy testy (kierunek, przepełnienie przy różnicy ID 2^32, sortowanie strumieniem). Faza czerwona dała dokładnie przewidziane 6 porażek na 40 testów, faza zielona 40/40. `compareTo` nie jest używane w kodzie aplikacji, więc zmiana nie wpływa na ekrany.
- *Przy okazji:* krzaczki w polskich komunikatach w Git Bash usunęła zmienna `MAVEN_OPTS="-Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8"` w `~/.bashrc` (ustawienie terminala, nie projektu).

**1.4 Dialekt Hibernate (P4).** Usunięcie `hibernate.dialect`. Hibernate 6 sam rozpoznaje wersję PostgreSQL z połączenia, a klasy `PostgreSQL10Dialect` są oznaczone jako przestarzałe.

- *Dialekt* to klasa Hibernate'a, która wie, jak mówić SQL-em konkretnej bazy: jak wygląda stronicowanie, sekwencje, typy kolumn. Hibernate 6 odczytuje nazwę i wersję bazy z połączenia JDBC (Java Database Connectivity, standardowy interfejs do baz danych) i sam dobiera dialekt.
- *Korekta planu:* sprawdzenie zawartości `hibernate-core-6.6.4.Final.jar` pokazało, że klasy `org.hibernate.dialect.PostgreSQL10Dialect` w nim **nie ma** (jest tylko `PostgreSQLDialect`). Więc to nie było tylko przestarzałe ustawienie. Konfiguracja produkcyjna wskazywała klasę, której nie ma, więc aplikacja w Tomcacie najpewniej nie wystartowałaby od czasu przejścia na Hibernate 6 (grudzień 2024). Testy tego nie wykryły, bo `TestConfiguration` (HSQLDB) w ogóle nie ustawia dialektu.
- Testy nie sprawdzą tej zmiany, bo `MainConfiguration` działa tylko z PostgreSQL przez JNDI w Tomcacie. Weryfikacja w kroku 1.6.

**1.5 Przestrzenie nazw JSF (P10).** Zamiana `http://java.sun.com/jsf/...` na `jakarta.faces.html`, `jakarta.faces.core`, `jakarta.faces.facelets`. Aktualizacja `web.xml` do wersji 6.0 (Jakarta EE 10). Stare adresy działają jeszcze dzięki zgodności wstecz, ale Faces 4 oznacza je jako przestarzałe.

- *Wynik:* 12 plików XHTML, po 3 przestrzenie nazw w każdym (`h`, `f`, `ui`). Przestrzeń `p` (PrimeFaces, `http://primefaces.org/ui`) zostaje, bo to adres PrimeFaces, a nie Jakarty. `faces-config.xml` przeszedł z wersji 2.2 na 4.0, a `web.xml` z 3.1 na 6.0. Oba pliki zostały sprawdzone parserem XML.
- Zamiana w XHTML przez `sed -b`: tryb binarny zachowuje końce linii CRLF. Zwykłe `sed -i` w Git Bash zamieniłoby je na LF i diff pokazałby zmianę każdej linii.
- Testy nie obejmują stron JSF. Weryfikacja w Tomcacie w kroku 1.6.

**1.6 Uruchomienie aplikacji w Tomcacie.** Sprawdzimy ręcznie, czy wszystkie ekrany działają po zmianach. Potrzebny będzie Tomcat 10.1 lub 11 i PostgreSQL. Przygotuję instrukcję i ewentualnie plik `docker-compose.yml` z bazą.

- *Ustalenia (7.11.2026):* Dockera nie ma, PostgreSQL 18 jest zainstalowany lokalnie. Tomcat: najpierw próba na `H:\app\apache-tomcat-10.1.34`, ostatecznie Tomcat 11 (patrz korekta niżej). Do zrobienia w tym kroku: baza i użytkownik, tabele ze skryptów `src/main/sql`, zasób JNDI `jdbc/akademik` w konfiguracji Tomcata, wdrożenie WAR-a i ręczne sprawdzenie ekranów.
- *Baza:* skrypt `src/main/sql/setup_postgres.sql` (uruchamiany w PowerShellu przez `psql -U postgres -f ...`) zakłada rolę `tomcat`, bazę `akademik` i tabele z danymi przykładowymi, dołączając stare skrypty przez `\ir` (ścieżka liczona względem katalogu skryptu). Polskie znaki w `psql`: przed uruchomieniem `chcp 1250`, bo `psql` pisze w stronie kodowej Windows 1250, a konsola domyślnie czyta 852.
- *Korekta planu (Tomcat 11 i Weld):* pierwsze wdrożenie na Tomcacie 10.1 padło z `NoClassDefFoundError: jakarta/enterprise/inject/spi/el/ELAwareBeanManager`. Przyczyny są dwie. Po pierwsze, Faces 4.x wymaga CDI (Contexts and Dependency Injection), a Tomcat go nie ma. Po drugie, Mojarra 4.1 należy do Jakarta EE 11 (Servlet 6.1, EL 6.0, CDI 4.1), a Tomcat 10.1 do Jakarta EE 10. Wybrana droga: **Tomcat 11** zamiast cofania bibliotek, bo Etap 4 (Spring 7, Boot 4) i tak wymaga Jakarta EE 11. Zmiany:
  - w `pom.xml` doszedł `weld-servlet-core` 6.0.4.Final (CDI 4.1). Weld 7 to już CDI 5, czyli Jakarta EE 12, i nie pasuje;
  - usunięta deklaracja `jakarta.enterprise.cdi-el-api` z zakresem *test*. Bliższa deklaracja wygrywa, więc wycięłaby tę bibliotekę z WAR-a, a Weld przynosi ją w zakresie *compile*;
  - nowa klasa `conf/FacesCdiActivator` (`@FacesConfig @ApplicationScoped`). Weld startuje tylko wtedy, gdy znajdzie choć jeden bean CDI, a nasze beany są beanami Springa;
  - nowy `WEB-INF/beans.xml` w trybie `annotated`: Weld zajmuje się tylko klasami z adnotacjami CDI, a klasy Springa zostawia w spokoju.
- *Korekta planu (wersja JPA):* drugie wdrożenie padło w Springu: `EntityManagerFactory interface [org.hibernate.SessionFactory] seems to conflict...`, a głębiej `methods with same signature getSchemaManager() but incompatible return types`. Przyczyna: `pom.xml` wykluczał `jakarta.persistence-api` z Hibernate'a i dokładał wersję 3.2.0 (Jakarta EE 11). Tymczasem Hibernate 6.6 implementuje JPA (Jakarta Persistence) 3.1. W API 3.2 metoda `getSchemaManager()` zwraca inny typ niż w `SessionFactory` Hibernate'a, a Java nie umie zrobić proxy implementującego oba interfejsy. Poprawka: usunięte wykluczenie i deklaracja 3.2.0, więc API 3.1.0 przychodzi teraz z Hibernate'a. Testy tego nie wykrywały, bo `TestConfiguration` obchodzi problem przez `setEntityManagerFactoryInterface(jakarta.persistence.EntityManagerFactory.class)`. JPA 3.2 wróci razem z Hibernate 7 w Etapie 4.
- *Korekta planu (upload w PrimeFaces):* trzecie wdrożenie: Spring już wstał, ale padło `ClassNotFoundException: org.primefaces.webapp.filter.FileUploadFilter`. PrimeFaces od wersji 13 nie ma własnego filtra uploadu ani parametru `primefaces.UPLOADER` i czyta pliki standardowym API Servletu (`HttpServletRequest.getParts()`). Poprawka w `web.xml`: usunięte filtr, jego mapowanie i parametr, a przy `FacesServlet` doszło `<multipart-config>` (limit 10 MB na plik, 20 MB na żądanie).
- *Przy okazji (logowanie):* przy starcie pojawiało się ostrzeżenie `SLF4J(W): No SLF4J providers were found`. W WAR-ze jest `slf4j-api` 2.0, a most do Log4j był w starej wersji `log4j-slf4j-impl`, przeznaczonej dla SLF4J 1.7, więc SLF4J go ignorował. Logi bibliotek piszących przez SLF4J przepadały. Zamiana na `log4j-slf4j2-impl` (ta sama wersja Log4j).
- *Przy okazji (szum w logu):* w `log4j2.xml` logger `org.jboss.weld` na poziomie `info`. Główny logger (`Root`) ma `debug`, więc bez tego Weld wypisywał setki linii przy starcie.
- *Co sprawdzamy przy okazji:* krok 1.4 (Hibernate sam wykrywa PostgreSQL, brak błędu o dialekcie) i krok 1.5 (strony JSF z nowymi przestrzeniami nazw). **Potwierdzone 8.11.2026:** wszystkie sześć stron się renderuje, a listy pokazują 7 studentów i 4 pokoje z PostgreSQL.
- *Część 2, błędy na ekranach (8.11.2026):*
  - motyw `nova-light` w `web.xml` nie istnieje w PrimeFaces 15 (komunikat „Unable to find resource primefaces-nova-light, theme.css” i `<link href="RES_NOT_FOUND">` na każdej stronie). Biblioteka ma wbudowany tylko `saga-blue`, więc zmiana na `saga-blue`;
  - szablon dołączał `akademik.css` i `favicon.ico` adresem względnym. Pod `/akademik/faces/student.xhtml` przeglądarka szukała `/akademik/faces/akademik.css`, a ten adres pasuje do mapowania `/faces/*`. FacesServlet traktował więc plik CSS jak stronę, rzucał `ViewHandlingStrategyNotFoundException` i przekierowywał na `errors.xhtml`. Poprawka: `akademik.css` przeniesiony do `resources/css/` i dołączany przez `<h:outputStylesheet name="css/akademik.css"/>`, bo Faces sam buduje adres zasobu. Ikonka dostała adres `#{request.contextPath}/favicon.ico`;
  - zapis nowego pokoju: przycisk „Zapisz” kręcił kółkiem bez końca, choć pokój był już w bazie. `oncomplete="PF('pokoje').addRow();"` odwoływał się do widgetu `pokoje`, a tabela pokoi nie miała `widgetVar` (w odróżnieniu od tabeli studentów z `widgetVar="studenci"`). `PF('pokoje')` zwracało `undefined`, wywołanie `.addRow()` rzucało błąd JavaScriptu i PrimeFaces nie kończył obsługi żądania AJAX (Asynchronous JavaScript and XML, czyli żądanie wysyłane w tle bez przeładowania strony). Serwer zrobił swoje, nie zawiodła transakcja. Poprawka: `widgetVar="pokoje"` w `pokoj.xhtml`;
  - znaczniki `<link href="akademik.css">` w nagłówkach poszczególnych stron są martwe: Facelets bierze tylko to, co jest wewnątrz `ui:composition`, a resztę pliku pomija. Usuniemy je przy okazji porządków w XHTML.

**1.7 Plik logu aplikacji we właściwym miejscu.** Log aplikacji będzie trafiał do `logs/akademik.log` w katalogu Tomcata, obok jego własnych logów.

- *Issues:* [#17](https://github.com/szaroblekitny/akademik/issues/17) (closes).
- *Dlaczego plik lądował w `bin`:* ścieżka względna, np. `fileName="akademik.log"`, liczy się od katalogu roboczego procesu, a Tomcat uruchamiany skryptem z `bin` ma tam swój katalog roboczy. Obecnie w `log4j2.xml` zapis do pliku jest w ogóle wykomentowany i wszystko idzie tylko na konsolę.
- *Rozwiązanie:* `fileName="${sys:catalina.base}/logs/akademik.log"`. Log4j wstawi tu właściwość systemową `catalina.base`, którą ustawia Tomcat. Do tego `RollingFile` zamiast `File`, czyli nowy plik co dzień, a stare pliki są z czasem usuwane, więc log nie rośnie bez końca.
- *Do sprawdzenia:* w testach nie ma Tomcata, więc nie ma też `catalina.base`. Trzeba podać wartość domyślną (`${sys:catalina.base:-target}`), żeby testy pisały do `target`.
- *Wynik (8.11.2026):* w `log4j2.xml` są dwie właściwości. `katalogLogow` = `${sys:catalina.base:-target}/logs` (część po `:-` to wartość domyślna), a `wzorzec` to format linii z pełną datą. Doszedł też appender `RollingFile` o nazwie `Plik`: bieżący plik `akademik.log`, a o północy poprzedni dostaje datę w nazwie i jest pakowany do `akademik-RRRR-MM-DD.log.gz`. Spakowane pliki starsze niż 30 dni usuwa `Delete` z `IfLastModified age="P30D"` (zapis okresu w ISO 8601: P = okres, 30D = 30 dni). Kodowanie pliku jest jawnie ustawione na UTF-8, więc polskie znaki nie zależą od strony kodowej Windowsa. `Root` pisze teraz i na konsolę, i do pliku. W testach plik powstaje w `akademik/target/logs`.

**Gotowe, gdy:** wszystkie testy zielone (40 po kroku 1.3: 36 pierwotnych + 4 nowe testy `compareTo`), aplikacja startuje w Tomcacie, każdy ekran się otwiera, a log aplikacji jest w `logs` Tomcata.

**Etap 1 zakończony 8.11.2026.** Wersja aplikacji podniesiona z 0.60-SNAPSHOT na **0.70-SNAPSHOT**, więc WAR nazywa się teraz `akademik##0.70-SNAPSHOT.war`. Gałąź `etap1-porzadki` trafia przez pull request do `master`, a Etap 2 zaczyna się na nowej gałęzi od `master`. W Tomcacie stary WAR i katalog `akademik##0.60-SNAPSHOT` trzeba usunąć ręcznie, bo inaczej Tomcat uruchomi obie wersje naraz (tak działa wdrażanie równoległe).

## Etap 2: import, eksport i raport

Cel: aplikacja robi wszystko, co zapowiada `opis.html`. Większość klocków już istnieje (`Plikowanie`, `Akademik.pobierzZPliku`), trzeba je tylko połączyć z ekranami.

**2.1 Wspólna usługa `DaneService` (warstwa serwisowa).** Logikę „plik → baza” i „baza → plik” przeniesiemy z `Akademik` do osobnej klasy z adnotacją `@Service` i `@Transactional`.

- *Objaśnienie:* bean JSF powinien tylko obsługiwać ekran, a serwis wykonywać pracę w jednej transakcji. Jeśli import 50 studentów padnie na 30., `@Transactional` wycofa wszystko i baza nie zostanie w połowie wypełniona.
- *Nowość:* wstrzykiwanie przez konstruktor zamiast setterów z `@Autowired`. Pola mogą być wtedy `final`, a od Springa 4.3 przy jednym konstruktorze adnotacja `@Autowired` jest zbędna.
- *Wynik (8.11.2026):* nowy pakiet `service` z klasą `DaneService` (`@Service @Transactional`) i rekordem `WynikImportu(int pokoje, int studenci)`. Metody: `importuj(reader)` (rozpoznaje typ obiektu przez `switch` z wzorcami typów z Javy 21), `eksportujPokoje(writer)` i `eksportujStudentow(writer)` (obie `readOnly = true`). `Akademik.pobierzZPliku()` usunięta, a `Akademik.akademik()` woła teraz usługę. Testy: nowy `DaneServiceTest` (4 testy, w tym wycofanie całego importu, gdy trzeci student wskazuje nieistniejący pokój), a dwa stare testy importu z `AkademikTest` przeszły do niego. Razem 42 testy.
- *Faza czerwona:* szkielet usługi zwracał zera. Pierwsze uruchomienie dało 3 błędy zamiast porażek, bo XStream nie umie zapisać listy z `List.of()`: jej klasa `java.util.ImmutableCollections$ListN` jest zamknięta w module `java.base` i refleksja nie ma do niej dostępu. W teście lista jest kopiowana do `ArrayList`. To kolejny argument za 2.1a. Drugie uruchomienie dało dokładnie przewidziane 4 porażki na 44 testy.
- *Pułapki `@Transactional`:* (1) wycofanie następuje domyślnie tylko przy `RuntimeException`, bo kontrolowany `IOException` transakcję zatwierdza; (2) wywołanie metody z wnętrza tej samej klasy omija proxy Springa, a więc i transakcję.

**2.1a JAXB zamiast XStream.** Odczyt i zapis XML w `Plikowanie` przejdzie z XStream na JAXB (Jakarta XML Binding), standard Jakarty. Format pliku opisują osobne klasy z adnotacjami `@XmlRootElement`, `@XmlElement` itp. (`AkademikXml`, `PokojXml`, `StudentXml` w pakiecie `plik`), a nie encje `Pokoj` i `Student`; `AkademikXStream` znika. Pierwsza wersja planu zakładała adnotacje JAXB na encjach; dlaczego zmieniliśmy zdanie, opisuje punkt *Klasy formatu osobno od encji* niżej.

- *Issues:* [#7](https://github.com/szaroblekitny/akademik/issues/7) (closes).
- *Dlaczego:* XStream z pliku XML potrafi utworzyć obiekt **dowolnej** klasy z classpath, jeśli plik o nią poprosi. W aplikacji, która przyjmuje pliki od użytkowników (nasz import), to klasyczna droga ataku. XStream miał wiele takich podatności i dziś chroni się listą dozwolonych klas, którą trzeba pilnować. JAXB tworzy tylko klasy, które sami wskażemy. Przy okazji zniknie ostrzeżenie o `sun.misc.Unsafe` z kroku 1.2b.
- *Kolejność:* przed eksportem (2.2) i importem (2.3), bo oba opierają się na `Plikowanie`. Krok zaczyna się od testu, który zapisuje i odczytuje listę pokoi i studentów. Test przechodzi na XStream, potem musi przejść na JAXB.
- *Decyzja (8.11.2026):* format może się zmienić. Propozycja formatu: schemat `src/main/resources/xsd/akademik.xsd` i przykład `src/test/resources/dane/przyklad.xml`. Główne założenia:
  - jeden korzeń `<akademik>` z opcjonalnymi sekcjami `<pokoje>` i `<studenci>`. Importujemy dokładnie taki plik, jaki wyeksportowaliśmy;
  - brak ID z bazy (#3). Pokój identyfikuje numer, unikalny w pliku (`xs:unique`);
  - **bez przydziału studentów do pokoi.** Plik zawiera tylko dane podstawowe. Kwaterunek jest wynikiem działania aplikacji, a nie daną wejściową, i pokazuje go raport (2.4, 2.5). Pierwsza propozycja miała element `<pokoj>` u studenta. Odrzucona 8.11.2026, bo eksport i import mają być symetryczne;
  - przestrzeń nazw `urn:wojtekz:akademik:dane:1` i atrybut `wersja`, żeby przyszłe zmiany formatu dało się rozpoznać;
  - schemat sprawdzony walidatorem z JDK (`javax.xml.validation`): przykład przechodzi, a duplikat numeru pokoju, nieznana płeć, atrybut `id`, 0 miejsc i `<pokoj>` u studenta są odrzucane.
- *Podział na dwie części (8.11.2026):*
  - **część 1:** zależności `jakarta.xml.bind-api` 4.0.5 i `jaxb-runtime` 4.0.9 (zakres `runtime`). Nowy pakiet `plik` z klasami formatu: `AkademikXml`, `PokojXml`, `StudentXml`, rekord `DaneZPliku` i wyjątek `NieprawidlowyPlikException`. W `Plikowanie` dwie nowe metody: `zapiszDane(OutputStream, ...)` i `wczytajDane(InputStream)`. Odczyt jest sprawdzany schematem `akademik.xsd`, a parser StAX (Streaming API for XML) ma wyłączone DTD i encje zewnętrzne, co chroni przed atakiem XXE (XML External Entity). Nowy test `PlikowanieJaxbTest` ma 4 testy. Faza czerwona: dokładnie przewidziane 4 porażki na 46 testów. XStream w tej części jeszcze zostaje;
  - **część 2:** `DaneService` przechodzi na nowe metody i nadaje ID wczytanym rekordom. Usunięte zostają XStream, `AkademikXStream`, beany `marshaller`/`unmarshaller` i stare testy, a `PlikowanieJaxbTest` zastępuje `PlikowanieTest`.
- *Wynik części 2 (8.11.2026):* `DaneService.importuj(InputStream)` wczytuje cały plik przez `wczytajDane`, nadaje ID (kolejne po `findLastId()`, a przy pustej tabeli od 1; rozwiązanie tymczasowe do kroku 3.3) i zapisuje rekordy. `eksportuj(OutputStream)` zapisuje wszystkie pokoje i wszystkich studentów do jednego pliku; pusta baza daje poprawny plik bez rekordów. Rekord `WynikImportu` nazywa się teraz `LiczbaRekordow`, bo zwraca go też eksport. `Akademik.akademik()` czyta jeden plik zamiast dwóch. Usunięte: zależności `xstream` i `spring-oxm`, klasa `AkademikXStream` z testem, interfejs `Plikowalny`, beany `marshaller`/`unmarshaller` oraz `saveObjectList`/`loadObjectList`. `PlikowanieJaxbTest` nazywa się teraz `PlikowanieTest`. `DaneServiceTest` ma 6 testów (nowe: nadawanie ID i eksport pustej bazy). Faza czerwona: dokładnie przewidziane 5 porażek i 2 błędy na 45 testów, zielona: 45/45.
- *Do ujednolicenia:* limit długości imienia i nazwiska jest różny w trzech miejscach: 500 znaków w schemacie XSD, 255 w testowej bazie HSQLDB (domyślne `varchar(255)` Hibernate'a) i brak limitu w PostgreSQL (`text`). Test wycofania importu celowo wykorzystuje tę różnicę: nazwisko z 300 znaków przechodzi przez schemat, ale nie zapisuje się w bazie.
- *Klasy formatu osobno od encji:* plik nie ma ID ani przydziału pokoi, więc adnotacje JAXB na encjach mieszałyby dwa modele. Klasy XML nie mogą być rekordami, bo JAXB tworzy obiekt konstruktorem bezargumentowym i dopiero potem wypełnia pola.

**2.2 Eksport do XML (P6).** `EksportBean` zamiast żyrafy wygeneruje jeden plik `akademik.xml` z pokojami i studentami w formacie z 2.1a. Format jest taki sam jak przy imporcie, więc eksport i import zrobią pełne koło.

- *Kolejność (zmiana 8.11.2026):* eksport przed importem. Plik wyeksportowany z prawdziwej bazy będzie gotowym materiałem do sprawdzenia importu w 2.3.
- *Objaśnienie:* obecny `EksportBean` liczy plik w konstruktorze, raz na sesję. Przeniesiemy to do metody wywoływanej przy kliknięciu, żeby eksport zawsze pokazywał aktualne dane.
- *Issues:* [#8](https://github.com/szaroblekitny/akademik/issues/8) (refs). Eksport danych zamiast żyrafy. Issue mówi jednak o danych **zakwaterowanych** studentów, a plik eksportu nie zawiera przydziału pokoi (decyzja z 2.1a), więc issue zamknie raport kwaterunku w 2.4.
- *Wynik (8.11.2026):* `EksportBean.getContent()` przy każdym kliknięciu woła `DaneService.eksportuj()` do tablicy bajtów i zwraca `DefaultStreamedContent` z nazwą `akademik.xml` i typem `application/xml`. Bajty zamiast `writer(...)` PrimeFaces, bo eksport kończy się w transakcji usługi, a lambda przechowuje tylko serializowalną tablicę. Konstruktor nie używa już `FacesContext`, a `zyrafa3.jpg` usunięta. Poprawka w `eksport.xhtml`: funkcje `start()`/`stop()` dla `PrimeFaces.monitorDownload` były w `<h:head>` poza `<ui:composition>`, więc Facelets je pomijał; teraz są w `<ui:define>`. Nowy `EksportBeanTest` (2 testy, w tym aktualne dane przy drugim eksporcie w tej samej sesji). Faza czerwona: 1 porażka i 1 błąd na 47, zielona: 47/47. Sprawdzone w Tomcacie: plik z PostgreSQL wygląda dobrze.
- *Ciekawostka:* JAXB z GlassFisha sam dopisuje `standalone="yes"` w deklaracji XML. Oznacza to, że dokument nie zależy od zewnętrznego DTD; z XSD nie ma to nic wspólnego.

**2.3 Import do bazy (P5).** `ImportBean.upload()` przekaże strumień z przesłanego pliku prosto do `DaneService`, bez zapisu na dysk `h:/TEMP/`. Ekran pokaże, ile pokoi lub studentów wczytano.

- *Nowość:* `try-with-resources` (Java 7), czyli `try (InputStream in = ...) { }`. Strumień zamyka się sam, także przy wyjątku. Obecny kod zamyka strumienie ręcznie i przy błędzie zostawia je otwarte.
- *Decyzja (10.11.2026):* na razie import **kasuje** stare dane (studentów, potem pokoje) i wczytuje plik. Przed importem ekran pokazuje okienko potwierdzenia z przypomnieniem, że obecne dane zostaną skasowane. Kasowanie i zapis idą w jednej transakcji `DaneService.importuj`, więc błędny plik albo błąd zapisu zostawia stare dane nietknięte.
- *Issues:* [#3](https://github.com/szaroblekitny/akademik/issues/3) (refs). Import przestanie wymagać pola `id` w plikach. Dopóki nie ma sekwencji (3.3), ID nadaje tymczasowo `DaneService` (od 1, bo tabele są po skasowaniu puste). Issue zamknie dopiero krok 3.3.
- *Wynik (10.11.2026):* `DaneService.importuj` kasuje stare dane przez `deleteAllInBatch` (najpierw studenci, potem pokoje) w tej samej transakcji co zapis. `deleteAllInBatch`, a nie `deleteAll`, bo nowe rekordy dostają te same ID co skasowane, a `deleteAll` zostawia skasowane encje w pamięci Hibernate'a do końca transakcji. `ImportBean.upload()` przekazuje strumień z `try-with-resources` prosto do usługi (bez `h:/TEMP/` i commons-io). Błąd pliku pokazuje treść z walidacji. Inne błędy (np. brak połączenia z bazą, przerwany odczyt pliku) od kroku 2.6 przenoszą na stronę błędu `errors.xhtml`, zgodnie z zasadą opisaną w 2.6. `Akademik.akademik()` nie kasuje już sam. Ekran importu:
  - przycisk „Importuj” sprawdza w przeglądarce, czy wybrano plik; bez pliku pokazuje ostrzeżenie, a z plikiem okienko `p:confirmDialog` z nazwą pliku i przypomnieniem o skasowaniu danych. Sprawdzenie na serwerze zostaje;
  - trzy growle: informacje znikają po 6 s, ostrzeżenia po 10 s, a błędy (`sticky`) zostają do zamknięcia.
  - Testy: nowy `ImportBeanTest` (3 testy z mockiem `UploadedFile`), `DaneServiceTest` ma 7 testów (zastępowanie danych, plik niezgodny ze schematem nie rusza starych danych, wycofanie przywraca też skasowane dane). Faza czerwona: dokładnie przewidziane 3 porażki na 51, zielona: 51/51. Sprawdzone w Tomcacie.

**2.4 Raport XML kwaterunku (P7).** Nowa metoda tworzy dokument XML: lista pokoi, w każdym zakwaterowani studenci, na końcu meldunek o wyniku.

- *Issues:* [#8](https://github.com/szaroblekitny/akademik/issues/8) (closes). To jest „eksport danych o zakwaterowanych studentach”, o który prosi issue. Raport ma własny format, inny niż plik danych z 2.1a, i nie służy do importu.

- *Nowość (Java 16):* `record`, czyli niezmienna klasa danych w jednej linii: `record WierszRaportu(String pokoj, List<String> mieszkancy) {}`. Kompilator sam tworzy konstruktor, gettery, `equals`, `hashCode` i `toString`.
- *Format (10.11.2026):* schemat `src/main/resources/xsd/raport.xsd` i przykład `src/test/resources/dane/raport-przyklad.xml`, zaakceptowane. Własna przestrzeń nazw `urn:wojtekz:akademik:raport:1`, atrybut `utworzono`, pokoje w kolejności numerów z atrybutami `miejsca` i `wolne`, w pokoju studenci w polskiej kolejności nazwisk i imion, opcjonalna sekcja `<niezakwaterowani>` i `<podsumowanie>` z liczbami. Podsumowanie zastąpiło tekstowy meldunek, bo meldunek istnieje tylko chwilę po kwaterowaniu i nie jest nigdzie zapisany, a raport można pobrać później.
- *Wynik (11.11.2026):* nowy pakiet `raport` z rekordami `RaportKwaterunku`, `PokojRaportu` i `StudentRaportu` (konstruktor kompaktowy robi niezmienne kopie list; liczby podsumowania wynikają z list). `RaportService` (`readOnly`) buduje raport z bazy, sortuje przez `Collator` dla języka polskiego i zapisuje XML przez StAX (`XMLStreamWriter`), bo JAXB nie obsługuje rekordów. Data idzie przez formater z sekundami, bo `LocalDateTime.toString()` pomija zerowe sekundy, a `xs:dateTime` ich wymaga. `RaportBean` daje plik `raport-kwaterunku.xml`. Przycisk „Raport XML” jest na stronie głównej (najpierw był na ekranie kwaterowania; przeniesiony 11.11.2026 na prośbę użytkownika, bo tam jest tabela kwaterunku). Testy: `RaportServiceTest` (4) i `RaportBeanTest` (1). Faza czerwona: 2 porażki i 3 błędy na 56, zielona: 56/56. Sprawdzone w Tomcacie.

**2.5 Raport HTML przez XSLT (P7).** XSLT (Extensible Stylesheet Language Transformations) to język opisujący, jak przekształcić jeden dokument XML w inny, np. w HTML. Arkusz `raport.xsl` w zasobach przekształci XML w tabelę HTML. Użyjemy standardowego `javax.xml.transform` z JDK, bez dodatkowych bibliotek. Na stronie głównej, obok przycisku „Raport XML”, pojawi się przycisk „Raport HTML”.

- *Wynik (11.11.2026):* arkusz `src/main/resources/xsl/raport.xsl` (XSLT 1.0, bo tę wersję ma procesor wbudowany w JDK) robi stronę z tabelą pokoi, sekcją „Bez pokoju” i zdaniem podsumowania; style są w stronie. `RaportService.zapiszRaportHtml` przekształca XML raportu skompilowanym arkuszem (`Templates` powstaje raz, `Transformer` przy każdym raporcie), z `FEATURE_SECURE_PROCESSING` i bez zewnętrznych DTD i arkuszy. Na stronie głównej przycisk „Raport HTML”. Testy: 3 w `RaportServiceTest` (w tym ochrona przed XSS: nazwisko `<b>Zły</b>` wychodzi jako tekst) i 1 w `RaportBeanTest`. Faza czerwona: 4 porażki na 60, zielona: 60/60. Sprawdzone w Tomcacie.
- *Pułapki:* (1) w trybie `method="html"` serializer z JDK zamieniał „ó” na `&oacute;`, a „ś” zostawiał, i dopisywał własny `<META>`; arkusz używa więc `method="xml"` z doctype HTML5 wstawionym jako tekst. Pusty element zapisałby się wtedy jako `<td/>`, więc puste komórki dostają napis. (2) `contentEncoding` w `DefaultStreamedContent` to nagłówek kompresji (np. gzip), a nie kodowanie znaków; kodowanie podaje `<meta charset>`.
- *Poprawki przy okazji (11.11.2026), po błędach zgłoszonych przy sprawdzaniu w Tomcacie:*
  - student bez płci był po cichu pomijany przy kwaterowaniu (meldunek „Kwaterowanie udane”); teraz meldunek wymienia studentów bez płci, a formularz i `StudentBean` nie pozwalają dodać studenta bez płci, imienia ani nazwiska (także same spacje; przy edycji wiersza tak samo). Pola wymagane mają gwiazdkę i objaśnienie pod formularzem;
  - raporty i eksport ze studentem bez płci kończyły się stroną błędu; teraz usługi rzucają `NiekompletneDaneException` z komunikatem dla użytkownika, a beany pokazują go w growlu i nie wysyłają pliku (`p:fileDownload` przy `null` niczego nie robi).

**2.6 Testy.** Każdy krok dostaje test: import z przykładowego XML w `src/test/resources`, eksport i ponowny import dają te same dane, raport zawiera wszystkie pokoje.

- *Zasada obsługi błędów (decyzja użytkownika, 11.11.2026):* komunikat na ekranie tylko dla błędów w danych, które użytkownik może poprawić: nieprawidłowy plik importu (`NieprawidlowyPlikException`) i niekompletne dane, czyli brak płci, imienia albo nazwiska (`NiekompletneDaneException`, walidacja w `StudentBean`). Grube błędy, np. brak połączenia z bazą, zawsze wychodzą z beana i JSF przenosi na stronę `errors.xhtml`, także przy imporcie, eksporcie i raportach.
- *Wynik (11.11.2026):* przegląd z raportem JaCoCo (81,1% instrukcji). Trzy wymagania kroku były już spełnione testami z poprzednich kroków. Klasy importu, eksportu i raportu mają 83–100% pokrycia, a luki to głównie ścieżki błędów. Nowe testy charakteryzujące (opisują istniejące zachowanie, więc zielone od razu): pełne koło na `przyklad.xml` pole po polu, odrzucenie pliku, który nie jest XML-em, odrzucenie starego formatu XStream, oraz trzy testy grubych błędów (przerwany odczyt pliku, awaria usługi eksportu i raportu), które muszą wyjść z beana. Przy okazji beany przestały łapać ogólne błędy (wcześniej dawały komunikat zamiast strony błędu, wbrew zasadzie wyżej); `ImportBean` opakowuje `IOException` w `UncheckedIOException`. Razem 75 testów, 75/75.
- *Do decyzji później:* reguła JaCoCo w pom.xml wymaga zera klas bez pokrycia, a `MainConfiguration` i `FacesCdiActivator` działają tylko w Tomcacie (testy używają `TestConfiguration`); reguła ma `haltOnFailure=false`, więc tylko ostrzega. *Rozstrzygnięte 15.11.2026 (punkt C7 audytu po Etapie 2):* obie klasy wyłączone z oceny reguł, a `haltOnFailure=true`.

**2.7 Sortowanie wyniku na stronie głównej.** Lista na stronie głównej będzie posortowana według pokoi, a w pokoju według nazwisk.

- *Issues:* [#16](https://github.com/szaroblekitny/akademik/issues/16) (closes).
- *Objaśnienie:* kolejność może ustalić baza (metoda repozytorium `findAllByOrderByNumerPokojuAsc()`, którą Spring Data tworzy z samej nazwy metody) albo Java (`Comparator.comparing(Pokoj::getNumerPokoju)`). Wybierzemy jedno i omówimy różnicę. `compareTo` z kroku 1.3 sortuje po ID, a nie po numerze pokoju, więc tu go nie wystarczy użyć wprost.
- *Wynik (11.11.2026):* sortuje Java, a nie baza (decyzja użytkownika): `ZakwaterujBean.getStudenci()` sortuje kopię `findAll()` komparatorem z `Collator` dla języka polskiego, czyli według numeru pokoju, nazwiska i imienia, ze studentami bez pokoju na końcu (`Comparator.nullsLast`). Dzięki temu kolejność liter jest ta sama w testach, w Tomcacie i w raporcie, niezależnie od ustawień bazy. Test `ZakwaterujBeanTest.testKolejnosciNaStronieGlownej` ma dane, które wychwytują i kolejność ID, i zwykłe `String.compareTo` („Tarka” przed „Świerk”). Faza czerwona: 1 porażka na 76, zielona: 76/76.

**Gotowe, gdy:** da się wczytać pliki XML z ekranu, zakwaterować, pobrać raport HTML i wyeksportować dane, a strona główna pokazuje dane posortowane według pokoi.

**Etap 2 zakończony 5.12.2026.** Po krokach 2.1–2.7 był audyt kodu (`AUDYT-ETAP2.md`): wszystkie jego punkty są rozstrzygnięte, poprawione na gałęzi `audyt_po_etapie2` albo przeniesione do kroków Etapów 3 i 4. W trakcie audytu wersja doszła do 0.80-SNAPSHOT (punkt C7, nowe wersje bibliotek), a na zamknięcie etapu jest **0.81-SNAPSHOT**, więc WAR nazywa się `akademik##0.81-SNAPSHOT.war`. Stan na koniec: 97 testów zielonych, Sonar bez uwag. Gałąź `audyt_po_etapie2` trafia przez pull request do `master`, a Etap 3 zaczyna się na nowej gałęzi od `master`. W Tomcacie stary WAR i katalog poprzedniej wersji trzeba usunąć ręcznie, tak jak po Etapie 1.

## Etap 3: lepsze kwaterowanie i identyfikatory

Cel: algorytm mieści więcej studentów, a ID nadaje baza danych. Ten etap robimy ściśle metodą TDD: najpierw test, który pada, potem kod.

**3.1 Test pokazujący słabość algorytmu (P9).**
- *Pierwszy przykład:* pokoje 4-osobowy i 1-osobowy, jedna kobieta i czterech mężczyzn. Obecny algorytm daje kobietę do pokoju 4-osobowego i trzech mężczyzn zostaje bez miejsca. Test będzie wymagał, żeby wszyscy się zmieścili.
- *Drugi przykład, z danych użytkownika (dopisane 24.11.2026):* 11 pokoi z miejscami 3, 3, 2, 2, 2, 2, 2, 1, 1, 1, 1 (razem 20), 10 mężczyzn i 9 kobiet. Wszyscy się mieszczą: mężczyźni w pokojach 3 + 3 + 2 + 2, kobiety w pozostałych (10 miejsc na 9 osób). Obecny algorytm kwateruje najpierw kobiety po kolei według ID pokoi; ostatnia kobieta zajmuje pokój częściowo, a wolnych tam miejsc nie dostanie żaden mężczyzna. Zapas to tylko 1 miejsce, więc przy niekorzystnej kolejności pokoi ktoś zostaje bez miejsca. Test powinien sprawdzić kilka kolejności pokoi, bo wynik obecnego algorytmu zależy od kolejności w bazie.
- *Wynik (5.12.2026):* symulacja obecnego algorytmu: przykład 1 pada, gdy pokój 4-osobowy jest pierwszy; przykład 2 pada w 730 z 6930 różnych kolejności pokoi, np. 2,2,2,2,3,2,3,1,1,1,1 (dziewiąta kobieta zajmuje sama pokój 3-osobowy). Kolejność „1-osobowe pierwsze” (1,1,1,1,2,2,2,2,2,3,3) wbrew wcześniejszemu przypuszczeniu przechodzi. Test parametryzowany `KwaterowanieTest` (`@ParameterizedTest` z `@MethodSource`) ma 6 przypadków: 3 padające i 3 przechodzące, które pilnują, żeby nowy algorytm nie zepsuł tego, co działa. Poza meldunkiem i tym, że każdy ma pokój, sprawdza też, że żaden pokój nie jest przepełniony ani mieszany. Uruchomiony sam: 6 przypadków, 3 niezaliczone. Do kroku 3.2 klasa ma `@Disabled`, żeby budowanie zostało zielone; usunięcie adnotacji to faza czerwona kroku 3.2.

**3.2 Nowy algorytm.** Propozycja prostej heurystyki: dla każdej płci policz liczbę osób, a potem przydzielaj pokoje tak, żeby suma miejsc była jak najbliższa potrzebom (najpierw grupa liczniejsza, największe pokoje najpierw). Jeśli się nie zmieszczą, komunikat poda, ilu osób zabrakło.

- *Wynik (5.12.2026):* zamiast heurystyki algorytm dokładny (programowanie dynamiczne po sumach miejsc, problem sumy podzbioru), bo heurystyka zawodzi np. dla pokoi 5, 4, 3, 3 oraz 7 kobiet i 7 mężczyzn. Decyzje użytkownika: gdy miejsc brakuje, bez miejsca zostaje jak najmniej osób bez względu na płeć (przy remisie osoba z liczniejszej grupy); w obrębie grupy najpierw najmniejsze pokoje. Meldunek: „Kwaterowanie udane” albo „Bez miejsca zostało osób: N (kobiet: a, mężczyzn: b)”. Opis algorytmu w Javadoc klasy `Akademik`. Trzy starsze testy z konkretnymi przydziałami (`testKwaterowania`, `testPlciowy`, `RaportServiceTest.testRaportuPoKwaterowaniu`) sprawdzone repliką algorytmu i dostosowane. Przy okazji zasady dla kodu: Javadoc bez historii (kroki, audyt, decyzje), zmienne bez jednoliterowych nazw.
- *C1 (5.12.2026):* `zakwateruj()` i `zakwaterujOdNowa()` zwracają `record WynikKwaterowania(boolean udane, int niezakwaterowani, String komunikat)`; do niezakwaterowanych liczą się też studenci bez płci. `ZakwaterujBean` dobiera poziom komunikatu po `udane()` zamiast porównywać napis; pilnują tego dwa testy w `ZakwaterujBeanTest` (INFO i ERROR). Do tego logi DEBUG w każdym kroku algorytmu (same numery pokoi i ID studentów).
- *C2 (5.12.2026):* usunięte `Akademik.akademik()`, `Akademik.podajStanAkademika()` i niepotrzebne już `DaneService` w `Akademik`, a z `AkademikTest` testy `testAkademika` i `testStanuAkademika` razem z zapisem plików w katalogu roboczym, więc `@TempDir` nie jest potrzebny. Raport kwaterunku daje `RaportService` z kroku 2.4. Z `pom.xml` zniknęły wpisy `maven-clean-plugin` dla plików, których nikt już nie tworzy (`raport_test_appl.txt`, `pokoje_test.xml`, `studenci_test.xml`), a przykład `raport-przyklad.xml` pokazuje przydział według nowego algorytmu.

- *Nowość (Java 8+):* strumienie (`stream()`, `filter`, `sorted`, `collect`) i `Comparator.comparingInt(Pokoj::getLiczbaMiejsc).reversed()` zamiast ręcznych pętli z iteratorami.
- *Nowość (Java 16/21):* zamiast zwracać tekst „Kwaterowanie udane” i porównywać go w `ZakwaterujBean`, zwrócimy `record WynikKwaterowania(boolean udane, int niezakwaterowani, String komunikat)`. Porównywanie napisów jest kruche: literówka psuje logikę bez błędu kompilacji. Ten sam wniosek ma punkt C1 audytu po Etapie 2 (`AUDYT-ETAP2.md`, 15.11.2026).
- *Pozostałości wersji z wiersza poleceń (punkt C2 audytu po Etapie 2, 15.11.2026):* `Akademik.akademik()` i `Akademik.podajStanAkademika()` używa już tylko `AkademikTest`, a `akademik()` łapie `Exception` i tylko loguje, wbrew zasadzie z kroku 2.6. Skoro ten krok przepisuje `Akademik`, usuniemy je razem z ich testami albo zastąpimy raportem z kroku 2.4. Te testy zapisują pliki w katalogu roboczym; jeśli któryś zostanie, dostanie `@TempDir` (punkt C5 audytu, 5.12.2026).

**3.3 ID z sekwencji bazy (P8).** `@Id @GeneratedValue(strategy = GenerationType.SEQUENCE)` w encjach i usunięcie `findLastId()`.

- *Podział (5.12.2026):* krok zebrał kilka dopisków, które zmieniają różne rzeczy (zapis rekordów, schemat, dane w bazie, wydajność), więc robimy go w czterech częściach, każda z własnym cyklem TDD i commitem. Gdy coś się zepsuje, łatwiej wtedy wskazać przyczynę.
  - *3.3a ID z sekwencji (P8, #3):* `@GeneratedValue(strategy = SEQUENCE)` z `@SequenceGenerator` w `Pokoj` i `Student`, osobna sekwencja dla każdej tabeli, `allocationSize = 1` (domyślne 50 rezerwuje numery paczkami, co przy naszym ruchu daje tylko dziury w numeracji po restarcie). Pole `id` zostaje typu `long`: Spring Data uznaje encję z `id = 0` za nową. Znikają `findLastId()` z obu repozytoriów, ich użycie w `StudentBean` i `PokojBean` oraz ręczne numerowanie w `DaneService.importuj`. W `src/main/sql` skrypt przejścia dla bazy w Tomcacie (sekwencje od `MAX(id) + 1`) i poprawione skrypty `create_*.sql`. Testy przestają ustawiać ID (około 50 wywołań `setId`) i biorą je z zapisanych obiektów, bo sekwencja nie wraca do 1 po `deleteAll()`, a Hibernate 6.6 może odrzucić zapis encji z ręcznie nadanym ID, którego nie ma w bazie (do sprawdzenia w czerwonej fazie). Czerwona faza: testy repozytoriów zapisują dwa nowe obiekty bez `setId` i oczekują dwóch rekordów o różnych ID.
  - *Wynik 3.3a (5.12.2026):* czerwona faza dała najpierw 3 dodatkowe problemy: `deleteAll()` pomija encje z `id = 0` (Spring Data uznaje je za nowe), więc rekordy testowe zostawały w bazie, a `testFindByPokoj` zależał od studenta zostawionego przez inny test; po poprawce 2 przewidziane błędy na 107. Zielona: sekwencje `pokoj_seq` i `student_seq`, bez `findLastId()`; beany dopisują do listy obiekt zwrócony przez `save()`, więc z ID z bazy. `DaneTestowe` zeruje ID przed zapisem i zapisuje obiekty w kolejności dawnych ID, więc przydziały w testach kwaterowania się nie zmieniły. `testMaxa` usunięty razem z `findLastId()` (106/106). W `src/main/sql` skrypt `przejscie_na_sekwencje.sql` dla istniejącej bazy (uruchomiony w Tomcacie), a skrypty nowej instalacji tworzą sekwencje i biorą z nich ID.
  - *3.3b Ograniczenia w bazie:* punkt *Ograniczenia w bazie* niżej, czyli `NOT NULL` na `student.imie`, `student.nazwisko` i `student.plec`, `UNIQUE` na `pokoj.numer_pokoju`, `CHECK (liczba_miejsc >= 1)` i jedna długość imienia i nazwiska. Ograniczenia zapisane w adnotacjach encji, żeby baza testowa (HSQLDB, schemat z encji) miała je tak samo jak PostgreSQL.
  - *Wynik 3.3b (6.12.2026):* długość imienia i nazwiska: 500 znaków, jak w `akademik.xsd` (stała `Student.MAKS_DLUGOSC_IMIENIA_NAZWISKA`; numer pokoju ma analogiczną `Pokoj.MAKS_DLUGOSC_NUMERU`). `CHECK` zapisany standardową adnotacją JPA 3.2 `@CheckConstraint` (przyszła z Hibernate 7 w kroku 4.1), ograniczenia mają nazwy takie jak w PostgreSQL (`pokoj_numer_pokoju_key`, `pokoj_liczba_miejsc_check`). `StudentBean` odrzuca za długie imię i nazwisko komunikatem, formularz ma `maxlength="500"`. Istniejąca baza dostaje ograniczenia skryptem `src/main/sql/ograniczenia.sql` (najpierw zapytania kontrolne, potem `ALTER TABLE` w jednej transakcji). Pięć testów zapisujących studenta bez płci zniknęło, bo baza już na to nie pozwala; zastąpił je test ograniczenia. Kod obsługi studenta bez płci (`findByPlecIsNull`, `NiekompletneDaneException`, meldunek „Bez określonej płci” w kwaterowaniu) stał się martwy i odszedł osobnym commitem „Porządki:” razem z obsługą komunikatów w `EksportBean` i `RaportBean`, które służyły tylko temu wyjątkowi (110 testów). Przegląd testów wyłapał też dwa ukryte kłopoty: `PokojRepositoryTest` zapisywał przed każdym testem pokój bez numeru i miejsc, a trzy klasy nie sprzątały po sobie, więc pokój „101” zostawał w bazie i przy `UNIQUE` psułby inne klasy. Zielona faza dała 1 niepowodzenie na 112: `DaneServiceTest.testImportWycofanyPrzyBledzie` wywoływał błąd zapisu nazwiskiem z 300 znaków, które przechodziło przez XSD (500), a nie mieściło się w HSQLDB (255). Po ujednoliceniu długości takiej niespójności już nie ma, więc test udaje awarię atrapą repozytorium, a `DaneService` z atrapą dostaje proxy z `TransactionInterceptor`, które obsługuje `@Transactional` jak bean Springa. Wynik: 112/112.
  - *3.3c Kody płci K i M:* punkt *Krótkie kody płci* niżej, razem z przepisaniem istniejących wierszy.
  - *Wynik 3.3c (9.12.2026):* `Plec` ma kody `K` i `M`, a `fromCode` szuka ich w pętli po `values()`, więc lista kodów jest w jednym miejscu. Kolumna `student.plec` to `char(1)`. Niespodzianka z fazy czerwonej: test odrzucenia nieznanego kodu przeszedł od razu, bo Hibernate 7 sam dodaje `CHECK` do kolumny enumeracji zapisywanej przez konwerter (przepuszcza każdą stałą przez `KonwerterPlci` i z wyników buduje warunek `IN`). Dlatego encja nie ma własnego `@CheckConstraint`; nazwane ograniczenie `student_plec_check` mają skrypty PostgreSQL. Istniejące bazy (`akademik` i `akademik_e2e`) przerobił skrypt `kody_plci.sql`: jedno `ALTER TABLE … TYPE char(1) USING (CASE …)` przepisuje wiersze i zmienia typ. Pierwszy krok z własnym testem E2E (`ImportIT.testPlciPoImporcie`, test pilnujący, bo w przeglądarce nic się nie zmienia). Skrypty dla Oracle zostały bez zmian (nieaktualne od 3.3a, decyzja w 4.3).
  - *3.3d LAZY zamiast EAGER:* punkt *Pobieranie powiązań* niżej. Do rozważenia: najpierw sprawdzimy, które strony czytają powiązania po zamknięciu transakcji, i dopiero wtedy zdecydujemy, czy zmiana się opłaca.
  - *Wynik 3.3d (9.12.2026):* zmiana się opłaciła, bo powiązania czytały poza transakcją tylko dwie strony. `Student.pokoj` i `Pokoj.zakwaterowani` są `LAZY`, a strony dostają dane z dwóch nowych metod z `@EntityGraph` (pobranie powiązania w tym samym zapytaniu, przez złączenie): `StudentRepository.wszyscyZPokojami()` dla tabeli kwaterunku na stronie głównej i `PokojRepository.wszystkieZMieszkancami()` dla ołówka w `pokoj.xhtml`. Zwykłe `findAll()` zostaje leniwe, więc raport, eksport i kwaterowanie (w transakcji) nie ciągną już powiązań, których nie potrzebują. `Akademik.zakwateruj()` dostał `@Transactional`, bo dopisuje studentów do list mieszkańców, a testy wołały go bez transakcji. Testy repozytoriów sprawdzają `Hibernate.isInitialized`: zwykły odczyt nie pobiera powiązania, nowe metody pobierają. Test E2E `PokojeIT.testOlowkaTylkoPrzyPustychPokojach` (test pilnujący).

- *Dlaczego:* dwóch użytkowników naraz może odczytać ten sam ostatni ID i obaj zapiszą `ID + 1`. Sekwencja w bazie wydaje numery atomowo.
- *Uwaga:* od kroku 2.1a pliki XML z importu nie zawierają ID (format `akademik.xsd` ich nie dopuszcza), więc import zawsze nadaje nowe. Dziś robi to `DaneService.importuj` (od 1, po skasowaniu starych danych); po tym kroku zrobi to sekwencja.
- *Issues:* [#3](https://github.com/szaroblekitny/akademik/issues/3) (closes). Po tym kroku ID w plikach wejściowych nie są już potrzebne do niczego. Issue chce, żeby program nadawał je sam, więc to przemawia za nadawaniem nowych.
- *Ograniczenia w bazie (dopisane 11.11.2026):* krok i tak zmienia tabele, więc przy okazji `NOT NULL` na kolumnie `student.plec`. Student bez płci nie trafia na listę kobiet ani mężczyzn, więc kwaterowanie go pomija, a eksport i raporty nie przechodzą przez schemat (błąd zgłoszony 11.11.2026, poprawiony w formularzu i w meldunku kwaterowania; baza ma to wykluczyć na stałe, także przy edycji wiersza). Z tego samego powodu `NOT NULL` na kolumnach `student.imie` i `student.nazwisko` (dopisane 13.11.2026): dziś pilnują tego tylko formularz i edycja wiersza w `StudentBean` oraz schemat importu, a baza powinna to wykluczyć niezależnie od drogi zapisu. `NOT NULL` nie odrzuca pustego napisu ani samych spacji; to zadanie `@NotBlank` z kroku 3.4. Dla pokoju (dopisane 15.11.2026, punkt B2 audytu po Etapie 2): `UNIQUE` na `pokoj.numer_pokoju` i `CHECK (liczba_miejsc >= 1)`; dziś pilnuje tego tylko `PokojBean`, a baza przyjęłaby dwa pokoje o tym samym numerze albo pokój bez miejsc. Do ujednolicenia także długość imienia i nazwiska (500 w XSD, 255 w HSQLDB, bez limitu w PostgreSQL; patrz 2.1a).
- *Krótkie kody płci (dopisane 5.12.2026, przy punkcie C5 audytu po Etapie 2):* w kolumnie `student.plec` zamiast napisów „Kobieta” i „Mezczyzna” zapisujemy `K` i `M`; długie napisy są zbędne. Zmiana obejmuje kody w enumeracji `Plec` (z nimi `fromCode` i `KonwerterPlci`), przepisanie istniejących wierszy (`UPDATE student SET plec = 'K' WHERE plec = 'Kobieta'` i to samo dla `M`), skrypty w `src/main/sql` oraz kolumnę: `char(1)` z `CHECK (plec IN ('K', 'M'))` obok `NOT NULL` z punktu wyżej. Pliki XML się nie zmieniają: schematy `akademik.xsd` i `raport.xsd` używają nazw `KOBIETA` i `MEZCZYZNA`, a nie kodów z bazy.
- *Pobieranie powiązań (dopisane 1.12.2026, punkt C4 audytu po Etapie 2):* `Student.pokoj` i `Pokoj.zakwaterowani` mają `FetchType.EAGER`, więc każde `findAll()` studentów dociąga też ich pokoje, a z nimi wszystkich mieszkańców (problem N+1 zapytań). C4 złagodził to paczką `hibernate.default_batch_fetch_size = 32` (zamiast 2). Skoro ten krok i tak zmienia encje, rozważymy `LAZY` (dla `@OneToMany` to domyślne ustawienie JPA) i jawne dociąganie (`JOIN FETCH` albo `@EntityGraph`) tam, gdzie powiązania są potrzebne. Przeszkoda: strony czytają `pokoj.zakwaterowani` po zamknięciu transakcji (np. `rendered="#{empty pokoj.zakwaterowani}"` w `pokoj.xhtml`), co przy `LAZY` dałoby `LazyInitializationException`.

**E2E Testy w przeglądarce (dopisane 6.12.2026, przed 3.3c).** Po każdym kroku ta sama lista do przeklikania w Tomcacie: pokoje, duplikat numeru, studenci, edycja wiersza, kwaterowanie, opróżnianie, import, eksport, raporty. Testy E2E (end-to-end, od końca do końca) robią to za nas: program steruje prawdziwą przeglądarką na działającej aplikacji. Od tego kroku każdy następny dopisuje swój test E2E zamiast listy do klikania.

- *Narzędzie:* Playwright for Java (Microsoft). Sam czeka na zakończenie żądań AJAX, co przy PrimeFaces oszczędza dużo kłopotów; ma nagrywarkę kliknięć (`codegen`), która podpowiada kod testu; działa z JUnit. Przy pierwszym uruchomieniu pobiera przeglądarkę (Chromium, kilkaset MB). Odrzucone: Selenium (czekanie na AJAX trzeba pisać samemu, testy częściej bywają niestabilne), HtmlUnit (słabo obsługuje JavaScript PrimeFaces), Arquillian (ciężki, dziś mało rozwijany).
- *Gdzie działają:* nie na Twoim Tomcacie i nie na bazie `akademik`, bo import czyści bazę. Wtyczka Cargo stawia na czas testów osobny Tomcat 11 z WAR-em i źródłem danych JNDI wskazującym osobną bazę `akademik_e2e` w lokalnym PostgreSQL, a po testach go zatrzymuje. Bazę zakłada jednorazowo skrypt w `src/main/sql` (hasło roli wpisujesz sam).
- *Jak uruchamiać:* klasy testów E2E mają końcówkę `IT` (Integration Test) i uruchamia je wtyczka Failsafe w `mvn verify`; zwykłe `mvn test` trwa tyle co dziś. Każdy test zaczyna od importu znanego pliku XML, więc zawsze startuje z tych samych danych i nie zależy od innych testów.
- *Pierwszy zestaw (najczęściej klikane ścieżki):* import pliku i liczby rekordów w komunikacie; dodanie pokoju i komunikat przy powtórzonym numerze; dodanie studenta, edycja wiersza i komunikat przy pustym nazwisku; kwaterowanie z komunikatem „Kwaterowanie udane” i przydziałami w tabeli, potem opróżnienie; eksport oraz raporty XML i HTML jako pliki do pobrania.
- *Rozstrzygnięte (6.12.2026):* Cargo używa zainstalowanego Tomcata 11 (konfiguracja „standalone” w `target`, więc instalacja i jej `conf` zostają nietknięte); hasło do bazy `akademik_e2e` jest we własnym `settings.xml` Mavena (`~/.m2/settings.xml`), poza repozytorium; pola formularzy dostają stałe `id` już w tym kroku, żeby testy łatwiej przetrwały przebudowę ekranów w 3.5.
- *Związki z innymi krokami:* przy przejściu na Spring Boot (4.2) Cargo zastąpi wbudowany Tomcat (`@SpringBootTest` z losowym portem), a testy Playwrighta zostaną prawie bez zmian. Osobna baza testowa to ta sama decyzja co w 4.4 (Testcontainers). Po logowaniu (3.7) testy będą musiały się logować.
- *Gotowe, gdy:* `mvn verify` stawia Tomcata, uruchamia testy E2E i zatrzymuje Tomcata, testy przechodzą, a ręczne sprawdzanie ogranicza się do tego, czego testy nie widzą (np. wygląd stron).

**3.4 Walidacja danych.** Adnotacje Bean Validation (`@NotBlank`, `@Min(1)`) na polach encji, żeby nie dało się zapisać pokoju z 0 miejsc ani studenta bez nazwiska. JSF pokaże błędy automatycznie przy formularzu. Potrzebna będzie implementacja walidacji, czyli zależność Hibernate Validator.

- *Luka do załatania (6.12.2026):* `PokojBean` przyjmuje dowolną liczbę miejsc od 1 wzwyż, a `akademik.xsd` pozwala na 1–20. Pokój z 25 miejscami zapisze się w bazie, ale eksport padnie na walidacji schematu (`NieprawidlowyPlikException`) i użytkownik trafi na stronę błędu zamiast dostać komunikat. Górna granica ma być jedna: w encji (`@Max`), w beanie i w schemacie.
- *Wynik 3.4 (10.12.2026):* reguły są w jednym miejscu, w adnotacjach Jakarta Validation na polach encji (`@NotBlank`, `@Size`, `@Min`, `@Max`, `@NotNull`) z komunikatami takimi jak na ekranie; zależność `hibernate-validator` 9.2, w testach implementacja EL `expressly` (w Tomcacie EL daje Tomcat). Sprawdzają je trzy warstwy: beany przez wspólny `Validator` (`LocalValidatorFactoryBean` w `AkademikConfiguration`, ręczne `bladDanychPokoju` i `bladImieniaLubNazwiska` zniknęły; ręcznie zostało tylko to, czego walidator nie sprawdzi bez bazy: zajęty numer i zamieszkany pokój), JSF przy edycji wiersza (pole powiązane z encją, więc `<f:validateLongRange>` zniknęło ze strony, inaczej byłyby dwa komunikaty) i Hibernate przed każdym zapisem (`ConstraintViolationException`, siatka bezpieczeństwa). Luka załatana: stała `Pokoj.MAKS_LICZBA_MIEJSC = 20` w `@Max` i w `CHECK (liczba_miejsc BETWEEN 1 AND 20)`; istniejące bazy przerobił skrypt `limit_miejsc.sql`. Testy ograniczeń bazy wstawiają wiersze zwykłym SQL, bo encję z błędem odrzuca walidator, zanim zapis dotrze do bazy; reguły encji sprawdza `WalidacjaEncjiTest`. Testy E2E: za dużo miejsc przy dodawaniu i przy edycji wiersza. Niespodzianka w Tomcacie: komentarz HTML w `h:panelGrid` dostał własną komórkę tabeli i przesunął pole formularza.

**3.5 Ręczne dodawanie, edycja i kasowanie rekordów.** Ekrany pokoi i studentów dostaną pełną obsługę: dodaj, popraw, usuń. To, co jest dziś na ekranach, sprawdzimy w kroku 1.6 i tu uzupełnimy braki.

- Ekran studentów nie ma przycisków kasowania (pokoje mają), więc trzeba je dodać, powinny być widoczne, ale nieaktywne, jeśli student jest zakwaterowany. To samo dotyczy przycisków kasowania dla pokojów.
- Na ekranie pokoi ołówek edycji (`p:rowEditor`) znika przy pokojach, w których ktoś mieszka. To wygląda jak błąd, bo nic nie mówi użytkownikowi. Robimy wyszarzony ołówek z podpowiedzią „Pokój zajęty, najpierw opróżnij akademik”. To samo dotyczy ołówka edycji studenta. Zakwaterowanego studenta nie można edytować.
- Pokoje są wyświetlane w przypadkowej kolejności (`findAll()` bez `ORDER BY`); mają być uporządkowane według numeru, tak jak studenci na stronie głównej od kroku 2.7. 

- W tym kroku poprawimy wygląd i zachowanie ekranów:
  - Zmienimy ogólną kolorystykę na błękitno-niebieską, obecnie cały ekran jest w zasadzie biały, teraz kolorem dominującym będzie jasno-błękitny.
  - Aplikacja rozciąga się na całą szerokość przeglądarki, przez co trzeba biegać wzrokiem z lewa na prawo prawie przez cały ekran. Można znacznie zmniejszyć szerokość. Dodatkowo zmniejszamy wysokość rekordów, tak żeby więcej mieściło się na ekranie.
  - W gruncie rzeczy studenci są prezentowani dwa razy w podobnym układzie: raz na strone głównej, a raz na stronie "Studenci", gdzie można wpisywać dane. Można to ograniczyć do jednej strony pokazującej stan akademika.
  - Żeby było łatwiej czytać rekordy, kolejne parzyste rekordy będą miały lekko ciemniejszy odcień tła.
  - Przyciski zrobimy jako menu z lewej strony, kolor ciemniejszy i ciemne litery. Menu będzie widoczne zawsze, więc nie będą konieczne przyciski "Do strony głównej".
  - Dodawanie nowego studenta i pokoju jako wyskakujące okienko, a nie pola pod rekordami danych. Przyciski dodawania jako pozycje menu. Po dodaniu rekordu okienko ma znikać, a wpisane dane znikać z jego pól (obecnie można było omyłkowo dodać dwóch jednakowych studentów klikając dwa razy "Zapisz").
  - Import: przycisk "Choose" jest zbędny: po prostu ma wyskoczyć okienko, gdzie wpisujemy nazwę pliku do zaimportowania.
  - Kwaterowanie nie musi wywoływać nowej strony, wystarczy przycisk "Opróżnienie akademika" w menu.
  - Raport HTML nie będzie eksportowany do pliku, tylko będzie wyświetlana strona z raportem, podobnym do obecnie eksportowanego.

- Znikną martwe znaczniki `<link href="akademik.css">` z nagłówków stron.
- Do wyglądu należy też czcionka z Google Fonts w `template/template.xhtml` (punkt C6 audytu po Etapie 2, 15.11.2026): każde wejście na stronę to zapytanie do zewnętrznego serwera (prywatność), a bez internetu czcionki nie ma. Zamiast niej czcionka w `resources` aplikacji albo systemowa.
- *Dodawanie studenta (zauważone przy 3.4, 10.12.2026):* w `student.xhtml` przycisk dodawania woła `addRow()`, gdy JSF nie wykrył błędu, więc błąd wykryty dopiero w beanie (np. imię z samych spacji) może dorysować pusty wiersz. Na ekranie pokoi rozwiązuje to odświeżenie całej tabeli zamiast `addRow()`.
- *Podział na etapy (13.12.2026):* każdy etap to osobny commit z fazą czerwoną, zieloną i sprawdzeniem w Tomcacie. Najpierw logika (etapy a i b, testy beanów i E2E), potem szkielet z menu (etap c), do którego etapy d i e dokładają pozycje (głównie testy E2E, bo zmieniają strony, a nie logikę).
  - *3.5a Kolejność pokoi i blokada edycji:* pokoje uporządkowane według numeru (sortowanie w Javie przez `PolskaKolejnosc`, jak na stronie głównej od 2.7, więc kolejność nie zależy od bazy); wyszarzony ołówek z podpowiedzią przy zajętym pokoju i przy zakwaterowanym studencie; bean sprawdza to samo w bazie, bo lista na ekranie mogła się zestarzeć. Przy okazji znika wymeldowywanie studenta przez `StudentBean.onRowEdit`, bo zakwaterowanego nie da się już edytować.
  - *Wynik 3.5a (13.12.2026):* `PokojBean.wczytaj()` sortuje kopię listy komparatorem `PolskaKolejnosc` (to porządek napisów, więc „20” stoi po „101”, tak jak na stronie głównej). `StudentBean.onRowEdit` najpierw sprawdza w bazie, czy student ma pokój; jeśli tak, daje komunikat i nic nie zapisuje, a `setPokoj(null)` tylko wyrównuje nieaktualny obiekt z listy do stanu w bazie. `p:rowEditor` nie ma atrybutu `disabled`, więc obok niego stoi `h:outputText id="edycjaZablokowana"` z ikoną `pi pi-pencil`, klasą `olowekNieaktywny` i podpowiedzią w `title`; na stronie jest zawsze jedno z dwojga. Niespodzianka w Tomcacie: ikona `ui-icon ui-icon-pencil` była pusta, bo motyw `saga` rysuje ją tylko wewnątrz `.ui-row-editor`; testy E2E tego nie wyłapały, bo sprawdzają element i podpowiedź, a nie wygląd. Podpowiedź przeglądarki pojawiała się z opóźnieniem, którego strona nie zmieni, więc pokazuje ją `p:tooltip globalSelector=".olowekNieaktywny" showDelay="100"` (tekst nadal w `title`). Testy: kolejność pokoi i edycja zakwaterowanego studenta w beanach, w E2E wyszarzony ołówek przy pokojach i studentach oraz kolejność pokoi.
  - *3.5b Kasowanie:* kosz przy studentach z okienkiem potwierdzenia, jak przy pokojach; kosz przy zajętym pokoju i zakwaterowanym studencie wyszarzony, bean też to sprawdza.
  - *Wynik 3.5b (13.12.2026):* `StudentBean.deleteStudent()` wzorowane na `deletePokoj()`: sprawdza w bazie, czy student mieszka w pokoju (wspólna metoda `zakwaterowanyWBazie()`, z której korzysta też `onRowEdit`), i wtedy daje komunikat zamiast kasowania. Strona studentów ma kolumnę z koszem i okienko potwierdzenia (`usunTak`, `usunNie`). Wyszarzony kosz zrobiony tak jak ołówek: przy zajętym pokoju i zakwaterowanym studencie zamiast przycisku `usun` stoi ikona `usunZablokowany` (`pi pi-trash`, klasa `koszNieaktywny`) z podpowiedzią w `title`, a `p:tooltip` obsługuje obie klasy. Rozważany wyłączony przycisk (`disabled`) odpadł: wyglądałby jak przycisk, ale przeglądarka nie wysyła do niego zdarzeń myszy, więc podpowiedź wymagałaby otoczki i sztuczki w CSS. Testy: kasowanie studenta zakwaterowanego i niezakwaterowanego w beanie, w E2E kasowanie studenta, wyszarzone kosze przy pokojach i studentach oraz identyfikatory okienka potwierdzenia.
  - *3.5c Szablon, menu i wygląd:* stałe menu z lewej strony w `template.xhtml` zamiast przycisków na stronie głównej, błękitna kolorystyka, węższa strona, niższe wiersze, co drugi wiersz ciemniejszy, czcionka bez Google Fonts, bez martwych `<link href="akademik.css">`. `PodstawaE2E` przechodzi na nawigację przez menu.
  - *Wynik 3.5c (17.12.2026):* `PodstawaE2E` zostało bez zmian, bo testy otwierają strony pod adresem, a nie przyciskami. Menu to `p:menu` w osobnym `h:form id="menu"` szablonu (formularzy JSF nie można zagnieżdżać), z sześcioma pozycjami nawigacji (`outcome`, czyli zwykłe odnośniki); bieżąca strona dostaje klasę `biezacaStrona` według `view.viewId`. Raporty zostały przyciskami na stronie głównej do 3.5e. Stopka z przyciskiem „Do strony głównej” zniknęła razem z `footer.xhtml`; strony błędów też mają menu. Tabele mają wbudowane w PrimeFaces `size="small"` i `stripedRows="true"`, a CSS zmienia tylko kolor pasków. Czcionka systemowa, taka jak w komponentach motywu `saga`. Martwe `<link href="akademik.css">` stały poza `ui:composition`, więc Facelets i tak ich nie wysyłał; zniknęły tylko ze źródeł. Kolory: tło `#d2e3f6` (wybrane z czterech próbek, bo pierwsze `#e3f0fb` wpadało w zieleń), menu `#9cc7ec` z ciemnym tekstem, bieżąca pozycja `#5f9fd8`, paski `#e8f1fb`, kolumna do 1100 px. Niespodzianka w Tomcacie: wiersz z koszem był wyższy, bo motyw daje okrągłemu przyciskowi 2,357rem, a ołówkowi 2rem; kosz ma teraz 2rem, a komórki z przyciskami mniejsze odstępy, więc wiersz ma tę samą wysokość z przyciskami i bez. Testy E2E: menu na każdej stronie z wyróżnioną bieżącą pozycją, przejście z menu, brak Google Fonts, paski w tabeli; identyfikatory pozycji menu zamiast przycisków strony głównej. Wygląd będzie się jeszcze zmieniał w 3.5d i 3.5e.
  - *3.5d Jedna strona studentów, dodawanie w okienkach:* `akademik.xhtml` i `student.xhtml` łączą się w jedną stronę stanu akademika (kolumna pokoju, edycja, kasowanie). „Nowy student” i „Nowy pokój” to pozycje menu otwierające okienko (`p:dialog`); po udanym zapisie okienko się zamyka, pola się czyszczą, tabela odświeża się w całości, co załatwia też `addRow()` i podwójne „Zapisz”. Przy okazji (zauważone przy 3.5a): `PokojBean.onAddNew` dopisuje nowy pokój na koniec listy, więc do ponownego wejścia na stronę stoi on poza kolejnością numerów; po dodaniu lista ma się wczytać na nowo albo wstawić pokój na właściwe miejsce. Strona „Pokoje” zostaje osobna. Robione w dwóch częściach: 3.5d1 (jedna strona studentów) i 3.5d2 (dodawanie w okienkach).
  - *Wynik 3.5d1 (17.12.2026):* `student.xhtml` zniknęła, strona główna `akademik.xhtml` ma tabelę studentów z kolumnami Pokój, Imię, Nazwisko, Płeć (tekstem, edycja przez przyciski wyboru), Id studenta (na końcu wiersza, na życzenie), ołówek i kosz; pod tabelą jeszcze okienko potwierdzenia kasowania i panel „Nowy student” (do 3.5d2). Menu ma pięć pozycji: „Studenci” z ikoną domku prowadzi na stronę główną. Kolejność (pokój, nazwisko, imię, bez pokoju na końcu) przeszła z `ZakwaterujBean` do `StudentBean.wczytaj()`, które czyta studentów razem z pokojami (`wszyscyZPokojami()`); `ZakwaterujBean` robi już tylko kwaterowanie i opróżnianie, a trzy jego testy listy zniknęły (kolejność sprawdza teraz `StudentBeanTest`). W fazie zielonej poprawiony test `ImportIT.testPlciPoImporcie`: komórka z edytorem zawiera też ukryte pola edycji, więc test czyta tylko widoczną część (`.ui-cell-editor-output`).
  - *3.5e Działania w menu:* kwaterowanie, opróżnienie akademika (z okienkiem potwierdzenia, bo cofnąć się go nie da), import, eksport i raporty jako pozycje menu; `kwateruj.xhtml`, `eksport.xhtml` i `import.xhtml` znikają. Import: przeglądarka nie da stronie przeczytać pliku z dysku na podstawie wpisanej nazwy, a nazwa wpisana ręcznie byłaby ścieżką na serwerze (luka: aplikacja czytałaby dowolny plik serwera), więc „Import” w menu od razu otwiera systemowe okno wyboru pliku, a po wyborze pokazuje obecne okienko potwierdzenia z nazwą pliku. Raport HTML to zwykła strona JSF z tabelą zbudowaną z danych, w wyglądzie aplikacji; arkusz XSLT przestaje być potrzebny. Raport XML i eksport zostają plikami do pobrania.
    - Uwaga z 3.5d1: na stronie głównej są dwa zestawy komunikatów, `glownemsgs`/`glownemsgsbledy` (raporty) i `form:msgs` (tabela studentów); komunikat bez wskazanego `update` może się pokazać w obu. Po przeniesieniu raportów do menu zostawić jeden zestaw.
- *Issues:* [#12](https://github.com/szaroblekitny/akademik/issues/12) (closes).

**3.6 Generator danych (opcjonalny).** Program pomocniczy tworzy pliki XML z losowymi pokojami i studentami w zadanej liczbie, np. 50 pokoi i 150 studentów.

- *Issues:* [#21](https://github.com/szaroblekitny/akademik/issues/21) (closes).
- *Po co:* do sprawdzania algorytmu na dużych danych i do ręcznych testów importu. Imiona i nazwiska będą losowane z krótkich list, a płeć dopasowana do imienia.
- *Nowość (Java 17):* `RandomGenerator` i `RandomGenerator.of("L64X128MixRandom")`, nowy interfejs generatorów liczb losowych, oraz `random.nextInt(1, 5)` z zakresem od-do. Opcjonalnie `java Generator.java` (Java 11) uruchamia plik źródłowy bez osobnej kompilacji.
- *Kolejność:* krok nie zależy od innych poza formatem XML z 2.1a. Można go zrobić wcześniej, np. przed 3.1, jeśli będzie potrzebny do testów algorytmu.

**3.7 Logowanie użytkowników (dopisane 11.11.2026, z przeglądu kodu).** Dziś aplikacja nie ma żadnego logowania: każdy, kto dotrze do adresu w sieci, może jednym importem skasować wszystkie dane albo usuwać pokoje. Krok dodaje uwierzytelnianie (kto to jest) i autoryzację (co mu wolno).

- *Propozycja:* bezpieczeństwo zarządzane przez kontener (container-managed security), czyli to, co daje sam Tomcat, bez nowych bibliotek. W `web.xml` `<security-constraint>` chroni wszystkie strony, `<login-config>` z metodą `FORM` wskazuje własną stronę logowania (`login.xhtml` z polami `j_username` i `j_password`), a `<security-role>` opisuje role. Użytkowników i hasła trzyma realm Tomcata: na początek `tomcat-users.xml`, docelowo `DataSourceRealm` z tabelą użytkowników w PostgreSQL.
- *Role:* np. `kierownik` (import, edycja, kasowanie, kwaterowanie) i `podglad` (strona główna, raporty, eksport). Bean może sprawdzić rolę przez `FacesContext.getCurrentInstance().getExternalContext().isUserInRole(...)`, a strona przez `rendered="#{request.isUserInRole('kierownik')}"`, żeby nie pokazywać przycisków, których użytkownik i tak nie może użyć. Ochrona musi być też po stronie serwera, nie tylko ukryte przyciski.
- *Hasła:* nigdy jawnym tekstem. Realm Tomcata ma `CredentialHandler` z funkcją skrótu dla haseł (np. PBKDF2); skrót tworzy narzędzie `digest.bat` z katalogu `bin` Tomcata.
- *Przy okazji:* przycisk „Wyloguj” (`HttpServletRequest.logout()` i unieważnienie sesji), zmiana identyfikatora sesji po zalogowaniu (Tomcat robi to sam, ochrona przed przejęciem sesji, session fixation), ciasteczko sesji z `HttpOnly` i `Secure` oraz HTTPS w Tomcacie, bo formularz logowania wysyła hasło. Ochronę przed CSRF (Cross-Site Request Forgery, podszywaniem się pod żądania zalogowanego użytkownika) daje już w dużej mierze `ViewState` JSF; do sprawdzenia przy imporcie, który kasuje dane.
- *Testy:* Spring nie zna ról Tomcata, więc testy beanów sprawdzą logikę ról przez mock `ExternalContext`; całość logowania sprawdzimy ręcznie w Tomcacie.
- *Kolejność i Etap 4:* krok nie zależy od pozostałych kroków Etapu 3. Przy przejściu na Spring Boot (4.2) logowanie można przenieść do Spring Security (`SecurityFilterChain`), które daje to samo w konfiguracji Javy oraz gotową ochronę przed CSRF.

**3.8 Przegląd dokumentacji Javadoc (dopisane 5.12.2026).** Użytkownik przejrzał wygenerowaną dokumentację i widzi w niej sporo niejasności do doprecyzowania.

- *Zakres:* opisy klas i metod w `src/main/java` (także `package-info.java`): czy mówią, co metoda robi i po co, a nie tylko powtarzają jej nazwę; czy `@param`, `@return` i `@throws` zgadzają się z kodem; czy nie zostały opisy nieaktualne po zmianach z Etapów 1–3 (np. javadoc `StudentBean.onRowEdit` wspomina `p:cellEditor`); wzmianki o historii (kroki planu, punkty audytu, issues, decyzje użytkownika, daty zgłoszeń) do usunięcia, bo Javadoc opisuje działający program, a historia jest w planie, audycie i commitach (zasada użytkownika z 5.12.2026; od kroku 3.2 nowy Javadoc pisany już bez nich); literówki i brakujące polskie znaki (np. „właściwosci”, „podaczas”, „wyswietlająca”); jednolity zapis autora (`Wojciech Zaręba` i `Wojtek Zaręba`).
- *Jak:* najpierw lista niejasności zauważonych przez użytkownika, potem `mvn javadoc:javadoc` z ostrzeżeniami doclint (brakujące opisy, złe odnośniki `{@link}`, błędny HTML) jako lista kontrolna. Poprawki tylko w komentarzach, bez zmian w działaniu kodu.
- *Kolejność:* ostatni krok etapu, bo 3.2–3.7 zmieniają `Akademik`, encje i beany, więc wcześniejszy przegląd trzeba by powtarzać.

**Gotowe, gdy:** test z 3.1 przechodzi, nowe rekordy dostają ID z sekwencji, formularze odrzucają błędne dane, pokoje i studentów da się dodawać, poprawiać i usuwać z ekranu, do aplikacji wchodzi się dopiero po zalogowaniu, a dokumentacja Javadoc opisuje kod jasno i zgodnie ze stanem po zmianach.

## Etap 4 (opcjonalny): Spring Boot i nowoczesne narzędzia

Cel: projekt wygląda jak typowa aplikacja Springa z 2026 roku. Ten etap daje najwięcej nauki, bo tak dziś pisze się aplikacje w pracy. Aktualne wersje (Maven Central, listopad 2026): Spring Framework 7.0.10, Spring Boot 4.1.2, Hibernate 7.4, JoinFaces 6.1.2.

**4.1 Najpierw Spring 7 bez Boota.** Podbicie Springa z 6.2 do 7.0 i Hibernate do 7.x jako osobny krok. Mniejsza zmiana, łatwiej znaleźć przyczynę, jeśli coś pęknie.

- *Powód zrobienia przed końcem Etapu 3:* CVE-2026-59281 ([GHSA-549f-4rpc-3rw9](https://github.com/advisories/GHSA-549f-4rpc-3rw9)), XSS (Cross-Site Scripting, wstrzyknięcie HTML lub JavaScriptu do strony) w `spring-web` przez `EscapedErrors`. Podatne są wersje do 6.2.19 włącznie. Poprawka 6.2.20 jest tylko w płatnym wsparciu (Enterprise Support), a w wersji open source dopiero w 7.0.9. Akademik nie używa Spring MVC ani `Errors`, więc realne ryzyko jest znikome, ale podatna biblioteka trafiała do WAR-a.
- *Wersje:* Spring Framework 7.0.11, Spring Data JPA 4.1.3, Hibernate 7.4.15.Final (z tym zestawem Spring Data JPA 4.1.3 jest budowane), JPA 3.2.0 (przychodzi z Hibernate'em). Linię Spring 7.1 i Spring Data 4.2 zostawiamy na później. JUnit 6.0.3 (z nim też jest budowane Spring Data JPA 4.1.3) zamiast 5.14: `SpringExtension` ze Springa 7 woła metodę `ExtensionContext.Store.computeIfAbsent(…, Function, Class)`, której JUnit 5 nie ma. Z JUnit 5.14 każda klasa testów ze Springiem kończyła się błędem `NoSuchMethodError`. Atomikos zostaje na 6.0.0. Hibernate 7 nadal ma platformę JTA `Atomikos` i wszystkie klucze z `MainConfiguration.hibernateProperties()`. Kod nie wymagał zmian, tylko komentarze. Wersja aplikacji: 0.81-SNAPSHOT → **0.82-SNAPSHOT** (WAR `akademik##0.82-SNAPSHOT.war`).
- *Uwaga o bazie:* gałąź z tym krokiem wyszła z `master`, bez kroku 3.3a, więc w Tomcacie nadawała ID po staremu (`MAX(id) + 1`) i wyprzedziła sekwencje założone w 3.3a. Przed wdrożeniem kodu z sekwencjami trzeba je przestawić za największe ID: `SELECT setval('public.pokoj_seq', COALESCE(MAX(id),0)+1, false) FROM public.pokoj;` i to samo dla `student_seq` i `public.student`.

**4.2 Przejście na Spring Boot.** Boot zastępuje większość ręcznej konfiguracji „autokonfiguracją”: wykrywa biblioteki w classpath i sam tworzy dla nich beany.

| Dziś (ręcznie) | Po migracji (Boot) |
| --- | --- |
| `MainConfiguration`: `DataSource` z JNDI, `EntityManagerFactory`, Atomikos, `JtaTransactionManager` | kilka linii w `application.properties`; zwykłe transakcje JPA bez JTA |
| `web.xml` z listenerami Springa i `FacesServlet` | brak `web.xml`; JoinFaces rejestruje JSF |
| plik WAR wdrażany do zewnętrznego Tomcata | wykonywalny JAR (Java Archive) z wbudowanym Tomcatem: `java -jar akademik.jar` |
| wersje każdej biblioteki wpisane w `pom.xml` | jeden rodzic `spring-boot-starter-parent` dobiera zgodne wersje |
| `log4j2.xml` + kilka zależności logowania | domyślnie Logback, konfiguracja w `application.properties` |

- *Objaśnienie JTA:* Atomikos jest potrzebny tylko wtedy, gdy jedna transakcja obejmuje kilka zasobów naraz (np. dwie bazy albo bazę i kolejkę JMS, czyli Jakarta Messaging, standard kolejek komunikatów). Akademik ma jedną bazę, więc wystarczy zwykły `JpaTransactionManager`. Jeśli chcesz ćwiczyć JTA, zostawimy go świadomie.
- *Decyzja do podjęcia:* usuwamy Atomikos, czy zostawiamy go do ćwiczenia transakcji rozproszonych? Ten sam wniosek ma punkt B6 audytu po Etapie 2 (`AUDYT-ETAP2.md`, 13.11.2026).
- *Do sprawdzenia przed startem:* zgodność JoinFaces 6.1 i PrimeFaces 15 z Bootem 4.1.
- *Sterownik JDBC (dopisane 6.12.2026):* przy każdym zatrzymaniu aplikacji Tomcat ostrzega, że aplikacja zarejestrowała `org.postgresql.Driver` i go nie wyrejestrowała, więc zrobił to za nią (w `catalina.*.log` od 15.11.2026, a od kroku E2E także w `mvn verify`). Przyczyna: źródło danych jest globalne, czyli należy do serwera, a sterownik leży w WAR-ze. Po przejściu na Boota pulę połączeń tworzy sama aplikacja i problem znika. Gdyby Etap 4 się odsunął: sterownik do `lib` Tomcata (oraz do classpath Cargo), w `pom.xml` zakres `provided`.
- *Issues:* [#22](https://github.com/szaroblekitny/akademik/issues/22) (closes). Ustawienia Hibernate'a z `MainConfiguration.hibernateProperties()` trafią do `application.properties` jako `spring.jpa.properties.hibernate.*`. Gdyby Etap 4 miał poczekać, da się to zrobić wcześniej bez Boota: plik `hibernate.properties` w zasobach i `@PropertySource` w konfiguracji.

**4.3 Flyway zamiast luźnych skryptów SQL.** Skrypty z `src/main/sql` staną się migracjami `V1__schemat.sql`, `V2__dane.sql`. Flyway uruchomi je przy starcie aplikacji i zapamięta w tabeli, które już wykonał. Skrypty dla Oracle można usunąć albo zostawić jako osobny zestaw.

- *Issues:* [#23](https://github.com/szaroblekitny/akademik/issues/23) (closes). Kolejna migracja, `V3__nazwy_tabel.sql`, zmieni nazwy: `pokoj` → `pokoje`, `student` → `studenci`, kolumna `zakwaterowani` → `pokoj_id`. Encje dostaną `@Table(name = "pokoje")`, `@Table(name = "studenci")` i `@JoinColumn(name = "pokoj_id")`. Właśnie do takich zmian służy Flyway: istniejąca baza dostaje `ALTER TABLE ... RENAME`, a dane zostają.

**4.4 Testcontainers zamiast HSQLDB.** Testy uruchomią prawdziwy PostgreSQL w kontenerze Dockera. HSQLDB zachowuje się inaczej niż PostgreSQL (typy, sekwencje), więc test może przejść na HSQLDB i paść w produkcji. Wymaga Docker Desktop. *Uwaga:* Dockera obecnie nie ma. Przed tym krokiem trzeba zdecydować, czy go instalować, czy np. testować na lokalnym PostgreSQL w osobnej bazie testowej.

**4.5 Opcjonalnie: alternatywa dla JSF.** JSF jest dziś niszowy. Jeśli chcesz poznać popularniejsze podejście, można dodać drugi interfejs: REST API (Representational State Transfer, usługi wymieniające dane, zwykle JSON, przez zwykłe żądania HTTP; w Springu `@RestController`) albo strony w Thymeleaf. Logika w `core` i serwisy z Etapu 2 zostaną bez zmian, i to dobrze pokazuje sens warstw.

**Gotowe, gdy:** `mvn spring-boot:run` uruchamia aplikację, a testy działają na PostgreSQL w kontenerze.

## Słowniczek nowości w Javie

To są nowości, które pojawią się w kodzie podczas prac. Każdą omówię szerzej przy pierwszym użyciu.

| Element | Od Javy | Przykład | Po co |
| --- | --- | --- | --- |
| try-with-resources | 7 | `try (var in = plik.getInputStream()) { ... }` | automatyczne zamykanie strumieni |
| lambdy i referencje metod | 8 | `studenci.forEach(s -> s.setPokoj(null))`, `Pokoj::getLiczbaMiejsc` | krótki kod zamiast klas anonimowych |
| strumienie (Stream API) | 8 | `pokoje.stream().filter(p -> p.getLiczbaMiejsc() > 1).toList()` | przetwarzanie kolekcji bez ręcznych pętli |
| `Optional` | 8 | `repo.findById(id).orElseThrow()` | jawne „może nie być wyniku” zamiast `null` |
| `var` | 10 | `var pokoje = pokojRepo.findAll();` | kompilator sam ustala typ zmiennej lokalnej |
| wyrażenia `switch` | 14 | `String s = switch (plec) { case KOBIETA -> "K"; case MEZCZYZNA -> "M"; };` | `switch` zwraca wartość, bez `break` |
| bloki tekstowe | 15 | `"""` wieloliniowy tekst `"""` | czytelny XML i SQL w testach |
| `record` | 16 | `record WynikKwaterowania(boolean udane, String komunikat) {}` | niezmienne klasy danych bez boilerplate'u |
| `instanceof` z wzorcem | 16 | `if (obj instanceof Pokoj p) { p.getId(); }` | bez dodatkowego rzutowania |
| `Stream.toList()` | 16 | `stream.toList()` | krócej niż `collect(Collectors.toList())` |
| wzorce typów w `switch` | 21 | `switch (obj) { case Pokoj p -> ...; case Student s -> ...; }` | rozpoznanie typu bez łańcucha `if`-ów (przyda się w `pobierzZPliku`) |
| kolekcje sekwencyjne | 21 | `lista.getFirst()`, `lista.getLast()` | zamiast `get(0)` i `get(size() - 1)` |

## Dziennik postępu

Po każdym kroku aktualizuję status i dopisuję skrót commita. Statusy: do zrobienia, w toku, zrobione, pominięte.

| Krok | Opis | Issues | Status | Commit |
| --- | --- | --- | --- | --- |
| 1.1 | Podbicie Mockito (+ ByteBuddy 1.17.7, JaCoCo 0.8.16) |  | zrobione | 1c29a35 |
| 1.2 | Wtyczki Maven i kompilator `release` |  | zrobione | 0b3964e |
| 1.2a | Migracja 10 klas testów na JUnit 5, usunięcie JUnit Vintage |  | zrobione | cdb193b, 04225a9 |
| 1.2b | Ostrzeżenia: statyczny `BeanPostProcessor`, XStream bez `Unsafe` (ostrzeżenie z XStreama zostaje) |  | zrobione | e166b4a |
| 1.3 | Poprawka `compareTo` |  | zrobione (TDD: czerwona 6 porażek, zielona 40/40) | 819a9b2 |
| 1.4 | Dialekt Hibernate (klasa `PostgreSQL10Dialect` nie istniała) |  | zrobione, sprawdzone w Tomcacie w 1.6 | 38cbab1 |
| 1.5 | Przestrzenie nazw JSF, `web.xml` 6.0 |  | zrobione, sprawdzone w Tomcacie w 1.6 | 4521296 |
| 1.6 | Uruchomienie w Tomcacie |  | zrobione: Tomcat 11 + Weld, PostgreSQL 18, wszystkie ekrany przeklikane | 97cd531, e008b10 |
| 1.7 | Plik logu w `logs` Tomcata | #17 | zrobione, sprawdzone w Tomcacie | 72ae1d4 |
| 2.1 | `DaneService` |  | zrobione (TDD: czerwona 4 porażki, zielona 42/42) | eb5a00a |
| 2.1a | JAXB zamiast XStream | #7 | zrobione (część 1: czerwona 4 porażki, zielona 46/46; część 2: czerwona 5 porażek i 2 błędy, zielona 45/45) | 1ac0212 (część 1), bd81a60 (część 2) |
| 2.2 | Eksport do XML | #8 (refs) | zrobione (TDD: czerwona 1 porażka i 1 błąd, zielona 47/47; sprawdzone w Tomcacie) | d565d42 |
| 2.3 | Import do bazy | #3 (refs) | zrobione (TDD: czerwona 3 porażki, zielona 51/51; sprawdzone w Tomcacie) | aa26d8c |
| 2.4 | Raport XML | #8 (closes) | zrobione (TDD: czerwona 2 porażki i 3 błędy, zielona 56/56; sprawdzone w Tomcacie) | 2a9ba29, d690854 (poprawka) |
| 2.5 | Raport HTML przez XSLT |  | zrobione (TDD: czerwona 4 porażki na 60, zielona 60/60; poprawki danych studenta i zabezpieczenie raportów: 69/69; sprawdzone w Tomcacie) | 6d94b75 (poprawka), a97317a |
| 2.6 | Testy importu, eksportu i raportu |  | zrobione (przegląd JaCoCo, 6 testów charakteryzujących, zasada obsługi błędów; 75/75) | e198a07 |
| 2.7 | Sortowanie strony głównej | #16 | zrobione (TDD: czerwona 1 porażka, zielona 76/76) | d61c690 |
| 3.1 | Test słabości algorytmu |  | zrobione (6 przypadków, 3 niezaliczone; do 3.2 `@Disabled`) | 8b10397 |
| 3.2 | Nowy algorytm kwaterowania |  | zrobione: algorytm (TDD: czerwona 6 porażek na 105, zielona 105/105); `WynikKwaterowania` (C1; czerwona 3 porażki na 107, zielona 107/107); C2 (2 testy mniej, 105/105; sprawdzone w Tomcacie) | 7dc83ae (algorytm), 3ea2894 (C1), cc5e8e9 (C2) |
| 3.3a | ID z sekwencji | #3 | zrobione (TDD: czerwona 2 błędy na 107, zielona 106/106; sprawdzone w Tomcacie) | 302ce4d |
| 3.3b | Ograniczenia w bazie |  | zrobione (TDD: czerwona 6 porażek i 3 błędy na 112, zielona 112/112; sprawdzone w Tomcacie) | d35b625 |
| E2E | Testy w przeglądarce: Playwright, osobny Tomcat (Cargo) i baza `akademik_e2e` |  | zrobione: E2E-1 (infrastruktura i `StronaGlownaIT`; 110/110 i 1/1 IT); E2E-2 (stałe `id`, TDD: czerwona 23 porażki na 37 IT, zielona 37/37); E2E-3 (11 scenariuszy od importu pliku, TDD: czerwona 3 błędy na 48 IT, zielona 48/48); sprawdzone w Tomcacie | 0db14fb (E2E-1), 0ea1847 (E2E-2), 40d9e0f (E2E-3) |
| 3.3c | Kody płci K i M |  | zrobione (TDD: czerwona 3 porażki i 1 błąd na 114, zielona 114/114 i 49/49 IT; migracja obu baz; sprawdzone w Tomcacie) | 4825a73 |
| 3.3d | LAZY zamiast EAGER |  | zrobione (TDD: czerwona 3 porażki na 118 i 50/50 IT, zielona 118/118 i 50/50 IT; sprawdzone w Tomcacie) | 1ba22ba |
| 3.4 | Walidacja danych |  | zrobione (TDD: czerwona 17 porażek na 138 i 2 na 52 IT, zielona 138/138 i 52/52 IT; migracja obu baz; sprawdzone w Tomcacie) | 32f64a5 |
| 3.5a | Kolejność pokoi i blokada edycji | #12 (refs) | zrobione (TDD: czerwona 2 porażki na 140 i 3 na 54 IT, zielona 140/140 i 54/54 IT; sprawdzone w Tomcacie) | a1b7bb7 |
| 3.5b | Kasowanie studentów i blokada kasowania | #12 (refs) | zrobione (TDD: czerwona 2 porażki na 142 oraz 4 porażki i 1 błąd na 59 IT, zielona 142/142 i 59/59 IT; sprawdzone w Tomcacie) | e774e00 |
| 3.5c | Szablon, menu i wygląd | #12 (refs) | zrobione (TDD: czerwona 20 porażek i 1 błąd na 74 IT, zielona 74/74 IT, testy jednostkowe bez zmian 142/142; sprawdzone w Tomcacie) | ace1c82 |
| 3.5d1 | Jedna strona studentów | #12 (refs) | zrobione (TDD: czerwona 2 porażki na 144 testach jednostkowych oraz 21 porażek i 4 błędy na 72 IT, zielona 141/141 i 72/72 IT po poprawce testu płci; sprawdzone w Tomcacie) | |
| 3.5d2 | Dodawanie w okienkach | #12 (refs) | do zrobienia | |
| 3.5e | Działania w menu, raport HTML jako strona | #12 (closes) | do zrobienia | |
| 3.6 | Generator danych (opcjonalny) | #21 | do zrobienia | |
| 3.7 | Logowanie użytkowników |  | do zrobienia | |
| 3.8 | Przegląd dokumentacji Javadoc |  | do zrobienia | |
| 4.1 | Spring 7 i Hibernate 7 |  | zrobione przed końcem Etapu 3 z powodu CVE-2026-59281 (97/97 zielonych; sprawdzone w Tomcacie) | 07a5016 |
| 4.2 | Spring Boot 4 + JoinFaces | #22 | do zrobienia | |
| 4.3 | Flyway | #23 | do zrobienia | |
| 4.4 | Testcontainers |  | do zrobienia | |
| 4.5 | REST API lub Thymeleaf |  | do zrobienia | |
