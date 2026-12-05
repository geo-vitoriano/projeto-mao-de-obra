package br.com.maodeobra.mapper;

import br.com.maodeobra.business.comparacao.DetalheProposta;
import br.com.maodeobra.business.comparacao.EscolhaRealizada;
import br.com.maodeobra.business.comparacao.FiltroPropostas;
import br.com.maodeobra.business.indicacao.Criterio;
import br.com.maodeobra.business.indicacao.ResultadoIndicacao;
import br.com.maodeobra.dto.comparacao.DetalhePropostaResponse;
import br.com.maodeobra.dto.comparacao.EscolhaResponse;
import br.com.maodeobra.dto.comparacao.FiltroPropostasRequest;
import br.com.maodeobra.dto.comparacao.PropostaRankingResponse;
import br.com.maodeobra.dto.comparacao.ValoresCriteriosResponse;
import br.com.maodeobra.entity.Proposta;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Ranking, detalhe e escolha de propostas (specs 005 e 006).
 * Aqui se aplica a RN-006-06: os contatos da empresa só saem para a proposta escolhida.
 */
@Component
public class ComparacaoMapper {

    private final EmpresaMapper empresaMapper;
    private final PropostaMapper propostaMapper;

    public ComparacaoMapper(EmpresaMapper empresaMapper, PropostaMapper propostaMapper) {
        this.empresaMapper = empresaMapper;
        this.propostaMapper = propostaMapper;
    }

    public FiltroPropostas toFiltro(FiltroPropostasRequest request) {
        return request == null
                ? FiltroPropostas.semFiltro()
                : new FiltroPropostas(request.precoMax(), request.prazoMax(), request.marca(), request.ordenarPor());
    }

    public PropostaRankingResponse toRankingResponse(ResultadoIndicacao resultado) {
        Proposta p = resultado.proposta();
        return new PropostaRankingResponse(
                p.getId(),
                empresaMapper.toResumo(p.getEmpresa()),
                resultado.posicao(),
                resultado.recomendada(),
                resultado.notaFinal(),
                valores(resultado.notas()),
                valores(resultado.pesosEfetivos()),
                p.getPrecoMaterial(),
                p.getPrecoMaoDeObra(),
                p.getPrecoTotal(),
                p.getPrazoConclusaoDias(),
                propostaMapper.toPagamentoDto(p.getPagamento()),
                p.getMarcas(),
                p.getValidadeAte());
    }

    public DetalhePropostaResponse toDetalheResponse(DetalheProposta detalhe) {
        Proposta p = detalhe.proposta();
        ResultadoIndicacao r = detalhe.resultado();
        return new DetalhePropostaResponse(
                p.getId(),
                empresaMapper.toResumo(p.getEmpresa()),
                detalhe.contatosLiberados() ? empresaMapper.toContato(p.getEmpresa()) : null,
                p.getPrecoMaterial(),
                p.getPrecoMaoDeObra(),
                p.getPrecoTotal(),
                p.getPrazoConclusaoDias(),
                propostaMapper.toPagamentoDto(p.getPagamento()),
                p.getMarcas(),
                p.getValidadeAte(),
                detalhe.vencida(),
                p.getObservacoes(),
                r == null ? null : r.posicao(),
                r != null && r.recomendada(),
                r == null ? null : r.notaFinal(),
                r == null ? null : valores(r.notas()));
    }

    public EscolhaResponse toEscolhaResponse(EscolhaRealizada escolha) {
        Proposta p = escolha.proposta();
        return new EscolhaResponse(
                escolha.cotacao().getId(),
                escolha.cotacao().getSituacao(),
                p.getId(),
                escolha.posicaoRanking(),
                p.getPrecoTotal(),
                p.getPrazoConclusaoDias(),
                escolha.cotacao().getEscolhidaEm(),
                empresaMapper.toResumo(p.getEmpresa()),
                empresaMapper.toContato(p.getEmpresa()));
    }

    private static ValoresCriteriosResponse valores(Map<Criterio, BigDecimal> valores) {
        return new ValoresCriteriosResponse(
                valores.get(Criterio.PRECO),
                valores.get(Criterio.PRAZO),
                valores.get(Criterio.PAGAMENTO),
                valores.get(Criterio.MARCA));
    }
}
