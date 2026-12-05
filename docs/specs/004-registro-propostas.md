# Spec 004 — Registro de propostas

## 1. Contexto

A proposta é a resposta de uma empresa a uma cotação. Ela guarda os quatro critérios de indicação: preço (material e mão de obra), prazo, forma de pagamento e marca do material (documento arquitetural, seções 3 e 7).

**Decisão padrão até nova definição:** no MVP, o `ADMIN` registra as propostas que as empresas enviam (por e-mail, telefone ou formulário externo). Quando houver o perfil `EMPRESA` (spec 002), a própria empresa usará os mesmos endpoints.

## 2. Histórias de usuário

- Como **admin**, quero registrar a proposta de uma empresa para uma cotação, para que o cliente possa compará-la.
- Como **admin**, quero corrigir uma proposta registrada com erro, enquanto a cotação estiver aberta.
- Como **cliente**, quero ver todas as propostas recebidas na minha cotação.

## 3. Requisitos funcionais

| ID | Requisito |
| --- | --- |
| RF-004-01 | O admin registra proposta com: empresa, preço do material, preço da mão de obra, prazo de conclusão (dias), forma de pagamento, marcas dos materiais, validade e observações. |
| RF-004-02 | A forma de pagamento é estruturada: tipo (`A_VISTA`, `PARCELADO`, `ENTRADA_MAIS_PARCELAS`), percentual de entrada, número de parcelas e se há juros. |
| RF-004-03 | O admin edita ou retira uma proposta enquanto a cotação estiver `ABERTA` e sem escolha. |
| RF-004-04 | Ao registrar a primeira proposta de uma cotação, o sistema publica o evento `proposta.registrada` (spec 008). |
| RF-004-05 | O cliente lista as propostas de sua cotação (detalhe e ranking na spec 006). |

## 4. Regras de negócio

| ID | Regra |
| --- | --- |
| RN-004-01 | Só empresas associadas à cotação (ativas na região no momento da criação) podem ter proposta nela. |
| RN-004-02 | Cada empresa tem no máximo uma proposta ativa por cotação. Uma nova proposta substitui a anterior, que fica no histórico. |
| RN-004-03 | Só entram propostas enquanto a cotação está `ABERTA` e dentro do prazo de propostas. |
| RN-004-04 | Preço do material ≥ 0 e preço da mão de obra > 0. Valores em `BigDecimal`, com 2 casas decimais. Preço total = material + mão de obra. |
| RN-004-05 | Prazo de conclusão entre 1 e 1.095 dias (3 anos). |
| RN-004-06 | `A_VISTA`: 1 parcela, entrada 100%. `PARCELADO`: 2 a 60 parcelas, entrada 0%. `ENTRADA_MAIS_PARCELAS`: entrada de 1% a 99% e 1 a 60 parcelas. |
| RN-004-07 | Pelo menos uma marca de material deve ser informada. |
| RN-004-08 | A validade da proposta é de no mínimo 7 dias. Proposta vencida aparece marcada e não pode ser escolhida. |

## 5. Critérios de aceitação

```gherkin
CA-004-01
Dado que a cotação 10 está ABERTA, dentro do prazo, e a "Construtora Alfa" está associada a ela
Quando registro uma proposta da "Construtora Alfa" com material R$ 20.000,00, mão de obra R$ 15.000,00 e prazo de 45 dias
Então a proposta é criada com preço total R$ 35.000,00

CA-004-02
Dado que a "Construtora Beta" não está associada à cotação 10
Quando registro uma proposta da "Construtora Beta" para a cotação 10
Então recebo o erro 422 "Empresa não participa desta cotação"

CA-004-03
Dado que a "Construtora Alfa" já tem proposta ativa na cotação 10
Quando registro uma nova proposta dela na mesma cotação
Então a nova proposta fica ativa e a anterior vai para o histórico

CA-004-04
Dado que o prazo de propostas da cotação 10 já terminou
Quando registro uma proposta
Então recebo o erro 422 "Prazo de propostas encerrado"

CA-004-05
Quando registro uma proposta PARCELADO com 1 parcela
Então recebo o erro 400 informando a regra da forma de pagamento
```

## 6. Contrato da API (proposta)

| Método | Endpoint | Perfil | Descrição |
| --- | --- | --- | --- |
| POST | `/api/admin/cotacoes/{cotacaoId}/propostas` | ADMIN | Registra proposta |
| PUT | `/api/admin/propostas/{id}` | ADMIN | Edita proposta |
| DELETE | `/api/admin/propostas/{id}` | ADMIN | Retira proposta (vai para o histórico) |
| GET | `/api/cotacoes/{cotacaoId}/propostas` | CLIENTE | Lista propostas da cotação com ranking (spec 006) |

Exemplo de registro:

```json
{
  "empresaId": 5,
  "precoMaterial": 20000.00,
  "precoMaoDeObra": 15000.00,
  "prazoConclusaoDias": 45,
  "pagamento": {
    "tipo": "ENTRADA_MAIS_PARCELAS",
    "percentualEntrada": 20,
    "numeroParcelas": 10,
    "comJuros": false
  },
  "marcas": ["Tigre", "Portobello"],
  "validadeAte": "2027-01-15",
  "observacoes": "Inclui descarte de entulho."
}
```

## 7. Fora do escopo

- Envio da proposta pela própria empresa (depende do perfil `EMPRESA`).
- Proposta detalhada por item (orçamento item a item).
- Negociação ou contraproposta entre cliente e empresa.

## 8. Questões em aberto

- **[A definir]** As empresas enviarão propostas pelo próprio sistema já no MVP?
- **[A definir]** As marcas serão texto livre ou uma lista cadastrada? Lista cadastrada facilita comparar com a preferência do cliente.
