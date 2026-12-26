-- Tabele w bazie testów jednostkowych akademik_test, zakładane od zera tymi samymi skryptami
-- co w bazie aplikacji. KASUJE wszystko, co w tej bazie było. Uruchamiać:
--   - raz, po założeniu bazy (polecenie createdb niżej),
--   - ponownie po każdej zmianie skryptów create_*.sql i trigger_wersji.sql.
-- Danych przykładowych nie ma: każdy test wstawia własne.
--
-- Z katalogu akademik (tego z pom.xml), w PowerShellu. Pusta baza, raz, jako superużytkownik
-- postgres (rolę tomcat zakłada wcześniej setup_postgres.sql):
--   & "C:\Program Files\PostgreSQL\18\bin\createdb.exe" -U postgres -O tomcat -E UTF8 -T template0 akademik_test
-- Tabele, jako tomcat:
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U tomcat -d akademik_test -f src\main\sql\setup_test.sql
--
-- Tego samego skryptu używa GitHub Actions (.github/workflows/testy.yml).

\encoding UTF8
\set ON_ERROR_STOP on

-- zabezpieczenie: w każdej innej bazie ten skrypt skasowałby prawdziwe dane
DO $$
BEGIN
    IF current_database() <> 'akademik_test' THEN
        RAISE EXCEPTION 'Ten skrypt jest tylko dla bazy akademik_test, a to jest baza %', current_database();
    END IF;
END
$$;

-- bez wypisywania każdej kasowanej tabeli
SET client_min_messages = warning;
DROP SCHEMA public CASCADE;
CREATE SCHEMA public;

\ir create_pokoj.sql
\ir create_student.sql
\ir trigger_wersji.sql
\ir limit_czekania.sql
\ir create_uzytkownik.sql

\dt
