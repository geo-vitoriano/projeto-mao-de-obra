# Spec 006 — Comparação e escolha da proposta

## 1. Contexto

O cliente vê todas as propostas da cotação, ordenadas pela regra de indicação (spec 005), compara e escolhe uma empresa. A escolha conclui a cotação.

## 2. Histórias de usuário

- Como **cliente**, quero ver todas as propostas lado a lado, para comparar preço, prazo, pagamento e marcas.
- Como **cliente**, quero filtrar e reordenar as propostas por um critério específico (por exemplo, só menor prazo).
- Como **cliente**, quero escolher uma proposta e receber os contatos da empresa.

## 3. Requisitos funcionais

| ID | Requisito |
| --- | --- |
| RF-006-01 | O sistema lista as propostas válidas da cotação na ordem do ranking, com nota final, notas por critério e selo de recomendada. |
| RF-006-02 | O cliente reordena a lista por preço total, prazo ou nota final, sem alterar o ranking oficial. |
| RF-006-03 | O cliente filtra propostas por prazo máximo, preço máximo e marca. |
| RF-006-04 | O cliente vê o detalhe de uma proposta: valores separados (material e mão de obra), forma de pagamento, marcas, validade e observações. |
| RF-006-05 | O cliente compara de 2 a 4 propostas lado a lado. |
| RF-006-06 | O cliente escolhe uma proposta, confirmando a ação. |
| RF-006-07 | Ao escolher, o sistema grava a escolha, muda a cotação para `CONCLUIDA`, mostra os contatos da empresa e publica o evento `proposta.escolhida` (spec 008). |
| RF-006-08 | O ADMIN vê o ranking de qualquer cotação na tela da cotação. Com **Sugerir**, o sistema destaca a 1ª colocada pela regra de indicação (spec 005) e mostra as notas por critério e os pesos. Com **Concluir**, o ADMIN conclui a cotação em nome do cliente, confirmando a ação, com a sugerida ou outra proposta válida. A conclusão segue as mesmas regras e efeitos da escolha do cliente (RF-006-07). |

## 4. Regras de negócio

| ID | Regra |
| --- | --- |
| RN-006-01 | Só o dono da cotação e o ADMIN veem as propostas dela. |
| RN-006-02 | Só é possível escolher proposta de cotação `ABERTA`. |
| RN-006-03 | Proposta vencida ou retirada não pode ser escolhida. |
| RN-006-04 | A escolha é única e definitiva: depois de `CONCLUIDA`, a cotação não aceita nova escolha. |
| RN-006-05 | O cliente (ou o ADMIN, RF-006-08) pode escolher qualquer proposta válida, não só as recomendadas. O sistema registra a posição da proposta escolhida no ranking (dado usado nos dashboards). |
| RN-006-06 | Os contatos completos da empresa (e-mail e telefone) só aparecem depois da escolha. |

## 5. Critérios de aceitação

```gherkin
CA-006-01
Dado que minha cotação ABERTA tem as propostas Alfa, Beta e Gama
Quando abro a lista de propostas
Então vejo as três na ordem do ranking, com nota final e selo de recomendada

CA-006-02
Dado a mesma lista
Quando reordeno por menor prazo
Então a ordem exibida muda, mas a posição no ranking de cada proposta continua a mesma

CA-006-03
Dado que escolho a proposta Beta, que está em 3º lugar no ranking
Quando confirmo a escolha
Então a cotação fica CONCLUIDA
E a escolha registra a posição 3
E vejo o e-mail e o telefone da "Construtora Beta"
E o evento "proposta.escolhida" é publicado

CA-006-04
Dado que minha cotação já está CONCLUIDA
Quando tento escolher outra proposta
Então recebo o erro 422 "Cotação já finalizada"

CA-006-05
Dado que a proposta Gama está vencida
Quando tento escolhê-la
Então recebo o erro 422 "Proposta vencida"
```

## 6. Contrato da API (proposta)

| Método | Endpoint | Perfil | Descrição |
| --- | --- | --- | --- |
| GET | `/api/cotacoes/{cotacaoId}/propostas` | CLIENTE | Lista com ranking; parâmetros `ordenarPor`, `precoMax`, `prazoMax`, `marca` |
| GET | `/api/cotacoes/{cotacaoId}/propostas/{id}` | CLIENTE | Detalhe da proposta |
| POST | `/api/cotacoes/{cotacaoId}/escolha` | CLIENTE | Corpo: `{ "propostaId": 31 }`. Devolve a cotação concluída e os contatos da empresa |

## 7. Fora do escopo

- Contratação, assinatura de contrato ou pagamento dentro do sistema.
- Desfazer a escolha.
- Chat entre cliente e empresa.

## 8. Questões em aberto

- **[A definir]** O cliente pode desfazer a escolha em um prazo curto (por exemplo, 24 horas)?
