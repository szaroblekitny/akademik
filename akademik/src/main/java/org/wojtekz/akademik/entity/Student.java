package org.wojtekz.akademik.entity;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Version;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Odzwierciedla studenta jako rekord w bazie danych.
 * Zawiera pola:
 * <ul>
 * <li>long id, nadawane przez sekwencję {@code student_seq} w bazie przy pierwszym zapisie
 * <li>String imie
 * <li>String nazwisko
 * <li>Plec plec
 * <li>Pokoj pokoj
 * </ul>
 * Reguły poprawności (adnotacje Jakarta Validation) sprawdzają beany przed zapisem, JSF przy
 * edycji wiersza i Hibernate przed każdym zapisem; komunikaty są takie, jak na ekranie.
 * 
 * @author Wojtek Zaręba
 *
 */
@Entity
public class Student implements Serializable, Comparable<Student> {
	private static final long serialVersionUID = 6073222260778454843L;

	/** Najdłuższe imię i nazwisko: tyle przyjmuje kolumna w bazie i schemat pliku danych. */
	public static final int MAKS_DLUGOSC_IMIENIA_NAZWISKA = 500;
	
	/**
	 * Identyfikator nadawany przez bazę z sekwencji {@code student_seq}. Nowy student ma
	 * {@code id = 0}; Spring Data uznaje go wtedy za nowego i przy zapisie bierze kolejny
	 * numer z sekwencji. Sekwencja wydaje numery atomowo, więc dwaj użytkownicy dodający
	 * studenta naraz dostaną różne ID. {@code allocationSize = 1}: każdy zapis pobiera jeden
	 * numer, bez rezerwowania paczek, które po restarcie zostawiałyby dziury w numeracji.
	 */
	@Id
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "student_seq")
	@SequenceGenerator(name = "student_seq", sequenceName = "student_seq", allocationSize = 1)
	private long id;

	/**
	 * Numer wersji rekordu, którym zarządza Hibernate: nowy student ma 0, a każda zmiana
	 * podnosi go o 1. Zapis i usunięcie dotyczą tylko rekordu w tej wersji, którą wczytano,
	 * więc gdy ktoś w międzyczasie go zmienił albo usunął, zamiast nadpisania jego zmiany
	 * jest {@link org.springframework.dao.OptimisticLockingFailureException}.
	 */
	@Version
	@ColumnDefault("0")
	@Column(nullable = false)
	private int wersja;
	
	/**
	 * Imię studenta, obowiązkowe.
	 */
	@NotBlank(message = "Podaj imię studenta")
	@Size(max = MAKS_DLUGOSC_IMIENIA_NAZWISKA, message = "Imię może mieć najwyżej {max} znaków")
	@Column(nullable = false, length = MAKS_DLUGOSC_IMIENIA_NAZWISKA)
	private String imie;
	
	/**
	 * Nazwisko studenta, obowiązkowe.
	 */
	@NotBlank(message = "Podaj nazwisko studenta")
	@Size(max = MAKS_DLUGOSC_IMIENIA_NAZWISKA, message = "Nazwisko może mieć najwyżej {max} znaków")
	@Column(nullable = false, length = MAKS_DLUGOSC_IMIENIA_NAZWISKA)
	private String nazwisko;

	/**
	 * Płeć studenta. Jestem skrajnym konserwatystą: są dwie płcie
	 * i różnopłciowi studenci nie mieszkają razem.
	 * <p>
	 * W bazie jednoliterowy kod ({@code K} albo {@code M}) w kolumnie {@code char(1)}. Ograniczenie do tych dwóch
	 * kodów Hibernate dodaje sam na podstawie {@link KonwerterPlci}, więc nie ma go tutaj.
	 */
	@NotNull(message = "Wybierz płeć studenta")
	@Convert( converter = KonwerterPlci.class )
	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(nullable = false, length = 1)
	private Plec plec;
	
	/**
	 * Pokój przydzielony studentowi podczas kwaterunku. Odczyt studenta daje tu zastępnik
	 * (proxy) znający tylko ID pokoju; resztę Hibernate doczyta przy pierwszym użyciu,
	 * i to tylko w otwartej transakcji. Strony, które czytają pokój później, dostają studentów
	 * z {@link org.wojtekz.akademik.repo.StudentRepository#wszyscyZPokojami()}.
	 */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name="zakwaterowani", nullable=true)
	private Pokoj pokoj;
	

	public long getId() {
		return id;
	}

	public void setId(long id) {
		this.id = id;
	}

	public String getImie() {
		return imie;
	}

	public void setImie(String imie) {
		this.imie = imie;
	}

	public String getNazwisko() {
		return nazwisko;
	}

	public void setNazwisko(String nazwisko) {
		this.nazwisko = nazwisko;
	}

	public Plec getPlec() {
		return plec;
	}

	public void setPlec(Plec plec) {
		this.plec = plec;
	}
	

	public Pokoj getPokoj() {
		return pokoj;
	}

	public void setPokoj(Pokoj pokoj) {
		this.pokoj = pokoj;
	}

	@Override
	public String toString() {
		return "Student [id=" + id + ", imie=" + imie + ", nazwisko="
				+ nazwisko + ", plec=" + plec + ", nr pokoju="
				+ (pokoj != null ? pokoj.getNumerPokoju() : "niezakw.") + "]";
	}

	/**
	 * Porównuje ten obiekt z określonym obiektem do posortowania.
	 * Zwraca ujemną liczbę całkowitą, zero lub dodatnią liczbę całkowitą,
	 * ponieważ ten obiekt jest mniejszy, równy lub większy niż porównywany obiekt.
	 * Zgłasza ClassCastException, jeśli określony typ obiektu
	 * uniemożliwia porównanie go z obiektem podanym w parametrze.
	 * 
	 * <p>W przypadku klasy Student całkowicie wystarczające jest porównanie
	 * po identyfikatorze, rosnąco.
	 *
	 * <p>Long.compare zamiast odejmowania: różnica dwóch long rzutowana na int
	 * może się przepełnić i dać zły znak albo zero.
	 *
	 * @param innyStudent porównywany student
	 * @return wartość ujemna, zero lub dodatnia, gdy ten student ma mniejsze, równe lub większe ID
	 */
	@Override
	public int compareTo(Student innyStudent) {
		return Long.compare(this.id, innyStudent.id);
	}
	
	
} 
