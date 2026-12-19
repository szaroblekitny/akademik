-- Kody płci w istniejącej bazie: zamiast napisów 'Kobieta' i 'Mezczyzna' jednoliterowe
-- kody K i M, kolumna char(1) i ograniczenie do tych dwóch kodów.
--
-- Nowa baza (setup_postgres.sql, setup_e2e.sql) ma to od razu; ten skrypt przerabia bazę
-- założoną wcześniej. Uruchamiać raz w każdej bazie, jako tomcat (właściciel tabel),
-- z katalogu akademik (tego z pom.xml), w PowerShellu:
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U tomcat -d akademik -f src\main\sql\kody_plci.sql
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U tomcat -d akademik_e2e -f src\main\sql\kody_plci.sql
--
-- Najpierw zapytanie kontrolne: powinno zwrócić zero wierszy. Jeśli coś pokaże,
-- ALTER TABLE niżej się nie uda (nieznany napis zamieniłby się w NULL), a transakcja
-- wycofa zmiany; wtedy trzeba poprawić te wiersze i uruchomić skrypt ponownie.

\encoding UTF8

SELECT id, plec AS "studenci z nieznaną płcią"
  FROM public.student
 WHERE plec NOT IN ('Kobieta', 'Mezczyzna');

\set ON_ERROR_STOP on

-- przepisanie wierszy i zmiana typu kolumny w jednym poleceniu (USING)
BEGIN;

ALTER TABLE public.student
    ALTER COLUMN plec TYPE char(1)
        USING (CASE plec WHEN 'Kobieta' THEN 'K' WHEN 'Mezczyzna' THEN 'M' END),
    ADD CONSTRAINT student_plec_check CHECK (plec IN ('K', 'M'));

COMMIT;

-- sprawdzenie: liczba studentów według kodu płci i ograniczenia tabeli
SELECT plec, count(*) AS ile
  FROM public.student
 GROUP BY plec
 ORDER BY plec;

SELECT conname AS ograniczenie, pg_get_constraintdef(oid) AS definicja
  FROM pg_constraint
 WHERE conrelid = 'public.student'::regclass
 ORDER BY 1;
