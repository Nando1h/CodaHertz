package com.codahertz.controllers;

import com.codahertz.models.Cancion;
import com.codahertz.repositories.CancionRepository;
import com.codahertz.service.ImagenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/canciones")
@Tag(name = "Canciones", description = "Imagen de portada de cada canción")
public class ImagenController {

    private final CancionRepository repository;
    private final ImagenService imagenService;

    public ImagenController(CancionRepository repository, ImagenService imagenService) {
        this.repository = repository;
        this.imagenService = imagenService;
    }

    @Operation(summary = "Subir la imagen de una canción", description = "Acepta JPG o PNG de hasta 2 MB.")
    @PostMapping(value = "/{id}/imagen", consumes = "multipart/form-data")
    public ResponseEntity<Cancion> subirImagen(@PathVariable Long id,
                                               @RequestParam("archivo") MultipartFile archivo) {
        Cancion cancion = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La canción no existe"));
        cancion.setImagenUrl(imagenService.guardar(archivo));
        return ResponseEntity.ok(repository.save(cancion));
    }
}