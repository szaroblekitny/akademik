-- Dodaje użytkownika aplikacji. Pyta o login, rolę i hasło, a do bazy zapisuje tylko skrót hasła.
--
-- Uruchamiać jako superużytkownik postgres, z katalogu akademik (tego z pom.xml), podając bazę:
--   psql -U postgres -d akademik -f src\main\sql\dodaj_uzytkownika.sql
-- (dla testów E2E: -d akademik_e2e). Tabelę uzytkownik musi już mieć ta baza (create_uzytkownik.sql).
--
-- Skrót liczy rozszerzenie pgcrypto PostgreSQL: crypt z solą gen_salt('bf', 10) to BCrypt
-- z kosztem 10 (2^10 rund), taki sam jak domyślny w Spring Security. Przedrostek {bcrypt}
-- mówi Spring Security, którym algorytmem sprawdzać hasło.
-- Uwaga: psql pokazuje hasło na ekranie przy wpisywaniu; nie trafia ono do historii poleceń.

\encoding UTF8
\set ON_ERROR_STOP on

-- bez komunikatu „rozszerzenie już istnieje” przy kolejnych użytkownikach (NOTICE); tylko w tym połączeniu
SET client_min_messages = warning;
CREATE EXTENSION IF NOT EXISTS pgcrypto;

\prompt 'Login: ' login
\prompt 'Rola (KIEROWNIK albo PODGLAD): ' rola
\prompt 'Hasło (widoczne przy wpisywaniu): ' haslo

INSERT INTO uzytkownik (id, login, haslo, rola, aktywny)
VALUES (nextval('uzytkownik_seq'), :'login', '{bcrypt}' || crypt(:'haslo', gen_salt('bf', 10)), upper(:'rola'), true);

\unset haslo

SELECT id, login, rola, aktywny FROM uzytkownik ORDER BY id;
