package br.com.maodeobra.business.empresa;

import br.com.maodeobra.entity.Empresa;
import br.com.maodeobra.entity.Regiao;
import br.com.maodeobra.exception.ConflitoException;
import br.com.maodeobra.exception.DadosInvalidosException;
import br.com.maodeobra.exception.RecursoNaoEncontradoException;
import br.com.maodeobra.exception.RegraNegocioException;
import br.com.maodeobra.repository.EmpresaRepository;
import br.com.maodeobra.repository.RegiaoRepository;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Cadastro de empresas (spec 002). No MVP quem cadastra é o ADMIN. */
@Service
@Transactional(readOnly = true)
public class EmpresaService {

    static final int TAMANHO_MAXIMO_NOME = 150;
    static final int TAMANHO_MAXIMO_EMAIL = 160;
    static final int TAMANHO_MAXIMO_TELEFONE = 20;

    private final EmpresaRepository empresaRepository;
    private final RegiaoRepository regiaoRepository;

    public EmpresaService(EmpresaRepository empresaRepository, RegiaoRepository regiaoRepository) {
        this.empresaRepository = empresaRepository;
        this.regiaoRepository = regiaoRepository;
    }

    /** Empresa com as regiões carregadas. */
    public Empresa buscar(Long id) {
        return empresaRepository.findComRegioesById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empresa não encontrada"));
    }

    /** RF-002-05: listagem com filtros e paginação; as regiões de cada empresa vêm carregadas. */
    public Page<Empresa> listar(FiltroEmpresas filtro, Pageable pageable) {
        Page<Empresa> pagina = empresaRepository.findAll(especificacao(filtro), pageable);
        pagina.forEach(empresa -> empresa.getRegioes().size()); // carrega as regiões dentro da transação
        return pagina;
    }

    @Transactional
    public Empresa criar(DadosEmpresa dados) {
        String cnpj = validarCnpj(dados.cnpj());
        if (empresaRepository.existsByCnpj(cnpj)) {
            throw new ConflitoException("CNPJ já cadastrado");
        }
        Empresa empresa = new Empresa();
        preencher(empresa, dados, cnpj);
        return empresaRepository.save(empresa);
    }

    @Transactional
    public Empresa atualizar(Long id, DadosEmpresa dados) {
        Empresa empresa = buscar(id);
        String cnpj = validarCnpj(dados.cnpj());
        if (empresaRepository.existsByCnpjAndIdNot(cnpj, id)) {
            throw new ConflitoException("CNPJ já cadastrado");
        }
        preencher(empresa, dados, cnpj);
        return empresa;
    }

    /** RN-002-04 e RN-002-05: empresa nunca é apagada; inativa não recebe novas cotações. */
    @Transactional
    public Empresa alterarSituacao(Long id, boolean ativa) {
        Empresa empresa = buscar(id);
        empresa.setAtiva(ativa);
        return empresa;
    }

    private void preencher(Empresa empresa, DadosEmpresa dados, String cnpj) {
        empresa.setRazaoSocial(texto(dados.razaoSocial(), "razão social", TAMANHO_MAXIMO_NOME));
        empresa.setNomeFantasia(texto(dados.nomeFantasia(), "nome fantasia", TAMANHO_MAXIMO_NOME));
        empresa.setCnpj(cnpj);
        empresa.setEmail(email(dados.email()));
        empresa.setTelefone(texto(dados.telefone(), "telefone", TAMANHO_MAXIMO_TELEFONE));
        empresa.substituirRegioes(carregarRegioes(dados.regiaoIds()));
    }

    /** RN-002-02: pelo menos uma região, todas existentes e ativas. */
    private Set<Regiao> carregarRegioes(Set<Long> regiaoIds) {
        if (regiaoIds == null || regiaoIds.isEmpty()) {
            throw new DadosInvalidosException("Informe ao menos uma região de atuação");
        }
        List<Regiao> regioes = regiaoRepository.findAllById(regiaoIds);
        if (regioes.size() != regiaoIds.size()) {
            throw new RecursoNaoEncontradoException("Região não encontrada");
        }
        if (regioes.stream().anyMatch(regiao -> !regiao.isAtiva())) {
            throw new RegraNegocioException("Não é possível vincular uma região inativa");
        }
        return new HashSet<>(regioes);
    }

    private static String validarCnpj(String cnpj) {
        if (!Cnpj.isValido(cnpj)) {
            throw new DadosInvalidosException("CNPJ inválido");
        }
        return Cnpj.somenteDigitos(cnpj);
    }

    private static String texto(String valor, String campo, int tamanhoMaximo) {
        String limpo = valor == null ? "" : valor.trim();
        if (limpo.isEmpty() || limpo.length() > tamanhoMaximo) {
            throw new DadosInvalidosException("Informe " + campo + " com até " + tamanhoMaximo + " caracteres");
        }
        return limpo;
    }

    private static String email(String valor) {
        String limpo = texto(valor, "e-mail", TAMANHO_MAXIMO_EMAIL).toLowerCase(Locale.ROOT);
        int arroba = limpo.indexOf('@');
        if (arroba < 1 || arroba == limpo.length() - 1) {
            throw new DadosInvalidosException("E-mail inválido");
        }
        return limpo;
    }

    private static Specification<Empresa> especificacao(FiltroEmpresas filtro) {
        FiltroEmpresas f = filtro == null ? FiltroEmpresas.semFiltro() : filtro;
        return (raiz, consulta, cb) -> {
            List<Predicate> condicoes = new ArrayList<>();
            if (f.ativa() != null) {
                condicoes.add(cb.equal(raiz.get("ativa"), f.ativa()));
            }
            if (f.regiaoId() != null) {
                Join<Empresa, Regiao> regiao = raiz.join("regioes");
                condicoes.add(cb.equal(regiao.get("id"), f.regiaoId()));
                consulta.distinct(true);
            }
            if (f.termo() != null && !f.termo().isBlank()) {
                String termo = "%" + f.termo().trim().toLowerCase(Locale.ROOT) + "%";
                List<Predicate> busca = new ArrayList<>(List.of(
                        cb.like(cb.lower(raiz.get("nomeFantasia")), termo),
                        cb.like(cb.lower(raiz.get("razaoSocial")), termo)));
                String digitos = Cnpj.somenteDigitos(f.termo());
                if (!digitos.isEmpty()) {
                    busca.add(cb.like(raiz.get("cnpj"), "%" + digitos + "%"));
                }
                condicoes.add(cb.or(busca.toArray(Predicate[]::new)));
            }
            return cb.and(condicoes.toArray(Predicate[]::new));
        };
    }
}
