package com.example.mssonorausuarios.controller;

import com.example.mssonorausuarios.exception.GlobalExceptionHandler;
import com.example.mssonorausuarios.exception.RecursoNoEncontradoException;
import com.example.mssonorausuarios.model.Usuario;
import com.example.mssonorausuarios.service.UsuarioService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UsuarioControllerTest {

    private UsuarioService service;
    private AuthenticationManager authenticationManager;
    private MockMvc mockMvc;

    private static final String BASE = "/api/usuarios";

    private static final String USUARIO_JSON = """
            {
                "nombre": "Usuario Sonora",
                "nickname": "musico",
                "correo": "usuario@sonora.cl",
                "password": "Password123!",
                "rol": "USUARIO"
            }
            """;

    @BeforeEach
    void setUp() {
        service = mock(UsuarioService.class);
        authenticationManager = mock(AuthenticationManager.class);

        UsuarioController controller =
                new UsuarioController(service, authenticationManager);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private Usuario usuario() {
        Usuario usuario = new Usuario(
                "Usuario Sonora", "musico", "usuario@sonora.cl",
                "Password123!", "USUARIO");

        usuario.setId(1L);
        return usuario;
    }

    @Test
    void debeListarUsuariosSinExponerPassword() throws Exception {
        when(service.listarUsuarios())
                .thenReturn(List.of(usuario()));

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Usuario Sonora"))
                .andExpect(jsonPath("$[0].nickname").value("musico"))
                .andExpect(jsonPath("$[0].correo").value("usuario@sonora.cl"))
                .andExpect(jsonPath("$[0].rol").value("USUARIO"))
                .andExpect(jsonPath("$[0].password").doesNotExist());

        verify(service).listarUsuarios();
    }

    @Test
    void debeObtenerUsuarioExistente() throws Exception {
        when(service.obtenerUsuarioPorId(1L))
                .thenReturn(Optional.of(usuario()));

        mockMvc.perform(get(BASE + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.correo").value("usuario@sonora.cl"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void debeRetornar404SiUsuarioNoExiste() throws Exception {
        when(service.obtenerUsuarioPorId(99L))
                .thenReturn(Optional.empty());

        mockMvc.perform(get(BASE + "/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void debeCrearUsuario() throws Exception {
        when(service.crearUsuario(any(Usuario.class)))
                .thenReturn(usuario());

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(USUARIO_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.password").doesNotExist());

        verify(service).crearUsuario(argThat(u ->
                "usuario@sonora.cl".equals(u.getCorreo())
                && "USUARIO".equals(u.getRol())));
    }

    @Test
    void debeRechazarUsuarioConDatosInvalidos() throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.nombre").exists())
                .andExpect(jsonPath("$.errors.correo").exists())
                .andExpect(jsonPath("$.errors.password").exists())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(service);
    }

    @Test
    void debeRechazarCorreoDuplicado() throws Exception {
        when(service.crearUsuario(any(Usuario.class)))
                .thenThrow(new RuntimeException(
                        "El correo ya se encuentra registrado"));

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(USUARIO_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("El correo ya se encuentra registrado"));
    }

    @Test
    void debeActualizarUsuario() throws Exception {
        when(service.actualizarUsuario(eq(1L), any(Usuario.class)))
                .thenReturn(usuario());

        mockMvc.perform(put(BASE + "/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(USUARIO_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.password").doesNotExist());

        verify(service).actualizarUsuario(eq(1L), any(Usuario.class));
    }

    @Test
    void debeEliminarUsuario() throws Exception {
        mockMvc.perform(delete(BASE + "/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(service).eliminarUsuario(1L);
    }

    @Test
    void debeRetornar404AlEliminarUsuarioInexistente() throws Exception {
        doThrow(new RecursoNoEncontradoException("Usuario no encontrado"))
                .when(service).eliminarUsuario(99L);

        mockMvc.perform(delete(BASE + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Usuario no encontrado"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void debePermitirLoginConCredencialesValidas() throws Exception {
        mockMvc.perform(post(BASE + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "correo": "usuario@sonora.cl",
                                    "password": "Password123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje")
                        .value("Inicio de sesi\u00f3n exitoso"));

        verify(authenticationManager).authenticate(argThat(auth ->
                auth instanceof UsernamePasswordAuthenticationToken
                && "usuario@sonora.cl".equals(auth.getPrincipal())
                && "Password123!".equals(auth.getCredentials())));
    }

    @Test
    void debeRechazarLoginConCredencialesInvalidas() throws Exception {
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException(
                        "Credenciales incorrectas"));

        mockMvc.perform(post(BASE + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "correo": "usuario@sonora.cl",
                                    "password": "incorrecta"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje")
                        .value("Correo o contrase\u00f1a incorrectos"));
    }
}
