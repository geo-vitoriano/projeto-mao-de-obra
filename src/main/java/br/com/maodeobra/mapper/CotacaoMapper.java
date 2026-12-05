package br.com.maodeobra.mapper;

import br.com.maodeobra.business.cotacao.NovaCotacao;
import br.com.maodeobra.dto.comum.PesosDto;
import br.com.maodeobra.dto.cotacao.CotacaoRequest;
import br.com.maodeobra.dto.cotacao.CotacaoResponse;
import br.com.maodeobra.dto.cotacao.CotacaoResumoResponse;
import br.com.maodeobra.dto.cotacao.PreferenciasDto;
import br.com.maodeobra.entity.Cotacao;
import br.com.maodeobra.entity.PesosCriterios;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Set;

/** Cotações (spec 003) e pesos da indicação (spec 005). */
@Component
public class CotacaoMapper {

    private final RegiaoMapper regiaoMapper;
    private final Clock clock;

    public CotacaoMapper(RegiaoMapper regiaoMapper, Clock clock) {
        this.regiaoMapper = regiaoMapper;
        this.clock = clock;
    }

    public NovaCotacao toNovaCotacao(CotacaoRequest request) {
        PreferenciasDto preferencias = request.preferencias();
        return new NovaCotacao(
                request.tipoServico(),
                request.tipoImovel(),
                request.regiaoId(),
                request.areaM2(),
                request.descricao(),
                request.prazoPropostasDias(),
                preferencias == null ? Set.of() : preferencias.marcas(),
                preferencias == null ? null : preferencias.prazoMaximoObraDias(),
                preferencias == null ? null : preferencias.formaPagamento(),
                toPesos(request.pesos()));
    }

    public CotacaoResumoResponse toResumo(Cotacao cotacao) {
        return new CotacaoResumoResponse(
                cotacao.getId(),
                cotacao.getTipoServico(),
                cotacao.getTipoImovel(),
                regiaoMapper.toResponse(cotacao.getRegiao()),
                cotacao.getSituacao(),
                cotacao.getPrazoPropostasAte(),
                cotacao.getCriadoEm());
    }

    /** A cotação deve vir com região e marcas preferidas carregadas. */
    public CotacaoResponse toResponse(Cotacao cotacao) {
        return new CotacaoResponse(
                cotacao.getId(),
                cotacao.getTipoServico(),
                cotacao.getTipoImovel(),
                regiaoMapper.toResponse(cotacao.getRegiao()),
                cotacao.getAreaM2(),
                cotacao.getDescricao(),
                cotacao.getSituacao(),
                cotacao.getPrazoPropostasAte(),
                cotacao.isPrazoPropostasEncerrado(clock.instant()),
                new PreferenciasDto(
                        Set.copyOf(cotacao.getMarcasPreferidas()),
                        cotacao.getPrazoMaximoObraDias(),
                        cotacao.getFormaPagamentoPreferida()),
                toPesosDto(cotacao.getPesos()),
                cotacao.getPropostaEscolhida() == null ? null : cotacao.getPropostaEscolhida().getId(),
                cotacao.getPosicaoRankingEscolhida(),
                cotacao.getEscolhidaEm(),
                cotacao.getCanceladaEm(),
                cotacao.getCriadoEm());
    }

    /** Nulo continua nulo: a camada business aplica os pesos padrão. */
    public PesosCriterios toPesos(PesosDto dto) {
        return dto == null ? null : new PesosCriterios(dto.preco(), dto.prazo(), dto.pagamento(), dto.marca());
    }

    public PesosDto toPesosDto(PesosCriterios pesos) {
        return new PesosDto(pesos.getPreco(), pesos.getPrazo(), pesos.getPagamento(), pesos.getMarca());
    }
}
