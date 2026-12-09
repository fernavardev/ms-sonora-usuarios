package com.example.mssonorausuarios.model;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class UsuarioTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void configurarValidador() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void cerrarValidador() {
        factory.close();
    }

    private Usuario usuarioValido() {
        return new Usuario(
                "Usuario Sonora", "musico", "usuario@sonora.cl",
                "Password123!", "USUARIO");
    }

    @Test
    void debeConstruirUsuarioConSusDatos() {
        Usuario usuario = usuarioValido();

        assertNull(usuario.getId());
        assertEquals("Usuario Sonora", usuario.getNombre());
        assertEquals("musico", usuario.getNickname());
        assertEquals("usuario@sonora.cl", usuario.getCorreo());
        assertEquals("Password123!", usuario.getPassword());
        assertEquals("USUARIO", usuario.getRol());
    }

    @Test
    void debePermitirAsignarYRecuperarSusPropiedades() {
        Usuario usuario = new Usuario();

        usuario.setId(1L);
        usuario.setNombre("Administrador");
        usuario.setNickname("admin");
        usuario.setCorreo("admin@sonora.cl");
        usuario.setPassword("Admin123!");
        usuario.setRol("ADMIN");

        assertEquals(1L, usuario.getId());
        assertEquals("Administrador", usuario.getNombre());
        assertEquals("admin", usuario.getNickname());
        assertEquals("admin@sonora.cl", usuario.getCorreo());
        assertEquals("Admin123!", usuario.getPassword());
        assertEquals("ADMIN", usuario.getRol());
    }

    @Test
    void debeAceptarUsuarioValidoConAmbosRoles() {
        Usuario usuario = usuarioValido();

        assertTrue(validator.validate(usuario).isEmpty());

        usuario.setRol("ADMIN");

        assertTrue(validator.validate(usuario).isEmpty());
    }

    @Test
    void debeRechazarCamposObligatoriosVacios() {
        Usuario usuario = new Usuario();

        Set<String> campos = validator.validate(usuario)
                .stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertEquals(Set.of(
                "nombre", "nickname", "correo",
                "password", "rol"), campos);
    }

    @Test
    void debeRechazarFormatosYLongitudesInvalidas() {
        Usuario usuario = new Usuario(
                "A", "B", "correo-invalido",
                "123", "INVITADO");

        Set<String> campos = validator.validate(usuario)
                .stream()
                .map(v -> v.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertEquals(Set.of(
                "nombre", "nickname", "correo",
                "password", "rol"), campos);
    }
}
