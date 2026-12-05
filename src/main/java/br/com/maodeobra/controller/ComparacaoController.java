package br.com.maodeobra.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import br.com.maodeobra.business.comparacao.ComparacaoService;
import br.com.maodeobra.business.dashboard.DashboardService;
import br.com.maodeobra.dto.comparacao.DetalhePropostaResponse;
import br.com.maodeobra.dto.comparacao.EscolhaRequest;
import br.com.maodeobra.dto.comparacao.EscolhaResponse;
import br.com.maodeobra.dto.comparacao.FiltroPropostasRequest;
import br.com.maodeobra.dto.comparacao.PropostaRankingResponse;
import br.com.maodeobra.dto.dashboard.DashboardCotacaoResponse;
import br.com.maodeobra.mapper.ComparacaoMapper;
import br.com.maodeobra.mapper.DashboardMapper;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Comparação, escolha e dashboard de uma cotação do cliente (specs 005, 006 e 007). */
@Tag(name = "05. Propostas, escolha e dashboard (cliente)")
@RestController
@RequestMapping("/api/cotacoes/{cotacaoId}")
@PreAuthorize("hasRole('CLIENTE')")
public class ComparacaoController {

    private final ComparacaoService comparacaoService;
    private final DashboardService dashboardService;
    private final ComparacaoMapper comparacaoMapper;
    private final DashboardMapper dashboardMapper;

    public ComparacaoController(ComparacaoService comparacaoService,
                                DashboardService dashboardService,
                                ComparacaoMapper comparacaoMapper,
                                DashboardMapper dashboardMapper) {
        this.comparacaoService = comparacaoService;
        this.dashboardService = dashboardService;
        this.comparacaoMapper = comparacaoMapper;
        this.dashboardMapper = dashboardMapper;
    }

    /** RF-006-01 a RF-006-03: ranking com filtros e ordenação de exibição. */
    @GetMapping("/propostas")
    public List<PropostaRankingResponse> listarPropostas(@AuthenticationPrincipal Jwt jwt,
                                                         @PathVariable Long cotacaoId,
                                                         @Valid FiltroPropostasRequest filtro) {
        return comparacaoService.listarPropostas(UsuarioLogado.id(jwt), cotacaoId, comparacaoMapper.toFiltro(filtro))
                .stream().map(comparacaoMapper::toRankingResponse).toList();
    }

    /** RF-006-04: contatos só aparecem na proposta escolhida (RN-006-06). */
    @GetMapping("/propostas/{propostaId}")
    public DetalhePropostaResponse detalharProposta(@AuthenticationPrincipal Jwt jwt,
                                                    @PathVariable Long cotacaoId,
                                                    @PathVariable Long propostaId) {
        return comparacaoMapper.toDetalheResponse(
                comparacaoService.detalhar(UsuarioLogado.id(jwt), cotacaoId, propostaId));
    }

    /** RF-006-06 e RF-006-07 (CA-006-03 a CA-006-05). */
    @PostMapping("/escolha")
    public EscolhaResponse escolher(@AuthenticationPrincipal Jwt jwt,
                                    @PathVariable Long cotacaoId,
                                    @Valid @RequestBody EscolhaRequest request) {
        return comparacaoMapper.toEscolhaResponse(
                comparacaoService.escolher(UsuarioLogado.id(jwt), cotacaoId, request.propostaId()));
    }

    /** RF-007-01 a RF-007-06 (CA-007-01, CA-007-02). */
    @GetMapping("/dashboard")
    public DashboardCotacaoResponse dashboard(@AuthenticationPrincipal Jwt jwt, @PathVariable Long cotacaoId) {
        return dashboardMapper.toResponse(dashboardService.dashboardCotacao(UsuarioLogado.id(jwt), cotacaoId));
    }
}
