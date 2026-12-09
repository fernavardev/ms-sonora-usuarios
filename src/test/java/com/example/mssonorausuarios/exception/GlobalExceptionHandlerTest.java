package com.example.mssonorausuarios.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler =
            new GlobalExceptionHandler();

    private Map<?, ?> verificarRespuesta(
            ResponseEntity<Object> response, int status) {

        assertEquals(status, response.getStatusCode().value());

        Map<?, ?> body = assertInstanceOf(
                Map.class, response.getBody());

        assertEquals(status, body.get("status"));
        assertInstanceOf(LocalDateTime.class, body.get("timestamp"));

        return body;
    }

    @Test
    void debeGestionarRecursoNoEncontrado() {
        ResponseEntity<Object> response =
                handler.handleRecursoNoEncontrado(
                        new RecursoNoEncontradoException(
                                "Usuario no encontrado"));

        Map<?, ?> body = verificarRespuesta(response, 404);

        assertEquals("Usuario no encontrado", body.get("message"));
    }

    @Test
    void debeGestionarRuntimeException() {
        ResponseEntity<Object> response =
                handler.handleRuntimeException(
                        new RuntimeException("Correo duplicado"));

        Map<?, ?> body = verificarRespuesta(response, 400);

        assertEquals("Correo duplicado", body.get("message"));
    }

    @Test
    void debeGestionarErroresDeValidacion() {
        MethodArgumentNotValidException exception =
                mock(MethodArgumentNotValidException.class);

        BindingResult bindingResult = mock(BindingResult.class);

        when(exception.getBindingResult()).thenReturn(bindingResult);

        when(bindingResult.getFieldErrors()).thenReturn(List.of(
                new FieldError("usuario", "nombre", "Nombre obligatorio"),
                new FieldError("usuario", "correo", "Correo invalido")));

        ResponseEntity<Object> response =
                handler.handleValidationException(exception);

        Map<?, ?> body = verificarRespuesta(response, 400);

        assertEquals(Map.of(
                "nombre", "Nombre obligatorio",
                "correo", "Correo invalido"), body.get("errors"));
    }

    @Test
    void debeGestionarExcepcionGeneral() {
        ResponseEntity<Object> response =
                handler.handleGeneralException(
                        new Exception("Fallo simulado"));

        Map<?, ?> body = verificarRespuesta(response, 500);

        assertEquals("Error inesperado", body.get("message"));
        assertEquals("Fallo simulado", body.get("details"));
    }
}
