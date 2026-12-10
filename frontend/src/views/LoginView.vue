<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { Mail, Lock, ArrowRight, AlertCircle } from 'lucide-vue-next'
import { api } from '../api'
import { salvarTokens, paginaInicial } from '../sessao'
import { mostrarToast } from '../toast'
import AuthLayout from '../components/AuthLayout.vue'

const router = useRouter()
const email = ref('')
const senha = ref('')
const erro = ref('')
const enviando = ref(false)

async function entrar() {
  erro.value = ''
  enviando.value = true
  try {
    salvarTokens(await api.post('/auth/login', { email: email.value, senha: senha.value }))
    mostrarToast('Bem-vindo de volta!', 'sucesso')
    router.push(paginaInicial())
  } catch (e) {
    erro.value = e.message
  } finally {
    enviando.value = false
  }
}
</script>

<template>
  <AuthLayout
    titulo="Entrar na plataforma"
    subtitulo="Acesse suas cotações ou o painel administrativo."
  >
    <form class="space-y-4" @submit.prevent="entrar">
      <div>
        <label for="login-email" class="mb-1.5 block text-sm font-medium text-slate-700">E-mail</label>
        <div class="relative">
          <Mail class="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            id="login-email"
            v-model="email"
            type="email"
            autocomplete="username"
            required
            placeholder="voce@exemplo.com"
            class="w-full rounded-xl border border-slate-300 bg-white py-2.5 pr-3.5 pl-10 text-sm text-slate-900 transition outline-none placeholder:text-slate-400 focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
          />
        </div>
      </div>

      <div>
        <label for="login-senha" class="mb-1.5 block text-sm font-medium text-slate-700">Senha</label>
        <div class="relative">
          <Lock class="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            id="login-senha"
            v-model="senha"
            type="password"
            autocomplete="current-password"
            required
            placeholder="••••••••"
            class="w-full rounded-xl border border-slate-300 bg-white py-2.5 pr-3.5 pl-10 text-sm text-slate-900 transition outline-none placeholder:text-slate-400 focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
          />
        </div>
      </div>

      <div v-if="erro" class="flex items-start gap-2.5 rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-sm text-rose-700">
        <AlertCircle class="mt-0.5 h-4 w-4 shrink-0" />
        <span>{{ erro }}</span>
      </div>

      <button
        type="submit"
        :disabled="enviando"
        class="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-amber-500 px-4 py-2.5 text-sm font-semibold text-slate-950 shadow-xs transition hover:bg-amber-400 disabled:opacity-60"
      >
        <span>{{ enviando ? 'Entrando…' : 'Entrar' }}</span>
        <ArrowRight v-if="!enviando" class="h-4 w-4" />
      </button>

      <p class="pt-2 text-center text-sm text-slate-600">
        Ainda não tem conta?
        <RouterLink to="/cadastro" class="font-semibold text-teal-700 hover:text-teal-800 hover:underline">
          Criar conta de cliente
        </RouterLink>
      </p>
    </form>
  </AuthLayout>
</template>
