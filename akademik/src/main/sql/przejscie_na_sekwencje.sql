-- Przejście istniejącej bazy na ID z sekwencji.
--
-- Aplikacja nie liczy już ID jako MAX(id) + 1, tylko bierze je z sekwencji pokoj_seq
-- i student_seq. Nowa baza (setup_postgres.sql) ma sekwencje od razu; ten skrypt
-- dodaje je do bazy założonej wcześniej. Sekwencje startują od największego
-- istniejącego ID + 1, więc nowe rekordy nie zderzą się ze starymi.
--
-- Uruchamiać raz, jako tomcat (właściciel tabel), z katalogu akademik (tego z pom.xml), w PowerShellu:
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U tomcat -d akademik -f src\main\sql\przejscie_na_sekwencje.sql
--
-- Całość w jednej transakcji: albo obie sekwencje, albo żadna.

\encoding UTF8
\set ON_ERROR_STOP on

BEGIN;

CREATE SEQUENCE public.pokoj_seq OWNED BY public.pokoj.id;
CREATE SEQUENCE public.student_seq OWNED BY public.student.id;

-- setval(..., false): następne nextval zwróci dokładnie tę wartość
SELECT setval('public.pokoj_seq', COALESCE((SELECT MAX(id) FROM public.pokoj), 0) + 1, false);
SELECT setval('public.student_seq', COALESCE((SELECT MAX(id) FROM public.student), 0) + 1, false);

COMMIT;

-- sprawdzenie: następne ID dla każdej tabeli
SELECT 'pokoj' AS tabela, last_value AS nastepne_id FROM public.pokoj_seq
UNION ALL
SELECT 'student', last_value FROM public.student_seq;
