import { sessao, salvarTokens, limparSessao } from './sessao'

/** Erro devolvido pela API (formato Problem Details), com a mensagem pronta para exibir. */
export class ErroApi extends Error {
  constructor(mensagem, status, campos = []) {
    super(mensagem)
    this.status = status
    this.campos = campos
  }
}

function mensagemDeErro(dados, status) {
  if (dados?.campos?.length) return dados.campos.map((c) => c.mensagem).join(' · ')
  if (dados?.detail) return dados.detail
  if (status === 403) return 'Você não tem permissão para esta ação.'
  if (status >= 500) return 'Erro no servidor. Tente novamente em instantes.'
  return `Erro ${status}`
}

let renovacaoEmAndamento = null

async function renovarToken() {
  if (!sessao.refreshToken) return false
  renovacaoEmAndamento ??= fetch('/api/auth/refresh', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ refreshToken: sessao.refreshToken })
  })
    .then(async (r) => {
      if (!r.ok) return false
      salvarTokens(await r.json())
      return true
    })
    .catch(() => false)
    .finally(() => {
      renovacaoEmAndamento = null
    })
  return renovacaoEmAndamento
}

async function requisicao(metodo, caminho, corpo, podeRenovar = true) {
  const headers = { Accept: 'application/json' }
  if (corpo !== undefined) headers['Content-Type'] = 'application/json'
  if (sessao.accessToken) headers.Authorization = `Bearer ${sessao.accessToken}`

  let resposta
  try {
    resposta = await fetch(`/api${caminho}`, {
      method: metodo,
      headers,
      body: corpo === undefined ? undefined : JSON.stringify(corpo)
    })
  } catch {
    throw new ErroApi('Não foi possível falar com o servidor. Ele está no ar?', 0)
  }

  // Token de acesso vencido (15 min): renova uma vez com o refresh token e repete a chamada
  if (resposta.status === 401 && podeRenovar && sessao.refreshToken && !caminho.startsWith('/auth/')) {
    if (await renovarToken()) return requisicao(metodo, caminho, corpo, false)
    limparSessao()
    window.location.assign('/login')
    throw new ErroApi('Sessão expirada. Faça login novamente.', 401)
  }

  if (resposta.status === 204) return null
  const dados = await resposta.json().catch(() => null)
  if (!resposta.ok) throw new ErroApi(mensagemDeErro(dados, resposta.status), resposta.status, dados?.campos)
  return dados
}

/** Monta a query string, ignorando valores vazios. */
export function query(parametros) {
  const p = new URLSearchParams()
  Object.entries(parametros).forEach(([k, v]) => {
    if (v !== null && v !== undefined && v !== '') p.append(k, v)
  })
  const texto = p.toString()
  return texto ? `?${texto}` : ''
}

export const api = {
  get: (caminho) => requisicao('GET', caminho),
  post: (caminho, corpo) => requisicao('POST', caminho, corpo ?? {}),
  put: (caminho, corpo) => requisicao('PUT', caminho, corpo),
  patch: (caminho, corpo) => requisicao('PATCH', caminho, corpo),
  delete: (caminho) => requisicao('DELETE', caminho)
}
