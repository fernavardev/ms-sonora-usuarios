package com.example.mssonorausuarios.service;

import com.example.mssonorausuarios.exception.RecursoNoEncontradoException;
import com.example.mssonorausuarios.model.Usuario;
import com.example.mssonorausuarios.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuarioServiceImplTest {

    private UsuarioRepository repository;
    private PasswordEncoder encoder;
    private UsuarioServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(UsuarioRepository.class);
        encoder = mock(PasswordEncoder.class);
        service = new UsuarioServiceImpl(repository, encoder);
    }

    private Usuario crearUsuario(Long id, String correo) {
        Usuario usuario = new Usuario(
                "Usuario Sonora", "musico", correo,
                "Password123!", "USUARIO");

        usuario.setId(id);
        return usuario;
    }

    @Test
    void debeListarUsuarios() {
        List<Usuario> usuarios = List.of(
                crearUsuario(1L, "uno@sonora.cl"),
                crearUsuario(2L, "dos@sonora.cl"));

        when(repository.findAll()).thenReturn(usuarios);

        assertEquals(usuarios, service.listarUsuarios());
        verify(repository).findAll();
    }

    @Test
    void debeObtenerUsuarioExistente() {
        Usuario usuario = crearUsuario(1L, "uno@sonora.cl");

        when(repository.findById(1L))
                .thenReturn(Optional.of(usuario));

        assertEquals(Optional.of(usuario),
                service.obtenerUsuarioPorId(1L));
    }

    @Test
    void debeRetornarOptionalVacioSiUsuarioNoExiste() {
        when(repository.findById(99L))
                .thenReturn(Optional.empty());

        assertTrue(service.obtenerUsuarioPorId(99L).isEmpty());
    }

    @Test
    void debeCrearUsuarioConPasswordCodificada() {
        Usuario usuario = crearUsuario(null, "nuevo@sonora.cl");

        when(repository.findByCorreo(usuario.getCorreo()))
                .thenReturn(Optional.empty());

        when(encoder.encode("Password123!"))
                .thenReturn("password-codificada");

        when(repository.save(usuario)).thenReturn(usuario);

        Usuario resultado = service.crearUsuario(usuario);

        assertSame(usuario, resultado);
        assertEquals("password-codificada", resultado.getPassword());

        verify(encoder).encode("Password123!");
        verify(repository).save(usuario);
    }

    @Test
    void debeRechazarCreacionConCorreoDuplicado() {
        Usuario usuario = crearUsuario(null, "uno@sonora.cl");

        when(repository.findByCorreo(usuario.getCorreo()))
                .thenReturn(Optional.of(
                        crearUsuario(1L, usuario.getCorreo())));

        RuntimeException error = assertThrows(
                RuntimeException.class,
                () -> service.crearUsuario(usuario));

        assertEquals("El correo ya se encuentra registrado",
                error.getMessage());

        verify(repository, never()).save(any());
        verifyNoInteractions(encoder);
    }

    @Test
    void debeActualizarDatosYPassword() {
        Usuario existente = crearUsuario(1L, "uno@sonora.cl");

        Usuario cambios = new Usuario(
                "Nombre actualizado", "nuevo-nickname",
                "nuevo@sonora.cl", "Nueva123!", "ADMIN");

        when(repository.findById(1L))
                .thenReturn(Optional.of(existente));

        when(repository.findByCorreo(cambios.getCorreo()))
                .thenReturn(Optional.empty());

        when(encoder.encode("Nueva123!"))
                .thenReturn("nueva-codificada");

        when(repository.save(existente)).thenReturn(existente);

        Usuario resultado = service.actualizarUsuario(1L, cambios);

        assertEquals(1L, resultado.getId());
        assertEquals("Nombre actualizado", resultado.getNombre());
        assertEquals("nuevo-nickname", resultado.getNickname());
        assertEquals("nuevo@sonora.cl", resultado.getCorreo());
        assertEquals("ADMIN", resultado.getRol());
        assertEquals("nueva-codificada", resultado.getPassword());

        verify(repository).save(existente);
    }

    @Test
    void debePermitirMantenerElMismoCorreo() {
        Usuario existente = crearUsuario(1L, "uno@sonora.cl");
        existente.setPassword("password-anterior");

        Usuario cambios = crearUsuario(1L, "uno@sonora.cl");
        cambios.setPassword(null);

        when(repository.findById(1L))
                .thenReturn(Optional.of(existente));

        when(repository.findByCorreo(cambios.getCorreo()))
                .thenReturn(Optional.of(existente));

        when(repository.save(existente)).thenReturn(existente);

        Usuario resultado = service.actualizarUsuario(1L, cambios);

        assertEquals("uno@sonora.cl", resultado.getCorreo());
        assertEquals("password-anterior", resultado.getPassword());

        verifyNoInteractions(encoder);
    }

    @Test
    void debeConservarPasswordCuandoEstaEnBlanco() {
        Usuario existente = crearUsuario(1L, "uno@sonora.cl");
        existente.setPassword("password-anterior");

        Usuario cambios = crearUsuario(1L, "nuevo@sonora.cl");
        cambios.setPassword(" ");

        when(repository.findById(1L))
                .thenReturn(Optional.of(existente));

        when(repository.findByCorreo(cambios.getCorreo()))
                .thenReturn(Optional.empty());

        when(repository.save(existente)).thenReturn(existente);

        Usuario resultado = service.actualizarUsuario(1L, cambios);

        assertEquals("password-anterior", resultado.getPassword());
        verifyNoInteractions(encoder);
    }

    @Test
    void debeRechazarCorreoPertenecienteAOtroUsuario() {
        Usuario existente = crearUsuario(1L, "uno@sonora.cl");
        Usuario otro = crearUsuario(2L, "dos@sonora.cl");
        Usuario cambios = crearUsuario(1L, "dos@sonora.cl");

        when(repository.findById(1L))
                .thenReturn(Optional.of(existente));

        when(repository.findByCorreo(cambios.getCorreo()))
                .thenReturn(Optional.of(otro));

        RuntimeException error = assertThrows(
                RuntimeException.class,
                () -> service.actualizarUsuario(1L, cambios));

        assertEquals("El correo ya se encuentra registrado",
                error.getMessage());

        verify(repository, never()).save(any());
        verifyNoInteractions(encoder);
    }

    @Test
    void debeRechazarActualizacionDeUsuarioInexistente() {
        when(repository.findById(99L))
                .thenReturn(Optional.empty());

        RecursoNoEncontradoException error = assertThrows(
                RecursoNoEncontradoException.class,
                () -> service.actualizarUsuario(
                        99L, crearUsuario(99L, "uno@sonora.cl")));

        assertEquals("Usuario no encontrado", error.getMessage());

        verify(repository, never()).save(any());
        verifyNoInteractions(encoder);
    }

    @Test
    void debeEliminarUsuarioExistente() {
        when(repository.existsById(1L)).thenReturn(true);

        service.eliminarUsuario(1L);

        verify(repository).deleteById(1L);
    }

    @Test
    void debeRechazarEliminacionDeUsuarioInexistente() {
        when(repository.existsById(99L)).thenReturn(false);

        RecursoNoEncontradoException error = assertThrows(
                RecursoNoEncontradoException.class,
                () -> service.eliminarUsuario(99L));

        assertEquals("Usuario no encontrado", error.getMessage());

        verify(repository, never()).deleteById(anyLong());
    }
}
