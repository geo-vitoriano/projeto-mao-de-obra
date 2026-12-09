/**
 * Teste E2E do fluxo principal do MVP (Specs 001 a 007 e 010):
 * 1. Cliente acessa a cotação criada pelo seed (ou cria uma nova)
 * 2. Verifica o Hero Card de Melhor Indicação (#1), KPIs e gráficos
 * 3. Recalcula o ranking ajustando os pesos
 * 4. Confirma a escolha da empresa no modal e verifica a liberação dos contatos
 * 5. Admin acessa o Dashboard e valida os indicadores atualizados
 *
 * Pré-requisito: sistema rodando em http://localhost:8080 e seed executado (`node scripts/seed-demo.mjs`).
 */

describe('Fluxo principal — Cotação, Indicação e Escolha', () => {
  const clienteEmail = Cypress.env('CLIENTE_EMAIL') || 'cliente.demo@maodeobra.com'
  const clienteSenha = Cypress.env('CLIENTE_SENHA') || 'Cliente1234'
  const adminEmail = Cypress.env('ADMIN_EMAIL') || 'admin@maodeobra.com'
  const adminSenha = Cypress.env('ADMIN_SENHA') || 'Admin1234'

  it('permite ao cliente visualizar ranking, escolher a empresa indicada e liberar contatos', () => {
    cy.loginUi(clienteEmail, clienteSenha)
    cy.url().should('include', '/cotacoes')
    cy.contains('h1', 'Minhas cotações').should('be.visible')

    // Abre a primeira cotação aberta disponível
    cy.contains('Ver propostas').first().click()
    cy.url().should('match', /\/cotacoes\/\d+/)

    // Valida Hero Card da melhor indicação e seção de propostas
    cy.contains('Melhor indicação').should('be.visible')
    cy.contains('Todas as propostas').should('be.visible')
    cy.contains('Análise visual das propostas').should('be.visible')

    // Recalcula o ranking mantendo soma 100%
    cy.contains('button', 'Recalcular ranking').should('not.be.disabled').click()
    cy.contains('Pesos atualizados e ranking recalculado.').should('be.visible')

    // Escolhe a empresa indicada via modal de confirmação
    cy.contains('button', 'Escolher esta empresa').click()
    cy.contains('Confirmar escolha da empresa').should('be.visible')
    cy.contains('button', 'Confirmar escolha').click()

    // Verifica estado concluído e liberação dos contatos da empresa
    cy.contains('Empresa escolhida').should('be.visible')
    cy.contains('Contatos liberados').should('be.visible')
  })

  it('exibe o dashboard gerencial atualizado para o administrador', () => {
    cy.loginUi(adminEmail, adminSenha)
    cy.url().should('include', '/admin/cotacoes')

    cy.contains('a', 'Dashboard').click()
    cy.url().should('include', '/admin/dashboard')
    cy.contains('h1', 'Dashboard gerencial').should('be.visible')
    cy.contains('Cotações no período').should('be.visible')
    cy.contains('Taxa de conversão').should('be.visible')
  })
})
