# AGENTS.md — Guia para Agentes de IA (`projeto-mao-de-obra`)

Este repositório segue desenvolvimento orientado a especificações (*Spec-Driven Development*). Antes de alterar código, consulte a documentação relevante em `docs/`.

## 1. Documentação de referência

- Arquitetura, stack, containers e CI/CD: `docs/documento-arquitetural.md`
- Especificações funcionais, não funcionais e de interface: `docs/specs/README.md` (`001` a `010`)
- Instruções de execução local e Docker Compose: `README.md`

## 2. Regras de arquitetura e fronteiras

### Backend (`src/main/java/br/com/maodeobra/`)
- **Linguagem e stack:** Java 21, Spring Boot 4, Spring Security (JWT), Spring Data JPA, PostgreSQL 17.
- **Fluxo obrigatório de camadas:** `controller` → `business` → `repository` → PostgreSQL.
- **Nunca** acesse `repository` diretamente a partir de `controller`.
- **Nunca** exponha entidades JPA (`entity/`) diretamente nas respostas REST — use sempre `dto/` e `mapper/`.
- **Valores monetários:** use sempre `BigDecimal` (no banco, `NUMERIC(12,2)`).
- **Idioma do domínio:** nomes de classes, métodos, campos de API e mensagens em português, seguindo o padrão existente.

### Frontend (`frontend/`)
- **Stack:** Vue.js 3 (`<script setup>`), Vite 6, Vue Router 4, Tailwind CSS v4 (`@tailwindcss/vite`), `lucide-vue-next` e Chart.js.
- **Design System (`docs/specs/010-interface-frontend.md`):** tema claro (`slate-50`/`white`) com sidebar escura (`slate-900`) e destaques em Âmbar (`amber-500`), Teal (`teal-600`) e Esmeralda (`emerald-600`).
- **Responsividade (`RNF-24`):** todas as telas devem funcionar de `360px` a `1920px` sem overflow horizontal.
- **Contratos da API:** consuma `/api/**` via `frontend/src/api.js` sem quebrar contratos das specs `001`–`007`.

## 3. Segurança e configuração

- **Nunca** commite `.env`, senhas reais, chaves JWT ou tokens de terceiros.
- Toda configuração sensível deve vir de variáveis de ambiente documentadas em `.env.example`.
- Use apenas **dados sintéticos** em testes, seeds e demonstrações.

## 4. Verificação obrigatória antes de concluir alterações

- **Backend:** `./mvnw -B verify` (ou `./mvnw test` para testes unitários rápidos).
- **Frontend:** `npm --prefix frontend run build` (deve compilar sem erros).
- **E2E (quando o sistema estiver rodando em `http://localhost:8080`):** `npm --prefix e2e test` (após `node scripts/seed-demo.mjs`).
- **Pipeline CI/CD (`.github/workflows/ci-cd.yml`):** mantém build Maven, testes contra PostgreSQL 17, build Docker, scan Trivy (`HIGH,CRITICAL`) e publicação no Docker Hub na `main`.
