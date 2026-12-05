# Spec 003 — Solicitação de cotação

## 1. Contexto

A cotação é o pedido do cliente: o que ele quer construir ou reformar, onde e com quais preferências. As empresas ativas da região são convidadas a enviar propostas (spec 004). Para que as propostas sejam comparáveis, a cotação padroniza o que é pedido (documento arquitetural, seção 9, riscos).

## 2. Histórias de usuário

- Como **cliente**, quero descrever a obra (tipo de serviço, tipo de imóvel, área, descrição), para receber propostas de empresas da minha região.
- Como **cliente**, quero informar minhas preferências (marcas de material, prazo desejado, forma de pagamento), para que a indicação leve isso em conta.
- Como **cliente**, quero acompanhar a situação das minhas cotações.
- Como **cliente**, quero cancelar uma cotação que não me interessa mais.

## 3. Requisitos funcionais

| ID | Requisito |
| --- | --- |
| RF-003-01 | O cliente cria cotação com: tipo de serviço, tipo de imóvel, região, área aproximada (m²), descrição e prazo para receber propostas. |
| RF-003-02 | O cliente informa preferências opcionais: marcas de material preferidas, prazo máximo desejado para a obra (dias) e forma de pagamento preferida. |
| RF-003-03 | O cliente ajusta os pesos dos critérios de indicação (spec 005); se não ajustar, valem os pesos padrão. |
| RF-003-04 | Ao criar a cotação, o sistema associa a ela todas as empresas ativas da região e publica o evento `cotacao.criada` (spec 008). |
| RF-003-05 | O cliente lista suas cotações, com filtro por situação, e consulta o detalhe de cada uma. |
| RF-003-06 | O cliente cancela uma cotação que ainda não teve escolha. |
| RF-003-07 | O sistema muda a cotação para `EXPIRADA` quando o prazo para propostas termina sem nenhuma proposta. |

## 4. Regras de negócio

| ID | Regra |
| --- | --- |
| RN-003-01 | Tipo de serviço: `CONSTRUCAO` ou `REFORMA`. Tipo de imóvel: `CASA`, `APARTAMENTO` ou `ESCRITORIO`. |
| RN-003-02 | A área deve ser maior que 0 e menor ou igual a 10.000 m². A descrição tem de 20 a 2.000 caracteres. |
| RN-003-03 | O prazo para receber propostas fica entre 3 e 30 dias a partir da criação. Padrão: 7 dias. |
| RN-003-04 | Só é possível criar cotação em região que tenha pelo menos uma empresa ativa. |
| RN-003-05 | Ciclo de vida da cotação: `ABERTA` → `CONCLUIDA` (cliente escolheu uma proposta) ou `CANCELADA` (cliente cancelou) ou `EXPIRADA` (prazo terminou sem propostas). `CONCLUIDA`, `CANCELADA` e `EXPIRADA` são finais. |
| RN-003-06 | Cotação com propostas continua `ABERTA` depois do prazo, até o cliente escolher ou cancelar. Depois do prazo, não entram novas propostas. |
| RN-003-07 | Um cliente vê e altera apenas as próprias cotações. |
| RN-003-08 | Um cliente pode ter no máximo 10 cotações `ABERTA` ao mesmo tempo. |

```mermaid
stateDiagram-v2
    [*] --> ABERTA: cliente cria
    ABERTA --> CONCLUIDA: cliente escolhe proposta
    ABERTA --> CANCELADA: cliente cancela
    ABERTA --> EXPIRADA: prazo termina sem propostas
    CONCLUIDA --> [*]
    CANCELADA --> [*]
    EXPIRADA --> [*]
```

## 5. Critérios de aceitação

```gherkin
CA-003-01
Dado que sou CLIENTE e a região "Fortaleza/CE" tem 3 empresas ativas
Quando crio uma cotação de REFORMA de CASA com 80 m² nessa região
Então a cotação é criada com situação ABERTA e prazo de propostas de 7 dias
E as 3 empresas ficam associadas à cotação
E o evento "cotacao.criada" é publicado

CA-003-02
Dado que a região "Sobral/CE" não tem empresas ativas
Quando crio uma cotação nessa região
Então recebo o erro 422 "Não há empresas atendendo esta região"

CA-003-03
Quando crio uma cotação com área 0
Então recebo o erro 400 informando a regra da área

CA-003-04
Dado que tenho uma cotação ABERTA sem escolha
Quando cancelo a cotação
Então a situação muda para CANCELADA

CA-003-05
Dado que tenho uma cotação CONCLUIDA
Quando tento cancelá-la
Então recebo o erro 422 "Cotação já finalizada"

CA-003-06
Dado que o prazo de propostas de uma cotação terminou e ela não recebeu propostas
Quando a rotina de expiração roda
Então a situação muda para EXPIRADA

CA-003-07
Dado que a cotação 42 pertence a outro cliente
Quando consulto a cotação 42
Então recebo o erro 404
```

## 6. Contrato da API (proposta)

| Método | Endpoint | Perfil | Descrição |
| --- | --- | --- | --- |
| POST | `/api/cotacoes` | CLIENTE | Cria cotação |
| GET | `/api/cotacoes` | CLIENTE | Lista as cotações do cliente (filtro `situacao`, paginação) |
| GET | `/api/cotacoes/{id}` | CLIENTE | Detalhe da cotação |
| PATCH | `/api/cotacoes/{id}/pesos` | CLIENTE | Ajusta os pesos dos critérios |
| POST | `/api/cotacoes/{id}/cancelamento` | CLIENTE | Cancela a cotação |
| GET | `/api/admin/cotacoes` | ADMIN | Lista todas as cotações (para registrar propostas) |

Exemplo de criação:

```json
{
  "tipoServico": "REFORMA",
  "tipoImovel": "CASA",
  "regiaoId": 1,
  "areaM2": 80,
  "descricao": "Reforma completa da cozinha e de dois banheiros.",
  "prazoPropostasDias": 7,
  "preferencias": {
    "marcas": ["Tigre", "Deca"],
    "prazoMaximoObraDias": 60,
    "formaPagamento": "PARCELADO"
  }
}
```

## 7. Fora do escopo

- Envio de fotos ou plantas da obra (candidato à próxima versão).
- Escolha manual de quais empresas recebem a cotação.
- Edição da cotação depois de criada (o cliente cancela e cria outra).

## 8. Questões em aberto

- **[A definir]** O cliente pode prorrogar o prazo de propostas?
- **[A definir]** Fotos da obra entram no MVP? Afetam armazenamento na VPS.
