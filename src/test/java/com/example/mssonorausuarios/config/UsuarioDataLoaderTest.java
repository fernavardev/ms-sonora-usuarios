package com.example.mssonorausuarios.config;

import com.example.mssonorausuarios.model.Usuario;
import com.example.mssonorausuarios.repository.UsuarioRepository;
import com.example.mssonorausuarios.service.UsuarioService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuarioDataLoaderTest {

    private UsuarioRepository repository;
    private UsuarioService service;
    private UsuarioDataLoader loader;

    @BeforeEach
    void setUp() {
        repository = mock(UsuarioRepository.class);
        service = mock(UsuarioService.class);
        loader = new UsuarioDataLoader(repository, service);
    }

    @Test
    void creaUsuariosInicialesCuandoNoExisten() {
        when(repository.findByCorreo(anyString()))
                .thenReturn(Optional.empty());

        loader.run();

        ArgumentCaptor<Usuario> captor =
                ArgumentCaptor.forClass(Usuario.class);

        verify(service, times(3)).crearUsuario(captor.capture());

        List<Usuario> usuarios = captor.getAllValues();

        assertEquals("fernando@sonora.cl", usuarios.get(0).getCorreo());
        assertEquals("camila@sonora.cl", usuarios.get(1).getCorreo());
        assertEquals("admin@sonora.cl", usuarios.get(2).getCorreo());

        assertEquals("USUARIO", usuarios.get(0).getRol());
        assertEquals("USUARIO", usuarios.get(1).getRol());
        assertEquals("ADMIN", usuarios.get(2).getRol());
    }

    @Test
    void noCreaUsuariosCuandoYaExisten() {
        when(repository.findByCorreo(anyString()))
                .thenReturn(Optional.of(mock(Usuario.class)));

        loader.run();

        verifyNoInteractions(service);
        verify(repository, times(3)).findByCorreo(anyString());
    }

    @Test
    void creaSolamenteUsuariosFaltantes() {
        when(repository.findByCorreo(anyString()))
                .thenReturn(Optional.empty());

        when(repository.findByCorreo("fernando@sonora.cl"))
                .thenReturn(Optional.of(mock(Usuario.class)));

        loader.run();

        ArgumentCaptor<Usuario> captor =
                ArgumentCaptor.forClass(Usuario.class);

        verify(service, times(2)).crearUsuario(captor.capture());

        assertEquals("camila@sonora.cl",
                captor.getAllValues().get(0).getCorreo());

        assertEquals("admin@sonora.cl",
                captor.getAllValues().get(1).getCorreo());
    }
}
