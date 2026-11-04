package com.codahertz.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonBackReference;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "canciones")
public class Cancion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String titulo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "artista_id")
    @JsonBackReference
    private Artista artista; 

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "genero_id")
    @JsonBackReference
    private Genero genero;

    @Column(length = 500)
    private String descripcion;

    @Column(length = 500)
    private String enlace;
}