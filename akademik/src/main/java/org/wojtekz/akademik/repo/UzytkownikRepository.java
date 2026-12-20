package org.wojtekz.akademik.repo;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.wojtekz.akademik.entity.Uzytkownik;

/**
 * Użytkownicy aplikacji w bazie danych.
 *
 * @author Wojciech Zaręba
 */
public interface UzytkownikRepository extends JpaRepository<Uzytkownik, Long> {

	/**
	 * Wyszukuje użytkownika po loginie. Zapytanie składa Spring Data z nazwy metody.
	 *
	 * @param login login użytkownika
	 * @return użytkownik albo pusty wynik, gdy nie ma takiego loginu
	 */
	Optional<Uzytkownik> findByLogin(String login);
}
