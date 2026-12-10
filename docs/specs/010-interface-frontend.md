# Spec 010 — Interface Frontend (Design System e UX)

## 1. Contexto

A primeira versão do frontend (`frontend/`) foi criada como protótipo funcional mínimo para validar a integração ponta a ponta com a API REST. Esta especificação define a identidade visual, a arquitetura de componentes, os padrões de experiência do usuário (UX) e os critérios de aceitação da interface definitiva do MVP em **Vue.js 3**, mantendo 100% de compatibilidade com os contratos da API descritos nas specs `001` a `007` e atendendo ao requisito de responsividade `RNF-24` (`360px` a `1920px`).

## 2. Decisão de Stack de UI (ADR)

- **Escolha:** **Tailwind CSS v4** (`@tailwindcss/vite`) + **`lucide-vue-next`** (ícones) + **Chart.js** (gráficos) + componentes Vue reutilizáveis próprios.
- **Alternativas consideradas:**
  - *CSS puro manual:* baixo acoplamento, mas lento para escalar consistência visual e responsividade em 10 telas antes da entrega.
  - *PrimeVue / Vuetify:* oferece componentes prontos, mas adiciona maior peso de bundle, curva de customização de tema e mais dependências externas para manter.
- **Consequências:**
  - Setup enxuto no Vite 6 (sem `tailwind.config.js` nem `postcss.config.js`).
  - No `frontend/Dockerfile` (multi-stage), o Tailwind roda apenas no estágio de build (`node:22-alpine`); a imagem final (`nginx:1.27-alpine`) recebe apenas o CSS purgado em `dist/`, sem aumentar a superfície de vulnerabilidades avaliada pelo Trivy.

## 3. Identidade Visual e Design Tokens

Tema **claro limpo com sidebar escura**, pensado para alto contraste em projetores (banca avaliadora) e afinidade com o domínio de construção civil e arquitetura:

| Papel | Token / Classe Tailwind | Uso principal |
| --- | --- | --- |
| Sidebar / Superfície escura | `slate-900` / `slate-800` | Navegação lateral fixa, painel lateral de Login/Cadastro |
| Fundo da página | `slate-50` | Área principal de conteúdo |
| Superfície de cards | `white` + borda `slate-200` | Cards, tabelas, formulários, gráficos |
| Cor primária (Ação / Marca) | `amber-500` / `amber-600` | Botões principais (CTA), destaques da marca, item ativo |
| Cor secundária (Dados / Apoio) | `teal-600` / `teal-700` | Gráficos comparativos, links secundários, indicadores |
| Sucesso / Indicação `#1` | `emerald-600` / `emerald-50` | Selo "Melhor indicação", cotação concluída, toasts de sucesso |
| Alerta / Aguardando | `amber-600` / `amber-50` | Status pendente / aguardando propostas |
| Erro / Cancelamento | `rose-600` / `rose-50` | Validações, erros da API, ações destrutivas |
| Texto principal / secundário | `slate-900` / `slate-600` | Hierarquia tipográfica clara |

## 4. Arquitetura de Layout e Navegação

- **Telas Públicas (`/login`, `/cadastro`):** layout **Split-Screen** (`AuthLayout.vue`) — painel esquerdo escuro (`slate-900`) com identidade visual, proposta de valor e destaques dos critérios de indicação; painel direito claro com formulário centralizado. Em telas `< 1024px`, o painel lateral recolhe para um cabeçalho compacto.
- **Telas Autenticadas (`AppLayout.vue`):**
  - **Desktop (`>= 1024px`):** sidebar fixa na altura da tela (`h-screen`, `slate-900`), retrátil (`w-64` ↔ `w-20` com preferência salva em `localStorage`), menu contextual por perfil (`CLIENTE` ou `ADMIN`), atalho do Swagger no perfil `ADMIN`, identificação do usuário e botão de sair.
  - **Mobile (`360px` a `1023px`):** topbar compacta com botão hambúrguer abrindo a sidebar como **menu gaveta (drawer)** com overlay escuro.

## 5. Componentes Reutilizáveis (`frontend/src/components/`)

- `AppLayout.vue` — Shell autenticado com sidebar fixa + drawer mobile.
- `AuthLayout.vue` — Layout split-screen para Login e Cadastro.
- `ToastContainer.vue` + `src/toast.js` — Feedback não bloqueante de sucesso, erro e informação.
- `ModalConfirmacao.vue` — Diálogo acessível para confirmação de ações críticas (escolher proposta, cancelar cotação, excluir proposta).
- `StatusBadge.vue` — Badges padronizados para situações de cotação, proposta e cadastro ativo/inativo.
- `KpiCard.vue` — Cartão de métrica com ícone, valor em destaque e legenda (Dashboards e resumos).
- `EmptyState.vue` — Estado vazio orientado à ação (ícone, explicação e CTA).
- `SkeletonCard.vue` — Indicador visual de carregamento durante requisições à API.
- `Grafico.vue` — Wrapper responsivo para Chart.js com paleta alinhada ao Design System.

## 6. Escopo das 10 Telas

Mantém exatamente as 10 rotas existentes em `frontend/src/router.js`:

1. **`/login` (`LoginView.vue`)**: Split-screen, validação de campos, feedback de erro claro, link para cadastro.
2. **`/cadastro` (`CadastroView.vue`)**: Split-screen, requisitos de senha visíveis, criação de conta `CLIENTE`.
3. **`/cotacoes` (`CotacoesView.vue`)**: Cabeçalho com CTA "Nova cotação", resumo por status, cards/tabela responsiva com badges e `EmptyState`.
4. **`/cotacoes/nova` (`NovaCotacaoView.vue`)**: Formulário organizado por etapas visuais (Serviço/Imóvel, Região/Localização, Preferências e Pesos iniciais com totalizador visual em 100%).
5. **`/cotacoes/:id` (`CotacaoView.vue` — Tela Estrela da Demo)**:
   - **Hero Card `#1 Melhor Indicação`** com selo esmeralda, pontuação total, breakdown das notas (Preço, Prazo, Pagamento, Marca), valores de material/mão de obra e CTA de escolha.
   - **Painel de Pesos Interativo** com perfis prontos (*Menor preço*, *Equilibrado*, *Entrega mais rápida*) e sliders para recalcular o ranking em tempo real (validação visual de soma = 100%), além de barra de navegação interna suave entre seções.
   - **Lista/Tabela comparativa** das demais propostas com ordenação e visualização de detalhes.
   - **Seção de Gráficos (Chart.js)** com a paleta do sistema (composição de preço, prazo, dispersão preço × prazo).
   - **Modal de confirmação de escolha** + card destacado com os **dados de contato da empresa escolhida** (com botão de copiar e-mail/telefone) após a confirmação.
6. **`/admin/cotacoes` (`AdminCotacoesView.vue`)**: Filtros por situação, listagem limpa com contagem de propostas e acesso rápido.
7. **`/admin/cotacoes/:id` (`AdminCotacaoView.vue`)**: Detalhes da solicitação do cliente + formulário estruturado de cadastro/edição de propostas e exclusão com `ModalConfirmacao`. A tabela de propostas mostra a posição e a nota de cada uma pela regra de indicação; **Sugerir** destaca a 1ª colocada com as notas por critério, e **Concluir** fecha a cotação com a proposta selecionada (a sugerida ou outra válida), após confirmação em `ModalConfirmacao` (RF-006-08).
8. **`/admin/empresas` (`AdminEmpresasView.vue`)**: Busca/filtro, cadastro/edição de empresas com seleção clara de regiões atendidas e ativação/inativação com feedback via Toast.
9. **`/admin/regioes` (`AdminRegioesView.vue`)**: Gestão limpa de cidades/UFs atendidas com ativação/inativação.
10. **`/admin/dashboard` (`AdminDashboardView.vue`)**: Grade de `KpiCard`s + filtros por período/região/serviço + gráficos Chart.js estilizados.

## 7. Critérios de Aceitação

- **CA-010-01:** `npm run build` em `frontend/` compila sem erros e gera o bundle com Tailwind CSS v4.
- **CA-010-02:** Todas as 10 rotas existentes funcionam sem quebra de contrato com a API REST (`/api/**`).
- **CA-010-03:** A interface é utilizável e sem overflow horizontal em `360px` (mobile) e `1920px` (desktop) (`RNF-24`).
- **CA-010-04:** Na tela `/cotacoes/:id`, a proposta melhor ranqueada é destacada no Hero Card, os sliders de peso validam a soma de 100% e a escolha exige confirmação em modal antes de chamar `POST /api/cotacoes/{id}/escolha`.
- **CA-010-05:** Todas as ações de escrita (criar, editar, escolher, cancelar, excluir, ativar/inativar) exibem feedback claro via Toast.
