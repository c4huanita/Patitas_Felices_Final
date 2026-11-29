package com.patitasfelices.demo.api;

import com.patitasfelices.demo.api.ApiDtos.LoginRequest;
import com.patitasfelices.demo.api.ApiDtos.LoginResponse;
import com.patitasfelices.demo.security.Autoridades;
import com.patitasfelices.demo.security.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class ApiAuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public ApiAuthController(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public ResponseEntity<Object> login(@Valid @RequestBody LoginRequest peticion) {
        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(peticion.email().trim(), peticion.password()));
            String autoridad = auth.getAuthorities().iterator().next().getAuthority();
            String rol = Autoridades.nombreRol(autoridad);
            String token = jwtService.generar(auth.getName(), rol);
            return ResponseEntity.ok(new LoginResponse(token, "Bearer", auth.getName(), rol,
                    jwtService.getExpiracionSegundos()));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiDtos.Error("Correo o contraseña incorrectos"));
        }
    }
}
