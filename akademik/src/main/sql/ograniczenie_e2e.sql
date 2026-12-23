-- Ograniczenie tylko dla bazy testów w przeglądarce (E2E): baza odrzuca pokój o numerze BLAD.
-- Dla aplikacji to poprawny numer, więc test importu może sprawdzić, że błąd zapisu w bazie
-- wycofuje całą transakcję razem ze skasowaniem starych danych.
--
-- Nowa baza (setup_e2e.sql) ma je od razu. Do istniejącej trzeba je dodać raz, jako tomcat
-- (właściciel tabel), z katalogu akademik (tego z pom.xml), w PowerShellu:
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U tomcat -d akademik_e2e -f src\main\sql\ograniczenie_e2e.sql

\encoding UTF8
\set ON_ERROR_STOP on

-- zabezpieczenie: w bazie aplikacji to ograniczenie byłoby błędem
DO $$
BEGIN
    IF current_database() <> 'akademik_e2e' THEN
        RAISE EXCEPTION 'Ten skrypt jest tylko dla bazy akademik_e2e, a to jest baza %', current_database();
    END IF;
END
$$;

ALTER TABLE public.pokoj
    ADD CONSTRAINT pokoj_tylko_e2e_check CHECK (numer_pokoju <> 'BLAD');
