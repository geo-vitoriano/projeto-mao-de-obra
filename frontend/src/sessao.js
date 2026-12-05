import { reactive } from 'vue'

// Sessão do usuário logado. Os tokens ficam no localStorage para sobreviver a um recarregamento;
// o acesso é protegido com try/catch porque o navegador pode bloquear o armazenamento.
const CHAVE = 'maodeobra.sessao'

function ler() {
  try {
    return JSON.parse(localStorage.getItem(CHAVE)) || {}
  } catch {
    return {}
  }
}

function gravar(dados) {
  try {
    localStorage.setItem(CHAVE, JSON.stringify(dados))
  } catch {
    /* sem armazenamento: a sessão dura só até recarregar a página */
  }
}

/** Lê os claims do JWT (sem validar: quem valida é o backend). */
function claims(token) {
  try {
    const base64 = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    const json = decodeURIComponent(
      atob(base64).split('').map((c) => '%' + c.charCodeAt(0).toString(16).padStart(2, '0')).join('')
    )
    return JSON.parse(json)
  } catch {
    return {}
  }
}

const inicial = ler()

export const sessao = reactive({
  accessToken: inicial.accessToken || null,
  refreshToken: inicial.refreshToken || null,
  perfil: inicial.perfil || null,
  nome: inicial.nome || null
})

export function salvarTokens(tokens) {
  const c = claims(tokens.accessToken)
  sessao.accessToken = tokens.accessToken
  sessao.refreshToken = tokens.refreshToken
  sessao.perfil = c.perfil || null
  sessao.nome = c.nome || null
  gravar({ ...sessao })
}

export function limparSessao() {
  sessao.accessToken = null
  sessao.refreshToken = null
  sessao.perfil = null
  sessao.nome = null
  gravar({})
}

export const logado = () => !!sessao.accessToken
export const ehAdmin = () => sessao.perfil === 'ADMIN'
export const paginaInicial = () => (ehAdmin() ? '/admin/cotacoes' : '/cotacoes')
