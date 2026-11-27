package com.codahertz.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

@Service
public class ImagenService {

    private static final Path CARPETA = Path.of("uploads");
    private static final Map<String, String> EXTENSIONES = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png");

    // Guarda la imagen con un nombre único y devuelve su ruta pública, por ejemplo /uploads/abc.jpg
    public String guardar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debes elegir una imagen");
        }
        String tipo = archivo.getContentType();
        String extension = tipo == null ? null : EXTENSIONES.get(tipo);
        if (extension == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solo se permiten imágenes JPG o PNG");
        }

        String nombre = UUID.randomUUID() + extension;
        try {
            Files.createDirectories(CARPETA);
            try (InputStream in = archivo.getInputStream()) {
                Files.copy(in, CARPETA.resolve(nombre));
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar la imagen");
        }
        return "/uploads/" + nombre;
    }
}