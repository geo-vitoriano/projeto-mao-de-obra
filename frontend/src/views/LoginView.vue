<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../api'
import { salvarTokens, paginaInicial } from '../sessao'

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
    router.push(paginaInicial())
  } catch (e) {
    erro.value = e.message
  } finally {
    enviando.value = false
  }
}
</script>

<template>
  <div class="tela-acesso">
    <div class="cartao">
      <h1>Mão de Obra</h1>
      <p class="secundario">Compare propostas de empresas de construção e reforma.</p>
      <form @submit.prevent="entrar">
        <label>E-mail <input v-model="email" type="email" autocomplete="username" required /></label>
        <label>Senha <input v-model="senha" type="password" autocomplete="current-password" required /></label>
        <div v-if="erro" class="erro">{{ erro }}</div>
        <div class="acoes">
          <button :disabled="enviando">{{ enviando ? 'Entrando…' : 'Entrar' }}</button>
          <RouterLink to="/cadastro">Criar conta de cliente</RouterLink>
        </div>
      </form>
    </div>
  </div>
</template>
