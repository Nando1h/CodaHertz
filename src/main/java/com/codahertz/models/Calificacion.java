package com.codahertz.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Una calificación de 1 a 5 estrellas que un usuario da a una canción.
// La restricción única garantiza que cada usuario califique una vez por canción.
@Entity
@Table(name = "calificaciones",
        uniqueConstraints = @UniqueConstraint(columnNames = {"cancion_id", "usuario_id"}))
@Getter
@Setter
@NoArgsConstructor
public class Calificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Min(value = 1, message = "La calificación mínima es 1")
    @Max(value = 5, message = "La calificación máxima es 5")
    @Column(nullable = false)
    private Integer puntaje;

    @ManyToOne(optional = false)
    @JoinColumn(name = "cancion_id")
    @JsonIgnore
    private Cancion cancion;

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id")
    @JsonIgnore
    private Usuario usuario;
}