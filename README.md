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
- **Frontend:** Vue.js 3, Vite, Vue Router, Chart.js, servido pelo Nginx
- **Banco de dados:** PostgreSQL 17
- **Build:** Maven (wrapper `mvnw` incluído) e npm
- **CI/CD:** GitHub Actions, Semgrep (SAST), Trivy e Docker Hub

### Estrutura do repositório

```
projeto-mao-de-obra/
├── src/                  # Backend (Spring Boot)
├── frontend/             # Frontend (Vue.js + Nginx)
├── docs/                 # Documento arquitetural e specs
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

### Deploy em uma VPS Hostinger

O deploy de produção usa as imagens do backend (`italo12346/mao-de-obra`) e do frontend (`italo12346/mao-de-obra-frontend`) publicadas no Docker Hub. O Caddy recebe o tráfego nas portas 80/443, emite e renova o HTTPS automaticamente; PostgreSQL e API ficam somente na rede interna do Docker.

Na VPS Ubuntu, instale Docker Engine com o plugin Docker Compose, libere as portas TCP 80 e 443 no firewall da Hostinger e confirme que o domínio aponta para o IPv4 público da VPS. O domínio inicial `srv2132635.hstgr.cloud` já está preenchido no modelo; se não resolver para o IP da VPS, use um domínio próprio apontado para ela.

O mesmo `docker-compose.yml` serve nos dois ambientes. O `.env` local seleciona o build do frontend e não ativa o proxy. O `.env.production` seleciona as imagens publicadas, ativa o perfil `prod` (Caddy/HTTPS) e mantém os volumes de produção.

```sh
git clone https://github.com/geo-vitoriano/projeto-mao-de-obra.git
cd projeto-mao-de-obra
cp .env.production.example .env.production
nano .env.production
```

Edite `.env.production` e substitua todos os valores `SUBSTITUA_...` por segredos únicos. Gere os segredos do banco e JWT com `openssl rand -hex 32`; escolha também uma senha forte para o administrador inicial.

```sh
docker compose --env-file .env.production config
docker compose --env-file .env.production pull
docker compose --env-file .env.production up -d
docker compose --env-file .env.production ps
```

Depois, acesse `https://srv2132635.hstgr.cloud` (ou o domínio configurado) e entre com o `ADMIN_EMAIL` e `ADMIN_SENHA`. Após publicar novas imagens na branch `main`, execute na VPS `git pull` e repita os comandos `pull` e `up -d` acima. Veja os logs com `docker compose --env-file .env.production logs -f`.

O volume `dados-postgres` preserva o banco entre atualizações. **Não use `docker compose down -v` em produção**, pois isso apaga o banco e os certificados do proxy. Configure backups externos do PostgreSQL antes de usar dados reais. O Swagger fica desativado em produção.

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

A cada push na `main`, o GitHub Actions ([.github/workflows/ci-cd.yml](.github/workflows/ci-cd.yml)) roda os testes do backend, compila o frontend, analisa o código com Semgrep e faz scan das duas imagens com Trivy. Depois publica `italo12346/mao-de-obra` (backend) e `italo12346/mao-de-obra-frontend` no Docker Hub, ambas com as tags `prod` e `sha-<commit>`. Pull requests fazem build e scan, mas não publicam imagens.

Para rodar a imagem:

```
docker run -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://<host>:5432/maodeobra \
  -e DB_USERNAME=postgres -e DB_PASSWORD=<senha> \
  -e JWT_SEGREDO=<segredo com 32+ caracteres> \
  italo12346/mao-de-obra:prod
```

O health check fica em `/actuator/health`. Tokens e senhas nunca entram no repositório: `DOCKERHUB_USERNAME` e `DOCKERHUB_TOKEN` ficam nos secrets do GitHub. O token precisa ter permissão de escrita nos repositórios Docker Hub `mao-de-obra` e `mao-de-obra-frontend`.

## Status

Protótipo funcional, rodando localmente com `docker compose`.

| Item | Situação |
| --- | --- |
| Backend: autenticação, regiões, empresas, cotações, propostas, regra de indicação, escolha e dashboards (specs 001 a 007) | Pronto |
| Frontend: telas do cliente e do administrador | Pronto |
| Swagger e admin inicial | Pronto |
| Pipeline: testes com PostgreSQL, SAST com o Semgrep, Trivy e publicação das imagens do backend e frontend no Docker Hub | Pronto |
| Migrações do banco com Flyway (hoje o Hibernate cria as tabelas) | A fazer |
| Mensageria com RabbitMQ: avisos por e-mail e expiração automática das cotações (spec 008) | A fazer |
| Configuração de deploy na VPS Hostinger: Compose de produção e HTTPS automático | Pronta; falta executar na VPS |
| Deploy automático após publicação no Docker Hub e backup externo do PostgreSQL | A fazer |
| Sonar e testes end-to-end com Cypress no pipeline | A fazer |
