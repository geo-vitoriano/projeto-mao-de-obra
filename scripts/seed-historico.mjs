#!/usr/bin/env node
/**
 * Povoa a base local com um histórico sintético de 6 meses: regiões, empresas, clientes,
 * cotações em todas as situações e propostas, para as telas e os dashboards terem o que mostrar.
 *
 * Como funciona:
 *   1. Cria tudo pela API REST, que aplica as mesmas validações e regras de negócio do sistema
 *      (cotação só em região atendida, escolha pelo ranking, cancelamento etc.).
 *   2. Ajusta só as datas pelo banco (psql dentro do container "db"): a API grava tudo com a data
 *      de hoje, e o dashboard do administrador agrupa as cotações por mês. Nesse passo, cotações
 *      sem propostas com prazo vencido viram EXPIRADA, como faria a rotina de prazos (RN-003-06).
 *
 * Os dados são sempre os mesmos (gerador pseudoaleatório com semente fixa) e 100% sintéticos:
 * nomes inventados, CNPJs gerados e e-mails no domínio reservado example.com.
 *
 * Uso (com o sistema no ar pelo docker compose):
 *   node scripts/seed-historico.mjs
 *   node scripts/seed-historico.mjs --sem-datas   (só a parte da API; todas as datas ficam como hoje)
 *
 * Variáveis opcionais (ou lidas do .env na raiz): API_BASE_URL, WEB_PORTA, ADMIN_EMAIL,
 * ADMIN_SENHA e DB_USERNAME. Para recomeçar do zero: docker compose down -v && docker compose up -d
 */

import { readFileSync, existsSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
import { spawnSync } from 'node:child_process'

const RAIZ = resolve(dirname(fileURLToPath(import.meta.url)), '..')

function carregarEnv() {
  const caminho = resolve(RAIZ, '.env')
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
const DB_USUARIO = env.DB_USERNAME || 'postgres'
const AJUSTAR_DATAS = !process.argv.includes('--sem-datas')

const SENHA_CLIENTES = 'Cliente1234'
const TOTAL_COTACOES = 54
const DIAS_DE_HISTORICO = 180
const DIA_MS = 24 * 60 * 60 * 1000

// ---------------------------------------------------------------------------
// Gerador pseudoaleatório com semente fixa (mulberry32): mesmo resultado a cada execução
// ---------------------------------------------------------------------------

let estado = 20261210
function aleatorio() {
  estado = (estado + 0x6d2b79f5) | 0
  let t = estado
  t = Math.imul(t ^ (t >>> 15), t | 1)
  t ^= t + Math.imul(t ^ (t >>> 7), t | 61)
  return ((t ^ (t >>> 14)) >>> 0) / 4294967296
}
const entre = (min, max) => min + aleatorio() * (max - min)
const inteiro = (min, max) => Math.floor(entre(min, max + 1))
const umDe = (lista) => lista[Math.floor(aleatorio() * lista.length)]
const chance = (p) => aleatorio() < p
function sortearPeso(opcoes) {
  // opcoes: [[valor, peso], ...]
  const total = opcoes.reduce((s, [, p]) => s + p, 0)
  let r = aleatorio() * total
  for (const [valor, peso] of opcoes) {
    if ((r -= peso) < 0) return valor
  }
  return opcoes.at(-1)[0]
}
function alguns(lista, min, max) {
  const copia = [...lista]
  const n = Math.min(inteiro(min, max), copia.length)
  const escolhidos = []
  for (let i = 0; i < n; i++) escolhidos.push(copia.splice(Math.floor(aleatorio() * copia.length), 1)[0])
  return escolhidos
}
const arredondar = (valor, passo) => Math.round(valor / passo) * passo

// ---------------------------------------------------------------------------
// Dados sintéticos
// ---------------------------------------------------------------------------

const REGIOES = [
  { cidade: 'Fortaleza', uf: 'CE', peso: 40 },
  { cidade: 'Caucaia', uf: 'CE', peso: 12 },
  { cidade: 'Maracanaú', uf: 'CE', peso: 10 },
  { cidade: 'Eusébio', uf: 'CE', peso: 9 },
  { cidade: 'Aquiraz', uf: 'CE', peso: 7 },
  { cidade: 'Sobral', uf: 'CE', peso: 6 },
  { cidade: 'Recife', uf: 'PE', peso: 9 },
  { cidade: 'Natal', uf: 'RN', peso: 7 }
]

// fator: multiplica os preços da empresa; ritmo: multiplica os prazos; pagamentos: o que ela costuma oferecer
const EMPRESAS = [
  { nome: 'Alicerce Forte Construções', razao: 'Alicerce Forte Construções Ltda', regioes: ['Fortaleza', 'Caucaia', 'Maracanaú'], fator: 1.0, ritmo: 1.0, pagamentos: ['PARCELADO', 'ENTRADA_MAIS_PARCELAS'] },
  { nome: 'Lar Novo Reformas', razao: 'Lar Novo Reformas e Acabamentos Ltda', regioes: ['Fortaleza', 'Eusébio', 'Aquiraz'], fator: 0.92, ritmo: 1.15, pagamentos: ['A_VISTA', 'PARCELADO'] },
  { nome: 'Prumo Engenharia', razao: 'Prumo Engenharia e Construção S.A.', regioes: ['Fortaleza', 'Caucaia', 'Eusébio', 'Sobral'], fator: 1.18, ritmo: 0.8, pagamentos: ['ENTRADA_MAIS_PARCELAS'] },
  { nome: 'Casa & Cia Obras', razao: 'Casa e Cia Obras Ltda', regioes: ['Fortaleza', 'Maracanaú'], fator: 0.86, ritmo: 1.25, pagamentos: ['A_VISTA'] },
  { nome: 'Nordeste Reformas', razao: 'Nordeste Reformas Residenciais Ltda', regioes: ['Fortaleza', 'Caucaia', 'Aquiraz', 'Eusébio'], fator: 0.97, ritmo: 1.05, pagamentos: ['PARCELADO', 'A_VISTA'] },
  { nome: 'Vértice Arquitetura e Obras', razao: 'Vértice Arquitetura e Obras Ltda', regioes: ['Fortaleza', 'Eusébio'], fator: 1.25, ritmo: 0.9, pagamentos: ['ENTRADA_MAIS_PARCELAS', 'PARCELADO'] },
  { nome: 'Mãos à Obra Serviços', razao: 'Mãos à Obra Serviços de Construção Ltda', regioes: ['Maracanaú', 'Caucaia', 'Sobral'], fator: 0.9, ritmo: 1.1, pagamentos: ['A_VISTA', 'ENTRADA_MAIS_PARCELAS'] },
  { nome: 'Sertão Construtora', razao: 'Sertão Construtora e Incorporadora Ltda', regioes: ['Sobral', 'Fortaleza'], fator: 1.05, ritmo: 1.0, pagamentos: ['PARCELADO'] },
  { nome: 'Capibaribe Engenharia', razao: 'Capibaribe Engenharia Ltda', regioes: ['Recife'], fator: 1.08, ritmo: 0.95, pagamentos: ['ENTRADA_MAIS_PARCELAS', 'PARCELADO'] },
  { nome: 'Boa Vista Reformas', razao: 'Boa Vista Reformas Ltda', regioes: ['Recife'], fator: 0.93, ritmo: 1.1, pagamentos: ['A_VISTA', 'PARCELADO'] },
  { nome: 'Potengi Obras', razao: 'Potengi Obras e Serviços Ltda', regioes: ['Natal', 'Recife'], fator: 1.0, ritmo: 1.0, pagamentos: ['PARCELADO', 'ENTRADA_MAIS_PARCELAS'] },
  { nome: 'Dunas Construções', razao: 'Dunas Construções Ltda', regioes: ['Natal'], fator: 0.95, ritmo: 1.2, pagamentos: ['A_VISTA'] },
  // Fica inativa no fim: aparece no histórico, mas não recebe convites novos
  { nome: 'Ponto Firme Obras', razao: 'Ponto Firme Obras Ltda', regioes: ['Fortaleza', 'Aquiraz'], fator: 0.88, ritmo: 1.3, pagamentos: ['A_VISTA', 'PARCELADO'], inativarNoFim: true }
]

const CLIENTES = [
  'Ana Beatriz Lima', 'Bruno Carvalho', 'Carla Menezes', 'Diego Albuquerque', 'Elisa Rocha',
  'Fábio Nogueira', 'Gabriela Pinheiro', 'Henrique Sales', 'Isabela Freitas', 'João Pedro Moura'
]

const MARCAS = ['Portobello', 'Eliane', 'Deca', 'Tigre', 'Docol', 'Suvinil', 'Coral', 'Quartzolit',
  'Votorantim', 'Gerdau', 'Amanco', 'Tramontina', 'Lorenzetti', 'Tigre']

const DESCRICOES = {
  REFORMA: [
    'Reforma completa da cozinha com troca de revestimentos, bancada em granito e nova instalação elétrica.',
    'Reforma de dois banheiros: troca de louças e metais, impermeabilização do box e porcelanato no piso.',
    'Troca de todo o piso por porcelanato, regularização do contrapiso e rodapés novos.',
    'Pintura interna e externa, correção de fissuras e tratamento de infiltração na fachada.',
    'Reforma da área de serviço e varanda, com troca de esquadrias e nova iluminação.',
    'Revisão da instalação elétrica e hidráulica, com troca do quadro de distribuição e da tubulação.',
    'Adequação do layout: retirada de parede não estrutural, gesso no teto e nova pintura.'
  ],
  CONSTRUCAO: [
    'Construção de casa térrea com três quartos, sala integrada, cozinha americana e garagem coberta.',
    'Ampliação com construção de um pavimento superior com duas suítes e varanda.',
    'Construção de edícula com área gourmet, churrasqueira e banheiro de apoio.',
    'Construção de sala comercial térrea com banheiro acessível e fachada em vidro.',
    'Construção de muro de divisa, calçada e garagem para dois carros.'
  ]
}

const PESOS = [
  { preco: 40, prazo: 30, pagamento: 20, marca: 10 },
  { preco: 25, prazo: 25, pagamento: 25, marca: 25 },
  { preco: 60, prazo: 20, pagamento: 10, marca: 10 },
  { preco: 30, prazo: 40, pagamento: 20, marca: 10 },
  { preco: 35, prazo: 20, pagamento: 15, marca: 30 }
]

/** CNPJ sintético com dígitos verificadores válidos (base de 8 dígitos + filial 0001). */
function gerarCnpj(n) {
  const base = String(41_000_000 + n * 7_919_311 % 58_000_000).padStart(8, '0') + '0001'
  const dv = (digitos) => {
    const pesos = digitos.length === 12 ? [5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2] : [6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2]
    const resto = [...digitos].reduce((s, d, i) => s + Number(d) * pesos[i], 0) % 11
    return resto < 2 ? 0 : 11 - resto
  }
  const d1 = dv(base)
  const d2 = dv(base + d1)
  const c = base + d1 + d2
  return `${c.slice(0, 2)}.${c.slice(2, 5)}.${c.slice(5, 8)}/${c.slice(8, 12)}-${c.slice(12)}`
}

const semAcento = (texto) => texto.normalize('NFD').replace(/[̀-ͯ]/g, '')
const slug = (texto) => semAcento(texto).toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '')

// ---------------------------------------------------------------------------
// API
// ---------------------------------------------------------------------------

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
  let dados = null
  try { dados = texto ? JSON.parse(texto) : null } catch { dados = texto }
  if (!resp.ok) {
    const detalhe = dados?.mensagem || dados?.message || dados?.detail || ''
    const erro = new Error(`HTTP ${resp.status} em ${metodo} ${caminho}${detalhe ? `: ${detalhe}` : ''}`)
    erro.status = resp.status
    throw erro
  }
  return dados
}

async function login(email, senha) {
  return (await req('POST', '/auth/login', { corpo: { email, senha } })).accessToken
}

async function listarTudo(caminho, token) {
  return (await req('GET', `${caminho}?size=100`, { token })).conteudo
}

// ---------------------------------------------------------------------------
// Etapas
// ---------------------------------------------------------------------------

async function prepararRegioes(tokenAdmin) {
  const existentes = await listarTudo('/admin/regioes', tokenAdmin)
  const porCidade = {}
  for (const r of REGIOES) {
    let regiao = existentes.find((e) => e.cidade.toLowerCase() === r.cidade.toLowerCase() && e.uf === r.uf)
    if (!regiao) regiao = await req('POST', '/admin/regioes', { token: tokenAdmin, corpo: { cidade: r.cidade, uf: r.uf } })
    porCidade[r.cidade] = { ...regiao, peso: r.peso }
  }
  return porCidade
}

async function prepararEmpresas(tokenAdmin, regioes) {
  const existentes = await listarTudo('/admin/empresas', tokenAdmin)
  const empresas = []
  for (const [i, e] of EMPRESAS.entries()) {
    const cnpj = gerarCnpj(i + 1)
    let empresa = existentes.find((x) => x.cnpj === cnpj.replace(/\D/g, ''))
    if (!empresa) {
      empresa = await req('POST', '/admin/empresas', {
        token: tokenAdmin,
        corpo: {
          razaoSocial: e.razao,
          nomeFantasia: e.nome,
          cnpj,
          email: `orcamentos@${slug(e.nome)}.example.com`,
          telefone: `(85) 9${String(8100 + i * 37).padStart(4, '0')}-${String(1000 + i * 263).slice(-4)}`,
          regiaoIds: e.regioes.map((c) => regioes[c].id)
        }
      })
    }
    empresas.push({ ...e, id: empresa.id })
  }
  return empresas
}

async function prepararClientes() {
  const clientes = []
  for (const nome of CLIENTES) {
    const [primeiro, ...resto] = semAcento(nome).toLowerCase().split(' ')
    const email = `${primeiro}.${resto.at(-1)}@seed.example.com`
    try {
      await req('POST', '/auth/cadastro', { corpo: { nome: `${nome} (Seed)`, email, senha: SENHA_CLIENTES } })
    } catch (e) {
      if (e.status !== 409) throw e
    }
    clientes.push({ nome, email, token: await login(email, SENHA_CLIENTES) })
  }
  return clientes
}

/** Planeja a linha do tempo: idade, situação final e quantidade de propostas de cada cotação. */
function planejarCotacoes() {
  const planos = []
  for (let i = 0; i < TOTAL_COTACOES; i++) {
    // Mais cotações nos meses recentes: a raiz quadrada concentra os sorteios perto de hoje
    const diasAtras = Math.floor(DIAS_DE_HISTORICO * (1 - Math.sqrt(aleatorio())))
    const prazoDias = inteiro(5, 15)
    const prazoVencido = diasAtras > prazoDias
    let situacao
    if (diasAtras <= 2) {
      situacao = 'ABERTA'
    } else if (diasAtras <= 20) {
      situacao = sortearPeso([['ABERTA', 60], ['CONCLUIDA', 25], ['CANCELADA', 15]])
    } else {
      situacao = sortearPeso([['CONCLUIDA', 60], ['CANCELADA', 18], ['EXPIRADA', 15], ['ABERTA', 7]])
    }
    if (situacao === 'EXPIRADA' && !prazoVencido) situacao = 'CANCELADA'

    let propostas
    if (situacao === 'EXPIRADA') propostas = 0
    else if (situacao === 'CONCLUIDA') propostas = inteiro(2, 5)
    else if (situacao === 'CANCELADA') propostas = inteiro(0, 3)
    else propostas = prazoVencido ? inteiro(2, 5) : inteiro(0, 4) // aberta: aguardando escolha ou recebendo propostas

    planos.push({ diasAtras, prazoDias, situacao, propostas })
  }
  return planos.sort((a, b) => b.diasAtras - a.diasAtras)
}

function montarCotacao(regiao) {
  const tipoServico = sortearPeso([['REFORMA', 75], ['CONSTRUCAO', 25]])
  const tipoImovel = sortearPeso([['APARTAMENTO', 45], ['CASA', 40], ['ESCRITORIO', 15]])
  const area = tipoServico === 'CONSTRUCAO'
    ? arredondar(entre(60, 260), 0.5)
    : arredondar(tipoImovel === 'APARTAMENTO' ? entre(35, 140) : entre(40, 220), 0.5)
  const prazoReferencia = tipoServico === 'CONSTRUCAO' ? 90 + area * 0.9 : 20 + area * 0.35
  const formaPagamento = sortearPeso([[null, 30], ['A_VISTA', 20], ['PARCELADO', 30], ['ENTRADA_MAIS_PARCELAS', 20]])
  return {
    tipoServico,
    tipoImovel,
    regiaoId: regiao.id,
    areaM2: area,
    descricao: umDe(DESCRICOES[tipoServico]),
    preferencias: {
      marcas: alguns(MARCAS, 0, 3),
      prazoMaximoObraDias: chance(0.6) ? Math.round(prazoReferencia * entre(1.0, 1.4)) : null,
      formaPagamento
    },
    pesos: umDe(PESOS)
  }
}

function montarProposta(empresa, cotacao) {
  const construcao = cotacao.tipoServico === 'CONSTRUCAO'
  const area = cotacao.areaM2
  const variacao = () => entre(0.9, 1.12)
  const material = arredondar(area * (construcao ? entre(1100, 1600) : entre(220, 420)) * empresa.fator * variacao(), 10)
  const maoDeObra = arredondar(area * (construcao ? entre(700, 1050) : entre(170, 310)) * empresa.fator * variacao(), 10)
  const prazoBase = construcao ? 90 + area * 0.9 : 20 + area * 0.35
  const prazo = Math.max(7, Math.round(prazoBase * empresa.ritmo * entre(0.85, 1.2)))

  const tipo = umDe(empresa.pagamentos)
  const pagamento = tipo === 'A_VISTA'
    ? { tipo, percentualEntrada: 100, numeroParcelas: 1, comJuros: false }
    : tipo === 'PARCELADO'
      ? { tipo, percentualEntrada: 0, numeroParcelas: umDe([3, 6, 10, 12]), comJuros: chance(0.2) }
      : { tipo, percentualEntrada: umDe([10, 20, 30, 40]), numeroParcelas: umDe([3, 4, 6, 8, 10]), comJuros: false }

  const preferidas = cotacao.preferencias.marcas
  const marcas = [...new Set([...alguns(preferidas, 0, preferidas.length), ...alguns(MARCAS, 1, 2)])]
  const validade = new Date(Date.now() + inteiro(15, 45) * DIA_MS).toISOString().slice(0, 10)

  return {
    empresaId: empresa.id,
    precoMaterial: material,
    precoMaoDeObra: maoDeObra,
    prazoConclusaoDias: prazo,
    pagamento,
    marcas,
    validadeAte: validade,
    observacoes: umDe([
      'Inclui limpeza pós-obra e retirada de entulho.',
      'Garantia de 12 meses sobre a mão de obra.',
      'Visita técnica sem custo antes do início.',
      'Material entregue em etapas, conforme o cronograma.',
      null
    ])
  }
}

/** Escolhe pela posição no ranking: na maioria das vezes a recomendada (1º lugar). */
async function escolherPeloRanking(cliente, cotacaoId) {
  const ranking = await req('GET', `/cotacoes/${cotacaoId}/propostas`, { token: cliente.token })
  if (ranking.length === 0) return false
  const pesos = [[1, 65], [2, 25], [3, 10]].filter(([pos]) => pos <= ranking.length)
  const posicao = sortearPeso(pesos)
  const escolhida = ranking.find((p) => p.posicao === posicao) ?? ranking[0]
  await req('POST', `/cotacoes/${cotacaoId}/escolha`, { token: cliente.token, corpo: { propostaId: escolhida.propostaId } })
  return true
}

// ---------------------------------------------------------------------------
// Datas (psql no container do banco)
// ---------------------------------------------------------------------------

/** Horário comercial (8h às 19h, horário de Brasília) de um dia no passado. */
function momento(diasAtras, agora) {
  const d = new Date(agora - diasAtras * DIA_MS)
  d.setUTCHours(11 + inteiro(0, 11), inteiro(0, 59), inteiro(0, 59), 0)
  return Math.min(d.getTime(), agora - 3 * 60 * 60 * 1000)
}
const ts = (ms) => `'${new Date(ms).toISOString()}'::timestamptz`

function montarSqlDatas(registros, ids) {
  const agora = Date.now()
  const linhas = ['BEGIN;']
  const inicio = agora - (DIAS_DE_HISTORICO + 15) * DIA_MS

  // Cadastros antes da primeira cotação
  linhas.push(`UPDATE usuario SET criado_em = ${ts(inicio)}, atualizado_em = ${ts(inicio)} WHERE email LIKE '%@seed.example.com';`)
  linhas.push(`UPDATE empresa SET criado_em = ${ts(inicio)}, atualizado_em = ${ts(inicio)} WHERE id IN (${ids.empresas.join(',')});`)
  linhas.push(`UPDATE regiao SET criado_em = ${ts(inicio)}, atualizado_em = ${ts(inicio)} WHERE id IN (${ids.regioes.join(',')});`)

  for (const r of registros) {
    const criado = momento(r.diasAtras, agora)
    const prazoAte = criado + r.prazoDias * DIA_MS
    const ultimoDiaPropostas = Math.max(criado + 15 * 60 * 1000, Math.min(prazoAte, agora - 60 * 60 * 1000))
    const campos = [`criado_em = ${ts(criado)}`, `prazo_propostas_ate = ${ts(prazoAte)}`]
    let atualizado = criado

    // Propostas chegam entre a criação e o fim do prazo (ou agora, se o prazo não acabou)
    for (const id of r.propostaIds) {
      const chegada = criado + entre(0.05, 1) * (ultimoDiaPropostas - criado)
      atualizado = Math.max(atualizado, chegada)
      const sets = [`criado_em = ${ts(chegada)}`, `atualizado_em = ${ts(chegada)}`]
      // Em cotações já finalizadas, a validade acompanha a data da proposta
      if (r.situacao !== 'ABERTA') {
        sets.push(`validade_ate = '${new Date(chegada + inteiro(20, 40) * DIA_MS).toISOString().slice(0, 10)}'::date`)
      }
      linhas.push(`UPDATE proposta SET ${sets.join(', ')} WHERE id = ${id};`)
    }

    if (r.situacao === 'CONCLUIDA') {
      const escolha = Math.max(atualizado + 10 * 60 * 1000, Math.min(atualizado + entre(0.3, 6) * DIA_MS, agora - 30 * 60 * 1000))
      campos.push(`escolhida_em = ${ts(escolha)}`)
      atualizado = escolha
    } else if (r.situacao === 'CANCELADA') {
      const cancelamento = Math.max(atualizado + 10 * 60 * 1000, Math.min(atualizado + entre(0.5, 4) * DIA_MS, agora - 30 * 60 * 1000))
      campos.push(`cancelada_em = ${ts(cancelamento)}`)
      atualizado = cancelamento
    } else if (r.situacao === 'EXPIRADA') {
      // O que a rotina de prazos faz (RN-003-06): sem propostas no prazo, a cotação expira
      campos.push(`situacao = 'EXPIRADA'`, `prazo_encerrado_processado_em = ${ts(prazoAte)}`)
      atualizado = prazoAte
    } else if (prazoAte < agora) {
      // Aberta com prazo encerrado e propostas: aguardando a escolha do cliente
      campos.push(`prazo_encerrado_processado_em = ${ts(prazoAte)}`)
      atualizado = Math.max(atualizado, prazoAte)
    }
    campos.push(`atualizado_em = ${ts(atualizado)}`)
    linhas.push(`UPDATE cotacao SET ${campos.join(', ')} WHERE id = ${r.cotacaoId};`)
  }
  linhas.push('COMMIT;')
  return linhas.join('\n')
}

function executarSql(sql) {
  const r = spawnSync('docker', ['compose', 'exec', '-T', 'db', 'psql', '-U', DB_USUARIO, '-d', 'maodeobra', '-q', '-v', 'ON_ERROR_STOP=1'], {
    cwd: RAIZ,
    input: sql,
    encoding: 'utf-8'
  })
  if (r.error || r.status !== 0) {
    throw new Error(`falha ao executar o psql no container "db": ${r.error?.message || r.stderr.trim()}`)
  }
}

// ---------------------------------------------------------------------------

async function main() {
  console.log(`Conectando em ${BASE}...`)
  const tokenAdmin = await login(ADMIN_EMAIL, ADMIN_SENHA)

  // Idempotência: se o primeiro cliente do seed já existe, a base já foi povoada
  const [primeiro, ...resto] = semAcento(CLIENTES[0]).toLowerCase().split(' ')
  try {
    await login(`${primeiro}.${resto.at(-1)}@seed.example.com`, SENHA_CLIENTES)
    console.log('A base já tem os dados deste seed. Nada foi alterado.')
    console.log('Para recomeçar do zero: docker compose down -v && docker compose up -d')
    return
  } catch (e) {
    if (e.status === undefined || e.status >= 500) throw e
  }

  const regioes = await prepararRegioes(tokenAdmin)
  console.log(`✓ ${Object.keys(regioes).length} regiões`)
  const empresas = await prepararEmpresas(tokenAdmin, regioes)
  console.log(`✓ ${empresas.length} empresas`)
  const clientes = await prepararClientes()
  console.log(`✓ ${clientes.length} clientes`)

  const planos = planejarCotacoes()
  const registros = []
  const contagem = { ABERTA: 0, CONCLUIDA: 0, CANCELADA: 0, EXPIRADA: 0 }
  let totalPropostas = 0
  const regioesPorPeso = Object.values(regioes).map((r) => [r, r.peso])

  for (const [i, plano] of planos.entries()) {
    const cliente = clientes[i % clientes.length]
    const regiao = sortearPeso(regioesPorPeso)
    const corpo = { ...montarCotacao(regiao), prazoPropostasDias: plano.prazoDias }
    const cotacao = await req('POST', '/cotacoes', { token: cliente.token, corpo })

    const daRegiao = empresas.filter((e) => e.regioes.includes(regiao.cidade))
    const participantes = alguns(daRegiao, plano.propostas, plano.propostas)
    const propostaIds = []
    for (const empresa of participantes) {
      const proposta = await req('POST', `/admin/cotacoes/${cotacao.id}/propostas`, {
        token: tokenAdmin,
        corpo: montarProposta(empresa, corpo)
      })
      propostaIds.push(proposta.id ?? proposta.propostaId)
    }
    totalPropostas += propostaIds.length

    let situacao = plano.situacao
    if (situacao === 'CONCLUIDA' && !(await escolherPeloRanking(cliente, cotacao.id))) situacao = 'CANCELADA'
    if (situacao === 'CANCELADA') await req('POST', `/cotacoes/${cotacao.id}/cancelamento`, { token: cliente.token })
    if (situacao === 'EXPIRADA' && propostaIds.length > 0) situacao = 'ABERTA'

    contagem[situacao]++
    registros.push({ ...plano, situacao, cotacaoId: cotacao.id, propostaIds })
    process.stdout.write(`\r  cotações: ${i + 1}/${planos.length}`)
  }
  console.log(`\n✓ ${registros.length} cotações e ${totalPropostas} propostas`)

  for (const empresa of empresas.filter((e) => e.inativarNoFim)) {
    await req('PATCH', `/admin/empresas/${empresa.id}/situacao`, { token: tokenAdmin, corpo: { ativa: false } })
  }

  if (AJUSTAR_DATAS) {
    executarSql(montarSqlDatas(registros, {
      empresas: empresas.map((e) => e.id),
      regioes: Object.values(regioes).map((r) => r.id)
    }))
    console.log(`✓ Datas distribuídas nos últimos ${DIAS_DE_HISTORICO} dias`)
  } else {
    console.log('! --sem-datas: as datas ficaram como hoje e não há cotações expiradas')
    contagem.ABERTA += contagem.EXPIRADA
    contagem.EXPIRADA = 0
  }

  console.log('\n=== Base povoada ===')
  console.log(`Situações: ${Object.entries(contagem).map(([s, n]) => `${s} ${n}`).join(' · ')}`)
  console.log(`URL:       http://localhost:${PORTA}`)
  console.log(`Admin:     ${ADMIN_EMAIL} (senha do .env; no dashboard, escolha os últimos 6 meses)`)
  console.log(`Clientes:  ${clientes[0].email} … ${clientes.at(-1).email} / ${SENHA_CLIENTES}`)
}

main().catch((err) => {
  console.error('\nErro ao povoar a base:', err.message)
  process.exit(1)
})
