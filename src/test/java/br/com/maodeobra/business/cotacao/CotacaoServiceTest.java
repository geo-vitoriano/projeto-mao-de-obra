package br.com.maodeobra.business.cotacao;

import br.com.maodeobra.business.Fixtures;
import br.com.maodeobra.business.evento.CotacaoCanceladaEvento;
import br.com.maodeobra.business.evento.CotacaoCriadaEvento;
import br.com.maodeobra.business.evento.PrazoPropostasEncerradoEvento;
import br.com.maodeobra.entity.Cotacao;
import br.com.maodeobra.entity.Empresa;
import br.com.maodeobra.entity.PesosCriterios;
import br.com.maodeobra.entity.Regiao;
import br.com.maodeobra.entity.Usuario;
import br.com.maodeobra.entity.enums.SituacaoCotacao;
import br.com.maodeobra.entity.enums.SituacaoProposta;
import br.com.maodeobra.entity.enums.TipoImovel;
import br.com.maodeobra.entity.enums.TipoServico;
import br.com.maodeobra.exception.DadosInvalidosException;
import br.com.maodeobra.exception.RecursoNaoEncontradoException;
import br.com.maodeobra.exception.RegraNegocioException;
import br.com.maodeobra.repository.CotacaoRepository;
import br.com.maodeobra.repository.EmpresaRepository;
import br.com.maodeobra.repository.PropostaRepository;
import br.com.maodeobra.repository.RegiaoRepository;
import br.com.maodeobra.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static br.com.maodeobra.business.Fixtures.AGORA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Spec 003: criação, consulta, cancelamento e fim do prazo das cotações. */
class CotacaoServiceTest {

    private final CotacaoRepository cotacaoRepository = mock(CotacaoRepository.class);
    private final UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
    private final RegiaoRepository regiaoRepository = mock(RegiaoRepository.class);
    private final EmpresaRepository empresaRepository = mock(EmpresaRepository.class);
    private final PropostaRepository propostaRepository = mock(PropostaRepository.class);
    private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);

    private final CotacaoService service = new CotacaoService(cotacaoRepository, usuarioRepository, regiaoRepository,
            empresaRepository, propostaRepository, eventos, Fixtures.relogio());

    private final Usuario cliente = Fixtures.cliente(10);
    private final Regiao fortaleza = Fixtures.regiao(1, "Fortaleza");
    private final List<Empresa> empresas = List.of(
            Fixtures.empresa(1, "Alfa", fortaleza), Fixtures.empresa(2, "Beta", fortaleza), Fixtures.empresa(3, "Gama", fortaleza));

    @BeforeEach
    void preparar() {
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(cliente));
        when(regiaoRepository.findById(1L)).thenReturn(Optional.of(fortaleza));
        when(empresaRepository.findByAtivaTrueAndRegioes_Id(1L)).thenReturn(empresas);
        when(cotacaoRepository.save(any())).thenAnswer(chamada -> Fixtures.comId(chamada.<Cotacao>getArgument(0), 100L));
    }

    @Test
    @DisplayName("CA-003-01: cria cotação aberta, prazo de 7 dias, convida as empresas e publica o evento")
    void criaCotacao() {
        Cotacao cotacao = service.criar(10L, novaCotacao(new BigDecimal("80"), null));

        assertThat(cotacao.getSituacao()).isEqualTo(SituacaoCotacao.ABERTA);
        assertThat(cotacao.getPrazoPropostasAte()).isEqualTo(AGORA.plus(Duration.ofDays(7)));
        assertThat(cotacao.getEmpresasConvidadas()).containsExactlyInAnyOrderElementsOf(empresas);
        assertThat(cotacao.getPesos().getPreco()).isEqualTo(50);
        assertThat(cotacao.getMarcasPreferidas()).containsExactly("Tigre");

        ArgumentCaptor<CotacaoCriadaEvento> evento = ArgumentCaptor.forClass(CotacaoCriadaEvento.class);
        verify(eventos).publishEvent(evento.capture());
        assertThat(evento.getValue().cotacaoId()).isEqualTo(100L);
        assertThat(evento.getValue().empresaIds()).containsExactly(1L, 2L, 3L);
        assertThat(evento.getValue().tipo()).isEqualTo("cotacao.criada");
    }

    @Test
    @DisplayName("CA-003-02: região sem empresas ativas")
    void regiaoSemEmpresas() {
        when(empresaRepository.findByAtivaTrueAndRegioes_Id(1L)).thenReturn(List.of());

        assertThatThrownBy(() -> service.criar(10L, novaCotacao(new BigDecimal("80"), null)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("Não há empresas atendendo esta região");
        verify(cotacaoRepository, never()).save(any());
    }

    @Test
    @DisplayName("CA-003-03: área igual a zero")
    void areaZero() {
        assertThatThrownBy(() -> service.criar(10L, novaCotacao(BigDecimal.ZERO, null)))
                .isInstanceOf(DadosInvalidosException.class)
                .hasMessageContaining("área");
    }

    @Test
    @DisplayName("RN-003-03: prazo de propostas fora de 3 a 30 dias")
    void prazoForaDoLimite() {
        assertThatThrownBy(() -> service.criar(10L, novaCotacao(new BigDecimal("80"), 2)))
                .isInstanceOf(DadosInvalidosException.class);
    }

    @Test
    @DisplayName("RN-003-08: no máximo 10 cotações abertas por cliente")
    void limiteDeCotacoesAbertas() {
        when(cotacaoRepository.countByClienteIdAndSituacao(10L, SituacaoCotacao.ABERTA)).thenReturn(10L);

        assertThatThrownBy(() -> service.criar(10L, novaCotacao(new BigDecimal("80"), null)))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    @DisplayName("CA-003-04: cancela cotação aberta e avisa as empresas com proposta")
    void cancela() {
        Cotacao cotacao = cotacaoDoCliente();
        when(propostaRepository.listarIdsEmpresas(50L, SituacaoProposta.ATIVA)).thenReturn(List.of(2L));

        service.cancelar(10L, 50L);

        assertThat(cotacao.getSituacao()).isEqualTo(SituacaoCotacao.CANCELADA);
        assertThat(cotacao.getCanceladaEm()).isEqualTo(AGORA);
        ArgumentCaptor<CotacaoCanceladaEvento> evento = ArgumentCaptor.forClass(CotacaoCanceladaEvento.class);
        verify(eventos).publishEvent(evento.capture());
        assertThat(evento.getValue().empresaIdsComProposta()).containsExactly(2L);
    }

    @Test
    @DisplayName("CA-003-05: cotação concluída não pode ser cancelada")
    void naoCancelaConcluida() {
        cotacaoDoCliente().setSituacao(SituacaoCotacao.CONCLUIDA);

        assertThatThrownBy(() -> service.cancelar(10L, 50L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("Cotação já finalizada");
    }

    @Test
    @DisplayName("CA-003-07: cotação de outro cliente responde como não encontrada")
    void cotacaoDeOutroCliente() {
        when(cotacaoRepository.findDetalhadaByIdAndClienteId(42L, 10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarDoCliente(10L, 42L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    @DisplayName("CA-003-06: fim do prazo expira só as cotações sem proposta")
    void encerraPrazos() {
        Cotacao semPropostas = Fixtures.cotacaoAberta(60, cliente, fortaleza);
        Cotacao comPropostas = Fixtures.cotacaoAberta(61, cliente, fortaleza);
        when(cotacaoRepository.findBySituacaoAndPrazoPropostasAteLessThanEqualAndPrazoEncerradoProcessadoEmIsNull(
                SituacaoCotacao.ABERTA, AGORA)).thenReturn(List.of(semPropostas, comPropostas));
        when(propostaRepository.existsByCotacaoIdAndSituacao(61L, SituacaoProposta.ATIVA)).thenReturn(true);

        int tratadas = service.encerrarPrazosVencidos();

        assertThat(tratadas).isEqualTo(2);
        assertThat(semPropostas.getSituacao()).isEqualTo(SituacaoCotacao.EXPIRADA);
        assertThat(comPropostas.getSituacao()).isEqualTo(SituacaoCotacao.ABERTA);
        assertThat(semPropostas.getPrazoEncerradoProcessadoEm()).isEqualTo(AGORA);
        assertThat(comPropostas.getPrazoEncerradoProcessadoEm()).isEqualTo(AGORA);
        verify(eventos, times(2)).publishEvent(any(PrazoPropostasEncerradoEvento.class));
    }

    @Test
    @DisplayName("CA-005-03: pesos que não somam 100 são rejeitados")
    void pesosInvalidos() {
        cotacaoDoCliente();

        assertThatThrownBy(() -> service.atualizarPesos(10L, 50L, new PesosCriterios(50, 25, 10, 5)))
                .isInstanceOf(DadosInvalidosException.class)
                .hasMessage("A soma dos pesos deve ser 100");
    }

    @Test
    @DisplayName("RF-005-05: o cliente ajusta os pesos")
    void atualizaPesos() {
        Cotacao cotacao = cotacaoDoCliente();

        service.atualizarPesos(10L, 50L, new PesosCriterios(80, 10, 5, 5));

        assertThat(cotacao.getPesos().getPreco()).isEqualTo(80);
    }

    private Cotacao cotacaoDoCliente() {
        Cotacao cotacao = Fixtures.cotacaoAberta(50, cliente, fortaleza, empresas.toArray(Empresa[]::new));
        when(cotacaoRepository.findDetalhadaByIdAndClienteId(50L, 10L)).thenReturn(Optional.of(cotacao));
        return cotacao;
    }

    private static NovaCotacao novaCotacao(BigDecimal area, Integer prazoPropostasDias) {
        return new NovaCotacao(TipoServico.REFORMA, TipoImovel.CASA, 1L, area,
                "Reforma completa da cozinha e de dois banheiros.", prazoPropostasDias,
                Set.of(" Tigre "), null, null, null);
    }
}
