package br.com.maodeobra.mapper;

import br.com.maodeobra.business.autenticacao.TokensAutenticacao;
import br.com.maodeobra.dto.autenticacao.TokensResponse;
import br.com.maodeobra.dto.usuario.UsuarioResponse;
import br.com.maodeobra.entity.Usuario;
import org.springframework.stereotype.Component;

/** Usuários e tokens (spec 001). A senha nunca sai da API (RN-001-03). */
@Component
public class UsuarioMapper {

    public UsuarioResponse toResponse(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getPerfil(),
                usuario.getCriadoEm());
    }

    public TokensResponse toResponse(TokensAutenticacao tokens) {
        return new TokensResponse(
                tokens.accessToken(),
                TokensResponse.TIPO_BEARER,
                tokens.accessTokenExpiraEm(),
                tokens.refreshToken(),
                tokens.refreshTokenExpiraEm());
    }
}
