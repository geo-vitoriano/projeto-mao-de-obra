<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { User, Mail, Lock, ArrowRight, AlertCircle } from 'lucide-vue-next'
import { api } from '../api'
import { salvarTokens, paginaInicial } from '../sessao'
import { mostrarToast } from '../toast'
import AuthLayout from '../components/AuthLayout.vue'

const router = useRouter()
const form = ref({ nome: '', email: '', senha: '' })
const erro = ref('')
const enviando = ref(false)

async function cadastrar() {
  erro.value = ''
  enviando.value = true
  try {
    await api.post('/auth/cadastro', form.value)
    salvarTokens(await api.post('/auth/login', { email: form.value.email, senha: form.value.senha }))
    mostrarToast('Conta criada com sucesso!', 'sucesso')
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
    titulo="Criar conta de cliente"
    subtitulo="Solicite cotações gratuitas e compare propostas da sua região."
  >
    <form class="space-y-4" @submit.prevent="cadastrar">
      <div>
        <label for="cad-nome" class="mb-1.5 block text-sm font-medium text-slate-700">Nome completo</label>
        <div class="relative">
          <User class="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            id="cad-nome"
            v-model="form.nome"
            maxlength="120"
            required
            placeholder="Maria Silva"
            class="w-full rounded-xl border border-slate-300 bg-white py-2.5 pr-3.5 pl-10 text-sm text-slate-900 transition outline-none placeholder:text-slate-400 focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
          />
        </div>
      </div>

      <div>
        <label for="cad-email" class="mb-1.5 block text-sm font-medium text-slate-700">E-mail</label>
        <div class="relative">
          <Mail class="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            id="cad-email"
            v-model="form.email"
            type="email"
            maxlength="160"
            autocomplete="username"
            required
            placeholder="voce@exemplo.com"
            class="w-full rounded-xl border border-slate-300 bg-white py-2.5 pr-3.5 pl-10 text-sm text-slate-900 transition outline-none placeholder:text-slate-400 focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
          />
        </div>
      </div>

      <div>
        <label for="cad-senha" class="mb-1.5 block text-sm font-medium text-slate-700">Senha</label>
        <div class="relative">
          <Lock class="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            id="cad-senha"
            v-model="form.senha"
            type="password"
            minlength="8"
            maxlength="72"
            autocomplete="new-password"
            required
            placeholder="Mínimo 8 caracteres"
            class="w-full rounded-xl border border-slate-300 bg-white py-2.5 pr-3.5 pl-10 text-sm text-slate-900 transition outline-none placeholder:text-slate-400 focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20"
          />
        </div>
        <p class="mt-1.5 text-xs text-slate-500">Use pelo menos 8 caracteres, incluindo letras e números.</p>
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
        <span>{{ enviando ? 'Criando conta…' : 'Criar conta' }}</span>
        <ArrowRight v-if="!enviando" class="h-4 w-4" />
      </button>

      <p class="pt-2 text-center text-sm text-slate-600">
        Já tem conta?
        <RouterLink to="/login" class="font-semibold text-teal-700 hover:text-teal-800 hover:underline">
          Entrar agora
        </RouterLink>
      </p>
    </form>
  </AuthLayout>
</template>
