package br.com.maodeobra.business.empresa;

import br.com.maodeobra.business.Fixtures;
import br.com.maodeobra.business.regiao.RegiaoService;
import br.com.maodeobra.entity.Empresa;
import br.com.maodeobra.entity.Regiao;
import br.com.maodeobra.entity.enums.Uf;
import br.com.maodeobra.exception.ConflitoException;
import br.com.maodeobra.exception.DadosInvalidosException;
import br.com.maodeobra.exception.RegraNegocioException;
import br.com.maodeobra.repository.EmpresaRepository;
import br.com.maodeobra.repository.RegiaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Spec 002: empresas e regiões. */
class EmpresaServiceTest {

    private final EmpresaRepository empresaRepository = mock(EmpresaRepository.class);
    private final RegiaoRepository regiaoRepository = mock(RegiaoRepository.class);
    private final EmpresaService empresaService = new EmpresaService(empresaRepository, regiaoRepository);
    private final RegiaoService regiaoService = new RegiaoService(regiaoRepository, empresaRepository);
    private final Regiao fortaleza = Fixtures.regiao(1, "Fortaleza");

    @BeforeEach
    void preparar() {
        when(empresaRepository.save(any())).thenAnswer(chamada -> chamada.getArgument(0));
        when(regiaoRepository.save(any())).thenAnswer(chamada -> chamada.getArgument(0));
        when(regiaoRepository.findAllById(anyCollection())).thenReturn(List.of(fortaleza));
    }

    @Test
    @DisplayName("CA-002-01: cria empresa ativa, com CNPJ só em dígitos")
    void criaEmpresa() {
        Empresa empresa = empresaService.criar(dados("11.222.333/0001-81", Set.of(1L)));

        assertThat(empresa.isAtiva()).isTrue();
        assertThat(empresa.getCnpj()).isEqualTo("11222333000181");
        assertThat(empresa.getRegioes()).containsExactly(fortaleza);
        assertThat(empresa.getEmail()).isEqualTo("contato@alfa.com");
    }

    @Test
    @DisplayName("CA-002-02: CNPJ inválido")
    void cnpjInvalido() {
        assertThatThrownBy(() -> empresaService.criar(dados("11.111.111/1111-11", Set.of(1L))))
                .isInstanceOf(DadosInvalidosException.class)
                .hasMessage("CNPJ inválido");
    }

    @Test
    @DisplayName("CA-002-03: CNPJ já cadastrado")
    void cnpjDuplicado() {
        when(empresaRepository.existsByCnpj("11222333000181")).thenReturn(true);

        assertThatThrownBy(() -> empresaService.criar(dados("11222333000181", Set.of(1L))))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("CNPJ já cadastrado");
    }

    @Test
    @DisplayName("CA-002-04: empresa sem região")
    void semRegiao() {
        assertThatThrownBy(() -> empresaService.criar(dados("11222333000181", Set.of())))
                .isInstanceOf(DadosInvalidosException.class)
                .hasMessage("Informe ao menos uma região de atuação");
    }

    @Test
    @DisplayName("Não vincula região inativa")
    void regiaoInativa() {
        fortaleza.setAtiva(false);

        assertThatThrownBy(() -> empresaService.criar(dados("11222333000181", Set.of(1L))))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    @DisplayName("CA-002-06: região com empresas ativas não pode ser desativada")
    void desativarRegiaoComEmpresas() {
        when(regiaoRepository.findById(1L)).thenReturn(Optional.of(fortaleza));
        when(empresaRepository.existsByAtivaTrueAndRegioes_Id(1L)).thenReturn(true);

        assertThatThrownBy(() -> regiaoService.alterarSituacao(1L, false))
                .isInstanceOf(RegraNegocioException.class);
        assertThat(fortaleza.isAtiva()).isTrue();
    }

    @Test
    @DisplayName("RN-002-03: região repetida (cidade + UF)")
    void regiaoDuplicada() {
        when(regiaoRepository.existsByCidadeIgnoreCaseAndUf("Fortaleza", Uf.CE)).thenReturn(true);

        assertThatThrownBy(() -> regiaoService.criar("  Fortaleza ", Uf.CE))
                .isInstanceOf(ConflitoException.class);
    }

    private static DadosEmpresa dados(String cnpj, Set<Long> regioes) {
        return new DadosEmpresa("Alfa Construções Ltda", "Alfa", cnpj, "Contato@Alfa.com", "85999990000", regioes);
    }
}
