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
            FE["Frontend · Nginx + Vue.js<br/>HTTPS e arquivos do Vue<br/>proxy /api · portas 80 e 443"]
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

    U -- "HTTPS" --> FE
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
| Apresentação | Frontend (Nginx + Vue.js) | Termina o HTTPS, entrega os arquivos do Vue e repassa as chamadas `/api` ao backend |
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
| Um container por responsabilidade | Frontend, backend, worker, RabbitMQ e PostgreSQL definidos num único `docker-compose.yml` |
| Uma só porta de entrada | O Nginx publica as portas 80 e 443; os demais containers ficam na rede interna |
| HTTPS | Certificado gratuito do Let's Encrypt no Nginx, com renovação automática |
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
| Servidor web | Nginx | HTTPS, arquivos estáticos do Vue e proxy reverso para a API |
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

O pipeline roda no GitHub Actions. Ele só publica no Docker Hub as imagens do frontend e do backend que passaram pelo Sonar, pelo Semgrep, pelo Cypress e pelo Trivy.

```mermaid
flowchart TB
    subgraph Q["Qualidade · em todo push e pull request"]
        direction LR
        S1["1. Build e testes<br/>Maven compila o projeto<br/>e roda os testes unitários"] --> S2["2. Análise estática<br/>SonarQube: quality gate<br/>Semgrep: SAST de segurança"] --> S3["3. Testes end-to-end<br/>Cypress testa os fluxos<br/>do usuário no navegador"]
    end
    subgraph I["Imagem Docker · segurança e publicação"]
        direction LR
        S4["4. Build das imagens<br/>Dockerfiles geram as imagens<br/>do frontend e do backend"] --> S5["5. Scan de segurança<br/>Trivy procura falhas nas<br/>dependências e nas imagens"] --> S6["6. Publicação (CD)<br/>push da tag prod no Docker Hub,<br/>só na branch main"]
    end
    subgraph P["Produção · VPS Hostinger, sem porta SSH aberta"]
        S7["7. Deploy por pull<br/>timer a cada 5 minutos"]
    end
    S3 --> S4
    S6 -- "a VPS busca a imagem" --> S7
```

Em pull requests, o pipeline roda as etapas 1 a 5 e não publica nada. Na branch `main`, ele roda as etapas 1 a 6, e a VPS faz a etapa 7 sozinha.

| Ferramenta | Critério para o pipeline passar |
| --- | --- |
| SonarQube | Quality gate aprovado |
| Cypress | Todos os testes end-to-end passam |
| Semgrep | Nenhum achado de severidade alta (ERROR) nas regras `p/java`, `p/javascript`, `p/secrets`, `p/dockerfile` e `p/github-actions` |
| Trivy | Nenhuma vulnerabilidade de severidade alta ou crítica (com correção publicada) nas dependências do frontend, nas imagens do frontend e do backend (pacotes do Alpine e bibliotecas Java), nem configuração de risco nos Dockerfiles, como container rodando como root |

O workflow precisa de três secrets no GitHub: `SONAR_TOKEN`, `DOCKERHUB_USERNAME` e `DOCKERHUB_TOKEN`.

A imagem do backend é publicada em `italo12346/mao-de-obra` no Docker Hub. A imagem do frontend já é construída e verificada pelo Trivy no pipeline, mas ainda não é publicada. Os dois containers rodam sem root; o Nginx escuta na porta 8080 dentro do container, e o host mapeia as portas públicas para ela. O workflow está em `.github/workflows/ci-cd.yml`; a etapa do Sonar e os testes do Cypress entram quando o projeto no Sonar e o frontend existirem.

### Deploy na VPS por pull, sem SSH

O GitHub Actions não acessa a VPS. Ele só publica as imagens aprovadas no Docker Hub com a tag `prod`, e a própria VPS busca as atualizações.

1. Um timer do systemd na VPS roda a cada 5 minutos.
2. Ele executa `docker compose pull`. Se houver imagem nova com a tag `prod`, executa `docker compose up -d`, que recria só os containers que mudaram.
3. Depois da atualização, o script confere o healthcheck do backend e manda um aviso (e-mail ou Telegram) com o resultado.

| Ponto | Como fica |
| --- | --- |
| Credenciais | O GitHub não guarda nenhuma chave da VPS; a VPS só tem um token de leitura do Docker Hub |
| Portas abertas | Apenas 80 e 443; a porta SSH fica fechada no firewall |
| Administração da VPS | Pelo console web da Hostinger |
| Voltar uma versão | Apontar a tag `prod` para a imagem anterior no Docker Hub; o timer aplica em até 5 minutos |
| Custo da abordagem | O deploy leva até 5 minutos e o resultado não aparece no GitHub Actions, só no aviso do script |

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
| Deploy por pull em vez de SSH | O GitHub não guarda chave da VPS e a porta SSH fica fechada; troca alguns minutos de atraso por menos superfície de ataque |

### Riscos

- **Dados das empresas:** sem empresas e propostas cadastradas, não há o que comparar. A forma de cadastro precisa ser definida cedo.
- **Propostas comparáveis:** se as empresas descreverem o serviço de formas diferentes, a comparação fica injusta. A cotação deve padronizar o que é pedido.

### Próximos passos

- [ ] Definir os pesos da regra de indicação
- [ ] Definir como empresas e propostas são cadastradas
- [ ] Criar as entidades, os repositórios e as migrações Flyway do modelo de dados
- [ ] Criar o projeto Vue.js e o Dockerfile do frontend com Nginx
- [ ] Criar o Dockerfile do backend e o `docker-compose.yml` com os cinco containers e a rede interna
- [ ] Configurar o RabbitMQ: filas, dead letter queue e o perfil `worker`
- [ ] Criar o workflow do GitHub Actions, publicando as imagens com a tag `prod` só na branch `main`
- [ ] Configurar o projeto no Sonar e os secrets do Docker Hub no GitHub
- [ ] Preparar a VPS na Hostinger: Docker, firewall só com as portas 80 e 443, domínio e certificado HTTPS
- [ ] Criar o timer de deploy na VPS e o aviso por e-mail ou Telegram
- [ ] Definir a rotina de backup do PostgreSQL fora da VPS
