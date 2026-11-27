# CodaHertz

## 1. Descripción general del proyecto

CodaHertz es una aplicación web para descubrir, calificar y organizar música. No reproduce canciones: funciona como una plataforma de calificaciones y recomendaciones. Los usuarios pueden registrar canciones con su título, una breve descripción, el lugar donde encontrarlas (por ejemplo, un enlace a una plataforma de streaming) y una imagen de portada. Además, pueden calificarlas con de 1 a 5 estrellas, consultar un ranking con el promedio de cada canción y guardar sus canciones favoritas en playlists.

El objetivo es ofrecer una comunidad donde las personas compartan su opinión sobre la música y encuentren qué escuchar a partir de los rankings de otros usuarios.

## 2. Integrantes del equipo

- Ramírez Gutiérrez Alondra Yuritzi
- Leija Vargas Nelly Lizeth
- Rodriguez Zarate Fernando Alberto

## 3. Requerimientos (primeros 5)

| ID | Requerimiento | Tipo | Prioridad | Estado |
|----|---------------|------|-----------|--------|
| R1 | El sistema debe permitir registrar canciones con título, breve descripción y enlace o lugar donde encontrarla. | Funcional | Alta | Hecho (incluye imagen de portada) |
| R2 | El usuario debe poder calificar una canción con un puntaje de 1 a 5 estrellas. | Funcional | Alta | Hecho |
| R3 | El usuario debe poder escribir, editar y eliminar reseñas sobre una canción. | Funcional | Alta | Hecho |
| R4 | El usuario debe poder crear playlists y agregar o quitar canciones de ellas. | Funcional | Alta | Hecho |
| R5 | El sistema debe mostrar un ranking de canciones ordenado por su calificación promedio. | Funcional | Media | Hecho |

## 4. Funcionalidades que se resolvieron con paquetes de Spring Boot

| Funcionalidad | Paquete / Starter de Spring Boot | Estado |
|---------------|----------------------------------|--------|
| Registro e inicio de sesión de usuarios con JWT | Spring Security + JJWT | Hecho |
| Conexión y persistencia en base de datos (canciones, calificaciones, playlists) | Spring Data JPA | Hecho |
| Validación de datos (campos obligatorios, estrellas de 1 a 5) | Spring Validation | Hecho |
| Subida de imágenes de portada | Spring Web (MultipartFile) | Hecho |
| Registro de eventos y errores (logs) | Logback (incluido) | Hecho |
| Documentación de la API | springdoc-openapi (Swagger) | Hecho |
| Construcción de la API REST | Spring Web MVC | Hecho |
| Pruebas automatizadas | Spring Boot Starter Test | Prueba básica (`contextLoads`) |

## 5. Modelo de datos

```mermaid
erDiagram
    ARTISTA ||--o{ CANCION : "tiene"
    GENERO ||--o{ CANCION : "tiene"
    CANCION ||--o{ CALIFICACION : "recibe"
    USUARIO ||--o{ CALIFICACION : "emite"
    PLAYLIST }o--o{ CANCION : "contiene"

    ARTISTA {
        Long id PK
        String nombre
        String pais_origen
        String biografia
    }

    GENERO {
        Long id PK
        String nombre
        String descripcion
    }

    CANCION {
        Long id PK
        String titulo
        String descripcion
        String enlace
        String imagen_url
        Long artista_id FK
        Long genero_id FK
    }

    CALIFICACION {
        Long id PK
        Integer puntaje
        Long cancion_id FK
        Long usuario_id FK
    }

    USUARIO {
        Long id PK
        String nombre
        String correo
        String contrasena
        LocalDateTime fecha_registro
    }

    PLAYLIST {
        Long id PK
        String nombre
        String descripcion
    }
```

Reglas importantes:
- Cada usuario puede calificar una canción una sola vez. Si vuelve a calificarla, su calificación se reemplaza.
- Al borrar una canción se borran también sus calificaciones.
- El promedio y el total de calificaciones no se guardan en la base de datos: se calculan al consultar.

## 6. Cómo ejecutar

**Con el devcontainer (VS Code):** abrir la carpeta, elegir *Reopen in Container* y dentro correr:

```bash
./mvnw spring-boot:run
```

La base PostgreSQL (`codahertz` / usuario `codahertz` / contraseña `codahertz`) la levanta `docker-compose.yml`.
Si antes habías levantado el contenedor con otra configuración, recréalo con `docker compose down -v`.

**Sin PostgreSQL (base en memoria):**

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

Con este perfil los datos se borran al reiniciar la aplicación.

**Pruebas:**

```bash
./mvnw test
```

**Imágenes subidas:** se guardan en la carpeta `uploads/` de la raíz del proyecto, que se crea sola la primera vez. Esa carpeta no debe subirse a Git.

## 7. Autenticación

Los endpoints de `/api/auth/**` son públicos. Todos los demás requieren un token JWT en el encabezado:

```
Authorization: Bearer <token>
```

El token se obtiene al registrarse o al iniciar sesión, y dura 24 horas.

## 8. Endpoints

| Recurso | Ruta base | Métodos |
|---------|-----------|---------|
| Autenticación | `/api/auth` | POST `/register`, POST `/login` |
| Artistas | `/api/artistas` | GET, GET `/{id}`, POST, PUT `/{id}`, DELETE `/{id}` |
| Géneros | `/api/generos` | GET, GET `/{id}`, POST, PUT `/{id}`, DELETE `/{id}` |
| Canciones | `/api/canciones` | GET, GET `/{id}`, GET `/artista/{id}`, GET `/genero/{id}`, POST, PUT `/{id}`, DELETE `/{id}` |
| Calificaciones | `/api/canciones/{id}/calificacion` | POST |
| Ranking | `/api/canciones/ranking` | GET |
| Imagen de canción | `/api/canciones/{id}/imagen` | POST (multipart, campo `archivo`) |
| Usuarios | `/api/usuarios` | GET, GET `/{id}`, POST, PUT `/{id}`, DELETE `/{id}` |
| Playlists | `/api/playlists` | GET, GET `/{id}`, POST, DELETE `/{id}` |
| Canciones de una playlist | `/api/playlists/{id}/canciones` | GET, POST `/{cancionId}`, DELETE `/{cancionId}` |

Ejemplo para crear una canción (el artista y el género deben existir):

```json
{
  "titulo": "Mi canción",
  "descripcion": "Una descripción breve",
  "enlace": "https://open.spotify.com/...",
  "imagenUrl": "https://ejemplo.com/portada.jpg",
  "artista": { "id": 1 },
  "genero": { "id": 1 }
}
```

Ejemplo para calificar una canción (puntaje de 1 a 5):

```json
{
  "puntaje": 4
}
```

Las respuestas de canciones incluyen `promedio` y `totalCalificaciones`. Si la canción no tiene calificaciones, `promedio` es `null`.

## Documentación de la API (Swagger / OpenAPI)

Con la aplicación en ejecución, abre:

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Especificación OpenAPI (JSON): `http://localhost:8080/v3/api-docs`

Cada controlador tiene `@Tag`, `@Operation` y `@ApiResponses` con los códigos HTTP que devuelve (200, 201, 204, 400, 401, 404, 409).

