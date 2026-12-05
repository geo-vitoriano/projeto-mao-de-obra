<script setup>
import { useRouter } from 'vue-router'
import { api } from './api'
import { sessao, logado, ehAdmin, limparSessao } from './sessao'

const router = useRouter()

async function sair() {
  try {
    if (sessao.refreshToken) await api.post('/auth/logout', { refreshToken: sessao.refreshToken })
  } catch {
    /* mesmo com erro, a sessão local é encerrada */
  }
  limparSessao()
  router.push('/login')
}
</script>

<template>
  <header v-if="logado()" class="topo">
    <div class="topo-conteudo">
      <RouterLink to="/" class="marca">Mão de Obra</RouterLink>
      <nav class="menu" v-if="ehAdmin()">
        <RouterLink to="/admin/cotacoes">Cotações</RouterLink>
        <RouterLink to="/admin/empresas">Empresas</RouterLink>
        <RouterLink to="/admin/regioes">Regiões</RouterLink>
        <RouterLink to="/admin/dashboard">Dashboard</RouterLink>
      </nav>
      <nav class="menu" v-else>
        <RouterLink to="/cotacoes">Minhas cotações</RouterLink>
        <RouterLink to="/cotacoes/nova">Nova cotação</RouterLink>
      </nav>
      <div class="usuario">
        <span>{{ sessao.nome }} <span class="selo">{{ ehAdmin() ? 'Admin' : 'Cliente' }}</span></span>
        <button class="secundario pequeno" @click="sair">Sair</button>
      </div>
    </div>
  </header>
  <main class="pagina">
    <RouterView />
  </main>
</template>
