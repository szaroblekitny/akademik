-- Triggery podnoszące numer wersji pokoju i studenta przy każdym UPDATE, także zrobionym
-- ręcznie w psql. Dzięki temu aplikacja zauważy taką zmianę i nie nadpisze jej po cichu.
--
-- Hibernate też podnosi wersję (@Version w encjach). Trigger się z nim nie kłóci, bo liczy od
-- starej wartości z wiersza (OLD), a nie od tej z polecenia: obaj wpisują tę samą liczbę.
-- Samo wykrywanie konfliktu zostaje w aplikacji (warunek WHERE id = ... AND wersja = ...),
-- bo baza nie wie, którą wersję użytkownik miał na ekranie.
--
-- Nowa baza (setup_postgres.sql, setup_e2e.sql) ma to od razu. W bazie założonej wcześniej
-- uruchomić po wersje.sql, jako tomcat (właściciel tabel), z katalogu akademik (tego z pom.xml),
-- w PowerShellu:
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U tomcat -d akademik -f src\main\sql\trigger_wersji.sql
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U tomcat -d akademik_e2e -f src\main\sql\trigger_wersji.sql
-- Ponowne uruchomienie niczego nie psuje: zakłada to samo od nowa.

\encoding UTF8
\set ON_ERROR_STOP on

BEGIN;

CREATE OR REPLACE FUNCTION public.podnies_wersje() RETURNS trigger
    LANGUAGE plpgsql
AS $$
BEGIN
    NEW.wersja := OLD.wersja + 1;
    RETURN NEW;
END
$$;

CREATE OR REPLACE TRIGGER pokoj_wersja
    BEFORE UPDATE ON public.pokoj
    FOR EACH ROW EXECUTE FUNCTION public.podnies_wersje();

CREATE OR REPLACE TRIGGER student_wersja
    BEFORE UPDATE ON public.student
    FOR EACH ROW EXECUTE FUNCTION public.podnies_wersje();

COMMIT;

-- sprawdzenie: dwa wiersze, po jednym triggerze na tabelę
SELECT tgrelid::regclass AS tabela, tgname AS "trigger"
  FROM pg_trigger
 WHERE tgname IN ('pokoj_wersja', 'student_wersja')
 ORDER BY 2;
