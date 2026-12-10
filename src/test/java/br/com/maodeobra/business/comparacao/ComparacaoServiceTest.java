package br.com.maodeobra.business.comparacao;

import br.com.maodeobra.business.Fixtures;
import br.com.maodeobra.business.Fixtures.Cenario;
import br.com.maodeobra.business.evento.PropostaEscolhidaEvento;
import br.com.maodeobra.business.indicacao.CalculadoraIndicacao;
import br.com.maodeobra.business.indicacao.ResultadoIndicacao;
import br.com.maodeobra.entity.enums.SituacaoCotacao;
import br.com.maodeobra.entity.enums.SituacaoProposta;
import br.com.maodeobra.exception.RecursoNaoEncontradoException;
import br.com.maodeobra.exception.RegraNegocioException;
import br.com.maodeobra.repository.CotacaoRepository;
import br.com.maodeobra.repository.PropostaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static br.com.maodeobra.business.Fixtures.AGORA;
import static br.com.maodeobra.business.Fixtures.HOJE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Spec 006: comparação e escolha, com o cenário Alfa, Beta e Gama da spec 005. */
class ComparacaoServiceTest {

    private final CotacaoRepository cotacaoRepository = mock(CotacaoRepository.class);
    private final PropostaRepository propostaRepository = mock(PropostaRepository.class);
    private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
    private final ComparacaoService service = new ComparacaoService(
            cotacaoRepository, propostaRepository, new CalculadoraIndicacao(), eventos, Fixtures.relogio());

    private Cenario c;

    @BeforeEach
    void preparar() {
        c = Cenario.criar();
        when(cotacaoRepository.findDetalhadaByIdAndClienteId(50L, 10L)).thenReturn(Optional.of(c.cotacao()));
        when(propostaRepository.findByCotacaoIdAndSituacao(50L, SituacaoProposta.ATIVA))
                .thenReturn(List.of(c.alfa(), c.beta(), c.gama()));
        when(propostaRepository.findByIdAndCotacaoId(31L, 50L)).thenReturn(Optional.of(c.alfa()));
        when(propostaRepository.findByIdAndCotacaoId(32L, 50L)).thenReturn(Optional.of(c.beta()));
        when(propostaRepository.findByIdAndCotacaoId(33L, 50L)).thenReturn(Optional.of(c.gama()));
    }

    @Test
    @DisplayName("CA-006-01: lista na ordem do ranking")
    void listaNaOrdemDoRanking() {
        assertThat(nomes(service.listarPropostas(10L, 50L, null))).containsExactly("Alfa", "Gama", "Beta");
    }

    @Test
    @DisplayName("CA-006-02: reordenar por preço não muda a posição no ranking")
    void reordenaPorPreco() {
        List<ResultadoIndicacao> lista = service.listarPropostas(10L, 50L,
                new FiltroPropostas(null, null, null, OrdenacaoPropostas.PRECO));

        assertThat(nomes(lista)).containsExactly("Beta", "Alfa", "Gama");
        assertThat(lista).extracting(ResultadoIndicacao::posicao).containsExactly(3, 1, 2);
    }

    @Test
    @DisplayName("RF-006-03: filtros por preço máximo e por marca")
    void filtros() {
        assertThat(nomes(service.listarPropostas(10L, 50L,
                new FiltroPropostas(new BigDecimal("35000"), null, null, null)))).containsExactly("Alfa", "Beta");
        assertThat(nomes(service.listarPropostas(10L, 50L,
                new FiltroPropostas(null, null, " DECA ", null)))).containsExactly("Gama", "Beta");
    }

    @Test
    @DisplayName("CA-006-03: escolher a Beta (3º lugar) conclui a cotação e libera os contatos")
    void escolhe() {
        assertThat(service.detalhar(10L, 50L, 32L).contatosLiberados()).isFalse();

        EscolhaRealizada escolha = service.escolher(10L, 50L, 32L);

        assertThat(escolha.posicaoRanking()).isEqualTo(3);
        assertThat(c.cotacao().getSituacao()).isEqualTo(SituacaoCotacao.CONCLUIDA);
        assertThat(c.cotacao().getPropostaEscolhida()).isSameAs(c.beta());
        assertThat(c.cotacao().getPosicaoRankingEscolhida()).isEqualTo(3);
        assertThat(c.cotacao().getEscolhidaEm()).isEqualTo(AGORA);
        assertThat(escolha.proposta().getEmpresa().getTelefone()).isNotBlank();
        assertThat(service.detalhar(10L, 50L, 32L).contatosLiberados()).isTrue();

        ArgumentCaptor<PropostaEscolhidaEvento> evento = ArgumentCaptor.forClass(PropostaEscolhidaEvento.class);
        verify(eventos).publishEvent(evento.capture());
        assertThat(evento.getValue().empresaId()).isEqualTo(2L);
        assertThat(evento.getValue().posicaoRanking()).isEqualTo(3);
    }

    @Test
    @DisplayName("CA-006-04: cotação concluída não aceita nova escolha")
    void cotacaoConcluida() {
        c.cotacao().setSituacao(SituacaoCotacao.CONCLUIDA);

        assertThatThrownBy(() -> service.escolher(10L, 50L, 31L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("Cotação já finalizada");
        verify(eventos, never()).publishEvent(any());
    }

    @Test
    @DisplayName("CA-006-05: proposta vencida não pode ser escolhida")
    void propostaVencida() {
        c.gama().setValidadeAte(HOJE.minusDays(1));

        assertThatThrownBy(() -> service.escolher(10L, 50L, 33L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("Proposta vencida");
        assertThat(service.detalhar(10L, 50L, 33L).vencida()).isTrue();
        assertThat(service.detalhar(10L, 50L, 33L).resultado()).isNull();
    }

    @Test
    @DisplayName("RN-006-03: proposta retirada não pode ser escolhida")
    void propostaRetirada() {
        c.alfa().setSituacao(SituacaoProposta.RETIRADA);

        assertThatThrownBy(() -> service.escolher(10L, 50L, 31L))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    @DisplayName("RN-006-01: só o dono da cotação vê as propostas")
    void cotacaoDeOutroCliente() {
        assertThatThrownBy(() -> service.listarPropostas(99L, 50L, null))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    @DisplayName("RF-006-08: o admin vê o ranking de qualquer cotação, sem ser o dono")
    void adminVeRanking() {
        when(cotacaoRepository.findDetalhadaById(50L)).thenReturn(Optional.of(c.cotacao()));

        List<ResultadoIndicacao> ranking = service.rankingAdmin(50L);

        assertThat(nomes(ranking)).containsExactly("Alfa", "Gama", "Beta");
        assertThat(ranking.getFirst().recomendada()).isTrue();
    }

    @Test
    @DisplayName("RF-006-08: o admin conclui com qualquer proposta válida, com as regras do cliente")
    void adminConclui() {
        when(cotacaoRepository.findDetalhadaById(50L)).thenReturn(Optional.of(c.cotacao()));

        EscolhaRealizada escolha = service.escolherComoAdmin(50L, 33L);

        assertThat(escolha.posicaoRanking()).isEqualTo(2);
        assertThat(c.cotacao().getSituacao()).isEqualTo(SituacaoCotacao.CONCLUIDA);
        assertThat(c.cotacao().getPropostaEscolhida()).isSameAs(c.gama());
        assertThat(c.cotacao().getPosicaoRankingEscolhida()).isEqualTo(2);
        assertThat(c.cotacao().getEscolhidaEm()).isEqualTo(AGORA);
        verify(eventos).publishEvent(any(PropostaEscolhidaEvento.class));

        assertThatThrownBy(() -> service.escolherComoAdmin(50L, 31L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("Cotação já finalizada");
    }

    @Test
    @DisplayName("RF-006-08: o admin não conclui com proposta vencida ou retirada")
    void adminRespeitaRegras() {
        when(cotacaoRepository.findDetalhadaById(50L)).thenReturn(Optional.of(c.cotacao()));
        c.gama().setValidadeAte(HOJE.minusDays(1));
        c.alfa().setSituacao(SituacaoProposta.RETIRADA);

        assertThatThrownBy(() -> service.escolherComoAdmin(50L, 33L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("Proposta vencida");
        assertThatThrownBy(() -> service.escolherComoAdmin(50L, 31L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("Proposta indisponível para escolha");
        assertThat(c.cotacao().getSituacao()).isEqualTo(SituacaoCotacao.ABERTA);
        verify(eventos, never()).publishEvent(any());
    }

    @Test
    @DisplayName("RF-006-08: cotação inexistente responde não encontrada")
    void adminCotacaoInexistente() {
        when(cotacaoRepository.findDetalhadaById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.rankingAdmin(99L)).isInstanceOf(RecursoNaoEncontradoException.class);
    }

    private static List<String> nomes(List<ResultadoIndicacao> lista) {
        return lista.stream().map(r -> r.proposta().getEmpresa().getNomeFantasia()).toList();
    }
}
