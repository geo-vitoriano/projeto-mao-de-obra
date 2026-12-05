package br.com.maodeobra.entity;

import br.com.maodeobra.entity.enums.TipoPagamento;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Forma de pagamento estruturada da proposta (RF-004-02).
 * As combinações válidas de tipo, entrada e parcelas (RN-004-06) são verificadas na camada business.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
public class FormaPagamento {

    @Enumerated(EnumType.STRING)
    @Column(name = "pagamento_tipo", nullable = false, length = 30)
    private TipoPagamento tipo;

    /** Percentual de entrada, de 0 a 100. */
    @Column(name = "pagamento_percentual_entrada", nullable = false)
    private int percentualEntrada;

    @Column(name = "pagamento_numero_parcelas", nullable = false)
    private int numeroParcelas;

    @Column(name = "pagamento_com_juros", nullable = false)
    private boolean comJuros;
}
