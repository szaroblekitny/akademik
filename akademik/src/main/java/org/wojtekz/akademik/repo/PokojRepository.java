package org.wojtekz.akademik.repo;

import java.util.List;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.wojtekz.akademik.entity.Pokoj;

/**
 * Interfejs rozszerzający JpaRepository dla klasy Pokoj. Zawiera dodatkowe metody
 * dla obsługi Pokoi w bazie danych.
 * 
 * @author Wojtek Zaręba
 *
 */
public interface PokojRepository extends JpaRepository<Pokoj, Long> {
	
	/**
	 * Wyszukiwanie pokoju po jego numerze.
	 * Teoretycznie może być kilka pokoi o tym samym numerze, chociaż nie powinno,
	 * ale życie jest bogate.
	 * 
	 * @param numerPokoju numer pokoju, nie jest tożsamy z identyfikatorem, np. może być numer "103A"
	 * @return obiekt Pokoj
	 */
	List<Pokoj> findByNumerPokoju(String numerPokoju);
	
	/**
	 * Kasowanie pokoju o podanym numerze. Ponieważ rekordy są zmieniane,
	 * konieczne jest dodanie adnotacji Modifying.
	 * 
	 * @param numerPokoju numer pokoju
	 */
	@Modifying
	@Query("delete from Pokoj p where p.numerPokoju = ?1")
	void deleteByNumber(String numerPokoju);

	/**
	 * Wszystkie pokoje razem z listami mieszkańców, pobranymi w tym samym zapytaniu.
	 * Każdy pokój występuje w wyniku raz, bez względu na liczbę mieszkańców.
	 * Dla stron, które czytają mieszkańców pokoju już po zamknięciu transakcji.
	 *
	 * @return wszystkie pokoje z wczytanymi mieszkańcami
	 */
	@EntityGraph(attributePaths = "zakwaterowani")
	@Query("select pp from Pokoj pp")
	List<Pokoj> wszystkieZMieszkancami();

	/**
	 * Wszystkie pokoje zablokowane na czas kwaterowania, z podniesionymi numerami wersji.
	 * Kwaterowanie zapisuje przydział w rekordach studentów, więc sam zapis nie zmieniłby wersji
	 * pokoju i nikt by nie zauważył, że w tym samym czasie ktoś zmienił np. liczbę miejsc.
	 * Dzięki tej metodzie:
	 * <ul>
	 * <li>do końca transakcji nikt inny nie zmieni ani nie usunie żadnego pokoju, tylko poczeka;</li>
	 * <li>zapis pokoju wczytanego przed kwaterowaniem kończy się konfliktem wersji;</li>
	 * <li>gdy ta transakcja wczytała pokój już wcześniej, a ktoś go potem zmienił, konflikt
	 *     zgłasza kwaterowanie.</li>
	 * </ul>
	 * Pokoje są blokowane zawsze w kolejności ID, żeby dwa kwaterowania naraz nie zakleszczyły
	 * się na pokojach. Działa tylko w otwartej transakcji.
	 *
	 * @return wszystkie pokoje według ID
	 * @throws org.springframework.dao.ConcurrencyFailureException gdy ktoś w międzyczasie zmienił
	 *         któryś pokój albo nie udało się założyć blokady
	 */
	@Lock(LockModeType.PESSIMISTIC_FORCE_INCREMENT)
	@Query("select pp from Pokoj pp order by pp.id")
	List<Pokoj> wszystkieDoKwaterowania();

}
