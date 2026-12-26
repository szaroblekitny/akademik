-- Numery wersji pokoi i studentów w istniejącej bazie. Aplikacja sprawdza je przy zapisie
-- i usuwaniu, żeby nie nadpisać zmiany, którą ktoś zrobił w międzyczasie (@Version w encjach).
--
-- Nowa baza (setup_postgres.sql, setup_e2e.sql) ma to od razu; ten skrypt przerabia bazę
-- założoną wcześniej. Uruchamiać w każdej bazie, zanim ruszy nowa wersja aplikacji, jako tomcat
-- (właściciel tabel), z katalogu akademik (tego z pom.xml), w PowerShellu:
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U tomcat -d akademik -f src\main\sql\wersje.sql
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U tomcat -d akademik_e2e -f src\main\sql\wersje.sql
--
-- Potem uruchomić trigger_wersji.sql.
--
-- Dotychczasowe rekordy dostają wersję 0, tak jak nowe. Ponowne uruchomienie niczego nie zmienia.

\encoding UTF8
\set ON_ERROR_STOP on

BEGIN;

ALTER TABLE public.pokoj   ADD COLUMN IF NOT EXISTS wersja integer NOT NULL DEFAULT 0;
ALTER TABLE public.student ADD COLUMN IF NOT EXISTS wersja integer NOT NULL DEFAULT 0;

COMMIT;

-- sprawdzenie: dwa wiersze, po jednym na tabelę
SELECT table_name AS tabela, column_name AS kolumna, data_type AS typ, column_default AS domyslnie
  FROM information_schema.columns
 WHERE table_schema = 'public' AND column_name = 'wersja'
 ORDER BY 1;
