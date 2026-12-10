<script setup>
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  HardHat,
  FileText,
  PlusCircle,
  Building2,
  MapPin,
  BarChart3,
  LogOut,
  Menu,
  X,
  ChevronLeft,
  BookOpen,
  ExternalLink
} from 'lucide-vue-next'
import { api } from '../api'
import { sessao, ehAdmin, limparSessao } from '../sessao'
import { mostrarToast } from '../toast'

const route = useRoute()
const router = useRouter()
const menuAberto = ref(false)
const recolhida = ref(localStorage.getItem('maodeobra.sidebarRecolhida') === 'true')

watch(
  () => route.fullPath,
  () => {
    menuAberto.value = false
  }
)

function alternarRecolhida() {
  recolhida.value = !recolhida.value
  localStorage.setItem('maodeobra.sidebarRecolhida', String(recolhida.value))
}

const linksAdmin = [
  { para: '/admin/cotacoes', rotulo: 'Cotações', icone: FileText },
  { para: '/admin/empresas', rotulo: 'Empresas', icone: Building2 },
  { para: '/admin/regioes', rotulo: 'Regiões', icone: MapPin },
  { para: '/admin/dashboard', rotulo: 'Dashboard', icone: BarChart3 }
]

const linksCliente = [
  { para: '/cotacoes', rotulo: 'Minhas cotações', icone: FileText },
  { para: '/cotacoes/nova', rotulo: 'Nova cotação', icone: PlusCircle }
]

function ativo(para) {
  if (para === '/cotacoes') return route.path === '/cotacoes' || (route.path.startsWith('/cotacoes/') && route.path !== '/cotacoes/nova')
  return route.path === para || route.path.startsWith(para + '/')
}

async function sair() {
  try {
    if (sessao.refreshToken) await api.post('/auth/logout', { refreshToken: sessao.refreshToken })
  } catch {
    /* encerra sessão local mesmo se o servidor não responder */
  }
  limparSessao()
  mostrarToast('Você saiu da sua conta.', 'info')
  router.push('/login')
}
</script>

<template>
  <div class="min-h-screen bg-slate-50 lg:flex">
    <!-- Overlay mobile -->
    <div
      v-if="menuAberto"
      class="fixed inset-0 z-40 bg-slate-950/60 backdrop-blur-xs lg:hidden"
      @click="menuAberto = false"
    />

    <!-- Sidebar (fixa na altura da tela e retrátil no desktop; drawer no mobile) -->
    <aside
      class="fixed inset-y-0 left-0 z-50 flex flex-col bg-slate-900 text-slate-100 transition-all duration-200 ease-out lg:sticky lg:top-0 lg:h-screen lg:shrink-0 lg:translate-x-0"
      :class="[
        menuAberto ? 'translate-x-0' : '-translate-x-full',
        recolhida ? 'w-64 lg:w-20' : 'w-64'
      ]"
    >
      <!-- Botão retrátil moderno na borda direita (desktop) -->
      <button
        type="button"
        class="absolute top-12 -right-3.5 z-20 hidden h-7 w-7 items-center justify-center rounded-full border border-slate-200 bg-white text-slate-600 shadow-md transition hover:scale-105 hover:border-amber-400 hover:text-amber-600 lg:flex"
        :title="recolhida ? 'Expandir menu' : 'Recolher menu'"
        :aria-label="recolhida ? 'Expandir menu' : 'Recolher menu'"
        @click="alternarRecolhida"
      >
        <ChevronLeft class="h-4 w-4 transition-transform duration-200" :class="{ 'rotate-180': recolhida }" />
      </button>

      <div
        class="flex h-16 items-center border-b border-slate-800 px-4"
        :class="recolhida ? 'justify-between lg:justify-center' : 'justify-between'"
      >
        <RouterLink to="/" class="flex items-center gap-2.5 overflow-hidden" :title="recolhida ? 'Mão de Obra' : undefined">
          <div class="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-amber-500 text-slate-950 shadow-xs">
            <HardHat class="h-5 w-5" />
          </div>
          <div class="leading-tight" :class="{ 'lg:hidden': recolhida }">
            <span class="block text-sm font-bold tracking-tight text-white">Mão de Obra</span>
            <span class="block text-[11px] text-slate-400">{{ ehAdmin() ? 'Painel Admin' : 'Portal do Cliente' }}</span>
          </div>
        </RouterLink>

        <!-- Botão fechar no mobile -->
        <button
          type="button"
          class="rounded-lg p-1.5 text-slate-400 hover:bg-slate-800 hover:text-white lg:hidden"
          aria-label="Fechar menu"
          @click="menuAberto = false"
        >
          <X class="h-5 w-5" />
        </button>
      </div>

      <nav class="flex-1 space-y-1 overflow-y-auto px-3 py-4">
        <RouterLink
          v-for="item in ehAdmin() ? linksAdmin : linksCliente"
          :key="item.para"
          :to="item.para"
          :title="recolhida ? item.rotulo : undefined"
          class="flex items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-medium transition"
          :class="[
            recolhida ? 'lg:justify-center lg:px-2' : '',
            ativo(item.para)
              ? 'bg-amber-500/15 text-amber-400 ring-1 ring-amber-500/30'
              : 'text-slate-300 hover:bg-slate-800 hover:text-white'
          ]"
        >
          <component :is="item.icone" class="h-4.5 w-4.5 shrink-0" />
          <span :class="{ 'lg:hidden': recolhida }">{{ item.rotulo }}</span>
        </RouterLink>

        <!-- Atalho Swagger apenas para Admin -->
        <div v-if="ehAdmin()" class="pt-3">
          <div class="mb-2 border-t border-slate-800" />
          <a
            href="/swagger-ui.html"
            target="_blank"
            rel="noopener noreferrer"
            :title="recolhida ? 'Documentação da API (Swagger)' : undefined"
            class="flex items-center justify-between gap-2 rounded-xl px-3.5 py-2 text-xs font-medium text-slate-400 transition hover:bg-slate-800 hover:text-teal-300"
            :class="{ 'lg:justify-center lg:px-2': recolhida }"
          >
            <span class="flex items-center gap-3">
              <BookOpen class="h-4 w-4 shrink-0" />
              <span :class="{ 'lg:hidden': recolhida }">API Swagger</span>
            </span>
            <ExternalLink class="h-3.5 w-3.5 shrink-0 opacity-70" :class="{ 'lg:hidden': recolhida }" />
          </a>
        </div>
      </nav>

      <!-- Rodapé fixo com perfil + sair -->
      <div class="border-t border-slate-800 p-3">
        <div
          class="flex items-center gap-3 rounded-xl bg-slate-800/70 px-3 py-2.5"
          :class="{ 'lg:justify-center lg:px-2': recolhida }"
          :title="recolhida ? `${sessao.nome || 'Usuário'} (${ehAdmin() ? 'Admin' : 'Cliente'})` : undefined"
        >
          <div class="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-teal-600 text-xs font-bold text-white uppercase">
            {{ (sessao.nome || 'U').slice(0, 2) }}
          </div>
          <div class="min-w-0 flex-1" :class="{ 'lg:hidden': recolhida }">
            <p class="truncate text-sm font-semibold text-white">{{ sessao.nome || 'Usuário' }}</p>
            <p class="text-xs text-slate-400">{{ ehAdmin() ? 'Administrador' : 'Cliente' }}</p>
          </div>
        </div>
        <button
          type="button"
          :title="recolhida ? 'Sair da conta' : undefined"
          class="mt-2.5 flex w-full items-center justify-center gap-2 rounded-xl border border-slate-700 bg-slate-800/50 px-3 py-2 text-xs font-medium text-slate-300 transition hover:border-slate-600 hover:bg-slate-800 hover:text-white"
          @click="sair"
        >
          <LogOut class="h-4 w-4 shrink-0" />
          <span :class="{ 'lg:hidden': recolhida }">Sair da conta</span>
        </button>
      </div>
    </aside>

    <!-- Coluna principal -->
    <div class="flex min-w-0 flex-1 flex-col">
      <!-- Topbar mobile -->
      <header class="sticky top-0 z-30 flex h-14 items-center justify-between border-b border-slate-200 bg-white/95 px-4 backdrop-blur-xs lg:hidden">
        <button
          type="button"
          class="inline-flex items-center gap-2 rounded-lg p-1.5 text-slate-700 hover:bg-slate-100"
          aria-label="Abrir menu"
          @click="menuAberto = true"
        >
          <Menu class="h-5 w-5" />
        </button>
        <div class="flex items-center gap-2">
          <div class="flex h-7 w-7 items-center justify-center rounded-lg bg-amber-500 text-slate-950">
            <HardHat class="h-4 w-4" />
          </div>
          <span class="text-sm font-bold text-slate-900">Mão de Obra</span>
        </div>
        <span class="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-semibold text-slate-700">
          {{ ehAdmin() ? 'Admin' : 'Cliente' }}
        </span>
      </header>

      <main class="mx-auto w-full max-w-7xl flex-1 px-4 py-6 sm:px-6 lg:px-8 lg:py-8">
        <slot />
      </main>
    </div>
  </div>
</template>
