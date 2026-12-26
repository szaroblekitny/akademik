-- Baza dla testów w przeglądarce (E2E): osobna od bazy akademik, bo testy czyszczą dane importem.
--
-- Uruchamiać jako superużytkownik postgres, z katalogu akademik (tego z pom.xml), w PowerShellu:
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -f src\main\sql\setup_e2e.sql
--
-- Co robi:
--   1. zakłada bazę akademik_e2e, której właścicielem jest istniejąca rola tomcat
--      (tę zakłada setup_postgres.sql),
--   2. w tej bazie, jako tomcat, tworzy puste tabele tymi samymi skryptami co dla bazy akademik,
--   3. dodaje ograniczenie potrzebne testowi nieudanego importu (ograniczenie_e2e.sql).
-- Danych przykładowych nie ma: każdy test zaczyna od importu własnego pliku.
-- Testowego użytkownika dodaje potem dodaj_uzytkownika.sql.
-- Skrypt jest jednorazowy: drugie uruchomienie zatrzyma się na CREATE DATABASE, bo baza już istnieje.

\encoding UTF8
\set ON_ERROR_STOP on

CREATE DATABASE akademik_e2e OWNER tomcat ENCODING 'UTF8' TEMPLATE template0;

-- przełączenie na nową bazę; dalej działamy jako tomcat, więc to on jest właścicielem tabel
\connect akademik_e2e
SET ROLE tomcat;

\ir create_pokoj.sql
\ir create_student.sql
\ir trigger_wersji.sql
\ir limit_czekania.sql
\ir create_uzytkownik.sql
\ir ograniczenie_e2e.sql

\dt
