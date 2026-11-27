package com.codahertz.controllers;

import com.codahertz.dto.CalificacionRequest;
import com.codahertz.models.Artista;
import com.codahertz.models.Calificacion;
import com.codahertz.models.Cancion;
import com.codahertz.models.Genero;
import com.codahertz.models.Usuario;
import com.codahertz.repositories.ArtistaRepository;
import com.codahertz.repositories.CalificacionRepository;
import com.codahertz.repositories.CancionRepository;
import com.codahertz.repositories.GeneroRepository;
import com.codahertz.repositories.UsuarioRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.security.Principal;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/canciones")
@Tag(name = "Canciones", description = "Catálogo de canciones, calificaciones y ranking")
public class CancionController {

    private final CancionRepository repository;
    private final ArtistaRepository artistaRepository;
    private final GeneroRepository generoRepository;
    private final CalificacionRepository calificacionRepository;
    private final UsuarioRepository usuarioRepository;

    public CancionController(CancionRepository repository,
                             ArtistaRepository artistaRepository,
                             GeneroRepository generoRepository,
                             CalificacionRepository calificacionRepository,
                             UsuarioRepository usuarioRepository) {
        this.repository = repository;
        this.artistaRepository = artistaRepository;
        this.generoRepository = generoRepository;
        this.calificacionRepository = calificacionRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Operation(summary = "Listar canciones")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de canciones con su promedio")
    })
    @GetMapping
    public List<Cancion> listar() {
        return repository.findAll().stream().map(this::completar).toList();
    }

    @Operation(summary = "Ranking de canciones por promedio de calificación")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Canciones con al menos una calificación, de mayor a menor promedio")
    })
    @GetMapping("/ranking")
    public List<Cancion> ranking() {
        return repository.findAll().stream()
                .map(this::completar)
                .filter(c -> c.getTotalCalificaciones() > 0)
                .sorted(Comparator.comparing(Cancion::getPromedio).reversed()
                        .thenComparing(Cancion::getTotalCalificaciones, Comparator.reverseOrder()))
                .toList();
    }

    @Operation(summary = "Obtener una canción por ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Canción encontrada"),
            @ApiResponse(responseCode = "404", description = "No existe una canción con ese ID")
    })
    @GetMapping("/{id}")
    public ResponseEntity<Cancion> obtener(@PathVariable Long id) {
        return repository.findById(id)
                .map(this::completar)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Listar canciones de un artista")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de canciones del artista")
    })
    @GetMapping("/artista/{artistaId}")
    public List<Cancion> porArtista(@PathVariable Long artistaId) {
        return repository.findByArtistaId(artistaId);
    }

    @Operation(summary = "Listar canciones de un género")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de canciones del género")
    })
    @GetMapping("/genero/{generoId}")
    public List<Cancion> porGenero(@PathVariable Long generoId) {
        return repository.findByGeneroId(generoId);
    }

    @Operation(summary = "Crear una canción")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Canción creada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o artista/género inexistente")
    })
    @PostMapping
    public ResponseEntity<Cancion> crear(@Valid @RequestBody Cancion cancion) {
        cancion.setId(null);
        cancion.setArtista(buscarArtista(cancion.getArtista()));
        cancion.setGenero(buscarGenero(cancion.getGenero()));
        Cancion guardado = repository.save(cancion);
        return ResponseEntity.created(URI.create("/api/canciones/" + guardado.getId())).body(guardado);
    }

    @Operation(summary = "Actualizar una canción")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Canción actualizada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o artista/género inexistente"),
            @ApiResponse(responseCode = "404", description = "No existe una canción con ese ID")
    })
    @PutMapping("/{id}")
    public ResponseEntity<Cancion> actualizar(@PathVariable Long id, @Valid @RequestBody Cancion datos) {
        return repository.findById(id).map(existente -> {
            existente.setTitulo(datos.getTitulo());
            existente.setDescripcion(datos.getDescripcion());
            existente.setEnlace(datos.getEnlace());
            existente.setImagenUrl(datos.getImagenUrl());
            existente.setArtista(buscarArtista(datos.getArtista()));
            existente.setGenero(buscarGenero(datos.getGenero()));
            return ResponseEntity.ok(repository.save(existente));
        }).orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Eliminar una canción", description = "También elimina sus calificaciones.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Canción eliminada"),
            @ApiResponse(responseCode = "404", description = "No existe una canción con ese ID")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Calificar una canción",
            description = "Cada usuario tiene una sola calificación por canción; si ya calificó, la reemplaza.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Calificación guardada; devuelve la canción con su promedio"),
            @ApiResponse(responseCode = "400", description = "El puntaje debe estar entre 1 y 5"),
            @ApiResponse(responseCode = "401", description = "Falta el token o el usuario no existe"),
            @ApiResponse(responseCode = "404", description = "No existe una canción con ese ID")
    })
    @PostMapping("/{id}/calificacion")
    public ResponseEntity<Cancion> calificar(@PathVariable Long id,
                                             @Valid @RequestBody CalificacionRequest request,
                                             Principal principal) {
        Cancion cancion = repository.findById(id).orElse(null);
        if (cancion == null) {
            return ResponseEntity.notFound().build();
        }
        Usuario usuario = usuarioRepository.findByCorreo(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));

        Calificacion calificacion = calificacionRepository.findByCancionIdAndUsuarioId(id, usuario.getId())
                .orElseGet(Calificacion::new);
        calificacion.setCancion(cancion);
        calificacion.setUsuario(usuario);
        calificacion.setPuntaje(request.getPuntaje());
        calificacionRepository.save(calificacion);

        return ResponseEntity.ok(completar(cancion));
    }

    // ---- Resuelve {"artista": {"id": N}} a la entidad real (400 si no existe) ----
    private Artista buscarArtista(Artista ref) {
        if (ref == null) {
            return null;
        }
        if (ref.getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "artista.id es obligatorio");
        }
        return artistaRepository.findById(ref.getId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "El artista " + ref.getId() + " no existe"));
    }

    private Genero buscarGenero(Genero ref) {
        if (ref == null) {
            return null;
        }
        if (ref.getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "genero.id es obligatorio");
        }
        return generoRepository.findById(ref.getId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "El género " + ref.getId() + " no existe"));
    }

    // ---- Agrega promedio y total de calificaciones a la canción (no se guardan en la base) ----
    private Cancion completar(Cancion cancion) {
        cancion.setPromedio(calificacionRepository.promedioDe(cancion.getId()));
        cancion.setTotalCalificaciones(calificacionRepository.countByCancionId(cancion.getId()));
        return cancion;
    }
}