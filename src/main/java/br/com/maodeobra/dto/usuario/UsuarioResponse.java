package br.com.maodeobra.dto.usuario;

import br.com.maodeobra.entity.enums.Perfil;

import java.time.Instant;

/** Dados do usuário. A senha nunca é devolvida (RN-001-03, CA-001-01). */
public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        Perfil perfil,
        Instant criadoEm) {
}
