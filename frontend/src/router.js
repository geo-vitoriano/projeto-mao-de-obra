import { createRouter, createWebHistory } from 'vue-router'
import { logado, sessao, paginaInicial } from './sessao'

import LoginView from './views/LoginView.vue'
import CadastroView from './views/CadastroView.vue'
import CotacoesView from './views/cliente/CotacoesView.vue'
import NovaCotacaoView from './views/cliente/NovaCotacaoView.vue'
import CotacaoView from './views/cliente/CotacaoView.vue'
import AdminRegioesView from './views/admin/AdminRegioesView.vue'
import AdminEmpresasView from './views/admin/AdminEmpresasView.vue'
import AdminCotacoesView from './views/admin/AdminCotacoesView.vue'
import AdminCotacaoView from './views/admin/AdminCotacaoView.vue'
import AdminDashboardView from './views/admin/AdminDashboardView.vue'

const routes = [
  { path: '/', redirect: () => (logado() ? paginaInicial() : '/login') },
  { path: '/login', component: LoginView, meta: { publica: true } },
  { path: '/cadastro', component: CadastroView, meta: { publica: true } },

  { path: '/cotacoes', component: CotacoesView, meta: { perfil: 'CLIENTE' } },
  { path: '/cotacoes/nova', component: NovaCotacaoView, meta: { perfil: 'CLIENTE' } },
  { path: '/cotacoes/:id', component: CotacaoView, meta: { perfil: 'CLIENTE' }, props: true },

  { path: '/admin/cotacoes', component: AdminCotacoesView, meta: { perfil: 'ADMIN' } },
  { path: '/admin/cotacoes/nova', component: NovaCotacaoView, meta: { perfil: 'ADMIN' }, props: { modoAdmin: true } },
  { path: '/admin/cotacoes/:id', component: AdminCotacaoView, meta: { perfil: 'ADMIN' }, props: true },
  { path: '/admin/empresas', component: AdminEmpresasView, meta: { perfil: 'ADMIN' } },
  { path: '/admin/regioes', component: AdminRegioesView, meta: { perfil: 'ADMIN' } },
  { path: '/admin/dashboard', component: AdminDashboardView, meta: { perfil: 'ADMIN' } },

  { path: '/:caminho(.*)*', redirect: '/' }
]

const router = createRouter({ history: createWebHistory(), routes })

// Telas restritas exigem login e o perfil certo; quem já está logado não vê login/cadastro
router.beforeEach((destino) => {
  if (destino.meta.publica) return logado() ? paginaInicial() : true
  if (!logado()) return '/login'
  if (destino.meta.perfil && destino.meta.perfil !== sessao.perfil) return paginaInicial()
  return true
})

export default router
