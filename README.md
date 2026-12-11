# projeto-mao-de-obra

Projeto Final do Curso de Pós Graduação da Unifor

## Objetivo

Criar uma aplicação para pessoas que investem em construção ou desejam reformar suas casas ou escritórios. Para que gastem menos, a aplicação faz a cotação de empresas de arquitetura e engenharia com base em informações de tomada de decisão, como:

- **Preço**
- **Forma de pagamento**
- **Prazo**
- **Região de atuação**

## Problema

Quem vai fazer uma reforma ou construção muitas vezes paga mais caro porque não conhece outras empresas que fazem o mesmo serviço com vantagem econômica.

## Solução

O sistema cota o serviço junto a várias empresas e, com base em uma regra de escolha que favorece o usuário, indica a melhor empresa para o serviço.

## Público-alvo

- Pessoas que vão construir ou reformar a casa
- Empresas e profissionais que vão reformar o escritório
- Investidores em construção civil

## Funcionamento (visão geral)

1. O usuário informa o serviço que deseja (construção ou reforma), a localização e as suas preferências.
2. O sistema busca empresas de arquitetura e engenharia que atendem a região informada.
3. As empresas são comparadas por preço, forma de pagamento e prazo.
4. A regra de escolha classifica as propostas e indica a mais vantajosa para o usuário.

## Arquitetura

Aplicação **monolítica**. A arquitetura completa (camadas, containers, fila, CI/CD e hospedagem) está em [docs/documento-arquitetural.md](docs/documento-arquitetural.md). As especificações funcionais estão em [docs/specs](docs/specs/README.md).

- **Backend:** Java 21, Spring Boot 4, Spring Security (JWT), Spring Data JPA
- **Frontend:** Vue.js 3, Vite, Vue Router, Tailwind CSS v4, Lucide Icons, Chart.js, servido pelo Nginx
- **Banco de dados:** PostgreSQL 17
- **Build:** Maven (wrapper `mvnw` incluído) e npm
- **CI/CD:** GitHub Actions, Semgrep (SAST), Trivy e Docker Hub

### Estrutura do repositório

```
projeto-mao-de-obra/
├── src/                  # Backend (Spring Boot)
├── frontend/             # Frontend (Vue.js + Tailwind CSS v4 + Nginx)
├── e2e/                  # Testes end-to-end (Cypress)
├── scripts/              # Script de massa de dados sintéticos (demo)
├── docs/                 # Documento arquitetural e specs (001 a 010)
├── AGENTS.md             # Regras e convenções para agentes de IA
├── .github/workflows/    # Pipeline de CI/CD
├── Dockerfile            # Imagem do backend
├── docker-compose.yml    # Banco, backend, frontend e proxy para os dois ambientes
└── .env.example          # Modelo de configuração (copie para .env)
```

### Estrutura de pacotes do backend

```
src/main/java/br/com/maodeobra/
├── MaoDeObraApplication.java   # Classe principal
├── controller/                 # Endpoints REST (@RestController)
├── business/                   # Regras de negócio (@Service): cotação e regra de escolha
├── repository/                 # Acesso a dados (Spring Data JPA)
├── entity/                     # Entidades JPA (@Entity)
├── dto/                        # Objetos de requisição/resposta
├── mapper/                     # Conversão entre entidades e DTOs
├── config/                     # Configurações (@Configuration)
└── exception/                  # Exceções e tratamento global de erros
```

Fluxo de uma requisição: `controller` → `business` → `repository` → PostgreSQL.

### Ver o protótipo (Docker Compose)

Sobe o sistema completo: **banco** (PostgreSQL), **backend** (imagem `italo12346/mao-de-obra:prod` do Docker Hub) e **frontend** (Vue.js + Nginx, pasta `frontend/`). Precisa só do Docker Desktop.

1. Copie o modelo de configuração e troque os valores (senha do banco, segredo JWT, admin inicial e, se a 8080 estiver ocupada, `WEB_PORTA`):
   ```
   copy .env.example .env        # Windows
   cp .env.example .env          # Linux/macOS
   ```
2. Baixe a versão mais recente do backend e suba tudo:
   ```
   docker compose pull
   docker compose up -d
   ```
3. Abra **http://localhost:8080** (ou a porta de `WEB_PORTA`) e entre com o `ADMIN_EMAIL` e a `ADMIN_SENHA` do `.env`.

Roteiro de teste:
1. **Admin:** em *Regiões*, cadastre uma cidade; em *Empresas*, cadastre pelo menos 2 empresas nessa região.
2. **Cliente:** saia, clique em *Criar conta de cliente* e crie uma cotação na região.
3. **Admin:** em *Cotações*, abra a cotação e registre as propostas das empresas.
4. **Cliente:** abra a cotação, veja o ranking, os gráficos e escolha uma empresa (os contatos aparecem depois da escolha).
5. **Admin:** veja o *Dashboard*.

A documentação da API (Swagger) fica em `/swagger-ui.html`, no mesmo endereço.

Comandos úteis: `docker compose logs -f api` (logs do backend), `docker compose up -d --build web` (depois de mudar o frontend), `docker compose down` (para, mantendo os dados), `docker compose down -v` (para e apaga os dados).

Para desenvolver o frontend com recarga automática: com o compose no ar, `cd frontend && npm install && npm run dev` e abra http://localhost:5173.

### Dados sintéticos para demonstração

Com o sistema rodando em `http://localhost:8080`, popule regiões, 3 empresas sintéticas, 1 cliente demo (`cliente.demo@maodeobra.com` / `Cliente1234`) e 1 cotação aberta com 3 propostas prontas para comparação:

```
node scripts/seed-demo.mjs
```

Para as telas e os dashboards terem volume, há também um histórico sintético de 6 meses: 8 regiões, 13 empresas, 10 clientes (`ana.lima@seed.example.com` … `joao.moura@seed.example.com`, senha `Cliente1234`) e 54 cotações em todas as situações (aberta, concluída, cancelada e expirada), com cerca de 130 propostas:

```
node scripts/seed-historico.mjs
```

O script cria tudo pela API, com as mesmas validações do sistema, e depois distribui as datas pelo banco (`psql` no container `db`), porque a API grava tudo com a data de hoje. Os dados são sempre os mesmos e rodar de novo não duplica nada. Com `--sem-datas`, ele pula o ajuste das datas. Os dois scripts podem rodar na mesma base. Para recomeçar do zero: `docker compose down -v && docker compose up -d`.

### Testes end-to-end (Cypress)

Com o sistema no ar e o seed executado:

```
cd e2e
npm install
npm test
```

Para abrir a interface visual do Cypress: `npm --prefix e2e run test:open`.

### Como executar sem Docker

1. Crie o banco no PostgreSQL:
   ```sql
   CREATE DATABASE maodeobra;
   ```
2. Se o usuário/senha forem diferentes de `postgres`/`postgres`, defina as variáveis `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`.
3. Defina `JWT_SEGREDO` com pelo menos 32 caracteres (obrigatório).
4. Rode a aplicação:
   ```
   ./mvnw spring-boot:run      # Linux/macOS
   mvnw.cmd spring-boot:run    # Windows
   ```

### Imagem Docker

A cada push na `main`, o GitHub Actions ([.github/workflows/ci-cd.yml](.github/workflows/ci-cd.yml)) roda os testes do backend, compila o frontend, analisa o código com Semgrep e procura vulnerabilidades com o Trivy: nas dependências do frontend, nos Dockerfiles (ex.: container como root) e nas duas imagens. Depois publica `italo12346/mao-de-obra` (backend) e `italo12346/mao-de-obra-frontend` no Docker Hub com as tags `prod` e `sha-<commit-completo>`, e atualiza a VPS Hostinger via SSH usando a tag imutável do commit. Pull requests fazem build e scan, mas não publicam imagens nem fazem deploy.

### Deploy na Hostinger via GitHub Actions

O passo a passo completo, incluindo criação e validação da chave SSH, secrets e preparação da VPS, está no [Guia de deploy na Hostinger](docs/deploy-hostinger.md).

O deploy automático roda somente após a publicação bem-sucedida das imagens em um push para `main`. O workflow envia `docker-compose.yml` e `Caddyfile` à VPS, baixa as imagens do commit e executa `docker compose up`. Não envia nem sobrescreve `.env.production`.

Prepare a VPS antes do primeiro deploy:

1. Instale Docker Engine com o plugin Docker Compose v2 e configure o firewall para SSH, HTTP (80) e HTTPS (443).
2. Crie um usuário dedicado ao deploy com acesso ao Docker Compose e configure uma chave SSH **sem senha** para esse usuário. Não use a senha de `root` compartilhada na conversa; troque-a e não a cadastre no GitHub.
3. Configure o DNS do domínio para apontar à VPS e crie `/opt/mao-de-obra/.env.production` a partir de [.env.production.example](.env.production.example), preenchendo os segredos e o domínio. Restrinja o arquivo (`chmod 600`). O usuário SSH precisa poder ler o arquivo e executar `docker compose`.
4. Gere uma chave Ed25519 dedicada às Actions (`ssh-keygen -t ed25519 -C github-actions-hostinger -f hostinger-deploy`); deixe a senha da chave vazia quando solicitado. Instale `hostinger-deploy.pub` em `~/.ssh/authorized_keys` do usuário de deploy. Cadastre o conteúdo da chave privada no secret do GitHub.
5. Valide a chave de host da VPS por um canal confiável antes de cadastrá-la. O secret `HOSTINGER_KNOWN_HOSTS` deve conter a linha `known_hosts` correspondente ao host e à porta SSH; não confie cegamente no resultado de `ssh-keyscan`.
6. No GitHub, em **Settings → Secrets and variables → Actions**, configure:

   | Secret | Conteúdo |
   | --- | --- |
   | `DOCKERHUB_USERNAME` | Usuário Docker Hub com permissão de publicação |
   | `DOCKERHUB_TOKEN` | Token Docker Hub com permissão de escrita nas imagens |
   | `DOCKERHUB_READ_USERNAME` | Usuário Docker Hub para leitura na VPS |
   | `DOCKERHUB_READ_TOKEN` | Token Docker Hub somente leitura |
   | `HOSTINGER_HOST` | Host ou IP da VPS |
   | `HOSTINGER_USER` | Usuário SSH dedicado ao deploy |
   | `HOSTINGER_SSH_PORT` | Porta SSH da VPS (normalmente `22`) |
   | `HOSTINGER_SSH_KEY` | Chave privada Ed25519 do deploy |
   | `HOSTINGER_KNOWN_HOSTS` | Chave de host previamente verificada |
   | `HOSTINGER_DEPLOY_PATH` | Diretório remoto; padrão recomendado `/opt/mao-de-obra` |

O usuário de deploy precisa ter permissão de escrita nesse diretório. Faça um push em `main` para iniciar o deploy e acompanhe o job `Deploy na Hostinger` em **Actions**. O job também valida a configuração Compose e aguarda os serviços ficarem prontos; erros de SSH, pull ou inicialização fazem o workflow falhar.

Para rodar a imagem:

```
docker run -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://<host>:5432/maodeobra \
  -e DB_USERNAME=postgres -e DB_PASSWORD=<senha> \
  -e JWT_SEGREDO=<segredo com 32+ caracteres> \
  italo12346/mao-de-obra:prod
```

O health check fica em `/actuator/health`. Senhas, tokens e chaves nunca entram no repositório: os tokens de publicação/leitura e os dados de conexão SSH ficam nos secrets do GitHub.

## Status

Protótipo funcional, rodando localmente com `docker compose`.

| Item | Situação |
| --- | --- |
| Backend: autenticação, regiões, empresas, cotações, propostas, regra de indicação, escolha e dashboards (specs 001 a 007) | Pronto |
| Frontend: telas do cliente e do administrador | Pronto |
| Swagger e admin inicial | Pronto |
| Pipeline: testes com PostgreSQL, SAST com o Semgrep, Trivy (dependências, configurações e imagens) e publicação das imagens do backend e frontend no Docker Hub | Pronto |
| Migrações do banco com Flyway (hoje o Hibernate cria as tabelas) | A fazer |
| Mensageria com RabbitMQ: avisos por e-mail e expiração automática das cotações (spec 008) | A fazer |
| Configuração de deploy na VPS Hostinger: Compose de produção e HTTPS automático | Pronta; falta executar na VPS |
| Job de deploy Hostinger no GitHub Actions | Implementado; depende da configuração da VPS e dos secrets do GitHub |
| Backup externo do PostgreSQL | A fazer |
| Sonar e testes end-to-end com Cypress no pipeline | A fazer |
