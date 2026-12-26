CREATE TABLE public.student
(
    id integer NOT NULL,
    imie varchar(500) NOT NULL,
    nazwisko varchar(500) NOT NULL,
    plec char(1) NOT NULL CONSTRAINT student_plec_check CHECK (plec IN ('K', 'M')),
    zakwaterowani integer,
    -- numer wersji podnosi Hibernate (@Version), a przy ręcznych zmianach trigger (trigger_wersji.sql);
    -- zapis i usunięcie w aplikacji dotyczą tylko wczytanej wersji
    wersja integer NOT NULL DEFAULT 0,
    CONSTRAINT student_pkey PRIMARY KEY (id),
    CONSTRAINT fk_student_pokoj FOREIGN KEY (zakwaterowani)
        REFERENCES public.pokoj (id) MATCH SIMPLE
        ON UPDATE NO ACTION
        ON DELETE NO ACTION
        NOT VALID
)

TABLESPACE pg_default;

-- ID nadaje aplikacja z tej sekwencji (Hibernate: nextval przy zapisie nowego studenta)
CREATE SEQUENCE public.student_seq OWNED BY public.student.id;
