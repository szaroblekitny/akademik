CREATE TABLE public.pokoj (
    id           integer CONSTRAINT pokojkey PRIMARY KEY,
    numer_pokoju varchar(5),
    liczba_miejsc integer
);

-- ID nadaje aplikacja z tej sekwencji (Hibernate: nextval przy zapisie nowego pokoju)
CREATE SEQUENCE public.pokoj_seq OWNED BY public.pokoj.id;
