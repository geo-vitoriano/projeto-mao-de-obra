package br.com.maodeobra.repository;

import br.com.maodeobra.entity.Regiao;
import br.com.maodeobra.entity.enums.Uf;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RegiaoRepository extends JpaRepository<Regiao, Long> {

    List<Regiao> findByAtivaTrueOrderByUfAscCidadeAsc();

    boolean existsByCidadeIgnoreCaseAndUf(String cidade, Uf uf);

    boolean existsByCidadeIgnoreCaseAndUfAndIdNot(String cidade, Uf uf, Long id);
}
