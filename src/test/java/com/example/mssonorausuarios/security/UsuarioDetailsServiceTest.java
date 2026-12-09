package com.example.mssonorausuarios.security;

import com.example.mssonorausuarios.model.Usuario;
import com.example.mssonorausuarios.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuarioDetailsServiceTest {

    private UsuarioRepository repository;
    private UsuarioDetailsService service;

    @BeforeEach
    void setUp() {
        repository = mock(UsuarioRepository.class);
        service = new UsuarioDetailsService(repository);
    }

    @Test
    void recuperaCredencialesYRolUsuario() {
        Usuario usuario = new Usuario(
                "Usuario", "musico", "usuario@sonora.cl",
                "password-test", "USUARIO");

        when(repository.findByCorreo("usuario@sonora.cl"))
                .thenReturn(Optional.of(usuario));

        UserDetails resultado =
                service.loadUserByUsername("usuario@sonora.cl");

        assertEquals("usuario@sonora.cl", resultado.getUsername());
        assertEquals("password-test", resultado.getPassword());

        assertTrue(resultado.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_USUARIO")));

        verify(repository).findByCorreo("usuario@sonora.cl");
    }

    @Test
    void asignaRolAdministrador() {
        Usuario usuario = new Usuario(
                "Administrador", "admin", "admin@sonora.cl",
                "password-test", "ADMIN");

        when(repository.findByCorreo("admin@sonora.cl"))
                .thenReturn(Optional.of(usuario));

        UserDetails resultado =
                service.loadUserByUsername("admin@sonora.cl");

        assertTrue(resultado.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }

    @Test
    void lanzaExcepcionCuandoUsuarioNoExiste() {
        when(repository.findByCorreo("inexistente@sonora.cl"))
                .thenReturn(Optional.empty());

        UsernameNotFoundException excepcion = assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserByUsername("inexistente@sonora.cl"));

        assertEquals(
                "Usuario no encontrado: inexistente@sonora.cl",
                excepcion.getMessage());
    }
}
