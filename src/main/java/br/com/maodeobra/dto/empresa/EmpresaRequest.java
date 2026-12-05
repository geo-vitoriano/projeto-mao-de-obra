package br.com.maodeobra.dto.empresa;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * Cadastro e alteração de empresa (RF-002-02, RF-002-03).
 * O formato do CNPJ é conferido aqui; os dígitos verificadores, na camada business (RN-002-01).
 */
public record EmpresaRequest(
        @NotBlank(message = "Informe a razão social")
        @Size(max = 150, message = "A razão social deve ter até 150 caracteres")
        String razaoSocial,

        @NotBlank(message = "Informe o nome fantasia")
        @Size(max = 150, message = "O nome fantasia deve ter até 150 caracteres")
        String nomeFantasia,

        @NotBlank(message = "Informe o CNPJ")
        @Pattern(regexp = "^\\d{2}\\.?\\d{3}\\.?\\d{3}/?\\d{4}-?\\d{2}$",
                message = "Informe o CNPJ com 14 dígitos, com ou sem pontuação")
        String cnpj,

        @NotBlank(message = "Informe o e-mail")
        @Email(message = "E-mail inválido")
        @Size(max = 160, message = "O e-mail deve ter até 160 caracteres")
        String email,

        @NotBlank(message = "Informe o telefone")
        @Pattern(regexp = "^[0-9 ()+-]{8,20}$", message = "Telefone inválido")
        String telefone,

        @NotEmpty(message = "Informe ao menos uma região de atuação")
        Set<@NotNull(message = "Região inválida") Long> regiaoIds) {
}
