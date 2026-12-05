# Spec 005 — Regra de indicação

## 1. Contexto

A regra de indicação dá uma nota de 0 a 100 a cada proposta de uma cotação, combinando os quatro critérios com pesos. A nota ordena as propostas e destaca as mais vantajosas, mas **a escolha é sempre do cliente** (documento arquitetural, seção 2).

A regra fica isolada na camada `business` (pacote `br.com.maodeobra.business`), sem dependência de banco ou tela, para ser testada com testes unitários.

> **[A definir]** Os pesos e as fórmulas abaixo são a proposta padrão. Devem ser validados antes da implementação final.

## 2. Histórias de usuário

- Como **cliente**, quero ver as propostas ordenadas da mais vantajosa para a menos vantajosa.
- Como **cliente**, quero entender por que uma proposta ficou à frente de outra (nota por critério).
- Como **cliente**, quero dar mais peso ao critério que importa mais para mim (por exemplo, prazo).

## 3. Requisitos funcionais

| ID | Requisito |
| --- | --- |
| RF-005-01 | O sistema calcula, para cada proposta válida, uma nota parcial de 0 a 1 por critério e uma nota final de 0 a 100. |
| RF-005-02 | O sistema ordena as propostas pela nota final, da maior para a menor. |
| RF-005-03 | O sistema marca como **recomendadas** as até 3 primeiras propostas da ordenação. |
| RF-005-04 | O sistema devolve, junto com cada proposta, as notas parciais e os pesos usados. |
| RF-005-05 | O cliente altera os pesos da cotação, e o ranking é recalculado na hora. |

## 4. Regras de negócio

### Pesos

| ID | Regra |
| --- | --- |
| RN-005-01 | Pesos padrão: preço 50%, prazo 25%, pagamento 15%, marca 10%. |
| RN-005-02 | Os pesos são inteiros de 0 a 100 e a soma deve ser 100. |
| RN-005-03 | Se o cliente não informou marcas preferidas, o peso da marca é redistribuído entre os outros critérios, na proporção dos pesos deles. |

### Notas por critério (0 a 1)

| ID | Critério | Fórmula |
| --- | --- | --- |
| RN-005-04 | Preço | `menor preço total entre as propostas ÷ preço total da proposta` |
| RN-005-05 | Prazo | `menor prazo entre as propostas ÷ prazo da proposta`. Se o cliente informou prazo máximo e a proposta passa dele, a nota de prazo é multiplicada por 0,5. |
| RN-005-06 | Pagamento | `0,4 × (1 − entrada% ÷ 100) + 0,6 × (min(parcelas, 12) ÷ 12)`. Se houver juros, a nota é multiplicada por 0,8. Se a forma de pagamento for a preferida do cliente, soma 0,1 (limitado a 1). |
| RN-005-07 | Marca | `marcas da proposta que estão nas preferências ÷ total de marcas preferidas pelo cliente` |

### Nota final e desempate

| ID | Regra |
| --- | --- |
| RN-005-08 | Nota final = `100 × Σ (nota do critério × peso do critério ÷ 100)`, arredondada a 1 casa decimal. |
| RN-005-09 | Desempate, nesta ordem: menor preço total, menor prazo, proposta registrada primeiro. |
| RN-005-10 | Propostas retiradas ou vencidas não entram no cálculo (nem nos mínimos de preço e prazo). |
| RN-005-11 | Com uma única proposta válida, ela recebe nota 100 em preço e prazo. |

### Exemplo

Pesos padrão, cliente prefere as marcas Tigre e Deca, sem prazo máximo:

| Proposta | Preço total | Prazo | Pagamento | Marcas | Nota preço | Nota prazo | Nota pagamento | Nota marca | **Nota final** |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Alfa | R$ 35.000 | 45 dias | 20% + 10x sem juros | Tigre | 0,857 | 1,000 | 0,820 | 0,5 | **85,2** |
| Gama | R$ 40.000 | 50 dias | 12x sem juros | Deca | 0,750 | 0,900 | 1,000 | 0,5 | **80,0** |
| Beta | R$ 30.000 | 60 dias | à vista | Tigre, Deca | 1,000 | 0,750 | 0,050 | 1,0 | **79,5** |

Cálculo da Alfa: preço 30.000 ÷ 35.000 = 0,857; prazo 45 ÷ 45 = 1; pagamento 0,4 × 0,8 + 0,6 × (10 ÷ 12) = 0,820; marca 1 ÷ 2 = 0,5. Nota final = 100 × (0,857 × 0,50 + 1 × 0,25 + 0,820 × 0,15 + 0,5 × 0,10) = 85,2.

A Beta tem o menor preço, mas fica em 3º lugar porque só aceita pagamento à vista e tem o maior prazo. Esse é o tipo de diferença que o cliente precisa ver nas notas por critério.

## 5. Critérios de aceitação

```gherkin
CA-005-01
Dado as propostas Alfa, Beta e Gama do exemplo e os pesos padrão
Quando o ranking é calculado
Então a ordem é Alfa (85,2), Gama (80,0), Beta (79,5)
E as três são marcadas como recomendadas

CA-005-02
Dado o mesmo cenário
Quando o cliente muda os pesos para preço 80, prazo 10, pagamento 5, marca 5
Então a ordem passa a ser Beta (92,8), Alfa (85,2), Gama (76,5)

CA-005-03
Quando o cliente informa pesos que somam 90
Então recebe o erro 400 "A soma dos pesos deve ser 100"

CA-005-04
Dado que o cliente não informou marcas preferidas
Quando o ranking é calculado com os pesos padrão
Então os pesos efetivos são preço 55,6, prazo 27,8, pagamento 16,7 e marca 0

CA-005-05
Dado duas propostas com a mesma nota final
Quando o ranking é calculado
Então fica à frente a de menor preço total

CA-005-06
Dado que a proposta Beta está vencida
Quando o ranking é calculado
Então Beta não aparece no ranking e o menor preço passa a ser o da Alfa
```

## 6. Contrato da API (proposta)

O ranking é devolvido em `GET /api/cotacoes/{cotacaoId}/propostas` (spec 006). Cada item traz:

```json
{
  "propostaId": 31,
  "empresa": "Construtora Alfa",
  "posicao": 1,
  "recomendada": true,
  "notaFinal": 85.2,
  "notas": { "preco": 0.857, "prazo": 1.0, "pagamento": 0.82, "marca": 0.5 },
  "pesos": { "preco": 50, "prazo": 25, "pagamento": 15, "marca": 10 }
}
```

## 7. Fora do escopo

- Aprendizado de máquina ou recomendação com base no histórico de escolhas.
- Avaliação de qualidade ou reputação da empresa como critério.

## 8. Questões em aberto

- **[A definir]** Validar os pesos padrão e as fórmulas de pagamento e marca com usuários reais.
- **[A definir]** Quantas propostas são destacadas como recomendadas: 3 ou só a primeira?
