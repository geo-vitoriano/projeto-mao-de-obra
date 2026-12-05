package br.com.maodeobra.business.cotacao;

import br.com.maodeobra.business.evento.CotacaoCanceladaEvento;
import br.com.maodeobra.business.evento.CotacaoCriadaEvento;
import br.com.maodeobra.business.evento.PrazoPropostasEncerradoEvento;
import br.com.maodeobra.business.indicacao.CalculadoraIndicacao;
import br.com.maodeobra.entity.Cotacao;
import br.com.maodeobra.entity.Empresa;
import br.com.maodeobra.entity.PesosCriterios;
import br.com.maodeobra.entity.Regiao;
import br.com.maodeobra.entity.Usuario;
import br.com.maodeobra.entity.enums.SituacaoCotacao;
import br.com.maodeobra.entity.enums.SituacaoProposta;
import br.com.maodeobra.exception.DadosInvalidosException;
import br.com.maodeobra.exception.RecursoNaoEncontradoException;
import br.com.maodeobra.exception.RegraNegocioException;
import br.com.maodeobra.repository.CotacaoRepository;
import br.com.maodeobra.repository.EmpresaRepository;
import br.com.maodeobra.repository.PropostaRepository;
import br.com.maodeobra.repository.RegiaoRepository;
import br.com.maodeobra.repository.UsuarioRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Ciclo de vida da cotação (spec 003). */
@Service
@Transactional(readOnly = true)
public class CotacaoService {

    static final BigDecimal AREA_MAXIMA_M2 = new BigDecimal("10000");
    static final int DESCRICAO_MINIMA = 20;
    static final int DESCRICAO_MAXIMA = 2000;
    static final int PRAZO_PROPOSTAS_PADRAO_DIAS = 7;
    static final int PRAZO_PROPOSTAS_MINIMO_DIAS = 3;
    static final int PRAZO_PROPOSTAS_MAXIMO_DIAS = 30;
    static final int MAXIMO_COTACOES_ABERTAS = 10;
    static final int TAMANHO_MAXIMO_MARCA = 80;

    private final CotacaoRepository cotacaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final RegiaoRepository regiaoRepository;
    private final EmpresaRepository empresaRepository;
    private final PropostaRepository propostaRepository;
    private final ApplicationEventPublisher eventos;
    private final Clock clock;

    public CotacaoService(CotacaoRepository cotacaoRepository,
                          UsuarioRepository usuarioRepository,
                          RegiaoRepository regiaoRepository,
                          EmpresaRepository empresaRepository,
                          PropostaRepository propostaRepository,
                          ApplicationEventPublisher eventos,
                          Clock clock) {
        this.cotacaoRepository = cotacaoRepository;
        this.usuarioRepository = usuarioRepository;
        this.regiaoRepository = regiaoRepository;
        this.empresaRepository = empresaRepository;
        this.propostaRepository = propostaRepository;
        this.eventos = eventos;
        this.clock = clock;
    }

    /** RF-003-01 a RF-003-04: cria a cotação e convida as empresas ativas da região. */
    @Transactional
    public Cotacao criar(Long clienteId, NovaCotacao dados) {
        validar(dados);
        int prazoPropostasDias = Objects.requireNonNullElse(dados.prazoPropostasDias(), PRAZO_PROPOSTAS_PADRAO_DIAS);
        PesosCriterios pesos = dados.pesos() == null ? PesosCriterios.padrao() : copiar(dados.pesos());

        Usuario cliente = usuarioRepository.findById(clienteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
        if (cotacaoRepository.countByClienteIdAndSituacao(clienteId, SituacaoCotacao.ABERTA) >= MAXIMO_COTACOES_ABERTAS) {
            throw new RegraNegocioException("Você já tem " + MAXIMO_COTACOES_ABERTAS
                    + " cotações abertas. Conclua ou cancele uma antes de criar outra.");
        }

        Regiao regiao = regiaoRepository.findById(dados.regiaoId())
                .filter(Regiao::isAtiva)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Região não encontrada"));
        List<Empresa> empresas = empresaRepository.findByAtivaTrueAndRegioes_Id(regiao.getId());
        if (empresas.isEmpty()) {
            throw new RegraNegocioException("Não há empresas atendendo esta região");
        }

        Instant agora = clock.instant();
        Cotacao cotacao = new Cotacao();
        cotacao.setCliente(cliente);
        cotacao.setRegiao(regiao);
        cotacao.setTipoServico(dados.tipoServico());
        cotacao.setTipoImovel(dados.tipoImovel());
        cotacao.setAreaM2(dados.areaM2());
        cotacao.setDescricao(dados.descricao().trim());
        cotacao.setPrazoPropostasAte(agora.plus(Duration.ofDays(prazoPropostasDias)));
        cotacao.definirMarcasPreferidas(normalizarMarcas(dados.marcasPreferidas()));
        cotacao.setPrazoMaximoObraDias(dados.prazoMaximoObraDias());
        cotacao.setFormaPagamentoPreferida(dados.formaPagamentoPreferida());
        cotacao.setPesos(pesos);
        cotacao.convidarEmpresas(Set.copyOf(empresas));
        Cotacao salva = cotacaoRepository.save(cotacao);

        List<Long> empresaIds = empresas.stream()
                .map(Empresa::getId)
                .sorted(Comparator.nullsLast(Comparator.naturalOrder()))
                .toList();
        eventos.publishEvent(new CotacaoCriadaEvento(agora, salva.getId(), empresaIds));
        return salva;
    }

    /** RF-003-05: cotações do cliente, com filtro opcional por situação. */
    public Page<Cotacao> listarDoCliente(Long clienteId, SituacaoCotacao situacao, Pageable pageable) {
        return situacao == null
                ? cotacaoRepository.findByClienteId(clienteId, pageable)
                : cotacaoRepository.findByClienteIdAndSituacao(clienteId, situacao, pageable);
    }

    /** RN-003-07: cotação de outro cliente responde como não encontrada (CA-003-07). */
    public Cotacao buscarDoCliente(Long clienteId, Long cotacaoId) {
        return cotacaoRepository.findDetalhadaByIdAndClienteId(cotacaoId, clienteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cotação não encontrada"));
    }

    /** Detalhe de qualquer cotação, para o ADMIN registrar propostas. */
    public Cotacao buscar(Long cotacaoId) {
        return cotacaoRepository.findDetalhadaById(cotacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cotação não encontrada"));
    }

    /** Listagem do ADMIN, para registrar propostas. */
    public Page<Cotacao> listarTodas(SituacaoCotacao situacao, Pageable pageable) {
        return situacao == null
                ? cotacaoRepository.findAll(pageable)
                : cotacaoRepository.findBySituacao(situacao, pageable);
    }

    /** RF-005-05: o cliente ajusta os pesos; o ranking é recalculado na próxima consulta. */
    @Transactional
    public Cotacao atualizarPesos(Long clienteId, Long cotacaoId, PesosCriterios pesos) {
        Cotacao cotacao = buscarDoCliente(clienteId, cotacaoId);
        exigirAberta(cotacao);
        validarPesos(pesos);
        cotacao.setPesos(copiar(pesos));
        return cotacao;
    }

    /** RF-003-06: cancela uma cotação aberta (CA-003-04, CA-003-05). */
    @Transactional
    public Cotacao cancelar(Long clienteId, Long cotacaoId) {
        Cotacao cotacao = buscarDoCliente(clienteId, cotacaoId);
        exigirAberta(cotacao);

        Instant agora = clock.instant();
        cotacao.setSituacao(SituacaoCotacao.CANCELADA);
        cotacao.setCanceladaEm(agora);

        List<Long> empresasComProposta = propostaRepository.listarIdsEmpresas(cotacaoId, SituacaoProposta.ATIVA);
        eventos.publishEvent(new CotacaoCanceladaEvento(agora, cotacaoId, empresasComProposta));
        return cotacao;
    }

    /**
     * RF-003-07 e RN-003-06: trata as cotações cujo prazo de propostas terminou.
     * Sem propostas, a cotação expira; com propostas, continua aberta para a escolha.
     * Deve ser chamado periodicamente pelo worker (spec 008, RF-008-03).
     *
     * @return quantidade de cotações tratadas
     */
    @Transactional
    public int encerrarPrazosVencidos() {
        Instant agora = clock.instant();
        List<Cotacao> vencidas = cotacaoRepository
                .findBySituacaoAndPrazoPropostasAteLessThanEqualAndPrazoEncerradoProcessadoEmIsNull(
                        SituacaoCotacao.ABERTA, agora);

        for (Cotacao cotacao : vencidas) {
            boolean recebeuPropostas = propostaRepository.existsByCotacaoIdAndSituacao(
                    cotacao.getId(), SituacaoProposta.ATIVA);
            if (!recebeuPropostas) {
                cotacao.setSituacao(SituacaoCotacao.EXPIRADA);
            }
            cotacao.setPrazoEncerradoProcessadoEm(agora);
            eventos.publishEvent(new PrazoPropostasEncerradoEvento(
                    agora, cotacao.getId(), cotacao.getCliente().getId(), recebeuPropostas));
        }
        return vencidas.size();
    }

    static void exigirAberta(Cotacao cotacao) {
        if (cotacao.getSituacao() != SituacaoCotacao.ABERTA) {
            throw new RegraNegocioException("Cotação já finalizada");
        }
    }

    private static void validar(NovaCotacao dados) {
        if (dados.tipoServico() == null || dados.tipoImovel() == null || dados.regiaoId() == null) {
            throw new DadosInvalidosException("Informe o tipo de serviço, o tipo de imóvel e a região");
        }
        BigDecimal area = dados.areaM2();
        if (area == null || area.signum() <= 0 || area.compareTo(AREA_MAXIMA_M2) > 0) {
            throw new DadosInvalidosException("A área deve ser maior que 0 e no máximo 10.000 m²");
        }
        String descricao = dados.descricao() == null ? "" : dados.descricao().trim();
        if (descricao.length() < DESCRICAO_MINIMA || descricao.length() > DESCRICAO_MAXIMA) {
            throw new DadosInvalidosException("A descrição deve ter de 20 a 2.000 caracteres");
        }
        Integer prazo = dados.prazoPropostasDias();
        if (prazo != null && (prazo < PRAZO_PROPOSTAS_MINIMO_DIAS || prazo > PRAZO_PROPOSTAS_MAXIMO_DIAS)) {
            throw new DadosInvalidosException("O prazo para receber propostas deve ser de 3 a 30 dias");
        }
        if (dados.prazoMaximoObraDias() != null && dados.prazoMaximoObraDias() < 1) {
            throw new DadosInvalidosException("O prazo máximo da obra deve ser de pelo menos 1 dia");
        }
        if (dados.pesos() != null) {
            validarPesos(dados.pesos());
        }
    }

    private static void validarPesos(PesosCriterios pesos) {
        if (pesos == null) {
            throw new DadosInvalidosException("Informe os pesos dos critérios");
        }
        try {
            CalculadoraIndicacao.validarPesos(pesos);
        } catch (IllegalArgumentException e) {
            throw new DadosInvalidosException(e.getMessage());
        }
    }

    private static Set<String> normalizarMarcas(Set<String> marcas) {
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
        return resultado;
    }

    private static PesosCriterios copiar(PesosCriterios pesos) {
        return new PesosCriterios(pesos.getPreco(), pesos.getPrazo(), pesos.getPagamento(), pesos.getMarca());
    }
}
