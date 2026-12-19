CREATE TABLE public.pokoj (
    id           integer CONSTRAINT pokojkey PRIMARY KEY,
    numer_pokoju varchar(5) NOT NULL CONSTRAINT pokoj_numer_pokoju_key UNIQUE,
    liczba_miejsc integer NOT NULL CONSTRAINT pokoj_liczba_miejsc_check CHECK (liczba_miejsc BETWEEN 1 AND 20)
);

-- ID nadaje aplikacja z tej sekwencji (Hibernate: nextval przy zapisie nowego pokoju)
CREATE SEQUENCE public.pokoj_seq OWNED BY public.pokoj.id;
