-- Górna granica liczby miejsc w istniejącej bazie: pokój ma od 1 do 20 miejsc, tyle samo,
-- ile przyjmuje schemat pliku danych (akademik.xsd) i encja Pokoj.
--
-- Nowa baza (setup_postgres.sql, setup_e2e.sql) ma to od razu; ten skrypt przerabia bazę
-- założoną wcześniej. Uruchamiać raz w każdej bazie, jako tomcat (właściciel tabel),
-- z katalogu akademik (tego z pom.xml), w PowerShellu:
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U tomcat -d akademik -f src\main\sql\limit_miejsc.sql
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U tomcat -d akademik_e2e -f src\main\sql\limit_miejsc.sql
--
-- Najpierw zapytanie kontrolne: powinno zwrócić zero wierszy. Jeśli coś pokaże,
-- ALTER TABLE niżej się nie uda, a transakcja wycofa zmiany; wtedy trzeba zmniejszyć
-- liczbę miejsc w tych pokojach i uruchomić skrypt ponownie.

\encoding UTF8

SELECT id, numer_pokoju, liczba_miejsc AS "pokoje z więcej niż 20 miejscami"
  FROM public.pokoj
 WHERE liczba_miejsc > 20;

\set ON_ERROR_STOP on

-- stare ograniczenie (co najmniej 1) zastępuje nowe o tej samej nazwie (od 1 do 20)
BEGIN;

ALTER TABLE public.pokoj
    DROP CONSTRAINT pokoj_liczba_miejsc_check,
    ADD CONSTRAINT pokoj_liczba_miejsc_check CHECK (liczba_miejsc BETWEEN 1 AND 20);

COMMIT;

-- sprawdzenie: ograniczenia tabeli
SELECT conname AS ograniczenie, pg_get_constraintdef(oid) AS definicja
  FROM pg_constraint
 WHERE conrelid = 'public.pokoj'::regclass
 ORDER BY 1;
