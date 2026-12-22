package org.wojtekz.akademik.conf;

import java.util.Map;
import java.util.function.Supplier;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.ObjectFactory;
import org.springframework.beans.factory.config.Scope;

import jakarta.faces.component.UIViewRoot;
import jakarta.faces.context.FacesContext;

/**
 * Zakres widoku JSF dla beanów Springa: każde otwarcie strony w przeglądarce ma własny
 * egzemplarz beana, który żyje między kliknięciami na tej stronie.
 *
 * <h2>Co to jest zakres</h2>
 * Zakres (ang. <i>scope</i>) mówi, jak długo żyje bean i kto dzieli jeden egzemplarz.
 * Gdy strona albo inny bean prosi o beana, Spring pyta o niego zakres, a ten oddaje istniejący
 * egzemplarz albo każe utworzyć nowy. Najczęstsze zakresy to:
 * <ul>
 * <li>{@code singleton} (domyślny): jeden egzemplarz na całą aplikację;</li>
 * <li>{@code session}: jeden na sesję HTTP, czyli wspólny dla wszystkich kart przeglądarki;</li>
 * <li>{@code request}: nowy przy każdym żądaniu;</li>
 * <li>{@code view}, czyli ten: jeden na otwartą stronę. Trwa dłużej niż żądanie,
 *     a krócej niż sesja.</li>
 * </ul>
 * Spring nie ma zakresu widoku, bo widok to pojęcie z JSF. JSF ma do tego adnotację
 * {@code @ViewScoped}, ale działa ona tylko dla beanów CDI (Contexts and Dependency Injection),
 * a nasze beany tworzy Spring. Ta klasa łączy oba światy.
 *
 * <h2>Po co jest potrzebny</h2>
 * Przycisk w wierszu tabeli JSF nie przysyła identyfikatora rekordu, tylko numer wiersza, np.
 * {@code form:studentTab:1:usun}. Serwer bierze rekord spod tego numeru z listy w beanie, więc
 * musi to być ta sama lista, z której powstała strona. W zakresie sesji wszystkie karty
 * przeglądarki dzielą jedną listę: student dodany w jednej karcie przesuwa wiersze i kosz
 * w drugiej karcie usuwa kogoś innego, niż widać. W zakresie widoku każda karta ma własną listę.
 *
 * <h2>Jak długo żyje bean</h2>
 * <ul>
 * <li>Powstaje, gdy strona pierwszy raz o niego poprosi.</li>
 * <li>Zostaje ten sam przy kliknięciach, które nie opuszczają strony, także przez AJAX.</li>
 * <li>Nowy powstaje po wejściu na stronę z menu, po odświeżeniu (F5) i w nowej karcie.</li>
 * </ul>
 * Karta pokazuje więc dane z chwili otwarcia i nie widzi zmian z innych kart aż do odświeżenia.
 * Bean trzyma tylko stan ekranu; reguły i aktualny stan bazy sprawdzają usługi przy zapisie.
 *
 * <h2>Gdzie leży i ile kosztuje</h2>
 * Beany leżą w mapie widoku ({@link UIViewRoot#getViewMap()}), pod swoimi nazwami. JSF trzyma
 * te mapy w sesji i odnajduje właściwą po identyfikatorze widoku, który strona przysyła przy
 * każdym kliknięciu. Mapa zostaje w sesji także po opuszczeniu strony. Mojarra pamięta ich
 * najwyżej 25 na sesję (parametr {@code com.sun.faces.numberOfActiveViewMaps}) i usuwa najdawniej
 * używane, a z końcem sesji znikają wszystkie.
 *
 * <h2>Użycie</h2>
 * Zakres rejestruje {@link MainConfiguration#zakresWidoku()}, a bean wybiera go adnotacją:
 * <pre>{@code
 * @Component
 * @Scope(ZakresWidoku.WIDOK)
 * public class StudentBean implements Serializable { ... }
 * }</pre>
 * Takiego beana nie wolno wstrzykiwać wprost do singletona: singleton powstaje przy starcie
 * aplikacji, gdy żadnego widoku jeszcze nie ma.
 *
 * @author Wojciech Zaręba
 * @see Scope
 */
public class ZakresWidoku implements Scope {
	private static final Logger logg = LogManager.getLogger();

	/** Nazwa zakresu do adnotacji {@code @Scope}. */
	public static final String WIDOK = "view";

	/** Skąd wziąć mapę bieżącego widoku; pytamy przy każdym wywołaniu, bo każde żądanie może dotyczyć innej strony. */
	private final Supplier<Map<String, Object>> mapaWidoku;

	/**
	 * Tworzy zakres, który bierze mapę widoku z bieżącego żądania JSF.
	 */
	public ZakresWidoku() {
		this(ZakresWidoku::mapaBiezacegoWidoku);
	}

	/**
	 * Tworzy zakres z podanym źródłem mapy widoku. Pozwala testować zakres bez JSF,
	 * na zwykłej mapie.
	 *
	 * @param mapaWidoku daje mapę bieżącego widoku albo {@code null}, gdy widoku nie ma
	 */
	ZakresWidoku(Supplier<Map<String, Object>> mapaWidoku) {
		this.mapaWidoku = mapaWidoku;
	}

	/**
	 * Mapa widoku z bieżącego żądania. {@link FacesContext} jest przypisany do wątku, który
	 * obsługuje żądanie, więc każdy użytkownik i każda karta dostają swoją mapę.
	 *
	 * @return mapa widoku albo {@code null} poza żądaniem JSF i zanim JSF ustali widok
	 */
	private static Map<String, Object> mapaBiezacegoWidoku() {
		FacesContext kontekst = FacesContext.getCurrentInstance();
		if (kontekst == null || kontekst.getViewRoot() == null) {
			return null;
		}
		return kontekst.getViewRoot().getViewMap();
	}

	/**
	 * Mapa bieżącego widoku, z czytelnym błędem, gdy jej nie ma.
	 *
	 * @return mapa widoku, nigdy {@code null}
	 * @throws IllegalStateException gdy nie ma widoku
	 */
	private Map<String, Object> mapa() {
		Map<String, Object> mapa = mapaWidoku.get();
		if (mapa == null) {
			throw new IllegalStateException("Bean w zakresie widoku jest dostępny tylko w żądaniu strony JSF");
		}
		return mapa;
	}

	/**
	 * Oddaje beana z bieżącego widoku. Gdy go tam jeszcze nie ma, Spring tworzy nowy,
	 * a zakres zapamiętuje go w mapie widoku na następne kliknięcia.
	 *
	 * @param nazwa nazwa beana, np. {@code studentBean}
	 * @param fabryka tworzy nowy egzemplarz razem ze wstrzykniętymi zależnościami
	 * @return bean należący do bieżącego widoku
	 * @throws IllegalStateException gdy nie ma widoku, np. poza żądaniem JSF
	 */
	@Override
	public Object get(String nazwa, ObjectFactory<?> fabryka) {
		Map<String, Object> mapa = mapa();
		Object bean = mapa.get(nazwa);
		if (bean == null) {
			bean = fabryka.getObject();
			mapa.put(nazwa, bean);
		}
		return bean;
	}

	/**
	 * Usuwa beana z bieżącego widoku. Następne {@link #get(String, ObjectFactory)} utworzy nowego.
	 *
	 * @param nazwa nazwa beana
	 * @return usunięty bean albo {@code null}, gdy widok go nie miał
	 * @throws IllegalStateException gdy nie ma widoku, np. poza żądaniem JSF
	 */
	@Override
	public Object remove(String nazwa) {
		return mapa().remove(nazwa);
	}

	/**
	 * Spring woła tę metodę tylko dla beanów ze sprzątaniem (np. {@code @PreDestroy}).
	 * Ten zakres sprzątania nie obsługuje, więc zostawia ostrzeżenie w logu. Beany stron go
	 * nie potrzebują, bo trzymają tylko dane, a nie np. otwarte pliki czy połączenia.
	 *
	 * @param nazwa nazwa beana
	 * @param sprzatanie metoda sprzątająca, której ten zakres nie wywoła
	 */
	@Override
	public void registerDestructionCallback(String nazwa, Runnable sprzatanie) {
		logg.warn("----->>> zakres widoku nie wywoła metody sprzątającej beana {}", nazwa);
	}

	/**
	 * Obiekty związane z zakresem, dostępne w wyrażeniach Springa, tak jak {@code session}
	 * w zakresie sesji. Ten zakres żadnych nie udostępnia.
	 *
	 * @param klucz nazwa obiektu
	 * @return zawsze {@code null}
	 */
	@Override
	public Object resolveContextualObject(String klucz) {
		return null;
	}

	/**
	 * Identyfikator bieżącego widoku, w Springu nieobowiązkowy. Nic go tu nie używa.
	 *
	 * @return zawsze {@code null}
	 */
	@Override
	public String getConversationId() {
		return null;
	}
}
