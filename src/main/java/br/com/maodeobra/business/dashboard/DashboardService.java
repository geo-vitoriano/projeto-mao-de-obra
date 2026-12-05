package br.com.maodeobra.business.dashboard;

import br.com.maodeobra.business.comparacao.ComparacaoService;
import br.com.maodeobra.business.indicacao.ResultadoIndicacao;
import br.com.maodeobra.entity.Proposta;
import br.com.maodeobra.entity.enums.SituacaoCotacao;
import br.com.maodeobra.entity.enums.SituacaoProposta;
import br.com.maodeobra.exception.DadosInvalidosException;
import br.com.maodeobra.repository.CotacaoRepository;
import br.com.maodeobra.repository.PropostaRepository;
import br.com.maodeobra.repository.projecao.ContagemPropostas;
import br.com.maodeobra.repository.projecao.ResumoCotacao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Dashboards de apoio à decisão (spec 007).
 * <p>
 * O dashboard administrativo é calculado na hora. Quando o worker existir (spec 008),
 * ele pode guardar este resultado a cada hora (RF-007-11) sem mudar o formato.
 */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    private final ComparacaoService comparacaoService;
    private final CotacaoRepository cotacaoRepository;
    private final PropostaRepository propostaRepository;
    private final Clock clock;

    public DashboardService(ComparacaoService comparacaoService,
                            CotacaoRepository cotacaoRepository,
                            PropostaRepository propostaRepository,
                            Clock clock) {
        this.comparacaoService = comparacaoService;
        this.cotacaoRepository = cotacaoRepository;
        this.propostaRepository = propostaRepository;
        this.clock = clock;
    }

    /** RF-007-01 a RF-007-06: indicadores e séries dos gráficos de uma cotação do cliente. */
    public DashboardCotacao dashboardCotacao(Long clienteId, Long cotacaoId) {
        List<ResultadoIndicacao> ranking = comparacaoService.ranking(clienteId, cotacaoId);
        if (ranking.size() < DashboardCotacao.MINIMO_PROPOSTAS) {
            return DashboardCotacao.indisponivel(ranking.size());
        }

        List<BigDecimal> precos = ranking.stream().map(r -> r.proposta().getPrecoTotal()).toList();
        BigDecimal menor = precos.stream().min(Comparator.naturalOrder()).orElseThrow();
        BigDecimal maior = precos.stream().max(Comparator.naturalOrder()).orElseThrow();
        BigDecimal media = precos.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(precos.size()), 2, RoundingMode.HALF_UP);
        BigDecimal economia = media.subtract(menor);
        BigDecimal economiaPercentual = economia.multiply(CEM).divide(media, 1, RoundingMode.HALF_UP);

        int menorPrazo = ranking.stream().mapToInt(r -> r.proposta().getPrazoConclusaoDias()).min().orElseThrow();
        int maiorPrazo = ranking.stream().mapToInt(r -> r.proposta().getPrazoConclusaoDias()).max().orElseThrow();

        DashboardCotacao.Indicadores indicadores = new DashboardCotacao.Indicadores(
                menor, media, maior, menorPrazo, maiorPrazo, economia, economiaPercentual);
        List<DashboardCotacao.ItemProposta> itens = ranking.stream().map(DashboardService::item).toList();
        return new DashboardCotacao(true, null, ranking.size(), indicadores, itens);
    }

    /**
     * RF-007-07 a RF-007-10: indicadores das cotações criadas no período [de, ate).
     *
     * @param regiaoId nulo considera todas as regiões
     */
    public DashboardAdmin dashboardAdmin(Instant de, Instant ate, Long regiaoId) {
        if (de == null || ate == null || !de.isBefore(ate)) {
            throw new DadosInvalidosException("Informe um período válido: a data inicial deve ser anterior à final");
        }
        List<ResumoCotacao> cotacoes = cotacaoRepository.resumir(de, ate, regiaoId);
        Map<Long, Long> propostasPorCotacao = propostaRepository
                .contarPorCotacao(SituacaoProposta.ATIVA, de, ate).stream()
                .collect(Collectors.toMap(ContagemPropostas::cotacaoId, ContagemPropostas::quantidade));

        Map<SituacaoCotacao, Long> porSituacao = contarPorSituacao(cotacoes);
        long concluidas = porSituacao.get(SituacaoCotacao.CONCLUIDA);
        long finalizadas = concluidas + porSituacao.get(SituacaoCotacao.CANCELADA) + porSituacao.get(SituacaoCotacao.EXPIRADA);

        return new DashboardAdmin(
                de,
                ate,
                clock.instant(),
                cotacoes.size(),
                porSituacao,
                porMes(cotacoes),
                media(cotacoes.stream().mapToLong(c -> propostasPorCotacao.getOrDefault(c.cotacaoId(), 0L)).sum(),
                        cotacoes.size(), 1),
                porRegiao(cotacoes, propostasPorCotacao),
                finalizadas == 0 ? null : media(concluidas * 100, finalizadas, 1),
                posicaoMedia(cotacoes));
    }

    private static DashboardCotacao.ItemProposta item(ResultadoIndicacao r) {
        Proposta p = r.proposta();
        return new DashboardCotacao.ItemProposta(
                p.getId(), p.getEmpresa().getNomeFantasia(), r.posicao(), r.recomendada(),
                p.getPrecoMaterial(), p.getPrecoMaoDeObra(), p.getPrecoTotal(), p.getPrazoConclusaoDias(), r.notaFinal());
    }

    private static Map<SituacaoCotacao, Long> contarPorSituacao(List<ResumoCotacao> cotacoes) {
        Map<SituacaoCotacao, Long> contagem = new EnumMap<>(SituacaoCotacao.class);
        for (SituacaoCotacao situacao : SituacaoCotacao.values()) {
            contagem.put(situacao, 0L);
        }
        cotacoes.forEach(c -> contagem.merge(c.situacao(), 1L, Long::sum));
        return contagem;
    }

    private List<DashboardAdmin.CotacoesNoMes> porMes(List<ResumoCotacao> cotacoes) {
        Map<YearMonth, List<ResumoCotacao>> agrupado = cotacoes.stream().collect(Collectors.groupingBy(
                c -> YearMonth.from(c.criadoEm().atZone(clock.getZone())), TreeMap::new, Collectors.toList()));
        List<DashboardAdmin.CotacoesNoMes> meses = new ArrayList<>();
        agrupado.forEach((mes, doMes) -> meses.add(new DashboardAdmin.CotacoesNoMes(mes, contarPorSituacao(doMes))));
        return meses;
    }

    private static List<DashboardAdmin.MediaPorRegiao> porRegiao(List<ResumoCotacao> cotacoes,
                                                                 Map<Long, Long> propostasPorCotacao) {
        Map<Long, List<ResumoCotacao>> agrupado = cotacoes.stream().collect(Collectors.groupingBy(
                ResumoCotacao::regiaoId, LinkedHashMap::new, Collectors.toList()));
        return agrupado.values().stream()
                .map(daRegiao -> {
                    ResumoCotacao primeira = daRegiao.getFirst();
                    long propostas = daRegiao.stream()
                            .mapToLong(c -> propostasPorCotacao.getOrDefault(c.cotacaoId(), 0L)).sum();
                    return new DashboardAdmin.MediaPorRegiao(primeira.regiaoId(), primeira.cidade(), primeira.uf(),
                            daRegiao.size(), media(propostas, daRegiao.size(), 1));
                })
                .sorted(Comparator.comparing(DashboardAdmin.MediaPorRegiao::uf)
                        .thenComparing(DashboardAdmin.MediaPorRegiao::cidade))
                .toList();
    }

    private static BigDecimal posicaoMedia(List<ResumoCotacao> cotacoes) {
        List<Integer> posicoes = cotacoes.stream()
                .filter(c -> c.situacao() == SituacaoCotacao.CONCLUIDA && c.posicaoRankingEscolhida() != null)
                .map(ResumoCotacao::posicaoRankingEscolhida)
                .toList();
        if (posicoes.isEmpty()) {
            return null;
        }
        return media(posicoes.stream().mapToLong(Integer::longValue).sum(), posicoes.size(), 2);
    }

    private static BigDecimal media(long soma, long quantidade, int casas) {
        if (quantidade == 0) {
            return BigDecimal.ZERO.setScale(casas);
        }
        return BigDecimal.valueOf(soma).divide(BigDecimal.valueOf(quantidade), casas, RoundingMode.HALF_UP);
    }
}
