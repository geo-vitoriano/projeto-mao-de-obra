# Spec 008 — Notificações e processamento assíncrono

## 1. Contexto

O backend publica eventos no RabbitMQ e o worker os processa (documento arquitetural, seção 4). A fila é usada só para trabalho que o usuário não precisa esperar: notificações e consolidação dos dashboards. Criar cotação e calcular a indicação continuam síncronos.

## 2. Histórias de usuário

- Como **empresa**, quero ser avisada por e-mail quando houver uma cotação na minha região.
- Como **cliente**, quero ser avisado quando minha cotação receber a primeira proposta e quando o prazo de propostas terminar.
- Como **empresa**, quero ser avisada quando minha proposta for escolhida.

## 3. Eventos

| Evento | Publicado quando | Consumidores (worker) |
| --- | --- | --- |
| `cotacao.criada` | Cliente cria cotação (spec 003) | E-mail para cada empresa associada à cotação |
| `proposta.registrada` | Primeira proposta da cotação é registrada (spec 004) | E-mail para o cliente |
| `cotacao.prazo-encerrado` | Rotina agendada encontra cotação com prazo vencido | E-mail para o cliente (com propostas) ou marca como `EXPIRADA` (sem propostas) |
| `proposta.escolhida` | Cliente escolhe proposta (spec 006) | E-mail para a empresa escolhida; atualização do dashboard admin |
| `cotacao.cancelada` | Cliente cancela cotação (spec 003) | E-mail para as empresas que enviaram proposta; atualização do dashboard admin |

## 4. Requisitos funcionais

| ID | Requisito |
| --- | --- |
| RF-008-01 | O backend publica os eventos da tabela acima no exchange `maodeobra.eventos` (tipo topic), com a chave igual ao nome do evento. |
| RF-008-02 | O worker consome cada evento e executa as ações da tabela. |
| RF-008-03 | Uma rotina agendada no worker roda a cada hora: encerra prazos de propostas e consolida os indicadores do dashboard admin (spec 007). |
| RF-008-04 | Os e-mails usam modelos com o nome do sistema, o resumo da cotação e um link para a tela correspondente. |
| RF-008-05 | O admin consulta as mensagens que falharam (fila de erro) e pode reprocessá-las. |

## 5. Regras de negócio

| ID | Regra |
| --- | --- |
| RN-008-01 | Todo evento tem `eventoId` (UUID), `tipo`, `ocorridoEm` (ISO 8601) e `dados`. |
| RN-008-02 | O evento só é publicado depois que a transação do banco é confirmada (padrão outbox ou `@TransactionalEventListener(AFTER_COMMIT)`), para não avisar sobre algo que não foi gravado. |
| RN-008-03 | O consumo é idempotente: o worker grava o `eventoId` processado e ignora repetições. |
| RN-008-04 | Filas duráveis e mensagens persistentes. O worker confirma (ack) só depois de concluir a ação. |
| RN-008-05 | Em caso de falha, o worker tenta mais 3 vezes, com espera de 10 s, 1 min e 5 min. Depois disso, a mensagem vai para a fila de erro (`maodeobra.dlq`). |
| RN-008-06 | Falha no envio de e-mail não desfaz a operação do usuário (a cotação continua criada, a escolha continua gravada). |
| RN-008-07 | Os e-mails não expõem dados de um cliente para outro, nem o preço de uma empresa para outra. |

## 6. Critérios de aceitação

```gherkin
CA-008-01
Dado que a cotação 10 foi criada com 3 empresas associadas
Quando o worker processa o evento "cotacao.criada"
Então 3 e-mails são enviados, um para cada empresa

CA-008-02
Dado que o evento "cotacao.criada" com eventoId X já foi processado
Quando o mesmo evento chega de novo
Então nenhum e-mail é reenviado

CA-008-03
Dado que o servidor de e-mail está fora do ar
Quando o worker processa um evento
Então a mensagem é tentada mais 3 vezes
E depois vai para a fila "maodeobra.dlq"
E a cotação continua gravada normalmente

CA-008-04
Dado que a gravação da cotação falhou no banco
Então nenhum evento "cotacao.criada" é publicado
```

## 7. Fora do escopo

- Notificações por WhatsApp, SMS ou push no celular.
- Preferências de notificação por usuário (todos recebem os e-mails do MVP).

## 8. Questões em aberto

- **[A definir]** Serviço de envio de e-mail (SMTP da Hostinger, Amazon SES, Brevo ou outro).
- **[A definir]** Outbox (mais robusto) ou `AFTER_COMMIT` (mais simples) para publicar os eventos.
