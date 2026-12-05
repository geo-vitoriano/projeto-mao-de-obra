# Spec 007 — Dashboards de apoio à decisão

## 1. Contexto

Os dashboards ajudam o cliente a decidir, mostrando em gráficos como as propostas de uma cotação se comparam. Um segundo painel, para o admin, acompanha o uso do sistema. Os dados agregados do painel do admin são consolidados pelo worker (spec 008), para não pesar na API.

## 2. Histórias de usuário

- Como **cliente**, quero ver em gráficos o preço, o prazo e a nota de cada proposta, para entender as diferenças de relance.
- Como **cliente**, quero ver quanto economizo escolhendo a proposta mais barata em vez da média.
- Como **admin**, quero acompanhar quantas cotações e propostas o sistema recebe e quantas viram escolha.

## 3. Requisitos funcionais

### Dashboard da cotação (cliente)

| ID | Requisito |
| --- | --- |
| RF-007-01 | Indicadores: número de propostas, menor, média e maior preço total, menor e maior prazo. |
| RF-007-02 | Economia potencial: diferença entre o preço médio e o menor preço, em R$ e em %. |
| RF-007-03 | Gráfico de barras com o preço total de cada proposta, separado em material e mão de obra (barras empilhadas). |
| RF-007-04 | Gráfico de dispersão preço × prazo, um ponto por proposta, com as recomendadas em destaque. |
| RF-007-05 | Gráfico de barras com a nota final de cada proposta, em ordem de ranking. |
| RF-007-06 | Os gráficos são calculados na hora, a partir das propostas válidas da cotação. |

### Dashboard administrativo

| ID | Requisito |
| --- | --- |
| RF-007-07 | Cotações por mês e por situação (abertas, concluídas, canceladas, expiradas). |
| RF-007-08 | Média de propostas por cotação e por região. |
| RF-007-09 | Taxa de conversão: cotações concluídas ÷ cotações finalizadas. |
| RF-007-10 | Posição média, no ranking, da proposta escolhida (mostra se os clientes seguem a indicação). |
| RF-007-11 | Os indicadores administrativos são consolidados pelo worker a cada hora e ao receber os eventos `proposta.escolhida` e `cotacao.cancelada`. |

## 4. Regras de negócio

| ID | Regra |
| --- | --- |
| RN-007-01 | O dashboard da cotação só aparece com pelo menos 2 propostas válidas. |
| RN-007-02 | Valores em reais com 2 casas decimais e separador brasileiro (R$ 35.000,00). |
| RN-007-03 | O dashboard administrativo mostra os dados consolidados mais recentes e a data/hora da última consolidação. |
| RN-007-04 | O cliente só vê dados das próprias cotações; o admin vê apenas dados agregados, sem dados pessoais de clientes. |

## 5. Critérios de aceitação

```gherkin
CA-007-01
Dado que minha cotação tem as propostas Alfa (R$ 35.000), Beta (R$ 30.000) e Gama (R$ 40.000)
Quando abro o dashboard da cotação
Então vejo menor preço R$ 30.000,00, média R$ 35.000,00 e maior R$ 40.000,00
E a economia potencial de R$ 5.000,00 (14,3%)

CA-007-02
Dado que minha cotação tem só 1 proposta válida
Quando abro o dashboard da cotação
Então vejo a mensagem "O comparativo aparece a partir de 2 propostas"

CA-007-03
Dado que sou ADMIN
Quando abro o dashboard administrativo
Então vejo os indicadores e a data/hora da última consolidação
E nenhum nome ou e-mail de cliente
```

## 6. Contrato da API (proposta)

| Método | Endpoint | Perfil | Descrição |
| --- | --- | --- | --- |
| GET | `/api/cotacoes/{cotacaoId}/dashboard` | CLIENTE | Indicadores e séries dos gráficos da cotação |
| GET | `/api/admin/dashboard` | ADMIN | Indicadores consolidados; parâmetros `de`, `ate`, `regiaoId` |

## 7. Fora do escopo

- Exportação dos dashboards em PDF ou planilha.
- Dashboards personalizáveis pelo usuário.

## 8. Questões em aberto

- **[A definir]** Biblioteca de gráficos no Vue.js (por exemplo, ECharts ou Chart.js).
