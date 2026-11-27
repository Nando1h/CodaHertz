package com.codahertz.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "playlists")
@Getter
@Setter
@NoArgsConstructor
public class Playlist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre es obligatorio")
    @Column(nullable = false)
    private String nombre;

    @Column(length = 500)
    private String descripcion;

    // Relación Muchos a Muchos (lado propietario). Genera la tabla "playlist_canciones".
    // EAGER: open-in-view está desactivado, así que la colección debe cargarse antes de serializar.
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "playlist_canciones",
            joinColumns = @JoinColumn(name = "playlist_id"),
            inverseJoinColumns = @JoinColumn(name = "cancion_id")
    )
    private Set<Cancion> canciones = new HashSet<>();

    public void agregarCancion(Cancion cancion) {
        this.canciones.add(cancion);
    }

    public void quitarCancion(Cancion cancion) {
        this.canciones.remove(cancion);
    }
}
