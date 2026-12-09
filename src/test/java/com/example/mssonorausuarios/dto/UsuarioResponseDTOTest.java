package com.example.mssonorausuarios.dto;

import com.example.mssonorausuarios.model.Usuario;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UsuarioResponseDTOTest {

    @Test
    void debeTransformarUsuarioEnDTODeRespuesta() {
        Usuario usuario = new Usuario(
                "Usuario Sonora", "musico", "usuario@sonora.cl",
                "Password123!", "USUARIO");

        usuario.setId(1L);

        UsuarioResponseDTO dto = UsuarioResponseDTO.desde(usuario);

        assertEquals(1L, dto.id());
        assertEquals("Usuario Sonora", dto.nombre());
        assertEquals("musico", dto.nickname());
        assertEquals("usuario@sonora.cl", dto.correo());
        assertEquals("USUARIO", dto.rol());
    }
}
