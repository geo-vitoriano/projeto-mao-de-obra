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

A cada push na `main`, o GitHub Actions ([.github/workflows/ci-cd.yml](.github/workflows/ci-cd.yml)) roda os testes do backend, compila o frontend, analisa o código com Semgrep e procura vulnerabilidades com o Trivy: nas dependências do frontend, nos Dockerfiles (ex.: container como root) e nas duas imagens. Depois publica `italo12346/mao-de-obra` (backend) e `italo12346/mao-de-obra-frontend` no Docker Hub, ambas com as tags `prod` e `sha-<commit>`. O job de deploy na Hostinger existe apenas como placeholder e é sempre ignorado; ainda não executa deploy. Pull requests fazem build e scan, mas não publicam imagens nem fazem deploy.

Para rodar a imagem:

```
docker run -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://<host>:5432/maodeobra \
  -e DB_USERNAME=postgres -e DB_PASSWORD=<senha> \
  -e JWT_SEGREDO=<segredo com 32+ caracteres> \
  italo12346/mao-de-obra:prod
```

O health check fica em `/actuator/health`. Tokens e senhas nunca entram no repositório: `DOCKERHUB_USERNAME` e `DOCKERHUB_TOKEN` ficam nos secrets do GitHub; o token de publicação precisa ter permissão de escrita nos dois repositórios Docker Hub. Quando o deploy for implementado, serão definidos os parâmetros de conexão SSH à VPS e a autenticação de leitura do Docker Hub.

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
| Job de deploy Hostinger no GitHub Actions | Placeholder criado e sempre ignorado; implementação pendente |
| Backup externo do PostgreSQL | A fazer |
| Sonar e testes end-to-end com Cypress no pipeline | A fazer |
