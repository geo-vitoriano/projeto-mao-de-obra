package br.com.maodeobra.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Primeiro administrador, criado ao subir a aplicação quando ainda não existe nenhum ADMIN
 * (RN-001-05: depois disso, só um ADMIN cria outro). Lido de {@code app.admin-inicial.*},
 * que vem das variáveis ADMIN_EMAIL, ADMIN_NOME e ADMIN_SENHA. Sem e-mail, nada é criado.
 */
@ConfigurationProperties(prefix = "app.admin-inicial")
public record AdminInicialProperties(
        String email,
        @DefaultValue("Administrador") String nome,
        String senha) {

    public boolean configurado() {
        return email != null && !email.isBlank();
    }

    @Override
    public String toString() {
        return "AdminInicialProperties[email=" + email + ", nome=" + nome + ", senha=***]";
    }
}
