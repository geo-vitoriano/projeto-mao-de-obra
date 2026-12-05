package br.com.maodeobra.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import br.com.maodeobra.business.usuario.UsuarioService;
import br.com.maodeobra.dto.usuario.AtualizarUsuarioRequest;
import br.com.maodeobra.dto.usuario.UsuarioResponse;
import br.com.maodeobra.mapper.UsuarioMapper;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Dados do próprio usuário (RF-001-06). Vale para CLIENTE e ADMIN. */
@Tag(name = "02. Meus dados")
@RestController
@RequestMapping("/api/usuarios/me")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final UsuarioMapper usuarioMapper;

    public UsuarioController(UsuarioService usuarioService, UsuarioMapper usuarioMapper) {
        this.usuarioService = usuarioService;
        this.usuarioMapper = usuarioMapper;
    }

    @GetMapping
    public UsuarioResponse buscar(@AuthenticationPrincipal Jwt jwt) {
        return usuarioMapper.toResponse(usuarioService.buscar(UsuarioLogado.id(jwt)));
    }

    @PutMapping
    public UsuarioResponse atualizar(@AuthenticationPrincipal Jwt jwt,
                                     @Valid @RequestBody AtualizarUsuarioRequest request) {
        return usuarioMapper.toResponse(usuarioService.atualizar(
                UsuarioLogado.id(jwt), request.nome(), request.senhaAtual(), request.novaSenha()));
    }
}
