package br.com.maodeobra.repository;

import br.com.maodeobra.entity.Empresa;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface EmpresaRepository extends JpaRepository<Empresa, Long>, JpaSpecificationExecutor<Empresa> {

    boolean existsByCnpj(String cnpj);

    boolean existsByCnpjAndIdNot(String cnpj, Long id);

    /** Empresas que recebem uma nova cotação na região (RF-003-04, RN-002-05). */
    List<Empresa> findByAtivaTrueAndRegioes_Id(Long regiaoId);

    /** A região tem empresas ativas? (RN-002-06) */
    boolean existsByAtivaTrueAndRegioes_Id(Long regiaoId);

    @EntityGraph(attributePaths = "regioes")
    Optional<Empresa> findComRegioesById(Long id);
}
