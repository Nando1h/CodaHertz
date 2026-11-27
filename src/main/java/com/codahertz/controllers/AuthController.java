package com.codahertz.controllers;

import com.codahertz.dto.AuthRequest;
import com.codahertz.dto.AuthResponse;
import com.codahertz.dto.RegisterRequest;
import com.codahertz.models.Usuario;
import com.codahertz.repositories.UsuarioRepository;
import com.codahertz.security.CustomUserDetailsService;
import com.codahertz.security.JwtService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticación", description = "Registro e inicio de sesión con tokens JWT")
public class AuthController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;

    @PostMapping("/register")
    @Operation(summary = "Registrar un usuario nuevo", description = "Crea el usuario con contraseña cifrada y devuelve un token JWT.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuario registrado; devuelve el token"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "409", description = "Ya existe un usuario con ese correo")
    })
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        if (usuarioRepository.existsByCorreo(request.getEmail())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Ya existe un usuario registrado con ese correo electrónico."));
        }

        Usuario nuevo = new Usuario();
        nuevo.setNombre(request.getNombre());
        nuevo.setCorreo(request.getEmail());
        nuevo.setContrasena(passwordEncoder.encode(request.getPassword()));
        usuarioRepository.save(nuevo);

        UserDetails userDetails = userDetailsService.loadUserByUsername(nuevo.getCorreo());
        return ResponseEntity.status(HttpStatus.CREATED).body(AuthResponse.builder()
                .token(jwtService.generateToken(userDetails))
                .email(nuevo.getCorreo())
                .rol("ROLE_USER")
                .build());
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión", description = "Valida las credenciales y devuelve un token JWT.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Inicio de sesión correcto; devuelve el token"),
            @ApiResponse(responseCode = "401", description = "Correo o contraseña incorrectos")
    })
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody AuthRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

        UserDetails userDetails = userDetailsService.loadUserByUsername(request.getEmail());
        return ResponseEntity.ok(AuthResponse.builder()
                .token(jwtService.generateToken(userDetails))
                .email(request.getEmail())
                .rol("ROLE_USER")
                .build());
    }
}
