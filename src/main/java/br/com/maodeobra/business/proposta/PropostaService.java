package br.com.maodeobra.business.proposta;

import br.com.maodeobra.business.evento.PropostaRegistradaEvento;
import br.com.maodeobra.entity.Cotacao;
import br.com.maodeobra.entity.Empresa;
import br.com.maodeobra.entity.FormaPagamento;
import br.com.maodeobra.entity.Proposta;
import br.com.maodeobra.entity.enums.SituacaoCotacao;
import br.com.maodeobra.entity.enums.SituacaoProposta;
import br.com.maodeobra.entity.enums.TipoPagamento;
import br.com.maodeobra.exception.DadosInvalidosException;
import br.com.maodeobra.exception.RecursoNaoEncontradoException;
import br.com.maodeobra.exception.RegraNegocioException;
import br.com.maodeobra.repository.CotacaoRepository;
import br.com.maodeobra.repository.EmpresaRepository;
import br.com.maodeobra.repository.PropostaRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Registro de propostas pelo ADMIN (spec 004). */
@Service
@Transactional(readOnly = true)
public class PropostaService {

    static final BigDecimal VALOR_MAXIMO = new BigDecimal("9999999999.99"); // NUMERIC(12,2)
    static final int PRAZO_MINIMO_DIAS = 1;
    static final int PRAZO_MAXIMO_DIAS = 1095;
    static final int PARCELAS_MAXIMAS = 60;
    static final int VALIDADE_MINIMA_DIAS = 7;
    static final int TAMANHO_MAXIMO_MARCA = 80;
    static final int TAMANHO_MAXIMO_OBSERVACOES = 1000;

    private final PropostaRepository propostaRepository;
    private final CotacaoRepository cotacaoRepository;
    private final EmpresaRepository empresaRepository;
    private final ApplicationEventPublisher eventos;
    private final Clock clock;

    public PropostaService(PropostaRepository propostaRepository,
                           CotacaoRepository cotacaoRepository,
                           EmpresaRepository empresaRepository,
                           ApplicationEventPublisher eventos,
                           Clock clock) {
        this.propostaRepository = propostaRepository;
        this.cotacaoRepository = cotacaoRepository;
        this.empresaRepository = empresaRepository;
        this.eventos = eventos;
        this.clock = clock;
    }

    /** Todas as propostas da cotação, inclusive o histórico (visão do ADMIN). */
    public List<Proposta> listarDaCotacao(Long cotacaoId) {
        if (!cotacaoRepository.existsById(cotacaoId)) {
            throw new RecursoNaoEncontradoException("Cotação não encontrada");
        }
        return propostaRepository.findByCotacaoIdOrderByCriadoEmAsc(cotacaoId);
    }

    /**
     * RF-004-01: registra a proposta de uma empresa convidada. Se a empresa já tinha proposta
     * ativa, a anterior vira SUBSTITUIDA (RN-004-02).
     */
    @Transactional
    public Proposta registrar(Long cotacaoId, DadosProposta dados) {
        Instant agora = clock.instant();
        LocalDate hoje = LocalDate.now(clock);
        Validados validados = validar(dados, hoje);
        if (dados.empresaId() == null) {
            throw new DadosInvalidosException("Informe a empresa");
        }

        Cotacao cotacao = cotacaoRepository.findById(cotacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cotação não encontrada"));
        if (cotacao.getSituacao() != SituacaoCotacao.ABERTA) {
            throw new RegraNegocioException("Cotação já finalizada");
        }
        if (cotacao.isPrazoPropostasEncerrado(agora)) {
            throw new RegraNegocioException("Prazo de propostas encerrado");
        }

        Empresa empresa = empresaRepository.findById(dados.empresaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empresa não encontrada"));
        if (!cotacao.isEmpresaConvidada(empresa)) {
            throw new RegraNegocioException("Empresa não participa desta cotação");
        }
        if (!empresa.isAtiva()) {
            throw new RegraNegocioException("Empresa inativa não pode enviar propostas");
        }

        boolean primeiraDaCotacao = !propostaRepository.existsByCotacaoId(cotacaoId);
        propostaRepository.findByCotacaoIdAndEmpresaIdAndSituacao(cotacaoId, empresa.getId(), SituacaoProposta.ATIVA)
                .ifPresent(anterior -> {
                    anterior.setSituacao(SituacaoProposta.SUBSTITUIDA);
                    // grava antes da nova, por causa do índice único de proposta ativa por empresa
                    propostaRepository.saveAndFlush(anterior);
                });

        Proposta proposta = new Proposta();
        proposta.setEmpresa(empresa);
        preencher(proposta, validados);
        proposta.vincularCotacao(cotacao);
        Proposta salva = propostaRepository.save(proposta);

        if (primeiraDaCotacao) {
            eventos.publishEvent(new PropostaRegistradaEvento(
                    agora, cotacaoId, salva.getId(), cotacao.getCliente().getId()));
        }
        return salva;
    }

    /** RF-004-03: corrige uma proposta ativa enquanto a cotação está aberta. */
    @Transactional
    public Proposta editar(Long propostaId, DadosProposta dados) {
        Proposta proposta = buscarEditavel(propostaId);
        if (dados.empresaId() != null && !dados.empresaId().equals(proposta.getEmpresa().getId())) {
            throw new DadosInvalidosException("Não é possível trocar a empresa da proposta");
        }
        preencher(proposta, validar(dados, LocalDate.now(clock)));
        return proposta;
    }

    /** RF-004-03: retira a proposta; ela fica no histórico e sai do ranking. */
    @Transactional
    public Proposta retirar(Long propostaId) {
        Proposta proposta = buscarEditavel(propostaId);
        proposta.setSituacao(SituacaoProposta.RETIRADA);
        return proposta;
    }

    private Proposta buscarEditavel(Long propostaId) {
        Proposta proposta = propostaRepository.findComDetalhesById(propostaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Proposta não encontrada"));
        if (proposta.getCotacao().getSituacao() != SituacaoCotacao.ABERTA) {
            throw new RegraNegocioException("Cotação já finalizada");
        }
        if (proposta.getSituacao() != SituacaoProposta.ATIVA) {
            throw new RegraNegocioException("Só propostas ativas podem ser alteradas");
        }
        return proposta;
    }

    private static void preencher(Proposta proposta, Validados v) {
        proposta.setPrecoMaterial(v.precoMaterial());
        proposta.setPrecoMaoDeObra(v.precoMaoDeObra());
        proposta.setPrazoConclusaoDias(v.prazoDias());
        proposta.setPagamento(v.pagamento());
        proposta.definirMarcas(v.marcas());
        proposta.setValidadeAte(v.validadeAte());
        proposta.setObservacoes(v.observacoes());
    }

    // ---- Validação (RN-004-04 a RN-004-08) ----

    private record Validados(BigDecimal precoMaterial, BigDecimal precoMaoDeObra, int prazoDias,
                             FormaPagamento pagamento, Set<String> marcas, LocalDate validadeAte, String observacoes) {
    }

    static Validados validar(DadosProposta d, LocalDate hoje) {
        BigDecimal material = valor(d.precoMaterial(), "O preço do material", false);
        BigDecimal maoDeObra = valor(d.precoMaoDeObra(), "O preço da mão de obra", true);

        Integer prazo = d.prazoConclusaoDias();
        if (prazo == null || prazo < PRAZO_MINIMO_DIAS || prazo > PRAZO_MAXIMO_DIAS) {
            throw new DadosInvalidosException("O prazo de conclusão deve ser de 1 a 1.095 dias");
        }

        LocalDate validade = d.validadeAte();
        if (validade == null || validade.isBefore(hoje.plusDays(VALIDADE_MINIMA_DIAS))) {
            throw new DadosInvalidosException("A proposta deve valer por pelo menos 7 dias");
        }

        String observacoes = d.observacoes() == null || d.observacoes().isBlank() ? null : d.observacoes().trim();
        if (observacoes != null && observacoes.length() > TAMANHO_MAXIMO_OBSERVACOES) {
            throw new DadosInvalidosException("As observações devem ter até 1.000 caracteres");
        }

        return new Validados(material, maoDeObra, prazo, pagamento(d), marcas(d.marcas()), validade, observacoes);
    }

    /** RN-004-04: dinheiro com até 2 casas; material ≥ 0 e mão de obra > 0. */
    private static BigDecimal valor(BigDecimal valor, String campo, boolean exigePositivo) {
        if (valor == null) {
            throw new DadosInvalidosException(campo + " é obrigatório");
        }
        if (exigePositivo ? valor.signum() <= 0 : valor.signum() < 0) {
            throw new DadosInvalidosException(campo + (exigePositivo ? " deve ser maior que zero" : " não pode ser negativo"));
        }
        if (valor.stripTrailingZeros().scale() > 2 || valor.compareTo(VALOR_MAXIMO) > 0) {
            throw new DadosInvalidosException(campo + " deve ter até 2 casas decimais e no máximo 10 dígitos inteiros");
        }
        return valor.setScale(2);
    }

    /** RN-004-06: combinações válidas de tipo, entrada e parcelas. */
    private static FormaPagamento pagamento(DadosProposta d) {
        TipoPagamento tipo = d.tipoPagamento();
        if (tipo == null) {
            throw new DadosInvalidosException("Informe a forma de pagamento");
        }
        boolean comJuros = Boolean.TRUE.equals(d.comJuros());
        Integer entrada = d.percentualEntrada();
        Integer parcelas = d.numeroParcelas();

        return switch (tipo) {
            case A_VISTA -> {
                if (Objects.requireNonNullElse(entrada, 100) != 100
                        || Objects.requireNonNullElse(parcelas, 1) != 1
                        || comJuros) {
                    throw new DadosInvalidosException("Pagamento à vista deve ter entrada de 100%, 1 parcela e sem juros");
                }
                yield new FormaPagamento(tipo, 100, 1, false);
            }
            case PARCELADO -> {
                if (Objects.requireNonNullElse(entrada, 0) != 0
                        || parcelas == null || parcelas < 2 || parcelas > PARCELAS_MAXIMAS) {
                    throw new DadosInvalidosException("Pagamento parcelado deve ter de 2 a 60 parcelas e sem entrada");
                }
                yield new FormaPagamento(tipo, 0, parcelas, comJuros);
            }
            case ENTRADA_MAIS_PARCELAS -> {
                if (entrada == null || entrada < 1 || entrada > 99
                        || parcelas == null || parcelas < 1 || parcelas > PARCELAS_MAXIMAS) {
                    throw new DadosInvalidosException(
                            "Entrada mais parcelas exige entrada de 1% a 99% e de 1 a 60 parcelas");
                }
                yield new FormaPagamento(tipo, entrada, parcelas, comJuros);
            }
        };
    }

    /** RN-004-07: pelo menos uma marca. */
    private static Set<String> marcas(Set<String> marcas) {
        Set<String> resultado = new LinkedHashSet<>();
        if (marcas != null) {
            for (String marca : marcas) {
                String limpa = marca == null ? "" : marca.trim();
                if (limpa.length() > TAMANHO_MAXIMO_MARCA) {
                    throw new DadosInvalidosException("Cada marca deve ter até 80 caracteres");
                }
                if (!limpa.isEmpty()) {
                    resultado.add(limpa);
                }
            }
        }
        if (resultado.isEmpty()) {
            throw new DadosInvalidosException("Informe pelo menos uma marca de material");
        }
        return resultado;
    }
}
