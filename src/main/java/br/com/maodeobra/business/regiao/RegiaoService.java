package br.com.maodeobra.business.regiao;

import br.com.maodeobra.entity.Regiao;
import br.com.maodeobra.entity.enums.Uf;
import br.com.maodeobra.exception.ConflitoException;
import br.com.maodeobra.exception.DadosInvalidosException;
import br.com.maodeobra.exception.RecursoNaoEncontradoException;
import br.com.maodeobra.exception.RegraNegocioException;
import br.com.maodeobra.repository.EmpresaRepository;
import br.com.maodeobra.repository.RegiaoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Cadastro de regiões (spec 002: RF-002-01, RN-002-03, RN-002-04, RN-002-06). */
@Service
@Transactional(readOnly = true)
public class RegiaoService {

    static final int TAMANHO_MAXIMO_CIDADE = 100;

    private final RegiaoRepository regiaoRepository;
    private final EmpresaRepository empresaRepository;

    public RegiaoService(RegiaoRepository regiaoRepository, EmpresaRepository empresaRepository) {
        this.regiaoRepository = regiaoRepository;
        this.empresaRepository = empresaRepository;
    }

    /** Regiões ativas, para o formulário de cotação e o cadastro de empresas. */
    public List<Regiao> listarAtivas() {
        return regiaoRepository.findByAtivaTrueOrderByUfAscCidadeAsc();
    }

    public Page<Regiao> listar(Pageable pageable) {
        return regiaoRepository.findAll(pageable);
    }

    public Regiao buscar(Long id) {
        return regiaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Região não encontrada"));
    }

    @Transactional
    public Regiao criar(String cidade, Uf uf) {
        String cidadeValida = validarCidade(cidade);
        exigirUf(uf);
        if (regiaoRepository.existsByCidadeIgnoreCaseAndUf(cidadeValida, uf)) {
            throw new ConflitoException("Região já cadastrada");
        }
        return regiaoRepository.save(new Regiao(cidadeValida, uf));
    }

    @Transactional
    public Regiao atualizar(Long id, String cidade, Uf uf) {
        Regiao regiao = buscar(id);
        String cidadeValida = validarCidade(cidade);
        exigirUf(uf);
        if (regiaoRepository.existsByCidadeIgnoreCaseAndUfAndIdNot(cidadeValida, uf, id)) {
            throw new ConflitoException("Região já cadastrada");
        }
        regiao.setCidade(cidadeValida);
        regiao.setUf(uf);
        return regiao;
    }

    /** RN-002-04: nunca apaga, só desativa. RN-002-06: não desativa região com empresas ativas. */
    @Transactional
    public Regiao alterarSituacao(Long id, boolean ativa) {
        Regiao regiao = buscar(id);
        if (!ativa && empresaRepository.existsByAtivaTrueAndRegioes_Id(id)) {
            throw new RegraNegocioException("A região tem empresas ativas. Desative ou mova as empresas antes.");
        }
        regiao.setAtiva(ativa);
        return regiao;
    }

    private static String validarCidade(String cidade) {
        String limpa = cidade == null ? "" : cidade.trim().replaceAll("\\s+", " ");
        if (limpa.isEmpty() || limpa.length() > TAMANHO_MAXIMO_CIDADE) {
            throw new DadosInvalidosException("Informe a cidade com até " + TAMANHO_MAXIMO_CIDADE + " caracteres");
        }
        return limpa;
    }

    private static void exigirUf(Uf uf) {
        if (uf == null) {
            throw new DadosInvalidosException("Informe a UF");
        }
    }
}
