# Especificações do sistema

As specs descrevem **o que** cada funcionalidade faz e como saber se está pronta. O **como** (camadas, containers, stack) está no [documento arquitetural](../documento-arquitetural.md).

## Índice

| Spec | Funcionalidade | Prioridade |
| --- | --- | --- |
| [001](001-autenticacao-usuarios.md) | Cadastro de usuários e autenticação | Alta |
| [002](002-empresas-regioes.md) | Cadastro de empresas e regiões | Alta |
| [003](003-solicitacao-cotacao.md) | Solicitação de cotação | Alta |
| [004](004-registro-propostas.md) | Registro de propostas | Alta |
| [005](005-regra-indicacao.md) | Regra de indicação (ranking das propostas) | Alta |
| [006](006-comparacao-escolha.md) | Comparação e escolha da proposta | Alta |
| [007](007-dashboards.md) | Dashboards de apoio à decisão | Média |
| [008](008-notificacoes-assincronas.md) | Notificações e processamento assíncrono | Média |
| [009](009-requisitos-nao-funcionais.md) | Requisitos não funcionais | Alta |
| [010](010-interface-frontend.md) | Interface frontend (Design System e UX) | Alta |

Ordem sugerida de implementação: 001 → 002 → 003 → 004 → 005 → 006 → 008 → 007. A spec 009 vale para todas.

## Convenções

- **RF-NNN-XX:** requisito funcional (NNN = número da spec).
- **RN-NNN-XX:** regra de negócio.
- **RNF-XX:** requisito não funcional (spec 009).
- **CA-NNN-XX:** critério de aceitação, escrito em Gherkin (Dado / Quando / Então). Cada critério deve virar um teste automatizado: unitário/integração no backend ou end-to-end no Cypress.
- **[A definir]:** decisão ainda em aberto. A spec traz uma proposta padrão, que vale até a decisão ser tomada.

## Perfis de usuário

| Perfil | Quem é | O que faz |
| --- | --- | --- |
| `CLIENTE` | Pessoa que vai construir ou reformar | Solicita cotações, compara propostas, escolhe a empresa |
| `ADMIN` | Operador do sistema | Cadastra empresas e regiões, registra propostas, acompanha o sistema |
| `EMPRESA` | Empresa de construção ou reforma | **[A definir]** — ver spec 002. Proposta: fora do MVP |

## Estrutura de cada spec

1. Contexto
2. Histórias de usuário
3. Requisitos funcionais
4. Regras de negócio
5. Critérios de aceitação
6. Contrato da API (proposta)
7. Fora do escopo
8. Questões em aberto
