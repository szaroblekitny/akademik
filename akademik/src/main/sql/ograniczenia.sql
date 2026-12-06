-- Ograniczenia w istniejącej bazie: obowiązkowe pola, unikalny numer pokoju,
-- co najmniej jedno miejsce w pokoju i najwyżej 500 znaków w imieniu i nazwisku.
--
-- Nowa baza (setup_postgres.sql) ma je od razu; ten skrypt dodaje je do bazy założonej
-- wcześniej. Takie same ograniczenia mają encje Pokoj i Student, więc baza testowa
-- (schemat z encji) zachowuje się tak samo.
--
-- Uruchamiać raz, jako tomcat (właściciel tabel), z katalogu akademik (tego z pom.xml), w PowerShellu:
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U tomcat -d akademik -f src\main\sql\ograniczenia.sql
--
-- Najpierw zapytania kontrolne: każde powinno zwrócić zero wierszy. Jeśli któreś coś
-- pokaże, ALTER TABLE niżej się nie uda, a transakcja wycofa wszystkie zmiany;
-- wtedy trzeba poprawić te wiersze (np. na stronach aplikacji) i uruchomić skrypt ponownie.

\encoding UTF8

SELECT id, numer_pokoju, liczba_miejsc AS "pokoje bez numeru albo bez miejsc"
  FROM public.pokoj
 WHERE numer_pokoju IS NULL OR liczba_miejsc IS NULL OR liczba_miejsc < 1;

SELECT numer_pokoju AS "powtórzone numery pokoi", count(*) AS ile
  FROM public.pokoj
 GROUP BY numer_pokoju
HAVING count(*) > 1;

SELECT id AS "studenci bez imienia, nazwiska albo płci"
  FROM public.student
 WHERE imie IS NULL OR nazwisko IS NULL OR plec IS NULL;

SELECT id AS "za długie imię albo nazwisko"
  FROM public.student
 WHERE length(imie) > 500 OR length(nazwisko) > 500;

\set ON_ERROR_STOP on

-- całość w jednej transakcji: albo wszystkie ograniczenia, albo żadne
BEGIN;

ALTER TABLE public.pokoj
    ALTER COLUMN numer_pokoju SET NOT NULL,
    ALTER COLUMN liczba_miejsc SET NOT NULL,
    ADD CONSTRAINT pokoj_numer_pokoju_key UNIQUE (numer_pokoju),
    ADD CONSTRAINT pokoj_liczba_miejsc_check CHECK (liczba_miejsc >= 1);

ALTER TABLE public.student
    ALTER COLUMN imie TYPE varchar(500),
    ALTER COLUMN nazwisko TYPE varchar(500),
    ALTER COLUMN imie SET NOT NULL,
    ALTER COLUMN nazwisko SET NOT NULL,
    ALTER COLUMN plec SET NOT NULL;

COMMIT;

-- sprawdzenie: ograniczenia obu tabel
SELECT conrelid::regclass AS tabela, conname AS ograniczenie, pg_get_constraintdef(oid) AS definicja
  FROM pg_constraint
 WHERE conrelid IN ('public.pokoj'::regclass, 'public.student'::regclass)
 ORDER BY 1, 2;

SELECT table_name AS tabela, column_name AS kolumna, data_type AS typ,
       character_maximum_length AS dlugosc, is_nullable AS moze_byc_null
  FROM information_schema.columns
 WHERE table_schema = 'public' AND table_name IN ('pokoj', 'student')
 ORDER BY 1, ordinal_position;
