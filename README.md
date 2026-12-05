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

- **Linguagem:** Java 21
- **Framework:** Spring Boot
- **Banco de dados:** PostgreSQL
- **Build:** Maven (wrapper `mvnw` incluído)

### Estrutura de pacotes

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

Sobe o PostgreSQL e a API a partir da imagem publicada no Docker Hub. Precisa só do Docker Desktop.

1. Copie o modelo de configuração e troque os valores (senha do banco, segredo JWT e admin inicial):
   ```
   copy .env.example .env        # Windows
   cp .env.example .env          # Linux/macOS
   ```
2. Baixe a imagem mais recente e suba:
   ```
   docker compose pull
   docker compose up -d
   ```
3. Abra **http://localhost:8080**: a página leva ao Swagger, onde dá para usar toda a API pelo navegador.
4. Faça login em `POST /api/auth/login` com o `ADMIN_EMAIL` e a `ADMIN_SENHA` do `.env`, copie o `accessToken` e cole no botão **Authorize**.

Roteiro de teste: como admin, cadastre uma região e empresas; cadastre um cliente em `POST /api/auth/cadastro`; como cliente, crie uma cotação; como admin, registre propostas nela; como cliente, veja o ranking, o dashboard e escolha uma proposta.

Comandos úteis: `docker compose logs -f api` (logs), `docker compose down` (para, mantendo os dados), `docker compose down -v` (para e apaga os dados).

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

A cada push na `main`, o GitHub Actions ([.github/workflows/ci-cd.yml](.github/workflows/ci-cd.yml)) testa o código, procura vulnerabilidades com o Trivy e publica a imagem `italo12346/mao-de-obra` no Docker Hub, com as tags `prod` e `sha-<commit>`.

Para rodar a imagem:

```
docker run -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://<host>:5432/maodeobra \
  -e DB_USERNAME=postgres -e DB_PASSWORD=<senha> \
  -e JWT_SEGREDO=<segredo com 32+ caracteres> \
  italo12346/mao-de-obra:prod
```

O health check fica em `/actuator/health`. Tokens e senhas nunca entram no repositório: o token do Docker Hub fica nos secrets `DOCKERHUB_USERNAME` e `DOCKERHUB_TOKEN` do GitHub.

## Status

Em desenvolvimento.
