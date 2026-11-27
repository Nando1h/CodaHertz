package com.codahertz.controllers;

import com.codahertz.models.Genero;
import com.codahertz.repositories.GeneroRepository;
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
@RequestMapping("/api/generos")
@Tag(name = "Géneros", description = "Catálogo de géneros musicales")
public class GeneroController {

    private final GeneroRepository repository;

    public GeneroController(GeneroRepository repository) {
        this.repository = repository;
    }

    @Operation(summary = "Listar géneros")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de géneros")
    })
    @GetMapping
    public List<Genero> listar() {
        return repository.findAll();
    }

    @Operation(summary = "Obtener un género por ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Género encontrado"),
            @ApiResponse(responseCode = "404", description = "No existe un género con ese ID")
    })
    @GetMapping("/{id}")
    public ResponseEntity<Genero> obtener(@PathVariable Long id) {
        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Crear un género")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Género creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos (por ejemplo, nombre vacío)"),
            @ApiResponse(responseCode = "409", description = "Ya existe un género con ese nombre")
    })
    @PostMapping
    public ResponseEntity<Genero> crear(@Valid @RequestBody Genero genero) {
        genero.setId(null);
        Genero guardado = repository.save(genero);
        return ResponseEntity.created(URI.create("/api/generos/" + guardado.getId())).body(guardado);
    }

    @Operation(summary = "Actualizar un género")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Género actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "404", description = "No existe un género con ese ID"),
            @ApiResponse(responseCode = "409", description = "Ya existe otro género con ese nombre")
    })
    @PutMapping("/{id}")
    public ResponseEntity<Genero> actualizar(@PathVariable Long id, @Valid @RequestBody Genero datos) {
        return repository.findById(id).map(existente -> {
            existente.setNombre(datos.getNombre());
            existente.setDescripcion(datos.getDescripcion());
            return ResponseEntity.ok(repository.save(existente));
        }).orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Eliminar un género")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Género eliminado"),
            @ApiResponse(responseCode = "404", description = "No existe un género con ese ID"),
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
