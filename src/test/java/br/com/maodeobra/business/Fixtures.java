package br.com.maodeobra.business;

import br.com.maodeobra.entity.Cotacao;
import br.com.maodeobra.entity.Empresa;
import br.com.maodeobra.entity.FormaPagamento;
import br.com.maodeobra.entity.Proposta;
import br.com.maodeobra.entity.Regiao;
import br.com.maodeobra.entity.Usuario;
import br.com.maodeobra.entity.enums.Perfil;
import br.com.maodeobra.entity.enums.TipoImovel;
import br.com.maodeobra.entity.enums.TipoPagamento;
import br.com.maodeobra.entity.enums.TipoServico;
import br.com.maodeobra.entity.enums.Uf;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;

/** Dados de teste compartilhados. O cenário Alfa, Beta e Gama é o exemplo da spec 005. */
public final class Fixtures {

    public static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");
    public static final Instant AGORA = Instant.parse("2026-12-05T15:00:00Z");
    public static final LocalDate HOJE = LocalDate.ofInstant(AGORA, ZONA);

    private Fixtures() {
    }

    public static Clock relogio() {
        return Clock.fixed(AGORA, ZONA);
    }

    /** Define o id que o banco geraria. */
    public static <T> T comId(T entidade, long id) {
        ReflectionTestUtils.setField(entidade, "id", id);
        return entidade;
    }

    public static Usuario cliente(long id) {
        Usuario usuario = comId(new Usuario(), id);
        usuario.setNome("Ana");
        usuario.setEmail("ana@exemplo.com");
        usuario.setSenhaHash("hash");
        usuario.setPerfil(Perfil.CLIENTE);
        return usuario;
    }

    public static Regiao regiao(long id, String cidade) {
        return comId(new Regiao(cidade, Uf.CE), id);
    }

    public static Empresa empresa(long id, String nomeFantasia, Regiao... regioes) {
        Empresa empresa = comId(new Empresa(), id);
        empresa.setNomeFantasia(nomeFantasia);
        empresa.setRazaoSocial(nomeFantasia + " Ltda");
        empresa.setCnpj("11222333000181");
        empresa.setEmail("contato@" + nomeFantasia.toLowerCase() + ".com");
        empresa.setTelefone("85999990000");
        for (Regiao regiao : regioes) {
            empresa.adicionarRegiao(regiao);
        }
        return empresa;
    }

    /** Cotação aberta, prazo de propostas em 7 dias, cliente prefere Tigre e Deca, pesos padrão. */
    public static Cotacao cotacaoAberta(long id, Usuario cliente, Regiao regiao, Empresa... convidadas) {
        Cotacao cotacao = comId(new Cotacao(), id);
        cotacao.setCliente(cliente);
        cotacao.setRegiao(regiao);
        cotacao.setTipoServico(TipoServico.REFORMA);
        cotacao.setTipoImovel(TipoImovel.CASA);
        cotacao.setAreaM2(new BigDecimal("80"));
        cotacao.setDescricao("Reforma completa da cozinha e de dois banheiros.");
        cotacao.setPrazoPropostasAte(AGORA.plus(Duration.ofDays(7)));
        cotacao.definirMarcasPreferidas(Set.of("Tigre", "Deca"));
        cotacao.convidarEmpresas(Set.of(convidadas));
        return cotacao;
    }

    public static Proposta proposta(long id, Cotacao cotacao, Empresa empresa, String material, String maoDeObra,
                                    int prazoDias, FormaPagamento pagamento, String... marcas) {
        Proposta proposta = comId(new Proposta(), id);
        proposta.setEmpresa(empresa);
        proposta.setPrecoMaterial(new BigDecimal(material));
        proposta.setPrecoMaoDeObra(new BigDecimal(maoDeObra));
        proposta.setPrazoConclusaoDias(prazoDias);
        proposta.setPagamento(pagamento);
        proposta.definirMarcas(Set.of(marcas));
        proposta.setValidadeAte(HOJE.plusDays(30));
        proposta.vincularCotacao(cotacao);
        return proposta;
    }

    public static FormaPagamento entradaMaisParcelas(int entrada, int parcelas) {
        return new FormaPagamento(TipoPagamento.ENTRADA_MAIS_PARCELAS, entrada, parcelas, false);
    }

    public static FormaPagamento aVista() {
        return new FormaPagamento(TipoPagamento.A_VISTA, 100, 1, false);
    }

    public static FormaPagamento parcelado(int parcelas) {
        return new FormaPagamento(TipoPagamento.PARCELADO, 0, parcelas, false);
    }

    /** Cenário da spec 005: Alfa (R$ 35 mil, 45 dias), Beta (R$ 30 mil, 60 dias), Gama (R$ 40 mil, 50 dias). */
    public record Cenario(Usuario cliente, Cotacao cotacao, Empresa empresaAlfa, Empresa empresaBeta,
                          Empresa empresaGama, Proposta alfa, Proposta beta, Proposta gama) {

        public static Cenario criar() {
            Usuario cliente = Fixtures.cliente(10);
            Regiao fortaleza = Fixtures.regiao(1, "Fortaleza");
            Empresa empresaAlfa = Fixtures.empresa(1, "Alfa", fortaleza);
            Empresa empresaBeta = Fixtures.empresa(2, "Beta", fortaleza);
            Empresa empresaGama = Fixtures.empresa(3, "Gama", fortaleza);
            Cotacao cotacao = Fixtures.cotacaoAberta(50, cliente, fortaleza, empresaAlfa, empresaBeta, empresaGama);
            Proposta alfa = Fixtures.proposta(31, cotacao, empresaAlfa, "20000.00", "15000.00", 45,
                    entradaMaisParcelas(20, 10), "Tigre");
            Proposta beta = Fixtures.proposta(32, cotacao, empresaBeta, "18000.00", "12000.00", 60,
                    aVista(), "Tigre", "Deca");
            Proposta gama = Fixtures.proposta(33, cotacao, empresaGama, "25000.00", "15000.00", 50,
                    parcelado(12), "Deca");
            return new Cenario(cliente, cotacao, empresaAlfa, empresaBeta, empresaGama, alfa, beta, gama);
        }
    }
}
