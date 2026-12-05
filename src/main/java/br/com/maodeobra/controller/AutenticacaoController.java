package br.com.maodeobra.controller;

import br.com.maodeobra.business.autenticacao.AutenticacaoService;
import br.com.maodeobra.dto.autenticacao.CadastroRequest;
import br.com.maodeobra.dto.autenticacao.LoginRequest;
import br.com.maodeobra.dto.autenticacao.RefreshTokenRequest;
import br.com.maodeobra.dto.autenticacao.TokensResponse;
import br.com.maodeobra.dto.usuario.UsuarioResponse;
import br.com.maodeobra.mapper.UsuarioMapper;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Cadastro, login, renovação e logout (spec 001). Cadastro, login e refresh são públicos. */
@Tag(name = "01. Autenticação", description = "Cadastro de cliente, login, renovação do token e logout")
@RestController
@RequestMapping("/api/auth")
public class AutenticacaoController {

    private final AutenticacaoService autenticacaoService;
    private final UsuarioMapper usuarioMapper;

    public AutenticacaoController(AutenticacaoService autenticacaoService, UsuarioMapper usuarioMapper) {
        this.autenticacaoService = autenticacaoService;
        this.usuarioMapper = usuarioMapper;
    }

    /** RF-001-01: cria um CLIENTE (CA-001-01). */
    @SecurityRequirements
    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse cadastrar(@Valid @RequestBody CadastroRequest request) {
        return usuarioMapper.toResponse(
                autenticacaoService.cadastrarCliente(request.nome(), request.email(), request.senha()));
    }

    /** RF-001-02 (CA-001-04, CA-001-05). */
    @SecurityRequirements
    @PostMapping("/login")
    public TokensResponse login(@Valid @RequestBody LoginRequest request) {
        return usuarioMapper.toResponse(autenticacaoService.login(request.email(), request.senha()));
    }

    /** RF-001-03. */
    @SecurityRequirements
    @PostMapping("/refresh")
    public TokensResponse renovar(@Valid @RequestBody RefreshTokenRequest request) {
        return usuarioMapper.toResponse(autenticacaoService.renovar(request.refreshToken()));
    }

    /** RF-001-04: exige login. */
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshTokenRequest request) {
        autenticacaoService.logout(request.refreshToken());
    }
}
