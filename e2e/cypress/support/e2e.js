// Comandos auxiliares para os testes E2E do sistema Mão de Obra

Cypress.Commands.add('loginUi', (email, senha) => {
  cy.visit('/login')
  cy.get('#login-email').clear().type(email)
  cy.get('#login-senha').clear().type(senha)
  cy.contains('button', 'Entrar').click()
})
