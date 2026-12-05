package br.com.maodeobra.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import br.com.maodeobra.business.cotacao.CotacaoService;
import br.com.maodeobra.dto.comum.PaginaResponse;
import br.com.maodeobra.dto.comum.PesosDto;
import br.com.maodeobra.dto.cotacao.CotacaoRequest;
import br.com.maodeobra.dto.cotacao.CotacaoResponse;
import br.com.maodeobra.dto.cotacao.CotacaoResumoResponse;
import br.com.maodeobra.entity.enums.SituacaoCotacao;
import br.com.maodeobra.mapper.CotacaoMapper;
import br.com.maodeobra.mapper.Paginas;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Cotações do cliente (spec 003). Cada cliente só vê as próprias (RN-003-07). */
@Tag(name = "04. Cotações (cliente)")
@RestController
@RequestMapping("/api/cotacoes")
@PreAuthorize("hasRole('CLIENTE')")
public class CotacaoController {

    private final CotacaoService cotacaoService;
    private final CotacaoMapper cotacaoMapper;

    public CotacaoController(CotacaoService cotacaoService, CotacaoMapper cotacaoMapper) {
        this.cotacaoService = cotacaoService;
        this.cotacaoMapper = cotacaoMapper;
    }

    /** RF-003-01 a RF-003-04 (CA-003-01 a CA-003-03). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CotacaoResponse criar(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CotacaoRequest request) {
        return cotacaoMapper.toResponse(cotacaoService.criar(UsuarioLogado.id(jwt), cotacaoMapper.toNovaCotacao(request)));
    }

    /** RF-003-05: lista com filtro opcional por situação. */
    @GetMapping
    public PaginaResponse<CotacaoResumoResponse> listar(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) SituacaoCotacao situacao,
            @PageableDefault(sort = "criadoEm", direction = Sort.Direction.DESC) Pageable pageable) {
        return Paginas.de(cotacaoService.listarDoCliente(UsuarioLogado.id(jwt), situacao, pageable),
                cotacaoMapper::toResumo);
    }

    /** CA-003-07: cotação de outro cliente responde 404. */
    @GetMapping("/{id}")
    public CotacaoResponse buscar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return cotacaoMapper.toResponse(cotacaoService.buscarDoCliente(UsuarioLogado.id(jwt), id));
    }

    /** RF-005-05: ajusta os pesos; o ranking é recalculado na próxima consulta. */
    @PatchMapping("/{id}/pesos")
    public CotacaoResponse atualizarPesos(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                          @Valid @RequestBody PesosDto pesos) {
        return cotacaoMapper.toResponse(
                cotacaoService.atualizarPesos(UsuarioLogado.id(jwt), id, cotacaoMapper.toPesos(pesos)));
    }

    /** RF-003-06 (CA-003-04, CA-003-05). */
    @PostMapping("/{id}/cancelamento")
    public CotacaoResponse cancelar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return cotacaoMapper.toResponse(cotacaoService.cancelar(UsuarioLogado.id(jwt), id));
    }
}
