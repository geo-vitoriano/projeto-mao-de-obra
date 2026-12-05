package br.com.maodeobra.mapper;

import br.com.maodeobra.business.proposta.DadosProposta;
import br.com.maodeobra.dto.proposta.PagamentoDto;
import br.com.maodeobra.dto.proposta.PropostaAdminResponse;
import br.com.maodeobra.dto.proposta.PropostaRequest;
import br.com.maodeobra.entity.FormaPagamento;
import br.com.maodeobra.entity.Proposta;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

/** Propostas (spec 004). */
@Component
public class PropostaMapper {

    private final EmpresaMapper empresaMapper;
    private final Clock clock;

    public PropostaMapper(EmpresaMapper empresaMapper, Clock clock) {
        this.empresaMapper = empresaMapper;
        this.clock = clock;
    }

    public DadosProposta toDados(PropostaRequest request) {
        PagamentoDto pagamento = request.pagamento();
        return new DadosProposta(
                request.empresaId(),
                request.precoMaterial(),
                request.precoMaoDeObra(),
                request.prazoConclusaoDias(),
                pagamento == null ? null : pagamento.tipo(),
                pagamento == null ? null : pagamento.percentualEntrada(),
                pagamento == null ? null : pagamento.numeroParcelas(),
                pagamento == null ? null : pagamento.comJuros(),
                request.marcas(),
                request.validadeAte(),
                request.observacoes());
    }

    /** A proposta deve vir com empresa e marcas carregadas. */
    public PropostaAdminResponse toAdminResponse(Proposta proposta) {
        return new PropostaAdminResponse(
                proposta.getId(),
                proposta.getCotacao().getId(),
                empresaMapper.toResumo(proposta.getEmpresa()),
                proposta.getPrecoMaterial(),
                proposta.getPrecoMaoDeObra(),
                proposta.getPrecoTotal(),
                proposta.getPrazoConclusaoDias(),
                toPagamentoDto(proposta.getPagamento()),
                proposta.getMarcas(),
                proposta.getValidadeAte(),
                proposta.isVencida(LocalDate.now(clock)),
                proposta.getObservacoes(),
                proposta.getSituacao(),
                proposta.getCriadoEm());
    }

    public PagamentoDto toPagamentoDto(FormaPagamento pagamento) {
        return new PagamentoDto(
                pagamento.getTipo(),
                pagamento.getPercentualEntrada(),
                pagamento.getNumeroParcelas(),
                pagamento.isComJuros());
    }
}
