package com.codahertz.models;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.ArrayList;
import java.util.List;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Nota: no usar @Data en entidades JPA (equals/hashCode/toString sobre relaciones causan problemas).
@Entity
@Table(name = "canciones")
@Getter
@Setter
@NoArgsConstructor
public class Cancion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El título es obligatorio")
    @Column(nullable = false)
    private String titulo;

    // En el JSON se envía como {"artista": {"id": 1}}; el controlador busca el artista real.
    @ManyToOne
    @JoinColumn(name = "artista_id")
    private Artista artista;

    @ManyToOne
    @JoinColumn(name = "genero_id")
    private Genero genero;

    @Column(length = 500)
    private String descripcion;

    @Column(length = 500)
    private String enlace;
    
    // Enlace a la portada de la canción (opcional). Si está vacío, el front muestra un disco por defecto.
    @Column(name = "imagen_url", length = 500)
    private String imagenUrl;

    // Calificaciones de la canción. Se borran junto con la canción para no romper la llave foránea.
    @OneToMany(mappedBy = "cancion", cascade = CascadeType.REMOVE, orphanRemoval = true)
    @JsonIgnore
    private List<Calificacion> calificaciones = new ArrayList<>();

    // Datos calculados a partir de las calificaciones; no se guardan en la base de datos.
    @Transient
    private Double promedio;

    @Transient
    private Long totalCalificaciones;
}
