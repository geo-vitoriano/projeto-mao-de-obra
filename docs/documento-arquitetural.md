# Documento Arquitetural — Sistema de Cotação de Obras

Atualizado em 04/12/2026

## 1. Objetivo do sistema

O sistema cria cotações e indica empresas que constroem ou reformam casas, para que o usuário compare as opções e escolha a melhor para ele.

Quem vai construir ou reformar muitas vezes paga mais caro por não conhecer outras empresas que fazem o mesmo serviço em condições melhores. O sistema reúne essas empresas em um só lugar e compara as propostas por critérios objetivos.

Este documento descreve a arquitetura do sistema: o escopo, a visão arquitetural, a stack, o modelo de dados inicial e o pipeline de CI/CD. O projeto é o trabalho final da Pós-Graduação da Unifor ([repositório](https://github.com/geo-vitoriano/projeto-mao-de-obra)).

## 2. Escopo e funcionalidades

O sistema não escolhe pelo usuário. Ele mostra todas as opções, destaca as mais vantajosas e deixa a decisão final com o usuário.

| Funcionalidade | Descrição |
| --- | --- |
| Solicitar cotação | O usuário informa o tipo de serviço (construção ou reforma), a região e as preferências. |
| Cadastro de empresas | Empresas de construção e reforma, com a região onde atuam. |
| Registro de propostas | Cada empresa tem uma proposta com preço do material, preço da mão de obra, prazo, forma de pagamento e marca do material. |
| Lista de opções | O usuário vê todas as propostas da cotação, ordenadas pelos critérios. |
| Indicação | O sistema aponta as propostas mais vantajosas para o usuário. |
| Dashboards | Gráficos que comparam as propostas e ajudam na escolha. |
| Escolha | O usuário seleciona a empresa e a escolha fica registrada na cotação. |

**Pergunta em aberto:** como as empresas e as propostas entram no sistema? Elas podem ser cadastradas por um administrador ou pela própria empresa.

## 3. Critérios de indicação

As propostas são comparadas por quatro critérios. A regra que combina esses critérios fica na camada de negócio (`business`) do backend.

| Critério | O que é comparado | Melhor para o usuário |
| --- | --- | --- |
| Preço do material e da mão de obra | Valor total da proposta, separado em material e mão de obra | Menor valor |
| Prazo de conclusão | Tempo para concluir a obra, em dias | Menor prazo |
| Forma de pagamento | Condições oferecidas: à vista, parcelado, número de parcelas, entrada | Condição mais flexível para o usuário |
| Marca do material | Marca dos principais materiais usados na obra | Marca de preferência do usuário |

**Pergunta em aberto:** qual é o peso de cada critério? Uma opção é dar uma nota a cada critério e somar com pesos que o próprio usuário ajusta, por exemplo: preço 50%, prazo 25%, pagamento 15% e marca 10%.

## 4. Visão arquitetural

O sistema é um monólito modular: o backend é um único projeto Spring Boot, organizado nas camadas do MVC. Na implantação, cada responsabilidade roda em seu próprio container Docker — frontend, backend, worker, fila e banco —, orquestrados pelo Docker Compose numa VPS da Hostinger.

```mermaid
flowchart TB
    subgraph EXT["Externo · fora da VPS"]
        U["Usuário<br/>navegador, desktop ou celular"]
        DH["Docker Hub<br/>imagens do GitHub Actions"]
    end

    subgraph VPS["VPS Hostinger · Docker Compose"]
        subgraph APRES["Apresentação · porta de entrada"]
            FE["Frontend · Nginx + Vue.js<br/>arquivos do Vue e proxy /api"]
            PX["Caddy<br/>HTTPS · portas 80 e 443"]
        end
        subgraph APP["Aplicação · regras de negócio"]
            BE["Backend · Spring Boot (API)<br/>REST, regras e indicação<br/>publica eventos na fila"]
            WK["Worker · Spring Boot<br/>mesma imagem, perfil worker<br/>notificações e dashboards"]
        end
        subgraph MSG["Mensageria · desacoplamento"]
            MQ["RabbitMQ<br/>filas de eventos assíncronos"]
        end
        subgraph DADOS["Dados · persistência"]
            DB[("PostgreSQL<br/>volume persistente e backup fora da VPS")]
        end
    end

    U -- "HTTPS" --> PX
    PX --> FE
    FE -- "/api" --> BE
    BE -- "publica" --> MQ
    MQ -- "consome" --> WK
    BE -- "JDBC" --> DB
    WK -- "JDBC" --> DB
    VPS -. "pull da tag prod" .-> DH
```

Só o Nginx recebe tráfego da internet. O backend, o worker, o RabbitMQ e o PostgreSQL ficam numa rede interna do Docker, sem porta exposta. As imagens vêm do Docker Hub, publicadas pelo GitHub Actions (seção 8).

| Camada | Container | Responsabilidade |
| --- | --- | --- |
| Apresentação | Caddy + Frontend (Nginx + Vue.js) | Caddy termina o HTTPS; Nginx entrega o Vue e repassa `/api` ao backend |
| Aplicação | Backend (Spring Boot) | API REST, validação, regras de negócio e regra de indicação; publica eventos na fila |
| Aplicação | Worker (Spring Boot) | Mesma imagem do backend com o perfil `worker`; consome a fila e faz o trabalho demorado: notificações e consolidação dos dashboards |
| Mensageria | RabbitMQ | Desacopla a API das tarefas assíncronas; guarda as mensagens até o worker processá-las |
| Dados | PostgreSQL | Fonte única dos dados; grava num volume persistente |

O padrão MVC se divide assim:

- **View:** a interface em Vue.js, no container do frontend. Ela só conversa com o backend pela API REST.
- **Controller:** os controllers REST do Spring Boot (pacote `controller`). Eles recebem as requisições da View, validam os dados e chamam a camada de negócio.
- **Model:** as entidades (`entity`), as regras de negócio (`business`) e o acesso a dados (`repository`).

As camadas do backend seguem uma ordem fixa: `controller` → `business` → `repository` → PostgreSQL. O controller nunca acessa o repository direto, e as entidades não saem da API: a troca de dados com a View usa DTOs (`dto`), convertidos pelo pacote `mapper`.

Por que monólito: o projeto tem uma equipe pequena e um domínio único (cotação). Um monólito tem um só build, um só deploy e um só banco, o que reduz o custo de operação. A divisão em pacotes permite separar módulos no futuro, se for preciso.

### Boas práticas adotadas

| Prática | Como fica na solução |
| --- | --- |
| Um container por responsabilidade | Serviços dos dois ambientes no `docker-compose.yml`, configurados pelos arquivos de ambiente e pelo perfil de produção |
| Uma só porta de entrada | O Caddy publica as portas 80 e 443; os demais containers ficam na rede interna |
| HTTPS | Certificado gratuito do Let's Encrypt no Caddy, com renovação automática |
| Backend sem estado | Autenticação por token (JWT), sem sessão no servidor; permite subir mais instâncias do backend |
| Processamento assíncrono | Tarefas demoradas vão para o RabbitMQ e o worker as executa; a API responde rápido ao usuário |
| Mensagens confiáveis | Filas duráveis, confirmação de processamento (ack) e fila de mensagens com erro (dead letter queue) |
| Banco protegido | PostgreSQL sem porta exposta, dados num volume Docker e backup diário fora da VPS |
| Migrações versionadas | Flyway versiona o esquema do banco; `ddl-auto` fica desligado em produção |
| Configuração fora do código | Senhas e tokens em variáveis de ambiente, num arquivo `.env` que não entra no Git |
| Saúde dos containers | Spring Boot Actuator expõe `/actuator/health`, usado no healthcheck do Docker Compose |
| Imagens versionadas | Cada versão gera imagens com tag própria no Docker Hub; voltar uma versão é trocar a tag |

A fila entra só onde há trabalho que o usuário não precisa esperar. Criar a cotação e calcular a indicação continuam síncronos, porque o usuário precisa ver o resultado na hora.

## 5. Stack tecnológica

| Camada | Tecnologia | Papel |
| --- | --- | --- |
| Frontend (View) | Vue.js | Telas de cotação, lista de propostas e dashboards |
| Servidor web | Caddy + Nginx | Caddy gerencia HTTPS; Nginx serve o Vue e faz proxy reverso para a API |
| Backend | Java 21 + Spring Boot | API REST, regras de negócio e regra de indicação |
| Persistência | Spring Data JPA + Flyway | Acesso ao banco e migrações versionadas do esquema |
| Banco de dados | PostgreSQL | Empresas, cotações, propostas e escolhas |
| Mensageria | RabbitMQ (Spring AMQP) | Fila das tarefas assíncronas: notificações e consolidação dos dashboards |
| Build | Maven | Compilação, testes e empacotamento do JAR |
| Análise estática | SonarQube / SonarCloud | Qualidade do código, cobertura de testes e code smells |
| Testes end-to-end | Cypress | Testes dos fluxos do usuário pelo navegador |
| Segurança (SAST) | Semgrep | Falhas de segurança no código Java, JavaScript, Dockerfile e workflows (injeção, segredos no código, configurações fracas) |
| Segurança | Trivy | Vulnerabilidades nas dependências e nas imagens Docker |
| CI/CD | GitHub Actions | Pipeline de build, testes, análise e publicação |
| Registro de imagens | Docker Hub | Armazena as imagens do frontend e do backend |
| Hospedagem | VPS Hostinger + Docker Compose | Roda os cinco containers em produção |

## 6. Componentes e fluxo de uma cotação

```mermaid
flowchart LR
    U["Usuário<br/>(navegador)"] -- "HTTP / JSON" --> V["View · Vue.js<br/>telas e dashboards<br/>servidos pelo Nginx"]
    V --> C["Controller<br/>API REST e DTOs<br/>valida a entrada"]
    C --> B["Business<br/>cotação e regra<br/>de indicação"]
    B --> R["Repository<br/>Spring Data JPA<br/>e entidades"]
    R -- "SQL" --> P[("PostgreSQL")]
```

A View só conversa com a API. A regra de indicação fica isolada na camada `business`.

Uma cotação percorre estes passos:

1. O usuário preenche a cotação na tela em Vue.js: tipo de serviço, região e preferências.
2. A View envia os dados à API REST. O controller valida o DTO e chama a camada de negócio.
3. A camada `business` busca, pelo `repository`, as empresas que atuam na região e as propostas delas.
4. A regra de indicação avalia cada proposta pelos quatro critérios e ordena o resultado.
5. A View mostra a lista de propostas e os dashboards.
6. O usuário escolhe uma empresa, e a escolha é gravada na cotação.

## 7. Modelo de dados inicial

O modelo tem cinco entidades. A proposta é o centro do modelo, porque guarda os quatro critérios de indicação. Este é um ponto de partida e deve evoluir junto com o código.

| Entidade | Principais campos | Relacionamentos |
| --- | --- | --- |
| Usuario | nome, e-mail, senha | Tem várias cotações |
| Empresa | razão social, CNPJ, contato | Atua em várias regiões; tem várias propostas |
| Regiao | cidade, estado | Ligada a várias empresas (N:N) |
| Cotacao | tipo de serviço (construção ou reforma), descrição, data, status | Pertence a um usuário e a uma região; tem várias propostas; guarda a proposta escolhida |
| Proposta | preço do material, preço da mão de obra, prazo em dias, forma de pagamento, marca do material | Pertence a uma cotação e a uma empresa |

Os valores em dinheiro usam `NUMERIC(12,2)` no PostgreSQL e `BigDecimal` no Java, para evitar erros de arredondamento.

## 8. Pipeline de CI/CD

O pipeline roda no GitHub Actions: executa os testes do backend e o build do frontend, analisa o código com Semgrep, constrói as imagens e procura vulnerabilidades com Trivy. Só publica as imagens aprovadas no Docker Hub em pushes na branch `main`.

```mermaid
flowchart TB
    subgraph Q["Qualidade · em todo push e pull request"]
        direction LR
        S1["1. Build e testes<br/>Maven + PostgreSQL<br/>e build npm do frontend"] --> S2["2. Análise estática<br/>Semgrep: SAST de segurança"]
    end
    subgraph I["Imagem Docker · segurança e publicação"]
        S3["3. Build das imagens<br/>Dockerfiles geram as imagens<br/>do frontend e do backend"] --> S4["4. Scan de segurança<br/>Trivy procura falhas nas<br/>duas imagens"] --> S5["5. Publicação (CD)<br/>tags prod e sha no Docker Hub,<br/>só na branch main"]
    end
    subgraph P["Produção · VPS Hostinger"]
        S6["6. Deploy via SSH<br/>placeholder sempre ignorado; implementação futura"]
    end
    S2 --> S3
    S5 --> S6
```

Em pull requests, o pipeline roda as etapas 1 a 4 e não publica nada. Na branch `main`, ele roda as etapas 1 a 5. O job de deploy é apenas um placeholder, sempre ignorado e sem comandos de acesso à VPS.

| Ferramenta | Critério para o pipeline passar |
| --- | --- |
| Semgrep | Nenhum achado de severidade alta (ERROR) nas regras `p/java`, `p/javascript`, `p/secrets`, `p/dockerfile` e `p/github-actions` |
| Trivy | Nenhuma vulnerabilidade corrigível de severidade alta ou crítica nas dependências do frontend e nas imagens do backend e do frontend (achados sem correção disponível são ignorados), nem configuração de risco nos Dockerfiles, como container rodando como root |

O workflow precisa dos secrets `DOCKERHUB_USERNAME` e `DOCKERHUB_TOKEN` no GitHub; o token precisa de permissão de escrita nos dois repositórios de imagem. Sonar e Cypress ainda não estão configurados no pipeline atual.

As imagens do backend e do frontend são publicadas, com as tags `prod` e `sha-<commit>`, respectivamente em `italo12346/mao-de-obra` e `italo12346/mao-de-obra-frontend` no Docker Hub. Os dois containers rodam sem root; o Nginx do frontend escuta na porta 8080 dentro do container, e o Caddy (ou o host, em desenvolvimento) encaminha para ela. O workflow está em `.github/workflows/ci-cd.yml`.

### Deploy na VPS via GitHub Actions

O job `deploy-hostinger` depende da publicação das imagens, mas está explicitamente configurado para ser sempre ignorado (`if: false`). Ele não valida credenciais nem se conecta à VPS; o deploy ainda não foi implementado.

Na implementação futura, definir as variáveis de conexão SSH à VPS, armazenar a chave privada e a chave de host verificada em secrets, e configurar na VPS o `docker-compose.yml`, `.env.production` e autenticação somente de leitura no Docker Hub. O deploy planejado executará `docker compose pull` e `docker compose up -d` após a publicação bem-sucedida das imagens.

| Ponto | Como fica |
| --- | --- |
| Estado atual | Placeholder no workflow, sempre ignorado e sem operação de deploy |
| A implementar | Acesso SSH restrito, autenticação de leitura no Docker Hub e atualização do Compose |
| Resultado futuro | O status do deploy ficará visível no GitHub Actions |
| Reversão | Reimplantar as imagens da versão anterior e atualizar os serviços novamente |

## 9. Decisões, riscos e próximos passos

| Decisão | Motivo |
| --- | --- |
| Monólito em vez de microsserviços | Equipe pequena e domínio único: um só código de backend e um banco |
| Frontend em container próprio, com Nginx | Separa responsabilidades: o Nginx cuida de HTTPS e arquivos estáticos, e o backend só da API |
| Fila com RabbitMQ | Tarefas demoradas não travam a API; é leve para uma VPS e se integra ao Spring pelo Spring AMQP (Kafka seria grande demais para esse volume) |
| Worker com a mesma imagem do backend | Mantém um só código e separa o processamento assíncrono da API |
| DTOs entre a API e a View | As entidades do banco não ficam expostas e podem mudar sem quebrar o frontend |
| Regra de indicação na camada `business` | A regra fica em um só lugar e pode ser testada sem banco e sem tela |
| Credenciais por variáveis de ambiente | Senhas do banco e tokens do Sonar e do Docker Hub não entram no repositório |
| VPS na Hostinger com Docker Compose | Controle total do servidor a custo fixo; as mesmas imagens do Docker Hub rodam na VPS |
| Deploy acionado pelo GitHub Actions via SSH | Modelo planejado; job placeholder permanece ignorado até que o acesso e os comandos de deploy sejam implementados |

### Riscos

- **Dados das empresas:** sem empresas e propostas cadastradas, não há o que comparar. A forma de cadastro precisa ser definida cedo.
- **Propostas comparáveis:** se as empresas descreverem o serviço de formas diferentes, a comparação fica injusta. A cotação deve padronizar o que é pedido.

### Próximos passos

- [ ] Definir os pesos da regra de indicação
- [ ] Definir como empresas e propostas são cadastradas
- [ ] Criar as entidades, os repositórios e as migrações Flyway do modelo de dados
- [ ] Criar o projeto Vue.js e o Dockerfile do frontend com Nginx
- [x] Criar os Dockerfiles e os Compose base/overrides para banco, backend, frontend e proxy HTTPS
- [ ] Configurar o RabbitMQ: filas, dead letter queue e o perfil `worker`
- [ ] Criar o workflow do GitHub Actions, publicando as imagens com a tag `prod` só na branch `main`
- [ ] Configurar o projeto no Sonar e os secrets do Docker Hub no GitHub
- [ ] Preparar a VPS na Hostinger: Docker, firewall para HTTP/HTTPS e SSH restrito, domínio e certificado HTTPS
- [ ] Implementar o deploy via SSH no GitHub Actions após obter acesso à VPS
- [ ] Definir a rotina de backup do PostgreSQL fora da VPS
