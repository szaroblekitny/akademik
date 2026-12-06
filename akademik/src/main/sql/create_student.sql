CREATE TABLE public.student
(
    id integer NOT NULL,
    imie varchar(500) NOT NULL,
    nazwisko varchar(500) NOT NULL,
    plec text NOT NULL,
    zakwaterowani integer,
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
