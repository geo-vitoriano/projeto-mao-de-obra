package br.com.maodeobra.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import br.com.maodeobra.business.comparacao.ComparacaoService;
import br.com.maodeobra.business.cotacao.CotacaoService;
import br.com.maodeobra.business.proposta.PropostaService;
import br.com.maodeobra.dto.comparacao.EscolhaRequest;
import br.com.maodeobra.dto.comparacao.EscolhaResponse;
import br.com.maodeobra.dto.comparacao.PropostaRankingResponse;
import br.com.maodeobra.dto.comum.PaginaResponse;
import br.com.maodeobra.dto.cotacao.CotacaoRequest;
import br.com.maodeobra.dto.cotacao.CotacaoResponse;
import br.com.maodeobra.dto.cotacao.CotacaoResumoResponse;
import br.com.maodeobra.dto.proposta.PropostaAdminResponse;
import br.com.maodeobra.dto.proposta.PropostaRequest;
import br.com.maodeobra.entity.enums.SituacaoCotacao;
import br.com.maodeobra.mapper.ComparacaoMapper;
import br.com.maodeobra.mapper.CotacaoMapper;
import br.com.maodeobra.mapper.Paginas;
import br.com.maodeobra.mapper.PropostaMapper;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Cotações vistas pelo ADMIN, que registra as propostas das empresas (spec 004),
 * vê o ranking da indicação e pode concluir a cotação em nome do cliente (RF-006-08).
 */
@Tag(name = "08. Admin - Cotações e registro de propostas")
@RestController
@RequestMapping("/api/admin/cotacoes")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCotacaoController {

    private final CotacaoService cotacaoService;
    private final PropostaService propostaService;
    private final ComparacaoService comparacaoService;
    private final CotacaoMapper cotacaoMapper;
    private final PropostaMapper propostaMapper;
    private final ComparacaoMapper comparacaoMapper;

    public AdminCotacaoController(CotacaoService cotacaoService,
                                  PropostaService propostaService,
                                  ComparacaoService comparacaoService,
                                  CotacaoMapper cotacaoMapper,
                                  PropostaMapper propostaMapper,
                                  ComparacaoMapper comparacaoMapper) {
        this.cotacaoService = cotacaoService;
        this.propostaService = propostaService;
        this.comparacaoService = comparacaoService;
        this.cotacaoMapper = cotacaoMapper;
        this.propostaMapper = propostaMapper;
        this.comparacaoMapper = comparacaoMapper;
    }

    @GetMapping
    public PaginaResponse<CotacaoResumoResponse> listar(
            @RequestParam(required = false) SituacaoCotacao situacao,
            @PageableDefault(sort = "criadoEm", direction = Sort.Direction.DESC) Pageable pageable) {
        return Paginas.de(cotacaoService.listarTodas(situacao, pageable), cotacaoMapper::toResumo);
    }

    /** Permite ao ADMIN abrir uma nova cotação diretamente pelo painel administrativo. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CotacaoResponse criar(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CotacaoRequest request) {
        return cotacaoMapper.toResponse(cotacaoService.criar(UsuarioLogado.id(jwt), cotacaoMapper.toNovaCotacao(request)));
    }

    @GetMapping("/{cotacaoId}")
    public CotacaoResponse buscar(@PathVariable Long cotacaoId) {
        return cotacaoMapper.toResponse(cotacaoService.buscar(cotacaoId));
    }

    /** Todas as propostas da cotação, inclusive substituídas e retiradas. */
    @GetMapping("/{cotacaoId}/propostas")
    public List<PropostaAdminResponse> listarPropostas(@PathVariable Long cotacaoId) {
        return propostaService.listarDaCotacao(cotacaoId).stream().map(propostaMapper::toAdminResponse).toList();
    }

    /** RF-004-01 (CA-004-01 a CA-004-05). */
    @PostMapping("/{cotacaoId}/propostas")
    @ResponseStatus(HttpStatus.CREATED)
    public PropostaAdminResponse registrarProposta(@PathVariable Long cotacaoId,
                                                   @Valid @RequestBody PropostaRequest request) {
        return propostaMapper.toAdminResponse(propostaService.registrar(cotacaoId, propostaMapper.toDados(request)));
    }

    /** RF-006-08: ranking oficial da cotação, para o ADMIN sugerir a melhor proposta. */
    @GetMapping("/{cotacaoId}/ranking")
    public List<PropostaRankingResponse> ranking(@PathVariable Long cotacaoId) {
        return comparacaoService.rankingAdmin(cotacaoId).stream().map(comparacaoMapper::toRankingResponse).toList();
    }

    /** RF-006-08: o ADMIN conclui a cotação com qualquer proposta válida (RN-006-02 a RN-006-05). */
    @PostMapping("/{cotacaoId}/escolha")
    public EscolhaResponse escolher(@PathVariable Long cotacaoId, @Valid @RequestBody EscolhaRequest request) {
        return comparacaoMapper.toEscolhaResponse(comparacaoService.escolherComoAdmin(cotacaoId, request.propostaId()));
    }
}
