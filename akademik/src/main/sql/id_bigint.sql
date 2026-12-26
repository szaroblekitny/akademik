-- Identyfikatory typu bigint w istniejącej bazie, tak jak w encjach (long) i w sekwencjach,
-- które liczą w bigint. Dotąd kolumny były typu integer (do 2 147 483 647). Przy okazji pełna
-- kontrola klucza obcego student -> pokoj: był NOT VALID, czyli baza pilnowała nowych zapisów,
-- ale nigdy nie sprawdziła wierszy, które były w tabeli wcześniej.
--
-- Nowa baza (setup_postgres.sql, setup_e2e.sql) ma to od razu; ten skrypt przerabia bazę
-- założoną wcześniej. Najpierw zatrzymać Tomcata: zmiana typu wymaga wyłącznego dostępu do tabel,
-- a otwarte połączenia pamiętają stary typ. Uruchamiać w każdej bazie, jako tomcat (właściciel
-- tabel), z katalogu akademik (tego z pom.xml), w PowerShellu:
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U tomcat -d akademik -f src\main\sql\id_bigint.sql
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U tomcat -d akademik_e2e -f src\main\sql\id_bigint.sql
--
-- Danych nie zmienia, a ponowne uruchomienie niczego nie psuje. Gdy jakiś student wskazuje
-- nieistniejący pokój, VALIDATE się nie uda i transakcja wycofa wszystkie zmiany.

\encoding UTF8
\set ON_ERROR_STOP on

BEGIN;

ALTER TABLE public.pokoj      ALTER COLUMN id TYPE bigint;
ALTER TABLE public.student    ALTER COLUMN id TYPE bigint,
                              ALTER COLUMN zakwaterowani TYPE bigint;
ALTER TABLE public.uzytkownik ALTER COLUMN id TYPE bigint;

ALTER TABLE public.student VALIDATE CONSTRAINT fk_student_pokoj;

COMMIT;

-- sprawdzenie: cztery wiersze, wszystkie bigint
SELECT table_name AS tabela, column_name AS kolumna, data_type AS typ
  FROM information_schema.columns
 WHERE table_schema = 'public'
   AND table_name IN ('pokoj', 'student', 'uzytkownik')
   AND column_name IN ('id', 'zakwaterowani')
 ORDER BY 1, 2;

-- sprawdzenie: t (true), czyli klucz obcy sprawdzony także dla starych wierszy
SELECT conname AS ograniczenie, convalidated AS sprawdzone
  FROM pg_constraint
 WHERE conname = 'fk_student_pokoj';
