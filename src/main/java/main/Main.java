package main;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Persistence;
import model.*;

public class Main {
	private static final Logger LOG_HIBERNATE = Logger.getLogger("org.hibernate");

	public static void main(String[] args) {
		LOG_HIBERNATE.setLevel(Level.SEVERE);

		EntityManagerFactory emf = Persistence.createEntityManagerFactory("clasePU");
		EntityManager em = emf.createEntityManager();

		try {
			// Consultas SELECT
			// Sin usar JPQL
			//listadoNombresPaises(em);
			//verIdiomas(em, "Spain");
			//paisesDeUnContinente(em, "Europe");

			// Usando JPQL
			//paisesDeUnContinente2(em, "Europe");
			//idiomasOficiales(em, "Canada");
			//estadisticasDeUnPais(em, "Spain", 2018);
			//paisesConMasPib(em, 2018);
			//paisesPorRegion(em);
			//paisesQueEmpiezanPor(em, "Sp");
			
			// INSERT
			//insertaContinente(em,"Chiquitistán");
			//insertaRegion(em,"Región de la Pradera", "Chiquitistán");
			//insertaEstadisticas(em,"Spain",2026,49935642,1690000000000L);
			//insertaIdiomaenPais(em,"Spain","Shambala",true);
			
			//UPDATE
			//modificaNombrePais(em,"Spain","España");
			//modificaPais(em,"Spain",505990, LocalDate.of(1987, 10, 12));
			
			//DELETE
			//borraRegion(em,"Región de la Pradera");
			borraContinente(em,"Europe");
			
		} catch (Exception e) {
			System.out.println("Error: " + e.getMessage());
		}
		em.close();
		emf.close();
	}
	
	public static void insertaContinente(EntityManager em, String continente) {
		// inserta una entidad simple. Todas las operaciones que supongan modificar la base de datos
		// necesitan un objeto del tipo EntityTransaction
		EntityTransaction tx = em.getTransaction();
		try {
			// iniciamos la transacción
			tx.begin();
			// creamos el objeto que vamos a grabar 
			//Continents c = new Continents();
			//c.setName(continente);
			// o así:
			Continents c = new Continents(continente);
			// hacemos la grabación. Si no ejecutamos commit se perderá al cerrar la sesión
			em.persist(c);
			// si tiene un ID autoincrementable y lo necesitamos lo recuperamos después de grabado:
			System.out.println("ID del nuevo continente: " + c.getContinentId());
			// Hacemos el commit
			tx.commit();
		}catch (Exception e) {
			// En caso de excepción ejecutamos un rollback
			tx.rollback();
			System.out.println("Error: " + e.getMessage());
		}
	}
	
	public static void insertaRegion(EntityManager em, String region, String continente) {
		// inserta una entidad que depende de otra
		EntityTransaction tx = em.getTransaction();
		String jpql = "FROM Continents WHERE name = :name";
		try {
			tx.begin();
			// Al usar getSingleResult va a provocar excepción si no existe
			// o hay mas de uno con el mismo nombre. 
			// Cuidado con eso
			Continents c = em.createQuery(jpql, Continents.class).setParameter("name", continente)
					.getSingleResult();
			Regions r = new Regions(c, region);
			em.persist(r);
			System.out.println("ID de la nueva región: " + r.getRegionId());
			tx.commit();
		}catch (Exception e) {
			tx.rollback();
			System.out.println("Error: " + e.getMessage());
		}
	}
	
	public static void insertaEstadisticas(EntityManager em, String pais, int anno,int poblacion,long pib) {
		// Inserta una entidad con clave múltiple
		EntityTransaction tx = em.getTransaction();
		String jpql = "FROM Countries WHERE name = :name";
		try {
			tx.begin();
			Countries c = em.createQuery(jpql, Countries.class).setParameter("name", pais)
					.getSingleResult();
			CountryStatsId id = new CountryStatsId(c.getCountryId(), anno);
			CountryStats e = new CountryStats(id,c,poblacion,pib);
			em.persist(e);
			tx.commit();
			System.out.println("Estadísticas grabadas con éxito");
		}catch (Exception e) {
			tx.rollback();
			System.out.println("Error: " + e.getMessage());
		}
	}
	
	public static void insertaIdiomaenPais(EntityManager em,String pais,String idioma,boolean oficial) {
		// Inserta una relación entre dos entidades ya existentes
		EntityTransaction tx = em.getTransaction();
		String jpql1 = "FROM Countries WHERE name = :pais";
		String jpql2 = "FROM Languages WHERE language = :idioma";
		try {
			tx.begin();
			Countries c = em.createQuery(jpql1, Countries.class).setParameter("pais", pais)
					.getSingleResult();
			Languages l  = em.createQuery(jpql2, Languages.class).setParameter("idioma", idioma)
					.getSingleResult();
			CountryLanguages relacion = new CountryLanguages();
			relacion.setId(new CountryLanguagesId(c.getCountryId(), l.getLanguageId()));
			relacion.setOfficial(oficial);
			em.persist(relacion);
			tx.commit();
			System.out.println("Relación grabada con éxito");
		}catch (Exception e) {
			tx.rollback();
			System.out.println("Error: " + e.getMessage());
		}
	}
	
	public static void modificaNombrePais(EntityManager em, String antiguo, String nuevo) {
		// Modifica los datos de una entidad
		EntityTransaction tx = em.getTransaction();
		String jpql = "FROM Countries WHERE name = :pais";
		try {
			tx.begin();
			Countries c = em.createQuery(jpql, Countries.class).setParameter("pais", antiguo)
					.getSingleResult();
			c.setName(nuevo);
			tx.commit();
			System.out.println("Datos modificados con éxito");
		}catch (Exception e) {
			tx.rollback();
			System.out.println("Error: " + e.getMessage());
		}		
	}
	
	public static void modificaPais(EntityManager em, String pais,int area, LocalDate fecha) {
		// Modifica los datos de una entidad
		EntityTransaction tx = em.getTransaction();
		String jpql = "FROM Countries WHERE name = :pais";
		try {
			tx.begin();
			Countries c = em.createQuery(jpql, Countries.class).setParameter("pais", pais)
					.getSingleResult();
			// area aparece en la entidad como BigDecimal. Hay que convertirlo
			c.setArea(new BigDecimal(area));
			// la fecha aparece como Date y no como LocalDate. Date es mas antiguo
			// también hay que cambiarlo
			// cuidado que existe java.sql.Date y java.util.Date y son tipos diferentes
			// en nuestro caso vemos en el import que es java.sql.Date
			c.setNationalDay(java.sql.Date.valueOf(fecha));
			// No hace falta persist al hacer un update
			// Sólo hace falta cuando se crean nuevas entidades, no cuando se modifican
			// las existentes!
			tx.commit();
			System.out.println("Datos modificados con éxito");
		}catch (Exception e) {
			tx.rollback();
			System.out.println("Error: " + e.getMessage());
		}		
	}
	
	public static void borraRegion(EntityManager em, String region) {
		// borra entidad sin dependencias
		// si hay dependencias hay que borrarlas antes
		// también se puede especificar en la anotación de la entidad cascade = CascadeType.REMOVE
		// Por ejemplo así:
		// @OneToMany(fetch=FetchType.LAZY, mappedBy="regions", cascade = CascadeType.REMOVE)
		EntityTransaction tx = em.getTransaction();
		String jpql = "FROM Regions WHERE name = :name";
		try {
			tx.begin();
			Regions r = em.createQuery(jpql, Regions.class).setParameter("name", region)
					.getSingleResult();
			em.remove(r);
			// tampoco hace falta persist después de un delete
			tx.commit();
			System.out.println("Región eliminada");
		}catch (Exception e) {
			tx.rollback();
			System.out.println("Error: " + e.getMessage());
		}
	}
	
	public static void borraContinente(EntityManager em, String continente) {
		// borra entidad con dependencias
		
		// IMPORTANTE: hay dos países que tienen el día del día nacional a 0: Israel y Slovenia.
		// Eso hace que hibernate provoque una excepción al recuperarlos
		// Es un error de los datos de la base de datos y no de hibernate. El no sabe como tratar esa fecha
		// Lo solucionamos con este query:
		// UPDATE countries SET national_day = NULL WHERE name = "Israel" or name = "Slovenia";
		
		EntityTransaction tx = em.getTransaction();
		String jpql = "FROM Continents WHERE name = :continente";
		try {
			tx.begin();
			Continents c = em.createQuery(jpql, Continents.class).setParameter("continente", continente)
					.getSingleResult();
			// obtenemos las regiones del continente
			Set<Regions> regiones = c.getRegionses();
			for(Regions r:regiones) {
				System.out.println("- Borrando región " + r.getName());
				// obtenemos los paises de cada región
				Set<Countries> paises = r.getCountrieses();
				for(Countries p:paises) {
					// obtenemos las estadísticas de cada pais y las borramos
					Set<CountryStats> estadisticas = p.getCountryStatses();
					for(CountryStats e:estadisticas) {
						System.out.println("Borrando estadísticas...");
						em.remove(e);
					}
					// obtenemos las referencias a los idiomas hablados en cada pais y las borramos
					Set<CountryLanguages> idiomas = p.getCountryLanguageses();
					for(CountryLanguages i:idiomas) {
						System.out.println("Borrando relación con idioma...");
						em.remove(i);
					}
					// borramos el país
					System.out.println("   - Borrando pais " + p.getName());
					em.remove(p);
				}
				// borramos la región
				em.remove(r);
			}
			// borramos el continente
			em.remove(c);
			tx.commit();
			System.out.println("Continente eliminado y todas sus dependencias");
		}catch (Exception e) {
			tx.rollback();
			System.out.println("Error: " + e.getMessage());
		}
	}	
	public static void listadoNombresPaises(EntityManager em){
		String jpql = "SELECT pais.name FROM Countries pais";
		List<String> listaNombres = em.createQuery(jpql, String.class).getResultList();
		System.out.println("--- Nombres de todos los paises ---");
		for (String nombre : listaNombres) {
			System.out.println(nombre);
			}
		System.out.println("Total de paises: " + listaNombres.size());
	}
	
	public static void verIdiomas(EntityManager em, String pais) {
		// El nombre del pais no es clave primaria. Debería de ser único, pero no está definido así en la base de datos... 
		String jpql = "FROM Countries WHERE name = :pais";
		List<Countries> listaPaises = em.createQuery(jpql, Countries.class)
				.setParameter("pais", pais)
				.getResultList();
		/* Si la lista está vacía es que ese país no existe */
		if (listaPaises.isEmpty())
			System.out.println("No existe ese país");
		else if (listaPaises.size()!= 1)
			System.out.println("Hay mas de un país con el mismo nombre... Y eso no debería de ser posible!");
		else {
			/* En caso contrario el país existe y es único, así que cargamos el primer elemento de la lista */
			Countries miPais = (Countries)listaPaises.get(0);
			System.out.println("El código de " + pais + " es " + miPais.getCountryId());
			// cargamos la lista de idiomas de ese pais
			Set<CountryLanguages> listaIdiomas = miPais.getCountryLanguageses();
			if(listaIdiomas.size()!=0) {
				// Y mostramos los nombres de los idiomas
				System.out.println("--- Idiomas de " + pais + " ---");
				for(CountryLanguages fila: listaIdiomas)
					System.out.println(fila.getLanguages().getLanguage());
			}
			else
				System.out.println("No hay idiomas para " + pais);
		}
	}
	
	private static void paisesDeUnContinente(EntityManager em, String continente) {
		String jpql = "FROM Continents 	WHERE name = :continente";
		List<Continents> c = em.createQuery(jpql, Continents.class)
				.setParameter("continente", continente)
				.getResultList();	
		if (c.isEmpty())
			System.out.println("No existe ese continente");
		else if (c.size()!= 1)
			System.out.println("Hay mas de un continente con el mismo nombre... Y eso no debería de ser posible!");
		else {
			System.out.println("--- Paises de " + continente + " ---");
			Set<Regions> regiones = c.get(0).getRegionses();
			for (Regions r: regiones) {
				Set<Countries> paises = r.getCountrieses();
				for(Countries p: paises) {
					System.out.println(p.getName());
				}
			}
		}
	}
	
	// ejemplos usando JPQL
	private static void paisesDeUnContinente2(EntityManager em, String continente) {
		String jpql = "SELECT c FROM Countries c "
					+ "JOIN c.regions r "
					+ "JOIN r.continents co "
					+ "WHERE co.name = :continente "
					+ "ORDER BY c.name";
			List<Countries> paises = em.createQuery(jpql, Countries.class)
				.setParameter("continente", continente)
				.getResultList();
 
		System.out.println("--- Paises de " + continente + " ---");
		for (Countries pais : paises) {
			System.out.println(pais.getName());
		}
	}
	
	private static void idiomasOficiales(EntityManager em, String nombrePais) {
		String jpql = "SELECT l.language FROM CountryLanguages cl "
					+ "JOIN cl.countries c "
					+ "JOIN cl.languages l "
					+ "WHERE c.name = :pais AND cl.official = true "
					+ "ORDER BY l.language";
		List<String> idiomas = em.createQuery(jpql, String.class)
				.setParameter("pais", nombrePais)
				.getResultList();
 
		System.out.println("--- Idiomas oficiales de " + nombrePais + " ---");
		for (String idioma : idiomas) {
			System.out.println(idioma);
		}
	}
		
		private static void estadisticasDeUnPais(EntityManager em, String nombrePais, int anio) {
			String jpql = "SELECT cs FROM CountryStats cs "
					+ "JOIN cs.countries c "
					+ "WHERE c.name = :pais AND cs.id.year = :anio";
			List<CountryStats> lista = em.createQuery(jpql, CountryStats.class)
					.setParameter("pais", nombrePais)
					.setParameter("anio", anio)
					.getResultList();
	 
			System.out.println("--- Estadisticas de " + nombrePais + " en " + anio + " ---");
			if (lista.isEmpty()) {
				System.out.println("No hay datos");
			} else {
				CountryStats stats = lista.get(0);
				System.out.println("Poblacion: " + stats.getPopulation());
				System.out.println("PIB: " + stats.getGdp());
			}
		}
		
		private static void paisesConMasPib(EntityManager em, int anio) {
			String jpql = "SELECT c.name AS pais, cs.gdp AS pib "
					+ "FROM CountryStats cs "
					+ "JOIN cs.countries c "
					+ "WHERE cs.id.year = :anio AND cs.gdp IS NOT NULL "
					+ "ORDER BY cs.gdp DESC";
			List<Object[]> filas = em.createQuery(jpql, Object[].class)
					.setParameter("anio", anio)
					.setMaxResults(5)
					.getResultList();
	 
			System.out.println("--- Top 5 PIB en " + anio + " ---");
			for (Object[] fila : filas) {
				System.out.println((String)fila[0] + ": " + (Long)fila[1]);
			}
		}
		
		private static void paisesPorRegion(EntityManager em) {
			String jpql = "SELECT r.name AS region, COUNT(c) AS total "
					+ "FROM Countries c "
					+ "JOIN c.regions r "
					+ "GROUP BY r.name "
					+ "ORDER BY COUNT(c) DESC";
			List<Object[]> filas = em.createQuery(jpql, Object[].class).getResultList();
	 
			System.out.println("--- Paises por region ---");
			for (Object[] fila : filas) {
				System.out.println((String)fila[0] + ": " + (Long)fila[1]);
			}
		}
		
		private static void paisesQueEmpiezanPor(EntityManager em, String inicioNombre) {
			String jpql = "SELECT c FROM Countries c "
					+ "JOIN FETCH c.regions r "
					+ "JOIN FETCH r.continents "
					+ "WHERE c.name LIKE :patron "
					+ "ORDER BY c.name";
			List<Countries> paises = em.createQuery(jpql, Countries.class)
					.setParameter("patron", inicioNombre + "%")
					.getResultList();
	 
			System.out.println("--- Paises que empiezan por " + inicioNombre + " ---");
			for (Countries pais : paises) {
				System.out.println(pais.getName() + " - " + pais.getRegions().getName() + " - "
						+ pais.getRegions().getContinents().getName());
			}
		}
}