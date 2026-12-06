package com.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.entity.Obra;

public interface PopularidadRepository extends JpaRepository<Obra, Long> {

	@Query(value = """
			SELECT interacciones.obra_id,
			       SUM(interacciones.puntos) AS popularidad
			FROM (

			    SELECT lo.obra_id,
			           COUNT(DISTINCT l.usuario_id) AS puntos
			    FROM lista_obras lo
			    JOIN listas l ON l.id = lo.lista_id
			    WHERE lo.obra_id IN (:ids)
			    GROUP BY lo.obra_id

			    UNION ALL

			    SELECT obra_id,
			           COUNT(DISTINCT usuario_id) * 2
			    FROM estado_usuario_obra
			    WHERE obra_id IN (:ids)
			      AND estado = 'EN_CURSO'
			    GROUP BY obra_id

			    UNION ALL

			    SELECT obra_id,
			           COUNT(DISTINCT usuario_id) * 3
			    FROM estado_usuario_obra
			    WHERE obra_id IN (:ids)
			      AND estado = 'COMPLETADA'
			    GROUP BY obra_id

			    UNION ALL

			    SELECT obra_id,
			           COUNT(DISTINCT usuario_id) * 2
			    FROM valoraciones
			    WHERE obra_id IN (:ids)
			    GROUP BY obra_id

			    UNION ALL

			    SELECT obra_id,
			           COUNT(DISTINCT usuario_id) * 3
			    FROM resenas
			    WHERE obra_id IN (:ids)
			    GROUP BY obra_id

			    UNION ALL

			    SELECT obra_id,
			           COUNT(DISTINCT usuario_id) * 4
			    FROM favoritos
			    WHERE obra_id IN (:ids)
			    GROUP BY obra_id

			) interacciones
			GROUP BY interacciones.obra_id
			""", nativeQuery = true)
	List<Object[]> calcularPopularidad(@Param("ids") List<Long> ids);
}