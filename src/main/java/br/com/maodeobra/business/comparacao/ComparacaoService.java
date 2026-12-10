package br.com.maodeobra.business.comparacao;

import br.com.maodeobra.business.evento.PropostaEscolhidaEvento;
import br.com.maodeobra.business.indicacao.CalculadoraIndicacao;
import br.com.maodeobra.business.indicacao.PreferenciasIndicacao;
import br.com.maodeobra.business.indicacao.ResultadoIndicacao;
import br.com.maodeobra.entity.Cotacao;
import br.com.maodeobra.entity.Proposta;
import br.com.maodeobra.entity.enums.SituacaoCotacao;
import br.com.maodeobra.entity.enums.SituacaoProposta;
import br.com.maodeobra.exception.RecursoNaoEncontradoException;
import br.com.maodeobra.exception.RegraNegocioException;
import br.com.maodeobra.repository.CotacaoRepository;
import br.com.maodeobra.repository.PropostaRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Comparação das propostas e escolha da empresa pelo cliente (spec 006).
 * O ranking vem da {@link CalculadoraIndicacao} (spec 005). A escolha é do cliente; o ADMIN também
 * pode concluir a cotação em nome dele (RF-006-08), com as mesmas regras.
 */
@Service
@Transactional(readOnly = true)
public class ComparacaoService {

    private final CotacaoRepository cotacaoRepository;
    private final PropostaRepository propostaRepository;
    private final CalculadoraIndicacao calculadora;
    private final ApplicationEventPublisher eventos;
    private final Clock clock;

    public ComparacaoService(CotacaoRepository cotacaoRepository,
                             PropostaRepository propostaRepository,
                             CalculadoraIndicacao calculadora,
                             ApplicationEventPublisher eventos,
                             Clock clock) {
        this.cotacaoRepository = cotacaoRepository;
        this.propostaRepository = propostaRepository;
        this.calculadora = calculadora;
        this.eventos = eventos;
        this.clock = clock;
    }

    /** Ranking oficial das propostas válidas da cotação do cliente (RF-006-01). */
    public List<ResultadoIndicacao> ranking(Long clienteId, Long cotacaoId) {
        return calcularRanking(buscarCotacao(clienteId, cotacaoId));
    }

    /** RF-006-01 a RF-006-03: ranking com filtros e ordenação de exibição; a posição oficial não muda. */
    public List<ResultadoIndicacao> listarPropostas(Long clienteId, Long cotacaoId, FiltroPropostas filtro) {
        FiltroPropostas f = filtro == null ? FiltroPropostas.semFiltro() : filtro;
        return ranking(clienteId, cotacaoId).stream()
                .filter(filtrar(f))
                .sorted(ordenar(f.ordenarPor()))
                .toList();
    }

    /** RF-006-04: detalhe de uma proposta ativa da cotação. */
    public DetalheProposta detalhar(Long clienteId, Long cotacaoId, Long propostaId) {
        Cotacao cotacao = buscarCotacao(clienteId, cotacaoId);
        Proposta proposta = buscarPropostaAtiva(cotacaoId, propostaId);
        boolean vencida = proposta.isVencida(LocalDate.now(clock));
        ResultadoIndicacao resultado = calcularRanking(cotacao).stream()
                .filter(r -> mesmaProposta(r.proposta(), proposta))
                .findFirst()
                .orElse(null);
        boolean contatosLiberados = cotacao.getPropostaEscolhida() != null
                && mesmaProposta(cotacao.getPropostaEscolhida(), proposta);
        return new DetalheProposta(proposta, resultado, vencida, contatosLiberados);
    }

    /**
     * RF-006-06 e RF-006-07: o cliente escolhe uma proposta válida e a cotação é concluída.
     * Duas escolhas simultâneas são barradas pelo {@code @Version} da cotação (RN-006-04).
     */
    @Transactional
    public EscolhaRealizada escolher(Long clienteId, Long cotacaoId, Long propostaId) {
        return concluir(buscarCotacao(clienteId, cotacaoId), propostaId);
    }

    /** RF-006-08: o ADMIN vê o ranking oficial de qualquer cotação, para sugerir a melhor proposta. */
    public List<ResultadoIndicacao> rankingAdmin(Long cotacaoId) {
        return calcularRanking(buscarCotacao(cotacaoId));
    }

    /**
     * RF-006-08: o ADMIN conclui a cotação em nome do cliente, com as mesmas regras da escolha
     * do cliente (RN-006-02 a RN-006-05): qualquer proposta válida, não só a sugerida.
     */
    @Transactional
    public EscolhaRealizada escolherComoAdmin(Long cotacaoId, Long propostaId) {
        return concluir(buscarCotacao(cotacaoId), propostaId);
    }

    private EscolhaRealizada concluir(Cotacao cotacao, Long propostaId) {
        Long cotacaoId = cotacao.getId();
        if (cotacao.getSituacao() != SituacaoCotacao.ABERTA) {
            throw new RegraNegocioException("Cotação já finalizada");
        }
        Proposta proposta = buscarPropostaAtiva(cotacaoId, propostaId);
        if (proposta.isVencida(LocalDate.now(clock))) {
            throw new RegraNegocioException("Proposta vencida");
        }

        int posicao = calcularRanking(cotacao).stream()
                .filter(r -> mesmaProposta(r.proposta(), proposta))
                .mapToInt(ResultadoIndicacao::posicao)
                .findFirst()
                .orElseThrow(() -> new RegraNegocioException("Proposta indisponível para escolha"));

        Instant agora = clock.instant();
        cotacao.setPropostaEscolhida(proposta);
        cotacao.setPosicaoRankingEscolhida(posicao);
        cotacao.setEscolhidaEm(agora);
        cotacao.setSituacao(SituacaoCotacao.CONCLUIDA);

        eventos.publishEvent(new PropostaEscolhidaEvento(
                agora, cotacaoId, proposta.getId(), proposta.getEmpresa().getId(), posicao));
        return new EscolhaRealizada(cotacao, proposta, posicao);
    }

    private Cotacao buscarCotacao(Long clienteId, Long cotacaoId) {
        return cotacaoRepository.findDetalhadaByIdAndClienteId(cotacaoId, clienteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cotação não encontrada"));
    }

    private Cotacao buscarCotacao(Long cotacaoId) {
        return cotacaoRepository.findDetalhadaById(cotacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cotação não encontrada"));
    }

    private Proposta buscarPropostaAtiva(Long cotacaoId, Long propostaId) {
        Proposta proposta = propostaRepository.findByIdAndCotacaoId(propostaId, cotacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Proposta não encontrada"));
        if (proposta.getSituacao() != SituacaoProposta.ATIVA) {
            throw new RegraNegocioException("Proposta indisponível para escolha");
        }
        return proposta;
    }

    private List<ResultadoIndicacao> calcularRanking(Cotacao cotacao) {
        List<Proposta> ativas = propostaRepository.findByCotacaoIdAndSituacao(cotacao.getId(), SituacaoProposta.ATIVA);
        return calculadora.calcular(ativas, PreferenciasIndicacao.de(cotacao), LocalDate.now(clock));
    }

    /** Compara pelo id; sem id (antes de gravar), pela própria instância. */
    private static boolean mesmaProposta(Proposta a, Proposta b) {
        return a == b || (a.getId() != null && Objects.equals(a.getId(), b.getId()));
    }

    private static Predicate<ResultadoIndicacao> filtrar(FiltroPropostas f) {
        String marca = f.marca() == null ? null : f.marca().trim().toLowerCase(Locale.ROOT);
        return r -> {
            Proposta p = r.proposta();
            if (f.precoMaximo() != null && p.getPrecoTotal().compareTo(f.precoMaximo()) > 0) {
                return false;
            }
            if (f.prazoMaximo() != null && p.getPrazoConclusaoDias() > f.prazoMaximo()) {
                return false;
            }
            return marca == null || marca.isEmpty() || p.getMarcas().stream()
                    .anyMatch(m -> m.trim().toLowerCase(Locale.ROOT).equals(marca));
        };
    }

    private static Comparator<ResultadoIndicacao> ordenar(OrdenacaoPropostas ordenacao) {
        Comparator<ResultadoIndicacao> porPosicao = Comparator.comparingInt(ResultadoIndicacao::posicao);
        if (ordenacao == null) {
            return porPosicao;
        }
        return switch (ordenacao) {
            case RANKING -> porPosicao;
            case PRECO -> Comparator.<ResultadoIndicacao, java.math.BigDecimal>comparing(r -> r.proposta().getPrecoTotal())
                    .thenComparing(porPosicao);
            case PRAZO -> Comparator.<ResultadoIndicacao>comparingInt(r -> r.proposta().getPrazoConclusaoDias())
                    .thenComparing(porPosicao);
        };
    }
}
