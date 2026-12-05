<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../../api'
import { UFS } from '../../formatos'

const regioes = ref([])
const form = ref({ cidade: '', uf: 'CE' })
const erro = ref('')
const mensagem = ref('')

async function carregar() {
  try {
    regioes.value = (await api.get('/admin/regioes?size=100')).conteudo
  } catch (e) {
    erro.value = e.message
  }
}

async function criar() {
  erro.value = ''
  mensagem.value = ''
  try {
    const r = await api.post('/admin/regioes', form.value)
    mensagem.value = `Região ${r.cidade}/${r.uf} cadastrada.`
    form.value.cidade = ''
    await carregar()
  } catch (e) {
    erro.value = e.message
  }
}

async function alternar(r) {
  erro.value = ''
  mensagem.value = ''
  try {
    await api.patch(`/admin/regioes/${r.id}/situacao`, { ativa: !r.ativa })
    await carregar()
  } catch (e) {
    erro.value = e.message
  }
}

onMounted(carregar)
</script>

<template>
  <div class="cabecalho">
    <div>
      <h1>Regiões</h1>
      <p class="secundario">Cidades onde as empresas atuam. A região define quem recebe cada cotação.</p>
    </div>
  </div>

  <div class="cartao">
    <h2>Nova região</h2>
    <form @submit.prevent="criar">
      <div class="campos">
        <label>Cidade <input v-model="form.cidade" maxlength="100" required /></label>
        <label>UF
          <select v-model="form.uf"><option v-for="uf in UFS" :key="uf">{{ uf }}</option></select>
        </label>
      </div>
      <div class="acoes"><button>Cadastrar</button></div>
    </form>
  </div>

  <div v-if="mensagem" class="sucesso">{{ mensagem }}</div>
  <div v-if="erro" class="erro">{{ erro }}</div>

  <div class="cartao">
    <p v-if="!regioes.length" class="vazio">Nenhuma região cadastrada.</p>
    <table v-else>
      <thead><tr><th>Cidade</th><th>UF</th><th>Situação</th><th></th></tr></thead>
      <tbody>
        <tr v-for="r in regioes" :key="r.id">
          <td>{{ r.cidade }}</td>
          <td>{{ r.uf }}</td>
          <td><span class="selo" :class="r.ativa ? 'ATIVA' : 'EXPIRADA'">{{ r.ativa ? 'Ativa' : 'Inativa' }}</span></td>
          <td><button class="secundario pequeno" @click="alternar(r)">{{ r.ativa ? 'Desativar' : 'Ativar' }}</button></td>
        </tr>
      </tbody>
    </table>
  </div>
</template>
