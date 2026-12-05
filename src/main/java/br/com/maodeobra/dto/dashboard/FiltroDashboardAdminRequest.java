package br.com.maodeobra.dto.dashboard;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Período e região do dashboard administrativo, recebidos como parâmetros da URL.
 * Exemplo: {@code /api/admin/dashboard?de=2026-11-01&ate=2026-11-30&regiaoId=1}.
 * As duas datas entram no período (de 00:00 do primeiro dia até o fim do último dia).
 */
public record FiltroDashboardAdminRequest(
        @NotNull(message = "Informe a data inicial")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate de,

        @NotNull(message = "Informe a data final")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate ate,

        @Positive(message = "Região inválida")
        Long regiaoId) {

    @AssertTrue(message = "A data inicial deve ser anterior ou igual à final")
    public boolean isPeriodoValido() {
        return de == null || ate == null || !de.isAfter(ate);
    }
}
