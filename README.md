Akademik
========

[![Tests](https://github.com/szaroblekitny/akademik/actions/workflows/testy.yml/badge.svg)](https://github.com/szaroblekitny/akademik/actions/workflows/testy.yml)

A simple JSF (Jakarta Faces) application that assigns dormitory rooms to students
automatically. Women and men are housed in separate rooms. I use it to learn Spring and
other Java technologies. The user interface and the code comments are in Polish :-)

Features: managing rooms and students, automatic room assignment, import and export of
data as XML, and a room assignment report in XML or HTML.

Technologies: Jakarta EE 11 (Faces 4.1/Mojarra, CDI/Weld), PrimeFaces 15, Spring 7.1
with Spring Data JPA, Spring Security 7.2, Hibernate 7.4, JTA transactions (Atomikos, XA),
PostgreSQL. Tests: JUnit 6, Mockito, Playwright.

Requirements
------------

- JDK 21 or newer
- Maven 3.9+
- Apache Tomcat 11 (Tomcat 10.1 is not enough: the application needs Jakarta EE 11)
- PostgreSQL (tested with version 18)

Setup
-----

### 1. Database

Run the setup script once as the `postgres` superuser, from the `akademik` directory
(the one with `pom.xml`). It creates the `tomcat` role (and asks for its password), the
`akademik` database and the tables with sample data:

    psql -U postgres -f src/main/sql/setup_postgres.sql

On Windows, run `chcp 65001` first so that Polish characters display correctly: the SQL
scripts switch psql to UTF-8 (`\encoding UTF8`), and the application and Tomcat logs are
UTF-8 as well. Prefer passwords without Polish letters, because the Windows console in
this mode does not always pass typed non-ASCII characters correctly.

Only logged-in users can use the application. Users live in the `uzytkownik` table, with
passwords stored as salted BCrypt hashes; no passwords or hashes are in the repository.
Add at least one user. The script asks for the login, the role and the password, and
stores only the hash (computed by the PostgreSQL `pgcrypto` extension). Note that psql
shows the password on screen while you type it:

    psql -U postgres -d akademik -f src/main/sql/dodaj_uzytkownika.sql

To change a user's password later, run `zmien_haslo.sql` the same way; the new password
works from the next login:

    psql -U postgres -d akademik -f src/main/sql/zmien_haslo.sql

Roles: `KIEROWNIK` has full access. `PODGLAD` can view the Students, Rooms and Report
pages and create the export and XML report files, but cannot add, edit, delete,
accommodate students, empty the dormitory or import data: those menu items, dialogs and
the edit and delete columns are hidden, and the services refuse such calls as well.

#### Upgrading an existing database

A database created by the current setup script needs none of this. An older one needs the
scripts added after it was created. Make a backup and stop Tomcat, then run the scripts in
this order, one at a time, as the `tomcat` role, which owns the tables:

    psql -U tomcat -d akademik -f src/main/sql/przejscie_na_sekwencje.sql

| Order | Script | Needed if the database was created before | What it does |
|---|---|---|---|
| 1 | `przejscie_na_sekwencje.sql` | 2026-12-05 | sequences for room and student IDs |
| 2 | `ograniczenia.sql` | 2026-12-06 | required fields, unique room numbers, length limits |
| 3 | `kody_plci.sql` | 2026-12-09 | one-letter sex codes, `K` and `M` |
| 4 | `limit_miejsc.sql` | 2026-12-10 | at most 20 places in a room |
| 5 | `create_uzytkownik.sql` | 2026-12-20 | table of application users |
| 6 | `wersje.sql` | 2026-12-23 | record version columns |
| 7 | `trigger_wersji.sql` | 2026-12-26 | triggers that increase the versions |
| 8 | `limit_czekania.sql` | 2026-12-26 | 5-second limit on waiting for a lock |
| 9 | `id_bigint.sql` | 2026-12-26 | `bigint` identifiers, full foreign key check |

If you do not know when the database was created, run all of them. A script that was already
applied either changes nothing or stops with an "already exists" error, which you can ignore.
Any other error means that the script needs attention: scripts 2 to 4 first list the rows that
break the new rules, so correct those rows and run the script again.

After script 5, add at least one user as described above. Then start Tomcat.

### 2. Tomcat data source

The application uses JTA transactions managed by Atomikos. Tomcat provides an XA data
source, and Atomikos builds its own connection pool on top of it, so every connection
takes part in the current transaction.

Copy the PostgreSQL JDBC driver to Tomcat's `lib` directory, because Tomcat creates the
data source from the driver's factory when it starts. The WAR does not contain the driver.
Use the version from `pom.xml` (`postgresql-jdbc.version`), for example from your local
Maven repository:

    copy %USERPROFILE%\.m2\repository\org\postgresql\postgresql\42.7.15\postgresql-42.7.15.jar %CATALINA_HOME%\lib\

When the driver version in `pom.xml` changes, replace the JAR in `lib` and restart Tomcat.

Then add a global JNDI resource to `<GlobalNamingResources>` in Tomcat's `conf/server.xml`.
Use the password you set for the `tomcat` role:

```xml
<Resource name="jdbc/akademik" auth="Container"
          type="org.postgresql.xa.PGXADataSource"
          factory="org.postgresql.xa.PGXADataSourceFactory"
          serverName="localhost" portNumber="5432" databaseName="akademik"
          user="tomcat" password="CHANGE_ME" />
```

The application links to this resource in `META-INF/context.xml`. With a single database
Atomikos commits in one phase, so PostgreSQL does not need `max_prepared_transactions`.
Atomikos writes its transaction log files (`tmlog*`) to Tomcat's `logs` directory.

### 3. Build and deploy

    mvn test                   # unit tests, need the akademik_test database (see below)
    mvn package                # tests and builds target/akademik##<version>.war
    mvn package -DskipTests    # builds the WAR without a test database

The unit tests use their own PostgreSQL database, `akademik_test`, and delete its data.
Create it once, then create the tables (the `tomcat` role must already exist, see step 1).
Run the second command again whenever the table scripts change; it recreates everything
from scratch and refuses to run in any other database:

    createdb -U postgres -O tomcat -E UTF8 -T template0 akademik_test
    psql -U tomcat -d akademik_test -f src/main/sql/setup_test.sql

The tests take the password of the `tomcat` role from the `akademik.e2e.haslo` property in
`~/.m2/settings.xml` (see step 4). Outside Maven, for example in an IDE, set the
`AKADEMIK_TEST_HASLO` environment variable instead. Do not run the tests twice at the same
time, because both runs would use the same database. At startup Hibernate checks that the
tables match the entities.

GitHub Actions runs the unit tests, builds the WAR and checks the code coverage on every
pull request and every push to `master` (`.github/workflows/testy.yml`), with a temporary
PostgreSQL. The end-to-end tests described
below also need Tomcat and a browser, so they run only locally.

Copy the WAR to Tomcat's `webapps` directory and start Tomcat. The application runs at
<http://localhost:8080/akademik/>. Tomcat treats the part after `##` as the application
version, not as part of the address (parallel deployment). When you copy a newer version
next to the old one, new sessions go to the newer version, while existing sessions finish
on the old one.

The application log goes to `logs/akademik.log` in the Tomcat directory. The error page shows
an error number (`Numer błędu`); search the log for it to find the exception and its stack trace.

### 4. End-to-end tests in a browser

Classes ending in `IT` drive a real browser (Playwright, Chromium) through the running
application. `mvn verify` builds the WAR, starts a separate Tomcat with it (Cargo plugin,
ports 8180 and 8105, so your own Tomcat on 8080 can keep running), runs the tests
(Failsafe plugin) and stops that Tomcat. The test Tomcat uses your Tomcat installation
(`CATALINA_HOME`), but its configuration lives in `target/tomcat-e2e`, so your `conf`
stays untouched. The tests use their own database, `akademik_e2e`, because they replace
its data.

One-time setup:

1. Create the database (the `tomcat` role must already exist, see step 1):

       psql -U postgres -f src/main/sql/setup_e2e.sql

   If you created `akademik_e2e` earlier, upgrade it like the `akademik` database (see
   "Upgrading an existing database" in step 1), with `-d akademik_e2e`. If it was created
   before 2026-12-23, also add the constraint used by the failed import test:

       psql -U tomcat -d akademik_e2e -f src/main/sql/ograniczenie_e2e.sql

2. Put the password of the `tomcat` role in your Maven settings, `~/.m2/settings.xml`
   (outside the repository). If the password contains `&`, `<` or `"`, write them as
   `&amp;`, `&lt;` and `&quot;`, because it ends up in an XML file:

   ```xml
   <settings>
     <profiles>
       <profile>
         <id>akademik-e2e</id>
         <properties>
           <akademik.e2e.haslo>CHANGE_ME</akademik.e2e.haslo>
           <akademik.e2e.uzytkownik>CHANGE_ME</akademik.e2e.uzytkownik>
           <akademik.e2e.hasloUzytkownika>CHANGE_ME</akademik.e2e.hasloUzytkownika>
           <akademik.e2e.uzytkownikPodglad>CHANGE_ME</akademik.e2e.uzytkownikPodglad>
           <akademik.e2e.hasloPodglad>CHANGE_ME</akademik.e2e.hasloPodglad>
         </properties>
       </profile>
     </profiles>
     <activeProfiles>
       <activeProfile>akademik-e2e</activeProfile>
     </activeProfiles>
   </settings>
   ```

   The other properties are the logins and passwords of two test users: most tests log in
   as the first one, and the read-only tests as the second one. Create both users in the
   `akademik_e2e` database, the first with the `KIEROWNIK` role and the second with the
   `PODGLAD` role, using the same logins and passwords (run the script once per user):

       psql -U postgres -d akademik_e2e -f src/main/sql/dodaj_uzytkownika.sql

   Failsafe passes these properties to the tests as system properties, so the test
   password also appears in the reports in `target/failsafe-reports`.

3. Install the Chromium browser for Playwright (about 200 MB, into your user directory).
   The tests use only Chromium and do not download browsers themselves:

       mvn exec:java "-Dexec.mainClass=com.microsoft.playwright.CLI" "-Dexec.classpathScope=test" "-Dexec.args=install chromium"

   Run it again after upgrading Playwright in `pom.xml`: a new Playwright version needs
   a new browser build.

Then:

    mvn verify

Before starting Tomcat, Maven checks that all five properties are set and that
`CATALINA_HOME` points to Tomcat, and lists everything that is missing.

To skip the end-to-end tests, together with their Tomcat, set `e2e.pomin` to `true` for
that run. None of the setup above is needed then, except the `tomcat` password for the unit
tests. The unit tests, the WAR and the code coverage check still run:

    mvn verify "-De2e.pomin=true"

The filled-in `server.xml` with the password is written to
`target/tomcat-e2e-conf`, which Git ignores; `mvn clean` removes it.

Development notes
-----------------

The ongoing refactoring plan, with a progress log, is in [PLAN.md](PLAN.md) (in Polish).

What the application does and how its JTA/XA transactions work, with a diagram, is described
on the [project page](https://szaroblekitny.github.io/akademik/opis.html) (in Polish). GitHub Pages
publishes it from [opis.html](opis.html) on the `master` branch.

License
-------

The project is under Simple Public License 2.0 (see [LICENSE.TXT](LICENSE.TXT)).
