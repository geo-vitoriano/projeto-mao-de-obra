# Spec 009 — Requisitos não funcionais

Valem para todas as specs. Derivam das boas práticas e do pipeline do [documento arquitetural](../documento-arquitetural.md) (seções 4 e 8).

## Segurança

| ID | Requisito |
| --- | --- |
| RNF-01 | Todo acesso externo usa HTTPS (Let's Encrypt no Nginx). HTTP redireciona para HTTPS. |
| RNF-02 | HTTP/HTTPS públicos usam as portas 80 e 443. Backend, worker, RabbitMQ e PostgreSQL ficam na rede interna do Docker. A porta SSH é permitida para deploy, somente com autenticação por chave (sem senha) e com restrição de origem sempre que possível. |
| RNF-03 | Senhas gravadas com BCrypt; tokens JWT assinados com chave guardada em variável de ambiente. |
| RNF-04 | Nenhuma senha, token ou chave no repositório. Configuração por variáveis de ambiente (`.env` fora do Git). |
| RNF-05 | Entradas validadas no backend (Bean Validation) e consultas só por JPA/parâmetros, sem SQL montado com texto do usuário. |
| RNF-06 | O pipeline falha se o Trivy encontrar vulnerabilidade de severidade alta ou crítica nas dependências ou nas imagens. |
| RNF-27 | O pipeline falha se o Semgrep (SAST) encontrar um achado de severidade alta no código. |
| RNF-07 | Cabeçalhos de segurança no Nginx: HSTS, `X-Content-Type-Options`, `X-Frame-Options` e Content-Security-Policy. |
| RNF-08 | Dados pessoais tratados conforme a LGPD: só o necessário é coletado e o usuário pode pedir a exclusão da conta. |

## Qualidade

| ID | Requisito |
| --- | --- |
| RNF-09 | Quality gate do SonarQube aprovado em todo pull request. |
| RNF-10 | Cobertura de testes de pelo menos 80% na camada `business` e 70% no backend como um todo. |
| RNF-11 | Cada critério de aceitação (CA) das specs tem um teste automatizado correspondente. |
| RNF-12 | Os fluxos principais (cadastro, login, criar cotação, comparar e escolher proposta) têm testes end-to-end no Cypress. |
| RNF-13 | As camadas seguem `controller` → `business` → `repository`; o controller não acessa o repository e as entidades não saem da API (só DTOs). |

## Desempenho e disponibilidade

| ID | Requisito |
| --- | --- |
| RNF-14 | 95% das requisições síncronas da API respondem em até 500 ms, com até 50 usuários simultâneos. |
| RNF-15 | O ranking de uma cotação com até 50 propostas é calculado em até 200 ms. |
| RNF-16 | As listagens são paginadas (padrão 20 itens, máximo 100). |
| RNF-17 | Disponibilidade alvo de 99% ao mês, limitada pela VPS única. |
| RNF-18 | Cada container tem healthcheck; o Docker Compose reinicia containers que falham (`restart: unless-stopped`). |

## Dados e operação

| ID | Requisito |
| --- | --- |
| RNF-19 | O esquema do banco é versionado com Flyway; `ddl-auto` fica desligado em produção. |
| RNF-20 | Backup diário do PostgreSQL, guardado fora da VPS, com retenção de 30 dias. Teste de restauração a cada mês. |
| RNF-21 | Logs em formato JSON na saída padrão dos containers, sem senhas, tokens ou dados pessoais. |
| RNF-22 | Em push para `main`, após a publicação bem-sucedida, o GitHub Actions conecta-se à VPS por SSH, baixa as imagens com a tag SHA completa do commit e executa `docker compose up -d --wait`. A chave SSH e a chave de host ficam em secrets; o `.env.production` não é enviado pelo workflow. |
| RNF-23 | A imagem de produção é identificada pela tag SHA completa do commit, permitindo selecionar e reimplantar uma versão anterior sem reconstruí-la. |

## Usabilidade

| ID | Requisito |
| --- | --- |
| RNF-24 | Interface responsiva: funciona de 360 px (celular) a 1920 px de largura. |
| RNF-25 | Interface em português do Brasil, com datas no formato dd/mm/aaaa e valores em R$. |
| RNF-26 | Acessibilidade conforme WCAG 2.1 nível AA nas telas do cliente: contraste, navegação por teclado e rótulos nos campos. |
