# Spec 001 — Cadastro de usuários e autenticação

## 1. Contexto

Toda cotação pertence a um usuário. O backend não guarda sessão (documento arquitetural, seção 4): a autenticação usa token JWT enviado em cada requisição.

## 2. Histórias de usuário

- Como **cliente**, quero criar uma conta com nome, e-mail e senha, para solicitar cotações.
- Como **cliente**, quero entrar no sistema com e-mail e senha, para ver minhas cotações.
- Como **admin**, quero ter acesso às telas de administração, para cadastrar empresas e propostas.

## 3. Requisitos funcionais

| ID | Requisito |
| --- | --- |
| RF-001-01 | O sistema permite o cadastro de cliente com nome, e-mail e senha. |
| RF-001-02 | O sistema autentica o usuário por e-mail e senha e devolve um token de acesso (JWT). |
| RF-001-03 | O sistema renova o token de acesso por meio de um token de renovação (refresh token). |
| RF-001-04 | O sistema permite ao usuário sair (logout), invalidando o refresh token. |
| RF-001-05 | O sistema restringe cada endpoint ao perfil correto (`CLIENTE` ou `ADMIN`). |
| RF-001-06 | O usuário autenticado consulta e altera o próprio nome e senha. |

## 4. Regras de negócio

| ID | Regra |
| --- | --- |
| RN-001-01 | O e-mail é único no sistema e não diferencia maiúsculas de minúsculas. |
| RN-001-02 | A senha tem no mínimo 8 caracteres, com pelo menos uma letra e um número. |
| RN-001-03 | A senha é gravada apenas como hash (BCrypt); nunca é devolvida pela API. |
| RN-001-04 | O token de acesso vale 15 minutos; o refresh token vale 7 dias. |
| RN-001-05 | O cadastro público cria apenas usuários `CLIENTE`. Usuários `ADMIN` são criados por outro admin ou na carga inicial. |
| RN-001-06 | Após 5 tentativas de login erradas em 15 minutos, o e-mail fica bloqueado por 15 minutos. |

## 5. Critérios de aceitação

```gherkin
CA-001-01
Dado que não existe usuário com o e-mail "ana@exemplo.com"
Quando eu me cadastro com nome "Ana", e-mail "ana@exemplo.com" e senha "Senha123"
Então a conta é criada com o perfil CLIENTE
E a resposta não contém a senha

CA-001-02
Dado que já existe usuário com o e-mail "ana@exemplo.com"
Quando eu me cadastro com o e-mail "ANA@exemplo.com"
Então recebo o erro 409 "E-mail já cadastrado"

CA-001-03
Quando eu me cadastro com a senha "12345678"
Então recebo o erro 400 informando a regra da senha

CA-001-04
Dado que sou um cliente cadastrado
Quando faço login com e-mail e senha corretos
Então recebo um token de acesso e um refresh token

CA-001-05
Dado que errei a senha 5 vezes nos últimos 15 minutos
Quando tento fazer login com a senha correta
Então recebo o erro 429 e preciso esperar o fim do bloqueio

CA-001-06
Dado que estou autenticado como CLIENTE
Quando acesso um endpoint de administração
Então recebo o erro 403
```

## 6. Contrato da API (proposta)

| Método | Endpoint | Perfil | Descrição |
| --- | --- | --- | --- |
| POST | `/api/auth/cadastro` | público | Cria um cliente |
| POST | `/api/auth/login` | público | Devolve `accessToken` e `refreshToken` |
| POST | `/api/auth/refresh` | público | Troca o refresh token por um novo token de acesso |
| POST | `/api/auth/logout` | autenticado | Invalida o refresh token |
| GET | `/api/usuarios/me` | autenticado | Dados do usuário logado |
| PUT | `/api/usuarios/me` | autenticado | Altera nome e senha |

## 7. Fora do escopo

- Login social (Google, Facebook).
- Recuperação de senha por e-mail (candidata à próxima versão; depende da spec 008).
- Autenticação em dois fatores.

## 8. Questões em aberto

- **[A definir]** Recuperação de senha entra no MVP?
