package org.wojtekz.akademik.entity;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import org.hibernate.annotations.ColumnDefault;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;



/**
 * Entity dla pokoju - odzwierciedla pokój jako rekord w bazie danych.
 * Zawiera pola:
 * <ul>
 * <li>long id, nadawane przez sekwencję {@code pokoj_seq} w bazie przy pierwszym zapisie
 * <li>int wersja, podnoszona przez Hibernate'a przy każdej zmianie
 * <li>String numerPokoju
 * <li>int liczbaMiejsc
 * <li>List &lt;Student&gt; lista zakwaterowanych studentów
 * </ul>
 * Ograniczenia w bazie: numer pokoju jest obowiązkowy i unikalny, a pokój ma od 1
 * do {@value #MAKS_LICZBA_MIEJSC} miejsc. Są zapisane w adnotacjach, więc ma je też baza
 * testowa, której schemat powstaje z encji.
 * <p>
 * Reguły poprawności (adnotacje Jakarta Validation) sprawdzają beany przed zapisem, JSF przy
 * edycji wiersza i Hibernate przed każdym zapisem; komunikaty są takie, jak na ekranie.
 * Unikalności numeru walidator nie sprawdzi, bo do tego trzeba zapytać bazę.
 * 
 * @author Wojtek Zaręba
 *
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = Pokoj.UNIKALNY_NUMER, columnNames = "numer_pokoju"))
public class Pokoj implements Serializable, Comparable<Pokoj> {
	private static final long serialVersionUID = 3208928506624425725L;

	/** Najdłuższy numer pokoju: tyle przyjmuje kolumna w bazie i schemat pliku danych. */
	public static final int MAKS_DLUGOSC_NUMERU = 5;
	/** Najwięcej miejsc w pokoju: tyle przyjmuje baza i schemat pliku danych. */
	public static final int MAKS_LICZBA_MIEJSC = 20;
	/** Ograniczenie w bazie, które pilnuje, żeby numery pokoi się nie powtarzały. */
	public static final String UNIKALNY_NUMER = "pokoj_numer_pokoju_key";
	/** Jeden komunikat dla obu granic liczby miejsc. */
	private static final String KOMUNIKAT_LICZBY_MIEJSC = "Liczba miejsc musi wynosić od 1 do " + MAKS_LICZBA_MIEJSC;

	/**
	 * Identyfikator nadawany przez bazę z sekwencji {@code pokoj_seq}. Nowy pokój ma
	 * {@code id = 0}; Spring Data uznaje go wtedy za nowy i przy zapisie bierze kolejny
	 * numer z sekwencji. Sekwencja wydaje numery atomowo, więc dwaj użytkownicy dodający
	 * pokój naraz dostaną różne ID. {@code allocationSize = 1}: każdy zapis pobiera jeden
	 * numer, bez rezerwowania paczek, które po restarcie zostawiałyby dziury w numeracji.
	 */
	@Id
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "pokoj_seq")
	@SequenceGenerator(name = "pokoj_seq", sequenceName = "pokoj_seq", allocationSize = 1)
	private long id;

	/**
	 * Numer wersji rekordu, którym zarządza Hibernate: nowy pokój ma 0, a każda zmiana
	 * podnosi go o 1. Zapis i usunięcie dotyczą tylko rekordu w tej wersji, którą wczytano,
	 * więc gdy ktoś w międzyczasie go zmienił albo usunął, zamiast nadpisania jego zmiany
	 * jest {@link org.springframework.dao.OptimisticLockingFailureException}.
	 */
	@Version
	@ColumnDefault("0")
	@Column(nullable = false)
	private int wersja;
	
	@NotBlank(message = "Podaj numer pokoju")
	@Size(max = MAKS_DLUGOSC_NUMERU, message = "Numer pokoju może mieć najwyżej {max} znaków")
	@Column(name = "numer_pokoju", nullable = false, length = MAKS_DLUGOSC_NUMERU)
	private String numerPokoju;
	
	@Min(value = 1, message = KOMUNIKAT_LICZBY_MIEJSC)
	@Max(value = MAKS_LICZBA_MIEJSC, message = KOMUNIKAT_LICZBY_MIEJSC)
	@Column(name = "liczba_miejsc", check = @CheckConstraint(name = "pokoj_liczba_miejsc_check",
			constraint = "liczba_miejsc BETWEEN 1 AND " + MAKS_LICZBA_MIEJSC))
	private int liczbaMiejsc;
	
	/**
	 * Mieszkańcy pokoju, doczytywani z bazy dopiero przy pierwszym użyciu listy, i to tylko
	 * w otwartej transakcji. Strony, które czytają ich później, dostają pokoje
	 * z {@link org.wojtekz.akademik.repo.PokojRepository#wszystkieZMieszkancami()}.
	 */
	@OneToMany(mappedBy = "pokoj", fetch = FetchType.LAZY)
	private List<Student> zakwaterowani = new ArrayList<>();
	
	/**
	 * Przypisywanie studenta do pokoju.
	 * 
	 * @param student kwaterowany student
	 * 
	 */
	public void zakwateruj(Student student) {
		zakwaterowani.add(student);
		student.setPokoj(this);
	}
	
	/**
	 * Usuwanie studenta z pokoju.
	 * 
	 * @param student wypisywany student
	 * 
	 */
	public void wykwateruj(Student student) {
		zakwaterowani.remove(student);
		student.setPokoj(null);
	}
	
	public long getId() {
		return id;
	}
	
	public void setId(long id) {
		this.id = id;
	}
	
	public String getNumerPokoju() {
		return numerPokoju;
	}
	
	public void setNumerPokoju(String numerPokoju) {
		this.numerPokoju = numerPokoju;
	}
	
	public int getLiczbaMiejsc() {
		return liczbaMiejsc;
	}
	
	public void setLiczbaMiejsc(int liczbaMiejsc) {
		this.liczbaMiejsc = liczbaMiejsc;
	}
	
	public List<Student> getZakwaterowani() {
		return zakwaterowani;
	}

	public void setZakwaterowani(List<Student> zakwaterowani) {
		this.zakwaterowani = zakwaterowani;
	}

	@Override
	public String toString() {
		return "Pokoj [id=" + id + ", numerPokoju=" + numerPokoju
				+ ", liczbaMiejsc=" + liczbaMiejsc + "]";
	}

	/**
	 * Porównuje ten obiekt z określonym obiektem w celu posortowania.
	 * W przypadku klasy Pokoj całkowicie wystarczające jest porównanie
	 * po identyfikatorze, rosnąco.
	 *
	 * <p>Long.compare zamiast odejmowania: różnica dwóch long rzutowana na int
	 * może się przepełnić i dać zły znak albo zero.
	 *
	 * @param innyPokoj porównywany Pokój
	 * @return wartość ujemna, zero lub dodatnia, gdy ten pokój ma mniejsze, równe lub większe ID
	 */
	@Override
	public int compareTo(Pokoj innyPokoj) {
		return Long.compare(this.id, innyPokoj.id);
	}
	
}
