#!/usr/bin/env node
/**
 * Popula o ambiente local com dados sintéticos realistas para demonstração na banca.
 * Usa apenas Node.js nativo (fetch) contra a API REST em execução.
 *
 * Uso:
 *   node scripts/seed-demo.mjs
 *
 * Variáveis opcionais (ou lidas do .env na raiz):
 *   API_BASE_URL (padrão: http://localhost:8080/api)
 *   ADMIN_EMAIL  (padrão: admin@maodeobra.com)
 *   ADMIN_SENHA  (padrão: Admin1234)
 */

import { readFileSync, existsSync } from 'node:fs'
import { resolve } from 'node:path'

function carregarEnv() {
  const caminho = resolve(process.cwd(), '.env')
  if (!existsSync(caminho)) return {}
  const mapa = {}
  for (const linha of readFileSync(caminho, 'utf-8').split(/\r?\n/)) {
    const limpa = linha.trim()
    if (!limpa || limpa.startsWith('#')) continue
    const idx = limpa.indexOf('=')
    if (idx === -1) continue
    mapa[limpa.slice(0, idx).trim()] = limpa.slice(idx + 1).trim()
  }
  return mapa
}

const env = { ...carregarEnv(), ...process.env }
const PORTA = env.WEB_PORTA || '8080'
const BASE = (env.API_BASE_URL || `http://localhost:${PORTA}/api`).replace(/\/$/, '')
const ADMIN_EMAIL = env.ADMIN_EMAIL || 'admin@maodeobra.com'
const ADMIN_SENHA = env.ADMIN_SENHA || 'Admin1234'

const CLIENTE_DEMO = {
  nome: 'Mariana Costa (Demo)',
  email: 'cliente.demo@maodeobra.com',
  senha: 'Cliente1234'
}

function diasAFrente(dias) {
  const d = new Date()
  d.setDate(d.getDate() + dias)
  return d.toISOString().slice(0, 10)
}

async function req(metodo, caminho, { token, corpo } = {}) {
  const headers = {}
  if (token) headers.Authorization = `Bearer ${token}`
  if (corpo !== undefined) headers['Content-Type'] = 'application/json'

  const resp = await fetch(`${BASE}${caminho}`, {
    method: metodo,
    headers,
    body: corpo !== undefined ? JSON.stringify(corpo) : undefined
  })

  const texto = await resp.text()
  const dados = texto ? JSON.parse(texto) : null
  if (!resp.ok) {
    const erro = new Error(dados?.mensagem || dados?.message || `HTTP ${resp.status} em ${metodo} ${caminho}`)
    erro.status = resp.status
    throw erro
  }
  return dados
}

async function login(email, senha) {
  const tokens = await req('POST', '/auth/login', { corpo: { email, senha } })
  return tokens.accessToken
}

async function garantirRegiao(tokenAdmin, cidade, uf) {
  const lista = (await req('GET', '/admin/regioes?size=100', { token: tokenAdmin })).conteudo
  const existente = lista.find((r) => r.cidade.toLowerCase() === cidade.toLowerCase() && r.uf === uf)
  if (existente) return existente
  return req('POST', '/admin/regioes', { token: tokenAdmin, corpo: { cidade, uf } })
}

async function garantirEmpresa(tokenAdmin, dados) {
  const lista = (await req('GET', '/admin/empresas?size=100', { token: tokenAdmin })).conteudo
  const cnpjLimpo = dados.cnpj.replace(/\D/g, '')
  const existente = lista.find((e) => e.cnpj === cnpjLimpo)
  if (existente) return existente
  return req('POST', '/admin/empresas', { token: tokenAdmin, corpo: dados })
}

async function main() {
  console.log(`Conectando em ${BASE}...`)
  const tokenAdmin = await login(ADMIN_EMAIL, ADMIN_SENHA)
  console.log('✓ Login Admin realizado')

  const fortaleza = await garantirRegiao(tokenAdmin, 'Fortaleza', 'CE')
  await garantirRegiao(tokenAdmin, 'Caucaia', 'CE')
  console.log(`✓ Regiões prontas (Fortaleza/CE id=${fortaleza.id})`)

  const empresas = [
    await garantirEmpresa(tokenAdmin, {
      razaoSocial: 'Horizonte Engenharia e Obras Ltda',
      nomeFantasia: 'Construtora Horizonte',
      cnpj: '11.222.333/0001-81',
      email: 'orcamentos@horizonte-demo.com.br',
      telefone: '(85) 99111-2233',
      regiaoIds: [fortaleza.id]
    }),
    await garantirEmpresa(tokenAdmin, {
      razaoSocial: 'Costa Verde Arquitetura e Reformas S.A.',
      nomeFantasia: 'Costa Verde Reformas',
      cnpj: '11.444.777/0001-61',
      email: 'comercial@costaverde-demo.com.br',
      telefone: '(85) 99222-3344',
      regiaoIds: [fortaleza.id]
    }),
    await garantirEmpresa(tokenAdmin, {
      razaoSocial: 'Rápida Obra Soluções em Engenharia Ltda',
      nomeFantasia: 'Reforma Express',
      cnpj: '12.345.678/0001-95',
      email: 'contato@reformaexpress-demo.com.br',
      telefone: '(85) 99333-4455',
      regiaoIds: [fortaleza.id]
    })
  ]
  console.log(`✓ ${empresas.length} empresas sintéticas prontas`)

  try {
    await req('POST', '/auth/cadastro', { corpo: CLIENTE_DEMO })
    console.log(`✓ Cliente demo criado (${CLIENTE_DEMO.email})`)
  } catch (e) {
    if (e.status === 409) {
      console.log(`✓ Cliente demo já existia (${CLIENTE_DEMO.email})`)
    } else {
      throw e
    }
  }

  const tokenCliente = await login(CLIENTE_DEMO.email, CLIENTE_DEMO.senha)

  const cotacao = await req('POST', '/cotacoes', {
    token: tokenCliente,
    corpo: {
      tipoServico: 'REFORMA',
      tipoImovel: 'APARTAMENTO',
      regiaoId: fortaleza.id,
      areaM2: 88.5,
      descricao:
        'Reforma completa da cozinha, área de serviço e dois banheiros com troca de revestimento porcelanato, bancadas em granito e louças sanitárias.',
      prazoPropostasDias: 10,
      preferencias: {
        marcas: ['Portobello', 'Deca', 'Tigre'],
        prazoMaximoObraDias: 45,
        formaPagamento: 'PARCELADO'
      },
      pesos: { preco: 45, prazo: 25, pagamento: 20, marca: 10 }
    }
  })
  console.log(`✓ Cotação #${cotacao.id} criada`)

  const propostas = [
    {
      empresaId: empresas[0].id,
      precoMaterial: 24500,
      precoMaoDeObra: 18500,
      prazoConclusaoDias: 38,
      pagamento: { tipo: 'PARCELADO', percentualEntrada: 0, numeroParcelas: 10, comJuros: false },
      marcas: ['Portobello', 'Deca', 'Tigre'],
      validadeAte: diasAFrente(30),
      observacoes: 'Inclui limpeza pós-obra e garantia estrutural de 24 meses.'
    },
    {
      empresaId: empresas[1].id,
      precoMaterial: 28900,
      precoMaoDeObra: 21000,
      prazoConclusaoDias: 30,
      pagamento: { tipo: 'ENTRADA_MAIS_PARCELAS', percentualEntrada: 20, numeroParcelas: 6, comJuros: false },
      marcas: ['Portobello', 'Deca'],
      validadeAte: diasAFrente(30),
      observacoes: 'Equipe dedicada em turno estendido para entrega acelerada.'
    },
    {
      empresaId: empresas[2].id,
      precoMaterial: 22000,
      precoMaoDeObra: 19200,
      prazoConclusaoDias: 52,
      pagamento: { tipo: 'A_VISTA', percentualEntrada: 100, numeroParcelas: 1, comJuros: false },
      marcas: ['Tigre', 'Eliane'],
      validadeAte: diasAFrente(20),
      observacoes: 'Desconto especial para pagamento integral à vista.'
    }
  ]

  for (const p of propostas) {
    await req('POST', `/admin/cotacoes/${cotacao.id}/propostas`, { token: tokenAdmin, corpo: p })
  }
  console.log(`✓ ${propostas.length} propostas registradas na cotação #${cotacao.id}`)

  console.log('\n=== Ambiente pronto para demonstração ===')
  console.log(`URL:      http://localhost:${PORTA}`)
  console.log(`Cliente:  ${CLIENTE_DEMO.email} / ${CLIENTE_DEMO.senha}`)
  console.log(`Admin:    ${ADMIN_EMAIL} / ${ADMIN_SENHA}`)
  console.log(`Cotação:  http://localhost:${PORTA}/cotacoes/${cotacao.id}`)
}

main().catch((err) => {
  console.error('Erro ao popular dados de demonstração:', err.message)
  process.exit(1)
})
