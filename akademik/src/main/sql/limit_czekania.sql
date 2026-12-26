-- Limit czekania na blokadę: polecenie, które przez 5 sekund nie doczeka się wiersza (albo tabeli)
-- zablokowanego przez inną sesję, kończy się błędem, zamiast czekać bez końca. Aplikacja pokazuje
-- wtedy komunikat, żeby spróbować ponownie za chwilę.
--
-- Nowa baza (setup_postgres.sql, setup_e2e.sql) ma to od razu; w bazie założonej wcześniej
-- uruchomić raz, jako tomcat (właściciel bazy), z katalogu akademik (tego z pom.xml), w PowerShellu:
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U tomcat -d akademik -f src\main\sql\limit_czekania.sql
--   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U tomcat -d akademik_e2e -f src\main\sql\limit_czekania.sql
--
-- Działa w nowych połączeniach, więc Tomcata trzeba potem uruchomić ponownie. Dotyczy wszystkich
-- sesji w tej bazie, także psql; w jednej sesji wyłącza to: SET lock_timeout = 0;

\encoding UTF8
\set ON_ERROR_STOP on

-- DBNAME to zmienna psql z nazwą bazy, z którą jesteśmy połączeni
ALTER DATABASE :"DBNAME" SET lock_timeout = '5s';

-- sprawdzenie: jeden wiersz, a w ustawieniach lock_timeout=5s
SELECT datname AS baza, setconfig AS ustawienia
  FROM pg_db_role_setting
  JOIN pg_database ON pg_database.oid = setdatabase
 WHERE datname = current_database() AND setrole = 0;
