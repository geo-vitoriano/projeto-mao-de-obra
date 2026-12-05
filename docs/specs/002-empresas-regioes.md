# Spec 002 — Cadastro de empresas e regiões

## 1. Contexto

Sem empresas cadastradas não há o que comparar (documento arquitetural, seção 9, riscos). Cada empresa atua em uma ou mais regiões; a região define quais empresas participam de uma cotação.

**Decisão padrão até nova definição:** no MVP, as empresas são cadastradas pelo `ADMIN`. O autocadastro da empresa fica para uma versão futura.

## 2. Histórias de usuário

- Como **admin**, quero cadastrar uma empresa com seus dados e regiões de atuação, para que ela receba cotações.
- Como **admin**, quero desativar uma empresa, para que ela deixe de aparecer em novas cotações sem perder o histórico.
- Como **admin**, quero manter a lista de regiões (cidade e estado), para padronizar onde as empresas atuam.
- Como **cliente**, quero ver os dados de contato da empresa que escolhi.

## 3. Requisitos funcionais

| ID | Requisito |
| --- | --- |
| RF-002-01 | O admin cadastra, edita, lista e consulta regiões (cidade e UF). |
| RF-002-02 | O admin cadastra empresa com razão social, nome fantasia, CNPJ, e-mail, telefone e regiões de atuação. |
| RF-002-03 | O admin edita os dados e as regiões de uma empresa. |
| RF-002-04 | O admin ativa e desativa empresas. |
| RF-002-05 | O admin lista empresas com filtro por região, situação (ativa/inativa) e busca por nome ou CNPJ, com paginação. |
| RF-002-06 | O cliente vê nome fantasia e contato da empresa nas propostas de suas cotações. |

## 4. Regras de negócio

| ID | Regra |
| --- | --- |
| RN-002-01 | O CNPJ é obrigatório, único e validado pelos dígitos verificadores. É gravado só com números. |
| RN-002-02 | Uma empresa precisa de pelo menos uma região de atuação. |
| RN-002-03 | A região é única pelo par cidade + UF. A UF é uma das 27 siglas brasileiras. |
| RN-002-04 | Empresa e região nunca são apagadas fisicamente; apenas desativadas, para preservar o histórico das cotações. |
| RN-002-05 | Empresa inativa não recebe novas cotações nem novas propostas, mas suas propostas antigas continuam visíveis. |
| RN-002-06 | Uma região com empresas ativas não pode ser desativada. |

## 5. Critérios de aceitação

```gherkin
CA-002-01
Dado que sou ADMIN e existe a região "Fortaleza/CE"
Quando cadastro a empresa "Construtora Alfa" com CNPJ válido e região "Fortaleza/CE"
Então a empresa é criada como ativa

CA-002-02
Quando cadastro uma empresa com CNPJ "11.111.111/1111-11"
Então recebo o erro 400 "CNPJ inválido"

CA-002-03
Dado que já existe empresa com o CNPJ informado
Quando cadastro outra empresa com o mesmo CNPJ
Então recebo o erro 409 "CNPJ já cadastrado"

CA-002-04
Quando cadastro uma empresa sem nenhuma região
Então recebo o erro 400 "Informe ao menos uma região de atuação"

CA-002-05
Dado que a empresa "Construtora Alfa" está inativa
Quando um cliente cria uma cotação na região dela
Então a "Construtora Alfa" não participa da cotação

CA-002-06
Dado que a região "Fortaleza/CE" tem empresas ativas
Quando tento desativar essa região
Então recebo o erro 422 explicando que há empresas ativas
```

## 6. Contrato da API (proposta)

| Método | Endpoint | Perfil | Descrição |
| --- | --- | --- | --- |
| GET | `/api/regioes` | autenticado | Lista regiões ativas (usada também no formulário de cotação) |
| POST | `/api/admin/regioes` | ADMIN | Cria região |
| PUT | `/api/admin/regioes/{id}` | ADMIN | Edita região |
| PATCH | `/api/admin/regioes/{id}/situacao` | ADMIN | Ativa ou desativa |
| GET | `/api/admin/empresas` | ADMIN | Lista com filtros e paginação |
| GET | `/api/admin/empresas/{id}` | ADMIN | Detalhe |
| POST | `/api/admin/empresas` | ADMIN | Cria empresa |
| PUT | `/api/admin/empresas/{id}` | ADMIN | Edita empresa |
| PATCH | `/api/admin/empresas/{id}/situacao` | ADMIN | Ativa ou desativa |

## 7. Fora do escopo

- Autocadastro da empresa e perfil `EMPRESA` (próxima versão).
- Avaliação ou nota das empresas pelos clientes.
- Consulta automática do CNPJ na Receita Federal.

## 8. Questões em aberto

- **[A definir]** As empresas se cadastram sozinhas no futuro? Se sim, quem aprova o cadastro?
- **[A definir]** A região é só cidade/UF ou também bairro/raio de atendimento?
