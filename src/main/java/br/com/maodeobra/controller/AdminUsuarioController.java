package br.com.maodeobra.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import br.com.maodeobra.business.usuario.UsuarioService;
import br.com.maodeobra.dto.autenticacao.CadastroRequest;
import br.com.maodeobra.dto.usuario.UsuarioResponse;
import br.com.maodeobra.mapper.UsuarioMapper;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** RN-001-05: só um ADMIN cria outro ADMIN. */
@Tag(name = "11. Admin - Usuários")
@RestController
@RequestMapping("/api/admin/usuarios")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUsuarioController {

    private final UsuarioService usuarioService;
    private final UsuarioMapper usuarioMapper;

    public AdminUsuarioController(UsuarioService usuarioService, UsuarioMapper usuarioMapper) {
        this.usuarioService = usuarioService;
        this.usuarioMapper = usuarioMapper;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse criarAdmin(@Valid @RequestBody CadastroRequest request) {
        return usuarioMapper.toResponse(usuarioService.criarAdmin(request.nome(), request.email(), request.senha()));
    }
}
