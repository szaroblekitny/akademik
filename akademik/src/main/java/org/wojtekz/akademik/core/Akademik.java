package org.wojtekz.akademik.core;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.wojtekz.akademik.entity.Plec;
import org.wojtekz.akademik.entity.Pokoj;
import org.wojtekz.akademik.entity.Student;
import org.wojtekz.akademik.plik.NieprawidlowyPlikException;
import org.wojtekz.akademik.repo.PokojRepository;
import org.wojtekz.akademik.repo.StudentRepository;
import org.wojtekz.akademik.service.DaneService;

/**
 * Logika kwaterunku: {@link #zakwateruj()} przydziela studentów z bazy do pokoi
 * (kobiety i mężczyzn osobno) i zwraca meldunek dla użytkownika. Aplikacja webowa
 * woła tylko tę metodę.
 *
 * <h2>Algorytm kwaterowania</h2>
 * Pytanie brzmi: które pokoje dać kobietom, żeby ich miejsc starczyło dla kobiet, a reszty
 * dla mężczyzn? To klasyczny problem <b>sumy podzbioru</b>. Przy naszych rozmiarach
 * (dziesiątki, najwyżej setki pokoi) rozwiązujemy go dokładnie metodą programowania
 * dynamicznego, a nie heurystyką. Heurystyka „liczniejsza grupa i największe pokoje
 * pierwsze” zawodzi np. dla pokoi 5, 4, 3, 3 oraz 7 kobiet i 7 mężczyzn: jedna grupa
 * dostaje 5 + 4, druga 3 + 3, czyli 6 miejsc na 7 osób, a wszyscy mieszczą się przy
 * podziale 4 + 3 i 5 + 3.
 * <ol>
 * <li><b>Osiągalne sumy.</b> Tablica o długości „suma wszystkich miejsc + 1” mówi, jakie
 *     sumy miejsc da się złożyć z pokoi. Każdy kolejny pokój dodaje nowe sumy: {@code suma}
 *     jest osiągalna, jeśli osiągalna była {@code suma − pojemność}. Tablica pamięta, który
 *     pokój dał daną sumę, żeby potem odtworzyć zestaw pokoi.</li>
 * <li><b>Wybór sumy dla kobiet.</b> Spośród osiągalnych sum wybieramy tę, przy której
 *     zakwaterowanych jest najwięcej: {@code min(kobiet, suma) + min(mezczyzn, razem − suma)},
 *     gdzie {@code kobiet} i {@code mezczyzn} to liczby kobiet i mężczyzn. Gdy wszyscy się
 *     mieszczą, wychodzi liczba wszystkich studentów; gdy nie, ta sama reguła daje jak
 *     najmniej osób bez miejsca, bez względu na płeć. Przy remisie bez miejsca zostaje osoba
 *     z liczniejszej grupy, a przy dalszym remisie wygrywa mniejsza suma dla kobiet.</li>
 * <li><b>Przydział.</b> Kobiety idą do pokoi z wybranego zestawu, mężczyźni do pozostałych.
 *     W obrębie grupy najpierw najmniejsze pokoje, studenci w kolejności ID.</li>
 * <li><b>Wynik niezależny od kolejności w bazie.</b> Pokoje najpierw sortujemy (liczba
 *     miejsc malejąco, potem numer), więc to samo wejście daje zawsze ten sam przydział.</li>
 * </ol>
 * Koszt to (liczba pokoi) × (suma miejsc) prostych operacji: dla 100 pokoi po 3 miejsca
 * 30 tysięcy, czyli nic.
 * <p>
 * Metoda {@link #akademik(InputStream, BufferedWriter)} to pozostałość wersji
 * z wiersza poleceń: importuje plik danych, kwateruje i zapisuje stan akademika.
 * Używają jej już tylko testy.
 * 
 * @author Wojciech Zaręba
 *
 */
@Component
public class Akademik {
	private static final Logger logg = LogManager.getLogger();
	
	private DaneService daneService;
	private StudentRepository studentRepo;
	private PokojRepository pokojRepo;
	
	@Autowired
	public void setDaneService(DaneService daneService) {
		this.daneService = daneService;
	}

	@Autowired
	public void setStudentRepo(StudentRepository studentRepo) {
		this.studentRepo = studentRepo;
	}

	@Autowired
	public void setPokojRepo(PokojRepository pokojRepo) {
		this.pokojRepo = pokojRepo;
	}


	/**
	 * Wykonuje zadania dla aplikacji wywoływanej z wiersza poleceń.
	 * Kasuje wszystkie dane z bazy, wczytuje pokoje i studentów z pliku danych,
	 * wykonuje zakwaterowanie i generuje stan akademika po zakwaterowaniu.
	 * Dla aplikacji webowej całkowicie nieprzydatna :-).
	 * <p>
	 * Strumienie zamyka ten, kto je otworzył.
	 * 
	 * @param dane plik z pokojami i studentami w formacie {@code akademik.xsd}
	 * @param outputWriter zapisywacz wyniku stanu akademika po zakwaterowaniu
	 * 
	 */
	public void akademik(InputStream dane, BufferedWriter outputWriter) {
		// ot i cała logika naszej tekstowej aplikacji:
		try {
			
			// import sam kasuje stare dane (krok 2.3)
			daneService.importuj(dane);
			podajStanAkademika(outputWriter, zakwateruj().komunikat());
			outputWriter.flush();
			
		} catch (NieprawidlowyPlikException npe) {
			logg.error("----- ERROR >> Błędny plik z danymi: ", npe);
		} catch (Exception ee) {
			logg.error("----- ERROR >> Całkowicie błędny błąd: ", ee);
		}
	}
	 
	
	/** Meldunek, gdy wszyscy z określoną płcią dostali pokój. */
	static final String UDANE = "Kwaterowanie udane";

	/**
	 * Kwaterowanie studentów w pokojach według algorytmu opisanego w komentarzu klasy.
	 * Praktycznie wykonywany jest zapis pokoju w rekordzie studenta; rekord pokoju
	 * nie jest zmieniany. Przydział dostają wszyscy studenci z określoną płcią, więc wcześniejszy
	 * przydział się nie liczy; ci, dla których zabrakło miejsca, zachowują jednak stary pokój,
	 * dlatego aplikacja woła {@link #zakwaterujOdNowa()}, które najpierw opróżnia akademik.
	 *
	 * @return wynik z liczbą studentów bez pokoju i meldunkiem: {@value #UDANE} albo ile osób
	 *         zostało bez miejsca, oraz lista studentów bez określonej płci, jeśli tacy są
	 */
	public WynikKwaterowania zakwateruj() {
		logg.info("------------------>>> KWATERUNEK <<<-------------------");

		// pokoje w stałej kolejności: największe pierwsze, potem według numeru
		List<Pokoj> pokoje = new ArrayList<>(pokojRepo.findAll());
		pokoje.sort(Comparator.comparingInt(Pokoj::getLiczbaMiejsc).reversed()
				.thenComparing(Pokoj::getNumerPokoju, PolskaKolejnosc.napisow()));
		List<Student> kobiety = wedlugId(studentRepo.findByPlec(Plec.KOBIETA));
		List<Student> mezczyzni = wedlugId(studentRepo.findByPlec(Plec.MEZCZYZNA));
		logg.info("----->>> pokoi {}, kobiet {}, mężczyzn {}", pokoje.size(), kobiety.size(), mezczyzni.size());
		logg.debug("----->>> pokoje w kolejności algorytmu (numer/miejsca): {}", opis(pokoje));

		boolean[] dlaKobiet = pokojeDlaKobiet(pokoje, kobiety.size(), mezczyzni.size());
		List<Pokoj> pokojeKobiet = new ArrayList<>();
		List<Pokoj> pokojeMezczyzn = new ArrayList<>();
		for (int ii = 0; ii < pokoje.size(); ii++) {
			if (dlaKobiet[ii]) {
				pokojeKobiet.add(pokoje.get(ii));
			} else {
				pokojeMezczyzn.add(pokoje.get(ii));
			}
		}
		// w obrębie grupy najpierw najmniejsze pokoje
		Comparator<Pokoj> najmniejszePierwsze = Comparator.comparingInt(Pokoj::getLiczbaMiejsc)
				.thenComparing(Pokoj::getNumerPokoju, PolskaKolejnosc.napisow());
		pokojeKobiet.sort(najmniejszePierwsze);
		pokojeMezczyzn.sort(najmniejszePierwsze);
		logg.debug("----->>> pokoje dla kobiet: {}; dla mężczyzn: {}", opis(pokojeKobiet), opis(pokojeMezczyzn));

		logg.debug("----->>> kwaterowanie kobiet, ID {}", kobiety.stream().map(Student::getId).toList());
		int bezMiejscaKobiet = zakwaterujGrupe(pokojeKobiet, kobiety);
		logg.debug("----->>> kwaterowanie mężczyzn, ID {}", mezczyzni.stream().map(Student::getId).toList());
		int bezMiejscaMezczyzn = zakwaterujGrupe(pokojeMezczyzn, mezczyzni);
		logg.debug("----->>> bez miejsca: kobiet {}, mężczyzn {}", bezMiejscaKobiet, bezMiejscaMezczyzn);

		String meldunek;
		if (bezMiejscaKobiet + bezMiejscaMezczyzn == 0) {
			logg.info("---------------->>> ZAKWATEROWANO <<<-----------------");
			meldunek = UDANE;
		} else {
			meldunek = "Bez miejsca zostało osób: " + (bezMiejscaKobiet + bezMiejscaMezczyzn)
					+ " (kobiet: " + bezMiejscaKobiet + ", mężczyzn: " + bezMiejscaMezczyzn + ")";
			logg.warn("------->>> {} <<<-------", meldunek);
		}

		// Student bez płci nie trafia na żadną z dwóch list, więc kwaterowanie go pomija.
		// Bez tego sprawdzenia meldunek mógł brzmieć „Kwaterowanie udane”, choć ktoś
		// został bez pokoju (błąd zgłoszony 11.11.2026).
		List<Student> bezPlci = studentRepo.findByPlecIsNull();
		if (!bezPlci.isEmpty()) {
			String kto = String.join(", ", bezPlci.stream()
					.map(student -> student.getImie() + " " + student.getNazwisko())
					.toList());
			// w logu same ID: imiona i nazwiska to dane osobowe (punkt B3 audytu po Etapie 2)
			logg.warn("----->>> studenci bez określonej płci, bez pokoju, ID: {}",
					bezPlci.stream().map(Student::getId).toList());
			String brak = "Bez określonej płci: " + kto;
			meldunek = UDANE.equals(meldunek) ? brak : meldunek + ". " + brak;
		}
		int niezakwaterowani = bezMiejscaKobiet + bezMiejscaMezczyzn + bezPlci.size();
		return new WynikKwaterowania(niezakwaterowani == 0, niezakwaterowani, meldunek);
	}

	/**
	 * Kroki 1 i 2 algorytmu z opisu klasy: wybiera zestaw pokoi dla kobiet. Pozostałe pokoje
	 * są dla mężczyzn. Metoda nie zapisuje niczego w bazie, tylko liczy.
	 *
	 * <h4>1. Tablica osiągalnych sum</h4>
	 * {@code razem} to suma miejsc we wszystkich pokojach. Tablica {@code skad} ma długość
	 * {@code razem + 1}: element {@code skad[suma]} mówi, czy da się wybrać pokoje o łącznej
	 * liczbie miejsc dokładnie {@code suma}, a jeśli tak, to który pokój tę sumę „zamknął”.
	 * Wartości:
	 * <ul>
	 * <li>{@code NIEOSIAGALNA} (−1): takiej sumy nie da się złożyć z żadnych pokoi;</li>
	 * <li>{@code POCZATEK} (−2): tylko dla {@code suma = 0}, czyli pustego zestawu pokoi;</li>
	 * <li>indeks pokoju (0, 1, 2…): tę sumę złożył po raz pierwszy ten pokój razem
	 *     z pokojami o mniejszych indeksach, których suma wynosi {@code suma − jego miejsca}.</li>
	 * </ul>
	 * Pokoje dokładamy po kolei. Dla pokoju z {@code miejsc} miejscami każda {@code suma},
	 * dla której osiągalna była już {@code suma − miejsc}, staje się osiągalna. Pętla po
	 * {@code suma} idzie od góry w dół: dzięki temu {@code suma − miejsc} pochodzi tylko
	 * z wcześniejszych pokoi i żaden pokój nie jest liczony dwa razy. Pętla od dołu pozwoliłaby
	 * dodać ten sam pokój wielokrotnie (z 0 do {@code miejsc}, potem z {@code miejsc}
	 * do {@code 2 × miejsc} itd.).
	 * Osiągalna suma zapamiętuje pierwszy pokój, który ją złożył, i później się nie zmienia.
	 *
	 * <h4>2. Wybór sumy</h4>
	 * Dla każdej osiągalnej sumy kobiet w pokojach jest {@code min(kobiet, suma)}, a mężczyzn
	 * {@code min(mezczyzn, razem − suma)}. Wybieramy sumę, przy której razem jest ich najwięcej.
	 * Przy remisie wygrywa suma, przy której mniej osób bez miejsca ma mniej liczna grupa
	 * (bez miejsca zostaje więc ktoś z liczniejszej), a przy dalszym remisie
	 * suma najmniejsza, bo pętla idzie rosnąco i zamienia wybór tylko na lepszy. Gdy wszyscy
	 * się mieszczą, wychodzi najmniejsza suma nie mniejsza niż liczba kobiet, więc mężczyznom
	 * zostaje jak najwięcej miejsc.
	 *
	 * <h4>3. Odtworzenie zestawu pokoi</h4>
	 * Od wybranej sumy idziemy wstecz: pokój {@code skad[suma]} jest w zestawie, a reszta
	 * zestawu składa się na sumę {@code suma − jego miejsca}. Powtarzamy, aż suma spadnie do 0.
	 * Indeksy pokoi maleją po drodze (sumę mniejszą złożyły wcześniejsze pokoje), więc każdy
	 * pokój trafia do zestawu najwyżej raz.
	 *
	 * <h4>Przykład</h4>
	 * Pokoje 4, 3 i 2 miejsca (indeksy 0, 1, 2), 2 kobiety, 4 mężczyzn, {@code razem = 9}.
	 * <pre>
	 * po pokoju 0 (4 miejsca): skad[4] = 0
	 * po pokoju 1 (3 miejsca): skad[7] = 1, skad[3] = 1
	 * po pokoju 2 (2 miejsca): skad[9] = 2, skad[6] = 2, skad[5] = 2, skad[2] = 2
	 * osiągalne sumy: 0, 2, 3, 4, 5, 6, 7, 9 (nie da się złożyć 1 ani 8)
	 *
	 * suma = 0: 0 kobiet + 4 mężczyzn = 4
	 * suma = 2: 2 kobiety + 4 mężczyzn = 6   ← pierwsza najlepsza
	 * suma = 3, 4, 5: także 6               (remis, zostaje suma = 2)
	 * suma = 6: 2 kobiety + 3 mężczyzn = 5
	 * suma = 7: 2 kobiety + 2 mężczyzn = 4
	 * suma = 9: 2 kobiety + 0 mężczyzn = 2
	 *
	 * odtworzenie: suma = 2, skad[2] = 2 → pokój 2; suma = 2 − 2 = 0, koniec
	 * </pre>
	 * Kobiety dostają pokój 2-osobowy, mężczyźni pokoje 4- i 3-osobowy.
	 * <p>
	 * Koszt: (liczba pokoi) × {@code razem} kroków w punkcie 1, a w punktach 2 i 3 po
	 * {@code razem} kroków.
	 *
	 * @param pokoje pokoje w kolejności z kroku 4 algorytmu
	 * @param kobiet liczba kobiet
	 * @param mezczyzn liczba mężczyzn
	 * @return dla każdego pokoju (ten sam indeks co w {@code pokoje}) {@code true},
	 *         jeśli pokój jest dla kobiet
	 */
	static boolean[] pokojeDlaKobiet(List<Pokoj> pokoje, int kobiet, int mezczyzn) {
		int razem = pokoje.stream().mapToInt(Pokoj::getLiczbaMiejsc).sum();

		// skad[suma]: indeks pokoju, który jako pierwszy złożył tę sumę; NIEOSIAGALNA, gdy
		// takiej sumy nie da się złożyć; skad[0] (pusty zestaw) to POCZATEK
		final int NIEOSIAGALNA = -1;
		final int POCZATEK = -2;
		int[] skad = new int[razem + 1];
		Arrays.fill(skad, NIEOSIAGALNA);
		skad[0] = POCZATEK;
		for (int ii = 0; ii < pokoje.size(); ii++) {
			int miejsc = pokoje.get(ii).getLiczbaMiejsc();
			// od góry, żeby suma - miejsc pochodziła z wcześniejszych pokoi (każdy pokój raz)
			for (int suma = razem; suma >= miejsc; suma--) {
				if (skad[suma] == NIEOSIAGALNA && skad[suma - miejsc] != NIEOSIAGALNA) {
					skad[suma] = ii;
				}
			}
		}
		if (logg.isDebugEnabled()) {
			List<Integer> osiagalne = new ArrayList<>();
			for (int suma = 0; suma <= razem; suma++) {
				if (skad[suma] != NIEOSIAGALNA) {
					osiagalne.add(suma);
				}
			}
			logg.debug("----->>> osiągalne sumy miejsc ({} z {}): {}", osiagalne.size(), razem + 1, osiagalne);
		}

		// najwięcej zakwaterowanych; przy remisie mniej osób bez miejsca w mniej licznej
		// grupie; przy dalszym remisie mniejsza suma (pierwsza znaleziona)
		int najlepszaSuma = 0;
		int najwiecejZakwaterowanych = -1;
		int najmniejBezMiejscaWMniejszej = Integer.MAX_VALUE;
		for (int suma = 0; suma <= razem; suma++) {
			if (skad[suma] == NIEOSIAGALNA) {
				continue;
			}
			int kobietWPokojach = Math.min(kobiet, suma);
			int mezczyznWPokojach = Math.min(mezczyzn, razem - suma);
			int zakwaterowanych = kobietWPokojach + mezczyznWPokojach;
			int bezMiejscaWMniejszej = 0;
			if (kobiet < mezczyzn) {
				bezMiejscaWMniejszej = kobiet - kobietWPokojach;
			} else if (mezczyzn < kobiet) {
				bezMiejscaWMniejszej = mezczyzn - mezczyznWPokojach;
			}
			if (zakwaterowanych > najwiecejZakwaterowanych
					|| (zakwaterowanych == najwiecejZakwaterowanych
						&& bezMiejscaWMniejszej < najmniejBezMiejscaWMniejszej)) {
				najlepszaSuma = suma;
				najwiecejZakwaterowanych = zakwaterowanych;
				najmniejBezMiejscaWMniejszej = bezMiejscaWMniejszej;
			}
		}
		logg.debug("----->>> suma miejsc dla kobiet {} z {}: zakwaterowanych {} z {}, bez miejsca w mniej licznej grupie {}",
				najlepszaSuma, razem, najwiecejZakwaterowanych, kobiet + mezczyzn, najmniejBezMiejscaWMniejszej);

		// odtworzenie zestawu: idziemy wstecz po pokojach, które złożyły sumę
		boolean[] dlaKobiet = new boolean[pokoje.size()];
		for (int suma = najlepszaSuma; suma > 0; suma -= pokoje.get(skad[suma]).getLiczbaMiejsc()) {
			logg.debug("----->>> odtworzenie: suma {} złożona przez pokój {} ({} miejsc)", suma,
					pokoje.get(skad[suma]).getNumerPokoju(), pokoje.get(skad[suma]).getLiczbaMiejsc());
			dlaKobiet[skad[suma]] = true;
		}
		return dlaKobiet;
	}

	/**
	 * Krok 3 algorytmu: kwateruje grupę studentów jednej płci, po kolei w podanych pokojach.
	 *
	 * @param pokoje pokoje grupy, najmniejsze pierwsze
	 * @param studenci studenci grupy w kolejności ID
	 * @return liczba studentów, dla których zabrakło miejsca
	 */
	private int zakwaterujGrupe(List<Pokoj> pokoje, List<Student> studenci) {
		int nastepny = 0;
		for (Pokoj pokoj : pokoje) {
			int pierwszy = nastepny;
			for (int miejsce = 0; miejsce < pokoj.getLiczbaMiejsc() && nastepny < studenci.size(); miejsce++) {
				Student student = studenci.get(nastepny++);
				pokoj.zakwateruj(student);
				studentRepo.save(student);
			}
			// w logu same ID: imiona i nazwiska to dane osobowe
			List<Student> mieszkancy = studenci.subList(pierwszy, nastepny);
			logg.debug("----->>> pokój {} ({} miejsc): ID studentów {}", pokoj.getNumerPokoju(),
					pokoj.getLiczbaMiejsc(), mieszkancy.stream().map(Student::getId).toList());
		}
		if (nastepny < studenci.size()) {
			logg.debug("----->>> bez miejsca, ID studentów {}",
					studenci.subList(nastepny, studenci.size()).stream().map(Student::getId).toList());
		}
		return studenci.size() - nastepny;
	}

	/** @return pokoje do logu, np. „103/4, 102/3” (numer/liczba miejsc) */
	private static String opis(List<Pokoj> pokoje) {
		return String.join(", ", pokoje.stream()
				.map(pokoj -> pokoj.getNumerPokoju() + "/" + pokoj.getLiczbaMiejsc())
				.toList());
	}

	/** @return kopia listy posortowana według ID */
	private static List<Student> wedlugId(List<Student> studenci) {
		List<Student> kopia = new ArrayList<>(studenci);
		kopia.sort(Comparator.comparingLong(Student::getId));
		return kopia;
	}
	
	/**
	 * Opróżnia akademik i kwateruje wszystkich od nowa, w jednej transakcji: albo zapisuje się
	 * cały nowy kwaterunek, albo, przy błędzie, nic i każdy zostaje w swoim pokoju.
	 * <p>
	 * {@code @Transactional} działa przez proxy Springa, więc tylko przy wywołaniu z zewnątrz,
	 * np. z {@code ZakwaterujBean}. Wywołania {@link #oproznij()} i {@link #zakwateruj()}
	 * wewnątrz tej metody omijają proxy, ale wykonują się już w otwartej transakcji.
	 *
	 * @return wynik z {@link #zakwateruj()}
	 */
	@Transactional
	public WynikKwaterowania zakwaterujOdNowa() {
		oproznij();
		return zakwateruj();
	}

	/**
	 * Opróżnienie akademika. Po prostu wymazuje numery pokoi z tabeli studentów,
	 * w jednej transakcji.
	 */
	@Transactional
	public void oproznij() {
		logg.info("-------- OPRÓŻNIENIE ---------");

		for (Student student : studentRepo.findAll()) {
			student.setPokoj(null);
			studentRepo.save(student);
		}
	}


	/**
	 * Wypisuje do bufora stan kwaterunku akademika w formie raportu tekstowego. Podaje listę pokoi z nazwiskami
	 * zakwaterowanych studentów.
	 * 
	 * @param writer BufferedWriter - tam zapiywany jest raport
	 * @param meldunek komunikat o wyniku kwaterowania
	 * @throws IOException błąd zapisu
	 */
	public void podajStanAkademika(BufferedWriter writer, String meldunek) throws IOException {
		List<Pokoj> spisPokoi = pokojRepo.findAll();
		for(Pokoj pokoj : spisPokoi) {
			writer.write(pokoj.toString());
			writer.newLine();
			// Wyświetlamy studentów z pokoju
			List<Student> mieszkancy = pokoj.getZakwaterowani();

			for (Student mieszka : mieszkancy) {
				writer.write(mieszka.toString());
				writer.newLine();
			}

			writer.newLine();
		}
		
		writer.write(meldunek);
		writer.newLine();
		writer.write("===================");
	}
}
