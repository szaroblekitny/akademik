-- Zmienia hasło użytkownika aplikacji. Pyta o login i nowe hasło, a do bazy zapisuje tylko skrót hasła.
--
-- Uruchamiać jako superużytkownik postgres, z katalogu akademik (tego z pom.xml), podając bazę:
--   psql -U postgres -d akademik -f src\main\sql\zmien_haslo.sql
-- (dla testów E2E: -d akademik_e2e). Rozszerzenie pgcrypto zakłada dodaj_uzytkownika.sql.
--
-- Skrót liczony tak samo jak w dodaj_uzytkownika.sql: BCrypt z kosztem 10 i nową solą.
-- Nowe hasło działa od następnego logowania; zalogowani zostają zalogowani do końca sesji.
-- Uwaga: psql pokazuje hasło na ekranie przy wpisywaniu; nie trafia ono do historii poleceń.

\encoding UTF8
\set ON_ERROR_STOP on

\prompt 'Login: ' login
\prompt 'Nowe hasło (widoczne przy wpisywaniu): ' haslo

UPDATE uzytkownik SET haslo = '{bcrypt}' || crypt(:'haslo', gen_salt('bf', 10)) WHERE login = :'login';

\unset haslo

-- UPDATE 0 znaczy, że nie ma takiego loginu
SELECT :ROW_COUNT = 1 AS zmieniono \gset
\if :zmieniono
\echo 'Hasło zmienione.'
\else
\echo 'Nie ma użytkownika o takim loginie, nic nie zmieniono.'
\endif
