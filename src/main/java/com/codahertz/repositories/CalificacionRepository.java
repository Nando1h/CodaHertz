package com.codahertz.repositories;

import com.codahertz.models.Calificacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CalificacionRepository extends JpaRepository<Calificacion, Long> {

    Optional<Calificacion> findByCancionIdAndUsuarioId(Long cancionId, Long usuarioId);

    long countByCancionId(Long cancionId);

    // Devuelve null si la canción todavía no tiene calificaciones.
    @Query("select avg(c.puntaje) from Calificacion c where c.cancion.id = :cancionId")
    Double promedioDe(@Param("cancionId") Long cancionId);
}