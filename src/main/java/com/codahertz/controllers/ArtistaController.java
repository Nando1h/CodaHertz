package com.codahertz.controllers;

import com.codahertz.models.Artista;
import com.codahertz.repositories.ArtistaRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/artistas")
@Tag(name = "Artistas", description = "Catálogo de artistas")
public class ArtistaController {

    private final ArtistaRepository repository;

    public ArtistaController(ArtistaRepository repository) {
        this.repository = repository;
    }

    @Operation(summary = "Listar artistas")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de artistas")
    })
    @GetMapping
    public List<Artista> listar() {
        return repository.findAll();
    }

    @Operation(summary = "Obtener un artista por ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Artista encontrado"),
            @ApiResponse(responseCode = "404", description = "No existe un artista con ese ID")
    })
    @GetMapping("/{id}")
    public ResponseEntity<Artista> obtener(@PathVariable Long id) {
        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Crear un artista")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Artista creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos (por ejemplo, nombre vacío)")
    })
    @PostMapping
    public ResponseEntity<Artista> crear(@Valid @RequestBody Artista artista) {
        artista.setId(null);
        Artista guardado = repository.save(artista);
        return ResponseEntity.created(URI.create("/api/artistas/" + guardado.getId())).body(guardado);
    }

    @Operation(summary = "Actualizar un artista")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Artista actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "404", description = "No existe un artista con ese ID")
    })
    @PutMapping("/{id}")
    public ResponseEntity<Artista> actualizar(@PathVariable Long id, @Valid @RequestBody Artista datos) {
        return repository.findById(id).map(existente -> {
            existente.setNombre(datos.getNombre());
            existente.setPaisOrigen(datos.getPaisOrigen());
            existente.setBiografia(datos.getBiografia());
            return ResponseEntity.ok(repository.save(existente));
        }).orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Eliminar un artista")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Artista eliminado"),
            @ApiResponse(responseCode = "404", description = "No existe un artista con ese ID"),
            @ApiResponse(responseCode = "409", description = "No se puede eliminar porque tiene canciones relacionadas")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
