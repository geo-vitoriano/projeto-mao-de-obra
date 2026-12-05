package br.com.maodeobra.repository;

import br.com.maodeobra.entity.Proposta;
import br.com.maodeobra.entity.enums.SituacaoProposta;
import br.com.maodeobra.repository.projecao.ContagemPropostas;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PropostaRepository extends JpaRepository<Proposta, Long> {

    /** Propostas com empresa e marcas carregadas, prontas para a indicação e para a tela. */
    @EntityGraph(attributePaths = {"empresa", "marcas"})
    List<Proposta> findByCotacaoIdAndSituacao(Long cotacaoId, SituacaoProposta situacao);

    @EntityGraph(attributePaths = {"empresa", "marcas"})
    List<Proposta> findByCotacaoIdOrderByCriadoEmAsc(Long cotacaoId);

    @EntityGraph(attributePaths = {"empresa", "marcas"})
    Optional<Proposta> findByIdAndCotacaoId(Long id, Long cotacaoId);

    @EntityGraph(attributePaths = {"empresa", "marcas"})
    Optional<Proposta> findComDetalhesById(Long id);

    Optional<Proposta> findByCotacaoIdAndEmpresaIdAndSituacao(Long cotacaoId, Long empresaId, SituacaoProposta situacao);

    boolean existsByCotacaoId(Long cotacaoId);

    boolean existsByCotacaoIdAndSituacao(Long cotacaoId, SituacaoProposta situacao);

    @Query("select distinct p.empresa.id from Proposta p where p.cotacao.id = :cotacaoId and p.situacao = :situacao")
    List<Long> listarIdsEmpresas(@Param("cotacaoId") Long cotacaoId, @Param("situacao") SituacaoProposta situacao);

    /** Quantidade de propostas por cotação criada no período (spec 007). */
    @Query("""
            select new br.com.maodeobra.repository.projecao.ContagemPropostas(p.cotacao.id, count(p))
            from Proposta p
            where p.situacao = :situacao and p.cotacao.criadoEm >= :de and p.cotacao.criadoEm < :ate
            group by p.cotacao.id
            """)
    List<ContagemPropostas> contarPorCotacao(@Param("situacao") SituacaoProposta situacao,
                                             @Param("de") Instant de,
                                             @Param("ate") Instant ate);
}
