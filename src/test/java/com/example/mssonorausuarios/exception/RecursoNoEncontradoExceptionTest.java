package com.example.mssonorausuarios.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RecursoNoEncontradoExceptionTest {

    @Test
    void debeConservarMensajeDeExcepcion() {
        RecursoNoEncontradoException exception =
                new RecursoNoEncontradoException(
                        "Usuario no encontrado");

        assertEquals("Usuario no encontrado", exception.getMessage());
        assertInstanceOf(RuntimeException.class, exception);
    }
}
