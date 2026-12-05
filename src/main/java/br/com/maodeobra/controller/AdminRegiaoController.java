package br.com.maodeobra.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import br.com.maodeobra.business.regiao.RegiaoService;
import br.com.maodeobra.dto.comum.PaginaResponse;
import br.com.maodeobra.dto.comum.SituacaoRequest;
import br.com.maodeobra.dto.regiao.RegiaoRequest;
import br.com.maodeobra.dto.regiao.RegiaoResponse;
import br.com.maodeobra.mapper.Paginas;
import br.com.maodeobra.mapper.RegiaoMapper;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Cadastro de regiões pelo ADMIN (RF-002-01). */
@Tag(name = "06. Admin - Regiões")
@RestController
@RequestMapping("/api/admin/regioes")
@PreAuthorize("hasRole('ADMIN')")
public class AdminRegiaoController {

    private final RegiaoService regiaoService;
    private final RegiaoMapper regiaoMapper;

    public AdminRegiaoController(RegiaoService regiaoService, RegiaoMapper regiaoMapper) {
        this.regiaoService = regiaoService;
        this.regiaoMapper = regiaoMapper;
    }

    @GetMapping
    public PaginaResponse<RegiaoResponse> listar(
            @PageableDefault(sort = {"uf", "cidade"}, direction = Sort.Direction.ASC) Pageable pageable) {
        return Paginas.de(regiaoService.listar(pageable), regiaoMapper::toResponse);
    }

    @GetMapping("/{id}")
    public RegiaoResponse buscar(@PathVariable Long id) {
        return regiaoMapper.toResponse(regiaoService.buscar(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RegiaoResponse criar(@Valid @RequestBody RegiaoRequest request) {
        return regiaoMapper.toResponse(regiaoService.criar(request.cidade(), request.uf()));
    }

    @PutMapping("/{id}")
    public RegiaoResponse atualizar(@PathVariable Long id, @Valid @RequestBody RegiaoRequest request) {
        return regiaoMapper.toResponse(regiaoService.atualizar(id, request.cidade(), request.uf()));
    }

    /** RN-002-06: região com empresas ativas não pode ser desativada (CA-002-06). */
    @PatchMapping("/{id}/situacao")
    public RegiaoResponse alterarSituacao(@PathVariable Long id, @Valid @RequestBody SituacaoRequest request) {
        return regiaoMapper.toResponse(regiaoService.alterarSituacao(id, request.ativa()));
    }
}
