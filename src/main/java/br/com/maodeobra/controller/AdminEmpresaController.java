package br.com.maodeobra.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import br.com.maodeobra.business.empresa.EmpresaService;
import br.com.maodeobra.dto.comum.PaginaResponse;
import br.com.maodeobra.dto.comum.SituacaoRequest;
import br.com.maodeobra.dto.empresa.EmpresaRequest;
import br.com.maodeobra.dto.empresa.EmpresaResponse;
import br.com.maodeobra.dto.empresa.FiltroEmpresasRequest;
import br.com.maodeobra.mapper.EmpresaMapper;
import br.com.maodeobra.mapper.Paginas;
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

/** Cadastro de empresas pelo ADMIN (spec 002). */
@Tag(name = "07. Admin - Empresas")
@RestController
@RequestMapping("/api/admin/empresas")
@PreAuthorize("hasRole('ADMIN')")
public class AdminEmpresaController {

    private final EmpresaService empresaService;
    private final EmpresaMapper empresaMapper;

    public AdminEmpresaController(EmpresaService empresaService, EmpresaMapper empresaMapper) {
        this.empresaService = empresaService;
        this.empresaMapper = empresaMapper;
    }

    /** RF-002-05: filtros por região, situação e termo, com paginação. */
    @GetMapping
    public PaginaResponse<EmpresaResponse> listar(
            @Valid FiltroEmpresasRequest filtro,
            @PageableDefault(sort = "nomeFantasia", direction = Sort.Direction.ASC) Pageable pageable) {
        return Paginas.de(empresaService.listar(empresaMapper.toFiltro(filtro), pageable), empresaMapper::toResponse);
    }

    @GetMapping("/{id}")
    public EmpresaResponse buscar(@PathVariable Long id) {
        return empresaMapper.toResponse(empresaService.buscar(id));
    }

    /** RF-002-02 (CA-002-01 a CA-002-04). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmpresaResponse criar(@Valid @RequestBody EmpresaRequest request) {
        return empresaMapper.toResponse(empresaService.criar(empresaMapper.toDados(request)));
    }

    @PutMapping("/{id}")
    public EmpresaResponse atualizar(@PathVariable Long id, @Valid @RequestBody EmpresaRequest request) {
        return empresaMapper.toResponse(empresaService.atualizar(id, empresaMapper.toDados(request)));
    }

    /** RF-002-04: ativa ou desativa; a empresa nunca é apagada (RN-002-04). */
    @PatchMapping("/{id}/situacao")
    public EmpresaResponse alterarSituacao(@PathVariable Long id, @Valid @RequestBody SituacaoRequest request) {
        return empresaMapper.toResponse(empresaService.alterarSituacao(id, request.ativa()));
    }
}
