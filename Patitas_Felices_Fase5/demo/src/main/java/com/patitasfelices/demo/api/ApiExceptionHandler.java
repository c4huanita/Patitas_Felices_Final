package com.patitasfelices.demo.api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

@RestControllerAdvice(basePackages = "com.patitasfelices.demo.api")
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validacion(MethodArgumentNotValidException e) {
        Map<String, String> detalles = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> detalles.putIfAbsent(f.getField(), f.getDefaultMessage()));
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("error", "Datos inválidos");
        cuerpo.put("detalles", detalles);
        return ResponseEntity.badRequest().body(cuerpo);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiDtos.Error> jsonInvalido(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(new ApiDtos.Error("El cuerpo de la petición no es un JSON válido"));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiDtos.Error> prohibido(AccessDeniedException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ApiDtos.Error("No tienes permisos para esta operación"));
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<ApiDtos.Error> noEncontrado(NoSuchElementException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiDtos.Error(e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiDtos.Error> peticionInvalida(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(new ApiDtos.Error(e.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiDtos.Error> conflicto(IllegalStateException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiDtos.Error(e.getMessage()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiDtos.Error> integridad(DataIntegrityViolationException e) {
        log.warn("Conflicto de integridad de datos en la API", e);
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiDtos.Error("La operación entra en conflicto con datos existentes"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiDtos.Error> inesperado(Exception e) {
        log.error("Error inesperado en la API", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiDtos.Error("Error interno del servidor"));
    }
}
