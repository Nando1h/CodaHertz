package com.codahertz.repositories;

import com.codahertz.models.Cancion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CancionRepository extends JpaRepository<Cancion, Long> {

    List<Cancion> findByArtistaId(Long artistaId);

    List<Cancion> findByGeneroId(Long generoId);
}
