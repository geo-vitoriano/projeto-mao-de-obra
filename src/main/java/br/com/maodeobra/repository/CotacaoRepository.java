package br.com.maodeobra.repository;

import br.com.maodeobra.entity.Cotacao;
import br.com.maodeobra.entity.enums.SituacaoCotacao;
import br.com.maodeobra.repository.projecao.ResumoCotacao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CotacaoRepository extends JpaRepository<Cotacao, Long> {

    @EntityGraph(attributePaths = "regiao")
    Page<Cotacao> findByClienteId(Long clienteId, Pageable pageable);

    @EntityGraph(attributePaths = "regiao")
    Page<Cotacao> findByClienteIdAndSituacao(Long clienteId, SituacaoCotacao situacao, Pageable pageable);

    /** Cotação do cliente com o que a tela de detalhe e a indicação usam (RN-003-07). */
    @EntityGraph(attributePaths = {"regiao", "marcasPreferidas"})
    Optional<Cotacao> findDetalhadaByIdAndClienteId(Long id, Long clienteId);

    /** Detalhe para o ADMIN, que registra propostas em qualquer cotação. */
    @EntityGraph(attributePaths = {"regiao", "marcasPreferidas"})
    Optional<Cotacao> findDetalhadaById(Long id);

    long countByClienteIdAndSituacao(Long clienteId, SituacaoCotacao situacao);

    /** Cotações cujo prazo de propostas terminou e ainda não foram tratadas (RF-003-07). */
    List<Cotacao> findBySituacaoAndPrazoPropostasAteLessThanEqualAndPrazoEncerradoProcessadoEmIsNull(
            SituacaoCotacao situacao, Instant agora);

    @EntityGraph(attributePaths = "regiao")
    Page<Cotacao> findBySituacao(SituacaoCotacao situacao, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "regiao")
    Page<Cotacao> findAll(Pageable pageable);

    /** Base do dashboard administrativo (spec 007). regiaoId nulo = todas as regiões. */
    @Query("""
            select new br.com.maodeobra.repository.projecao.ResumoCotacao(
                c.id, c.situacao, c.criadoEm, r.id, r.cidade, r.uf, c.posicaoRankingEscolhida)
            from Cotacao c join c.regiao r
            where c.criadoEm >= :de and c.criadoEm < :ate
              and (:regiaoId is null or r.id = :regiaoId)
            """)
    List<ResumoCotacao> resumir(@Param("de") Instant de, @Param("ate") Instant ate, @Param("regiaoId") Long regiaoId);
}
