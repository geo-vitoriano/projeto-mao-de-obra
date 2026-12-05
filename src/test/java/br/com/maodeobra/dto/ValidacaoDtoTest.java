package br.com.maodeobra.dto;

import br.com.maodeobra.dto.autenticacao.CadastroRequest;
import br.com.maodeobra.dto.comum.PesosDto;
import br.com.maodeobra.dto.cotacao.CotacaoRequest;
import br.com.maodeobra.dto.cotacao.PreferenciasDto;
import br.com.maodeobra.dto.dashboard.FiltroDashboardAdminRequest;
import br.com.maodeobra.dto.empresa.EmpresaRequest;
import br.com.maodeobra.dto.proposta.PagamentoDto;
import br.com.maodeobra.dto.proposta.PropostaRequest;
import br.com.maodeobra.dto.usuario.AtualizarUsuarioRequest;
import br.com.maodeobra.entity.enums.TipoImovel;
import br.com.maodeobra.entity.enums.TipoPagamento;
import br.com.maodeobra.entity.enums.TipoServico;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Validações dos DTOs de entrada, conforme as regras das specs. */
class ValidacaoDtoTest {

    private static ValidatorFactory fabrica;
    private static Validator validador;

    @BeforeAll
    static void criarValidador() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator();
    }

    @AfterAll
    static void fecharValidador() {
        fabrica.close();
    }

    @Test
    @DisplayName("CA-001-03: senha sem letra e número é rejeitada")
    void senhaFraca() {
        assertThat(mensagens(new CadastroRequest("Ana", "ana@exemplo.com", "12345678")))
                .containsExactly("A senha deve ter de 8 a 72 caracteres, com pelo menos uma letra e um número");
        assertThat(mensagens(new CadastroRequest("Ana", "ana@exemplo.com", "Senha123"))).isEmpty();
    }

    @Test
    @DisplayName("E-mail inválido no cadastro")
    void emailInvalido() {
        assertThat(mensagens(new CadastroRequest("Ana", "ana-sem-arroba", "Senha123"))).containsExactly("E-mail inválido");
    }

    @Test
    @DisplayName("Trocar a senha exige a senha atual")
    void trocaDeSenhaSemSenhaAtual() {
        assertThat(mensagens(new AtualizarUsuarioRequest(null, null, "NovaSenha9")))
                .containsExactly("Informe a senha atual para trocar a senha");
        assertThat(mensagens(new AtualizarUsuarioRequest("Ana", null, null))).isEmpty();
    }

    @Test
    @DisplayName("CA-005-03: pesos que não somam 100")
    void pesos() {
        assertThat(mensagens(new PesosDto(50, 25, 10, 5))).containsExactly("A soma dos pesos deve ser 100");
        assertThat(mensagens(new PesosDto(50, 25, 15, 10))).isEmpty();
    }

    @Test
    @DisplayName("CA-003-03: cotação com área 0 e pesos inválidos aninhados")
    void cotacao() {
        CotacaoRequest invalida = new CotacaoRequest(TipoServico.REFORMA, TipoImovel.CASA, 1L, BigDecimal.ZERO,
                "Reforma completa da cozinha e de dois banheiros.", 7,
                new PreferenciasDto(Set.of("Tigre"), 60, TipoPagamento.PARCELADO), new PesosDto(50, 25, 10, 5));

        assertThat(mensagens(invalida)).containsExactlyInAnyOrder(
                "A área deve ser maior que 0", "A soma dos pesos deve ser 100");
    }

    @Test
    @DisplayName("CA-002-04: empresa sem região e CNPJ fora do formato")
    void empresa() {
        EmpresaRequest invalida = new EmpresaRequest("Alfa Ltda", "Alfa", "123", "contato@alfa.com",
                "(85) 99999-0000", Set.of());

        assertThat(mensagens(invalida)).containsExactlyInAnyOrder(
                "Informe o CNPJ com 14 dígitos, com ou sem pontuação", "Informe ao menos uma região de atuação");
    }

    @Test
    @DisplayName("Proposta válida e proposta sem marca com preço de 3 casas")
    void proposta() {
        PagamentoDto pagamento = new PagamentoDto(TipoPagamento.ENTRADA_MAIS_PARCELAS, 20, 10, false);
        LocalDate validade = LocalDate.now().plusDays(30);

        assertThat(mensagens(new PropostaRequest(5L, new BigDecimal("20000.00"), new BigDecimal("15000.00"), 45,
                pagamento, Set.of("Tigre"), validade, null))).isEmpty();
        assertThat(mensagens(new PropostaRequest(5L, new BigDecimal("20000.001"), new BigDecimal("15000.00"), 45,
                pagamento, Set.of(), validade, null))).containsExactlyInAnyOrder(
                "O preço do material deve ter até 2 casas decimais", "Informe pelo menos uma marca de material");
    }

    @Test
    @DisplayName("Dashboard administrativo com data inicial depois da final")
    void periodoDashboard() {
        assertThat(mensagens(new FiltroDashboardAdminRequest(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 11, 1), null)))
                .containsExactly("A data inicial deve ser anterior ou igual à final");
    }

    private static Set<String> mensagens(Object dto) {
        return validador.validate(dto).stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.toSet());
    }
}
