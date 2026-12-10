/**
 * Teste E2E do RF-006-08: na tela da cotação, o admin vê a posição e a nota de cada proposta pela
 * regra de indicação, usa SUGERIR para destacar a melhor e CONCLUI a cotação com outra proposta válida.
 *
 * O teste prepara os próprios dados pela API (um cliente só dele, uma cotação em Fortaleza e três
 * propostas das empresas do seed). Pré-requisito: sistema no ar e `node scripts/seed-demo.mjs` executado.
 */

describe('Admin — sugerir a melhor proposta e concluir a cotação', () => {
  const adminEmail = Cypress.env('ADMIN_EMAIL') || 'admin@maodeobra.com'
  const adminSenha = Cypress.env('ADMIN_SENHA') || 'Admin1234'
  const cliente = { nome: 'Cliente E2E Admin', email: 'cliente.e2e.admin@maodeobra.com', senha: 'Cliente1234' }

  const diasAFrente = (dias) => new Date(Date.now() + dias * 86400000).toISOString().slice(0, 10)

  const login = (email, senha) =>
    cy.request('POST', '/api/auth/login', { email, senha }).then((r) => r.body.accessToken)

  const comToken = (token, metodo, url, body) =>
    cy.request({ method: metodo, url, body, headers: { Authorization: `Bearer ${token}` } }).its('body')

  let cotacaoId

  before(() => {
    cy.request({ method: 'POST', url: '/api/auth/cadastro', body: cliente, failOnStatusCode: false })
      .its('status')
      .should('be.oneOf', [201, 409])

    login(adminEmail, adminSenha).then((tokenAdmin) => {
      comToken(tokenAdmin, 'GET', '/api/admin/regioes?size=100').then((regioes) => {
        const fortaleza = regioes.conteudo.find((r) => r.cidade === 'Fortaleza' && r.uf === 'CE')

        login(cliente.email, cliente.senha).then((tokenCliente) => {
          comToken(tokenCliente, 'POST', '/api/cotacoes', {
            tipoServico: 'REFORMA',
            tipoImovel: 'CASA',
            regiaoId: fortaleza.id,
            areaM2: 60,
            descricao: 'Reforma do banheiro social com troca de louças e revestimento (teste E2E do admin).',
            prazoPropostasDias: 7,
            preferencias: { marcas: ['Deca'], prazoMaximoObraDias: 40, formaPagamento: 'PARCELADO' },
            pesos: { preco: 50, prazo: 30, pagamento: 10, marca: 10 }
          }).then((cotacao) => {
            cotacaoId = cotacao.id
            comToken(tokenAdmin, 'GET', `/api/admin/empresas?regiaoId=${fortaleza.id}&ativa=true&size=100`).then((empresas) => {
              const valores = [
                { material: 9000, maoDeObra: 6000, prazo: 30 },
                { material: 11000, maoDeObra: 7000, prazo: 20 },
                { material: 14000, maoDeObra: 9000, prazo: 45 }
              ]
              empresas.conteudo.slice(0, 3).forEach((empresa, i) => {
                comToken(tokenAdmin, 'POST', `/api/admin/cotacoes/${cotacaoId}/propostas`, {
                  empresaId: empresa.id,
                  precoMaterial: valores[i].material,
                  precoMaoDeObra: valores[i].maoDeObra,
                  prazoConclusaoDias: valores[i].prazo,
                  pagamento: { tipo: 'PARCELADO', percentualEntrada: 0, numeroParcelas: 6, comJuros: false },
                  marcas: ['Deca'],
                  validadeAte: diasAFrente(30)
                })
              })
            })
          })
        })
      })
    })
  })

  it('mostra o ranking, sugere a 1ª colocada e conclui com a proposta selecionada', () => {
    cy.loginUi(adminEmail, adminSenha)
    cy.url().should('include', '/admin/cotacoes')
    cy.visit(`/admin/cotacoes/${cotacaoId}`)

    // Análise pela regra: posição e nota de cada proposta
    cy.contains('h2', 'Propostas registradas (3)').should('be.visible')
    cy.contains('th', 'Posição').should('be.visible')
    cy.contains('td', '1º').should('be.visible')
    cy.contains('button', 'Concluir').should('be.disabled')

    // SUGERIR: card da proposta sugerida, com as notas por critério
    cy.contains('button', 'Sugerir').click()
    cy.contains('Proposta sugerida:').should('be.visible')
    cy.contains('peso 50%').should('be.visible')
    cy.get('input[name="proposta-selecionada"]').should('have.length', 3)
    cy.get('input[name="proposta-selecionada"]:checked').should('have.length', 1)

    // Troca para a 2ª colocada (RN-006-05) e conclui
    cy.contains('td', '2º').parent('tr').find('input[type="radio"]').check()
    cy.contains('button', 'Concluir').should('not.be.disabled').click()
    cy.contains('Concluir cotação?').should('be.visible')
    cy.contains('diferente da sugerida').should('be.visible')
    cy.contains('button', 'Concluir cotação').click()

    // Cotação concluída com a 2ª colocada; botões somem
    cy.contains('Cotação concluída com').should('be.visible')
    cy.contains('2º no ranking').should('be.visible')
    cy.contains('Escolhida').should('be.visible')
    cy.contains('button', 'Sugerir').should('not.exist')
  })
})
