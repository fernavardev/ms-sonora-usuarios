package com.example.mssonorausuarios.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SecurityConfigTest {

    private final SecurityConfig config = new SecurityConfig();

    @Test
    void debeProporcionarCodificadorBCrypt() {
        PasswordEncoder encoder = config.passwordEncoder();

        assertInstanceOf(BCryptPasswordEncoder.class, encoder);

        String password = "Password123!";
        String codificada = encoder.encode(password);

        assertNotEquals(password, codificada);
        assertTrue(encoder.matches(password, codificada));
        assertFalse(encoder.matches("incorrecta", codificada));
    }

    @Test
    void debeAutenticarUsuarioConPasswordCorrecta() {
        PasswordEncoder encoder = config.passwordEncoder();
        UsuarioDetailsService details = mock(UsuarioDetailsService.class);

        when(details.loadUserByUsername("usuario@sonora.cl"))
                .thenReturn(User.withUsername("usuario@sonora.cl")
                        .password(encoder.encode("Password123!"))
                        .roles("USUARIO")
                        .build());

        AuthenticationManager manager =
                config.authenticationManager(details, encoder);

        Authentication resultado = manager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        "usuario@sonora.cl", "Password123!"));

        assertTrue(resultado.isAuthenticated());
        assertEquals("usuario@sonora.cl", resultado.getName());

        assertTrue(resultado.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_USUARIO")));
    }

    @Test
    void debeRechazarPasswordIncorrecta() {
        PasswordEncoder encoder = config.passwordEncoder();
        UsuarioDetailsService details = mock(UsuarioDetailsService.class);

        when(details.loadUserByUsername("usuario@sonora.cl"))
                .thenReturn(User.withUsername("usuario@sonora.cl")
                        .password(encoder.encode("Password123!"))
                        .roles("USUARIO")
                        .build());

        AuthenticationManager manager =
                config.authenticationManager(details, encoder);

        assertThrows(BadCredentialsException.class,
                () -> manager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                "usuario@sonora.cl", "incorrecta")));
    }

    @Test
    void debeConstruirCadenaDeFiltrosHttp() throws Exception {
        try (var context = new org.springframework.web.context.support
                .AnnotationConfigWebApplicationContext()) {

            context.setServletContext(
                    new org.springframework.mock.web.MockServletContext());

            context.register(
                    ConfiguracionSeguridadPrueba.class,
                    SecurityConfig.class);

            context.refresh();

            var chain = context.getBean(
                    org.springframework.security.web.SecurityFilterChain.class);

            assertNotNull(chain);

            var filtros = chain.getFilters();

            assertFalse(filtros.isEmpty());

            assertTrue(filtros.stream().anyMatch(f ->
                    f instanceof org.springframework.security.web.access
                            .intercept.AuthorizationFilter));

            assertFalse(filtros.stream().anyMatch(f ->
                    f instanceof org.springframework.security.web.csrf
                            .CsrfFilter));

            assertFalse(filtros.stream().anyMatch(f ->
                    f instanceof org.springframework.security.web.authentication
                            .www.BasicAuthenticationFilter));

            assertFalse(filtros.stream().anyMatch(f ->
                    f instanceof org.springframework.security.web.authentication
                            .UsernamePasswordAuthenticationFilter));
        }
    }

    @org.springframework.context.annotation.Configuration
    @org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
    static class ConfiguracionSeguridadPrueba {

        @org.springframework.context.annotation.Bean
        UsuarioDetailsService usuarioDetailsService() {
            return mock(UsuarioDetailsService.class);
        }
    }
}
