package com.example.mssonorausuarios.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LoginRequestTest {

    @Test
    void debeAlmacenarCredencialesDeInicioDeSesion() {
        LoginRequest request = new LoginRequest();

        request.setCorreo("usuario@sonora.cl");
        request.setPassword("Password123!");

        assertEquals("usuario@sonora.cl", request.getCorreo());
        assertEquals("Password123!", request.getPassword());
    }
}
