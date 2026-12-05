<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../api'
import { salvarTokens, paginaInicial } from '../sessao'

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
      <h1>Criar conta</h1>
      <p class="secundario">Conta de cliente, para solicitar cotações.</p>
      <form @submit.prevent="cadastrar">
        <label>Nome <input v-model="form.nome" maxlength="120" required /></label>
        <label>E-mail <input v-model="form.email" type="email" maxlength="160" autocomplete="username" required /></label>
        <label>
          Senha
          <input v-model="form.senha" type="password" minlength="8" maxlength="72" autocomplete="new-password" required />
          <span class="secundario pequeno">Mínimo de 8 caracteres, com letra e número.</span>
        </label>
        <div v-if="erro" class="erro">{{ erro }}</div>
        <div class="acoes">
          <button :disabled="enviando">{{ enviando ? 'Criando…' : 'Criar conta' }}</button>
          <RouterLink to="/login">Já tenho conta</RouterLink>
        </div>
      </form>
    </div>
  </div>
</template>
