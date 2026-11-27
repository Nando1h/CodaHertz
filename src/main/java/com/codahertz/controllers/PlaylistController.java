package com.codahertz.controllers;

import com.codahertz.models.Cancion;
import com.codahertz.models.Playlist;
import com.codahertz.repositories.CancionRepository;
import com.codahertz.repositories.PlaylistRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/playlists")
@RequiredArgsConstructor
@Tag(name = "Playlists", description = "Playlists y su relación Muchos a Muchos con canciones")
public class PlaylistController {

    private final PlaylistRepository playlistRepository;
    private final CancionRepository cancionRepository;

    @GetMapping
    @Operation(summary = "Listar playlists")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de playlists (puede estar vacía)")
    })
    public List<Playlist> listar() {
        return playlistRepository.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener una playlist por ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Playlist encontrada"),
            @ApiResponse(responseCode = "404", description = "No existe una playlist con ese ID")
    })
    public ResponseEntity<Playlist> obtener(@PathVariable Long id) {
        return playlistRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @Operation(summary = "Crear una playlist")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Playlist creada; el encabezado Location apunta a su URL"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos (por ejemplo, nombre vacío)")
    })
    public ResponseEntity<Playlist> crear(@Valid @RequestBody Playlist playlist) {
        playlist.setId(null);
        Playlist guardada = playlistRepository.save(playlist);
        return ResponseEntity.created(URI.create("/api/playlists/" + guardada.getId())).body(guardada);
    }

    @GetMapping("/{playlistId}/canciones")
    @Operation(summary = "Listar las canciones de una playlist")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Canciones de la playlist"),
            @ApiResponse(responseCode = "404", description = "No existe una playlist con ese ID")
    })
    public ResponseEntity<Set<Cancion>> listarCanciones(@PathVariable Long playlistId) {
        return playlistRepository.findById(playlistId)
                .map(p -> ResponseEntity.ok(p.getCanciones()))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{playlistId}/canciones/{cancionId}")
    @Transactional
    @Operation(summary = "Agregar una canción a una playlist")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Canción agregada; devuelve la playlist actualizada"),
            @ApiResponse(responseCode = "404", description = "No existe la playlist o la canción")
    })
    public ResponseEntity<Playlist> agregarCancion(@PathVariable Long playlistId, @PathVariable Long cancionId) {
        Playlist playlist = playlistRepository.findById(playlistId).orElse(null);
        Cancion cancion = cancionRepository.findById(cancionId).orElse(null);
        if (playlist == null || cancion == null) {
            return ResponseEntity.notFound().build();
        }
        playlist.agregarCancion(cancion);
        return ResponseEntity.ok(playlistRepository.save(playlist));
    }

    @DeleteMapping("/{playlistId}/canciones/{cancionId}")
    @Transactional
    @Operation(summary = "Quitar una canción de una playlist")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Canción quitada; devuelve la playlist actualizada"),
            @ApiResponse(responseCode = "404", description = "No existe la playlist o la canción")
    })
    public ResponseEntity<Playlist> quitarCancion(@PathVariable Long playlistId, @PathVariable Long cancionId) {
        Playlist playlist = playlistRepository.findById(playlistId).orElse(null);
        Cancion cancion = cancionRepository.findById(cancionId).orElse(null);
        if (playlist == null || cancion == null) {
            return ResponseEntity.notFound().build();
        }
        playlist.quitarCancion(cancion);
        return ResponseEntity.ok(playlistRepository.save(playlist));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar una playlist")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Playlist eliminada"),
            @ApiResponse(responseCode = "404", description = "No existe una playlist con ese ID")
    })
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        if (!playlistRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        playlistRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
