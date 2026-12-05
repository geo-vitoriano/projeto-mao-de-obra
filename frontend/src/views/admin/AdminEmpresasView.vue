<script setup>
import { onMounted, ref } from 'vue'
import { api, query } from '../../api'

const empresas = ref([])
const regioes = ref([])
const filtro = ref({ termo: '', regiaoId: '', ativa: '' })
const vazio = () => ({ razaoSocial: '', nomeFantasia: '', cnpj: '', email: '', telefone: '', regiaoIds: [] })
const form = ref(vazio())
const erro = ref('')
const mensagem = ref('')

const cnpjFormatado = (c) => c.replace(/^(\d{2})(\d{3})(\d{3})(\d{4})(\d{2})$/, '$1.$2.$3/$4-$5')

async function carregar() {
  try {
    empresas.value = (await api.get('/admin/empresas' + query({ ...filtro.value, size: 100 }))).conteudo
  } catch (e) {
    erro.value = e.message
  }
}

async function criar() {
  erro.value = ''
  mensagem.value = ''
  try {
    const e = await api.post('/admin/empresas', form.value)
    mensagem.value = `Empresa ${e.nomeFantasia} cadastrada.`
    form.value = vazio()
    await carregar()
  } catch (e) {
    erro.value = e.message
  }
}

async function alternar(e) {
  erro.value = ''
  mensagem.value = ''
  try {
    await api.patch(`/admin/empresas/${e.id}/situacao`, { ativa: !e.ativa })
    await carregar()
  } catch (err) {
    erro.value = err.message
  }
}

onMounted(async () => {
  try {
    regioes.value = await api.get('/regioes')
  } catch (e) {
    erro.value = e.message
  }
  await carregar()
})
</script>

<template>
  <div class="cabecalho">
    <div>
      <h1>Empresas</h1>
      <p class="secundario">Empresas ativas recebem as cotações das regiões onde atuam.</p>
    </div>
  </div>

  <div class="cartao">
    <h2>Nova empresa</h2>
    <p v-if="!regioes.length" class="aviso">Cadastre uma região antes: <RouterLink to="/admin/regioes">Regiões</RouterLink>.</p>
    <form @submit.prevent="criar">
      <div class="campos">
        <label>Razão social <input v-model="form.razaoSocial" maxlength="150" required /></label>
        <label>Nome fantasia <input v-model="form.nomeFantasia" maxlength="150" required /></label>
        <label>CNPJ <input v-model="form.cnpj" placeholder="11.222.333/0001-81" required /></label>
        <label>E-mail <input v-model="form.email" type="email" maxlength="160" required /></label>
        <label>Telefone <input v-model="form.telefone" placeholder="(85) 99999-0000" required /></label>
      </div>
      <fieldset style="margin-top: 12px">
        <legend>Regiões de atuação</legend>
        <label v-for="r in regioes" :key="r.id" class="linha">
          <input v-model="form.regiaoIds" type="checkbox" :value="r.id" /> {{ r.cidade }}/{{ r.uf }}
        </label>
      </fieldset>
      <div class="acoes"><button :disabled="!form.regiaoIds.length">Cadastrar</button></div>
    </form>
  </div>

  <div v-if="mensagem" class="sucesso">{{ mensagem }}</div>
  <div v-if="erro" class="erro">{{ erro }}</div>

  <div class="cartao">
    <div class="acoes" style="margin-top: 0">
      <input v-model="filtro.termo" placeholder="Buscar por nome ou CNPJ" @keyup.enter="carregar" />
      <select v-model="filtro.regiaoId" @change="carregar">
        <option value="">Todas as regiões</option>
        <option v-for="r in regioes" :key="r.id" :value="r.id">{{ r.cidade }}/{{ r.uf }}</option>
      </select>
      <select v-model="filtro.ativa" @change="carregar">
        <option value="">Ativas e inativas</option>
        <option value="true">Ativas</option>
        <option value="false">Inativas</option>
      </select>
      <button class="secundario" @click="carregar">Buscar</button>
    </div>
    <p v-if="!empresas.length" class="vazio">Nenhuma empresa encontrada.</p>
    <div v-else class="tabela-rolagem">
      <table>
        <thead><tr><th>Empresa</th><th>CNPJ</th><th>Contato</th><th>Regiões</th><th>Situação</th><th></th></tr></thead>
        <tbody>
          <tr v-for="e in empresas" :key="e.id">
            <td><strong>{{ e.nomeFantasia }}</strong><br /><span class="secundario pequeno">{{ e.razaoSocial }}</span></td>
            <td>{{ cnpjFormatado(e.cnpj) }}</td>
            <td>{{ e.email }}<br />{{ e.telefone }}</td>
            <td>{{ e.regioes.map((r) => `${r.cidade}/${r.uf}`).join(', ') }}</td>
            <td><span class="selo" :class="e.ativa ? 'ATIVA' : 'EXPIRADA'">{{ e.ativa ? 'Ativa' : 'Inativa' }}</span></td>
            <td><button class="secundario pequeno" @click="alternar(e)">{{ e.ativa ? 'Desativar' : 'Ativar' }}</button></td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>
