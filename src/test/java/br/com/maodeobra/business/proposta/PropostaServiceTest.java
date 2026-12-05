package br.com.maodeobra.business.proposta;

import br.com.maodeobra.business.Fixtures;
import br.com.maodeobra.business.evento.PropostaRegistradaEvento;
import br.com.maodeobra.entity.Cotacao;
import br.com.maodeobra.entity.Empresa;
import br.com.maodeobra.entity.Proposta;
import br.com.maodeobra.entity.Regiao;
import br.com.maodeobra.entity.enums.SituacaoCotacao;
import br.com.maodeobra.entity.enums.SituacaoProposta;
import br.com.maodeobra.entity.enums.TipoPagamento;
import br.com.maodeobra.exception.DadosInvalidosException;
import br.com.maodeobra.exception.RegraNegocioException;
import br.com.maodeobra.repository.CotacaoRepository;
import br.com.maodeobra.repository.EmpresaRepository;
import br.com.maodeobra.repository.PropostaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

import static br.com.maodeobra.business.Fixtures.AGORA;
import static br.com.maodeobra.business.Fixtures.HOJE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Spec 004: registro, substituição e retirada de propostas. */
class PropostaServiceTest {

    private final PropostaRepository propostaRepository = mock(PropostaRepository.class);
    private final CotacaoRepository cotacaoRepository = mock(CotacaoRepository.class);
    private final EmpresaRepository empresaRepository = mock(EmpresaRepository.class);
    private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
    private final PropostaService service = new PropostaService(
            propostaRepository, cotacaoRepository, empresaRepository, eventos, Fixtures.relogio());

    private final Regiao fortaleza = Fixtures.regiao(1, "Fortaleza");
    private final Empresa alfa = Fixtures.empresa(1, "Alfa", fortaleza);
    private final Empresa beta = Fixtures.empresa(2, "Beta", fortaleza);
    private final Empresa forasteira = Fixtures.empresa(3, "Forasteira", fortaleza);
    private Cotacao cotacao;

    @BeforeEach
    void preparar() {
        cotacao = Fixtures.cotacaoAberta(50, Fixtures.cliente(10), fortaleza, alfa, beta);
        when(cotacaoRepository.findById(50L)).thenReturn(Optional.of(cotacao));
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(alfa));
        when(empresaRepository.findById(2L)).thenReturn(Optional.of(beta));
        when(empresaRepository.findById(3L)).thenReturn(Optional.of(forasteira));
        when(propostaRepository.save(any())).thenAnswer(chamada -> Fixtures.comId(chamada.<Proposta>getArgument(0), 500L));
    }

    @Test
    @DisplayName("CA-004-01: registra proposta com preço total = material + mão de obra")
    void registraProposta() {
        Proposta proposta = service.registrar(50L, dados(1L));

        assertThat(proposta.getPrecoTotal()).isEqualByComparingTo("35000.00");
        assertThat(proposta.getSituacao()).isEqualTo(SituacaoProposta.ATIVA);
        assertThat(proposta.getCotacao()).isSameAs(cotacao);
        assertThat(cotacao.getPropostas()).contains(proposta);
        assertThat(proposta.getPagamento().getNumeroParcelas()).isEqualTo(10);
    }

    @Test
    @DisplayName("RF-004-04: só a primeira proposta da cotação avisa o cliente")
    void eventoSoNaPrimeira() {
        service.registrar(50L, dados(1L));

        ArgumentCaptor<PropostaRegistradaEvento> evento = ArgumentCaptor.forClass(PropostaRegistradaEvento.class);
        verify(eventos).publishEvent(evento.capture());
        assertThat(evento.getValue().clienteId()).isEqualTo(10L);

        when(propostaRepository.existsByCotacaoId(50L)).thenReturn(true);
        org.mockito.Mockito.clearInvocations(eventos);
        service.registrar(50L, dados(2L));
        verify(eventos, never()).publishEvent(any());
    }

    @Test
    @DisplayName("CA-004-02: empresa que não participa da cotação")
    void empresaNaoConvidada() {
        assertThatThrownBy(() -> service.registrar(50L, dados(3L)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("Empresa não participa desta cotação");
    }

    @Test
    @DisplayName("CA-004-03: nova proposta da mesma empresa substitui a anterior")
    void substituiPropostaAnterior() {
        Proposta anterior = Fixtures.proposta(400, cotacao, alfa, "1000.00", "1000.00", 30, Fixtures.aVista(), "Tigre");
        when(propostaRepository.findByCotacaoIdAndEmpresaIdAndSituacao(50L, 1L, SituacaoProposta.ATIVA))
                .thenReturn(Optional.of(anterior));

        Proposta nova = service.registrar(50L, dados(1L));

        assertThat(anterior.getSituacao()).isEqualTo(SituacaoProposta.SUBSTITUIDA);
        assertThat(nova.getSituacao()).isEqualTo(SituacaoProposta.ATIVA);
        verify(propostaRepository).saveAndFlush(anterior);
    }

    @Test
    @DisplayName("CA-004-04: prazo de propostas encerrado")
    void prazoEncerrado() {
        cotacao.setPrazoPropostasAte(AGORA.minus(Duration.ofMinutes(1)));

        assertThatThrownBy(() -> service.registrar(50L, dados(1L)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("Prazo de propostas encerrado");
    }

    @Test
    @DisplayName("CA-004-05: parcelado com 1 parcela é inválido")
    void parceladoComUmaParcela() {
        DadosProposta dados = new DadosProposta(1L, new BigDecimal("20000.00"), new BigDecimal("15000.00"), 45,
                TipoPagamento.PARCELADO, null, 1, false, Set.of("Tigre"), HOJE.plusDays(30), null);

        assertThatThrownBy(() -> service.registrar(50L, dados))
                .isInstanceOf(DadosInvalidosException.class)
                .hasMessageContaining("2 a 60 parcelas");
    }

    @Test
    @DisplayName("À vista sem entrada e parcelas informadas assume 100% e 1 parcela")
    void aVistaComPadroes() {
        DadosProposta dados = new DadosProposta(1L, new BigDecimal("20000"), new BigDecimal("15000"), 45,
                TipoPagamento.A_VISTA, null, null, null, Set.of("Tigre"), HOJE.plusDays(30), null);

        Proposta proposta = service.registrar(50L, dados);

        assertThat(proposta.getPagamento().getPercentualEntrada()).isEqualTo(100);
        assertThat(proposta.getPagamento().getNumeroParcelas()).isEqualTo(1);
        assertThat(proposta.getPrecoMaterial()).isEqualByComparingTo("20000.00");
        assertThat(proposta.getPrecoMaterial().scale()).isEqualTo(2);
    }

    @Test
    @DisplayName("RN-004-04, RN-004-07 e RN-004-08: valores, marcas e validade")
    void validacoes() {
        assertThatThrownBy(() -> service.registrar(50L, dadosCom(new BigDecimal("100.123"), Set.of("Tigre"), HOJE.plusDays(30))))
                .isInstanceOf(DadosInvalidosException.class);
        assertThatThrownBy(() -> service.registrar(50L, dadosCom(new BigDecimal("100"), Set.of(" "), HOJE.plusDays(30))))
                .isInstanceOf(DadosInvalidosException.class)
                .hasMessage("Informe pelo menos uma marca de material");
        assertThatThrownBy(() -> service.registrar(50L, dadosCom(new BigDecimal("100"), Set.of("Tigre"), HOJE.plusDays(6))))
                .isInstanceOf(DadosInvalidosException.class)
                .hasMessage("A proposta deve valer por pelo menos 7 dias");
    }

    @Test
    @DisplayName("RF-004-03: retira proposta de cotação aberta; cotação concluída não aceita alteração")
    void retirada() {
        Proposta proposta = Fixtures.proposta(400, cotacao, alfa, "1000.00", "1000.00", 30, Fixtures.aVista(), "Tigre");
        when(propostaRepository.findComDetalhesById(400L)).thenReturn(Optional.of(proposta));

        service.retirar(400L);
        assertThat(proposta.getSituacao()).isEqualTo(SituacaoProposta.RETIRADA);

        proposta.setSituacao(SituacaoProposta.ATIVA);
        cotacao.setSituacao(SituacaoCotacao.CONCLUIDA);
        assertThatThrownBy(() -> service.retirar(400L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("Cotação já finalizada");
    }

    private static DadosProposta dados(Long empresaId) {
        return new DadosProposta(empresaId, new BigDecimal("20000.00"), new BigDecimal("15000.00"), 45,
                TipoPagamento.ENTRADA_MAIS_PARCELAS, 20, 10, false, Set.of("Tigre", "Portobello"),
                HOJE.plusDays(30), "Inclui descarte de entulho.");
    }

    private static DadosProposta dadosCom(BigDecimal material, Set<String> marcas, LocalDate validade) {
        return new DadosProposta(1L, material, new BigDecimal("15000.00"), 45,
                TipoPagamento.A_VISTA, 100, 1, false, marcas, validade, null);
    }
}
