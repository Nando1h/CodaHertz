package com.codahertz.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "artistas")
@Getter
@Setter
public class Artista {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre es obligatorio")
    @Column(nullable = false)
    private String nombre;

    @Column(name = "pais_origen")
    private String paisOrigen;

    @Column(length = 1000)
    private String biografia;

    // Lado inverso de la relación: no se expone en el JSON (evita ciclos) y no hay cascade,
    // así borrar un artista NO borra sus canciones en silencio.
    @OneToMany(mappedBy = "artista")
    @JsonIgnore
    private Set<Cancion> canciones = new HashSet<>();
}
