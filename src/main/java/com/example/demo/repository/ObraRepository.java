package com.example.demo.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.entity.EstadoValidacion;
import com.example.demo.entity.GeneroObra;
import com.example.demo.entity.Obra;
import com.example.demo.entity.TipoObra;

public interface ObraRepository extends JpaRepository<Obra, Long> {

	List<Obra> findByTituloContainingIgnoreCase(String titulo);

	List<Obra> findByTipo(TipoObra tipo);

	List<Obra> findByTituloContainingIgnoreCaseAndTipo(String titulo, TipoObra tipo);

	List<Obra> findTop5ByTituloStartingWithIgnoreCase(String titulo);

	// Devuelve todas las obras de un creador
	List<Obra> findByCreadorId(Long creadorId);

	// Devuelve las obras de un creador ordenadas por año
	List<Obra> findByCreadorIdOrderByAnioAsc(Long creadorId);

	// H3.2 - Relevancia de las obras de un creador: [obraId, nº de valoraciones]
	@Query("SELECT v.obraId, COUNT(v) FROM Valoracion v WHERE v.obraId IN "
			+ "(SELECT o.id FROM Obra o WHERE o.creador.id = :creadorId) GROUP BY v.obraId")
	List<Object[]> contarValoracionesDeObrasDelCreador(@Param("creadorId") Long creadorId);

	// ---------- NUEVO (Sprint 5: rendimiento) ----------

	// Versiones con Pageable: la base de datos solo devuelve las filas pedidas
	// (por ejemplo 50) en vez de todas las obras.
	List<Obra> findByTituloContainingIgnoreCase(String titulo, Pageable pageable);

	List<Obra> findByTipo(TipoObra tipo, Pageable pageable);

	List<Obra> findByTituloContainingIgnoreCaseAndTipo(String titulo, TipoObra tipo, Pageable pageable);

	// Las 12 obras más recientes, para mostrar contenido antes de buscar.
	List<Obra> findTop12ByOrderByIdDesc();

	// Obra + géneros en UNA sola consulta (antes eran 2: la obra y luego sus
	// géneros).
	@Query("select o from Obra o left join fetch o.generos where o.id = :id")
	Optional<Obra> findConGenerosById(@Param("id") Long id);

	// Obras que tengan CUALQUIERA de los géneros indicados (más recientes primero).
	@Query("select o from Obra o where o.id in "
			+ "(select x.id from Obra x join x.generos g where g in :generos) order by o.id desc")
	List<Obra> buscarPorGeneros(@Param("generos") Collection<GeneroObra> generos, Pageable pageable);

	// Lo mismo, pero limitado a un tipo (libro, película…).
	@Query("select o from Obra o where o.tipo = :tipo and o.id in "
			+ "(select x.id from Obra x join x.generos g where g in :generos) order by o.id desc")
	List<Obra> buscarPorGenerosYTipo(@Param("generos") Collection<GeneroObra> generos, @Param("tipo") TipoObra tipo,
			Pageable pageable);

	// Obras enviadas por un usuario (Mis obras).
	List<Obra> findByAutorIdOrderByIdDesc(Long autorId);

	// Obras por estado de validación (panel de moderación).
	List<Obra> findByEstadoValidacionOrderByIdAsc(EstadoValidacion estado);

	@Modifying
	@Query("update Obra o set o.autorId = null where o.autorId = :usuarioId")
	void desvincularAutor(@Param("usuarioId") Long usuarioId);

	// Busca una obra externa utilizando su API de origen,
	// su identificador original y su tipo.
	//
	// Ejemplo:
	// fuenteApi = "TMDB"
	// idExterno = "671"
	// tipo = TipoObra.PELICULA
	//
	// Si la obra ya existe en Neon, devuelve su registro.
	// Si todavía no existe, devuelve Optional.empty().
	Optional<Obra> findByFuenteApiAndIdExternoAndTipo(String fuenteApi, String idExterno, TipoObra tipo);

	// Obtiene las obras que tienen al menos una reseña en Shelfie.
	@Query("select o from Obra o where " + "(:tipo is null or o.tipo = :tipo) "
			+ "and o.id in (select r.obraId from Resena r) " + "and o.validada = true " + "order by o.id desc")
	List<Obra> buscarObrasConResenas(@Param("tipo") TipoObra tipo, Pageable pageable); // Obtiene las obras manuales que
																						// han sido validadas.

	@Query("select o from Obra o where " + "o.fuenteApi is null " + "and o.validada = true "
			+ "and (:tipo is null or o.tipo = :tipo) " + "order by o.id desc")
	List<Obra> buscarObrasOriginalesValidadas(@Param("tipo") TipoObra tipo, Pageable pageable);

	@Query("""
			SELECT DISTINCT o
			FROM Obra o
			JOIN o.generos g
			WHERE g IN :generos
			AND o.id <> :obraId
			ORDER BY o.id DESC
			""")
	List<Obra> buscarSimilares(@Param("generos") Collection<GeneroObra> generos, @Param("obraId") Long obraId,
			Pageable pageable);

	// Obras que comparten géneros con otra, ordenadas por nº de géneros en común.
	// Devuelve filas {id, nºGénerosEnComún}.
	@Query("""
			SELECT o.id, COUNT(g)
			FROM Obra o JOIN o.generos g
			WHERE g IN :generos
			  AND o.id <> :obraId
			  AND (o.fuenteApi IS NOT NULL OR o.validada = true)
			GROUP BY o.id
			ORDER BY COUNT(g) DESC, o.id DESC
			""")
	List<Object[]> buscarSimilaresOrdenadas(@Param("generos") Collection<GeneroObra> generos,
			@Param("obraId") Long obraId, Pageable pageable);

	// Obras de OTROS creadores que comparten alguno de esos géneros.
	@Query("""
			SELECT DISTINCT o
			FROM Obra o JOIN o.generos g
			WHERE g IN :generos
			  AND o.creador.id <> :creadorId
			  AND (o.fuenteApi IS NOT NULL OR o.validada = true)
			""")
	List<Obra> buscarObrasDeOtrosCreadoresPorGeneros(@Param("generos") Collection<GeneroObra> generos,
			@Param("creadorId") Long creadorId);

	List<Obra> findTop5ByCreadorIdAndIdNotOrderByIdDesc(Long creadorId, Long id);

	boolean existsByTituloIgnoreCaseAndCreadorId(String titulo, Long creadorId);

	// Recupera las obras utilizadas para calcular las preferencias.
	@Query("""
			SELECT DISTINCT o
			FROM Obra o
			LEFT JOIN FETCH o.generos
			LEFT JOIN FETCH o.generosExternos
			WHERE o.id IN :ids
			""")
	List<Obra> buscarObrasConTodosLosGeneros(@Param("ids") Collection<Long> ids);

	// Recupera las obras validadas que coinciden con las preferencias.
	@Query("""
			SELECT DISTINCT o
			FROM Obra o
			LEFT JOIN FETCH o.generos
			LEFT JOIN FETCH o.generosExternos
			WHERE o.validada = true
			AND (
			    o.id IN (
			        SELECT x.id FROM Obra x
			        JOIN x.generos g
			        WHERE g IN :generos
			    )
			    OR o.id IN (
			        SELECT x.id FROM Obra x
			        JOIN x.generosExternos g
			        WHERE g IN :generosExternos
			    )
			)
			""")
	List<Obra> buscarCandidatasRecomendaciones(@Param("generos") Collection<GeneroObra> generos,
			@Param("generosExternos") Collection<String> generosExternos);
}
