package org.wojtekz.akademik.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Użytkownik aplikacji: login, skrót hasła, rola i to, czy może się logować.
 * <p>
 * Hasła nie ma w bazie, jest tylko jego skrót BCrypt z przedrostkiem algorytmu,
 * np. {@code {bcrypt}$2a$10$...}. Przedrostek mówi Spring Security, którym algorytmem
 * sprawdzać hasło przy logowaniu. Użytkowników dodaje skrypt
 * {@code src/main/sql/dodaj_uzytkownika.sql}.
 * <p>
 * Ograniczenia w bazie (login obowiązkowy i unikalny, rola zapisana nazwą) są zapisane
 * w adnotacjach, więc ma je też baza testowa, której schemat powstaje z encji.
 *
 * @author Wojciech Zaręba
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uzytkownik_login_key", columnNames = "login"))
public class Uzytkownik {

	/** Najdłuższy login: tyle przyjmuje kolumna w bazie. */
	public static final int MAKS_DLUGOSC_LOGINU = 50;

	/** Identyfikator nadawany przez bazę z sekwencji {@code uzytkownik_seq}, tak jak w {@link Pokoj}. */
	@Id
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "uzytkownik_seq")
	@SequenceGenerator(name = "uzytkownik_seq", sequenceName = "uzytkownik_seq", allocationSize = 1)
	private long id;

	@Column(nullable = false, length = MAKS_DLUGOSC_LOGINU)
	private String login;

	/** Skrót hasła z przedrostkiem algorytmu; skrót BCrypt ma 60 znaków, przedrostek 8. */
	@Column(nullable = false, length = 100)
	private String haslo;

	/**
	 * Rola zapisana nazwą ({@code KIEROWNIK}), a nie numerem kolejnym w enumeracji:
	 * skrypt dodający użytkownika wpisuje nazwę, a nowa rola w środku enumeracji
	 * nie przesunie ról już zapisanych.
	 */
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Rola rola;

	/** Nieaktywny użytkownik zostaje w bazie, ale nie może się zalogować. */
	@Column(nullable = false)
	private boolean aktywny;

	public long getId() {
		return id;
	}

	public String getLogin() {
		return login;
	}

	public void setLogin(String login) {
		this.login = login;
	}

	public String getHaslo() {
		return haslo;
	}

	public void setHaslo(String haslo) {
		this.haslo = haslo;
	}

	public Rola getRola() {
		return rola;
	}

	public void setRola(Rola rola) {
		this.rola = rola;
	}

	public boolean isAktywny() {
		return aktywny;
	}

	public void setAktywny(boolean aktywny) {
		this.aktywny = aktywny;
	}
}
