-- Użytkownicy aplikacji: login, skrót hasła BCrypt z przedrostkiem {bcrypt}, rola i czy może się logować.
-- Haseł ani ich skrótów nie ma w repozytorium: użytkowników dodaje dodaj_uzytkownika.sql.
CREATE TABLE public.uzytkownik (
    id      integer CONSTRAINT uzytkownikkey PRIMARY KEY,
    login   varchar(50) NOT NULL CONSTRAINT uzytkownik_login_key UNIQUE,
    haslo   varchar(100) NOT NULL,
    rola    varchar(20) NOT NULL CONSTRAINT uzytkownik_rola_check CHECK (rola IN ('KIEROWNIK', 'PODGLAD')),
    aktywny boolean NOT NULL DEFAULT true
);

-- ID nadaje skrypt dodający użytkownika (i aplikacja, gdyby kiedyś sama dodawała) z tej sekwencji
CREATE SEQUENCE public.uzytkownik_seq OWNED BY public.uzytkownik.id;
