package br.com.maodeobra.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import br.com.maodeobra.business.cotacao.CotacaoService;
import br.com.maodeobra.business.proposta.PropostaService;
import br.com.maodeobra.dto.comum.PaginaResponse;
import br.com.maodeobra.dto.cotacao.CotacaoResponse;
import br.com.maodeobra.dto.cotacao.CotacaoResumoResponse;
import br.com.maodeobra.dto.proposta.PropostaAdminResponse;
import br.com.maodeobra.dto.proposta.PropostaRequest;
import br.com.maodeobra.entity.enums.SituacaoCotacao;
import br.com.maodeobra.mapper.CotacaoMapper;
import br.com.maodeobra.mapper.Paginas;
import br.com.maodeobra.mapper.PropostaMapper;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Cotações vistas pelo ADMIN, que registra as propostas das empresas (spec 004). */
@Tag(name = "08. Admin - Cotações e registro de propostas")
@RestController
@RequestMapping("/api/admin/cotacoes")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCotacaoController {

    private final CotacaoService cotacaoService;
    private final PropostaService propostaService;
    private final CotacaoMapper cotacaoMapper;
    private final PropostaMapper propostaMapper;

    public AdminCotacaoController(CotacaoService cotacaoService,
                                  PropostaService propostaService,
                                  CotacaoMapper cotacaoMapper,
                                  PropostaMapper propostaMapper) {
        this.cotacaoService = cotacaoService;
        this.propostaService = propostaService;
        this.cotacaoMapper = cotacaoMapper;
        this.propostaMapper = propostaMapper;
    }

    @GetMapping
    public PaginaResponse<CotacaoResumoResponse> listar(
            @RequestParam(required = false) SituacaoCotacao situacao,
            @PageableDefault(sort = "criadoEm", direction = Sort.Direction.DESC) Pageable pageable) {
        return Paginas.de(cotacaoService.listarTodas(situacao, pageable), cotacaoMapper::toResumo);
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
}
