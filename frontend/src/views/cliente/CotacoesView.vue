<script setup>
import { onMounted, ref } from 'vue'
import { api, query } from '../../api'
import { rotulos, dataHora } from '../../formatos'

const cotacoes = ref([])
const situacao = ref('')
const erro = ref('')
const carregando = ref(true)

async function carregar() {
  carregando.value = true
  erro.value = ''
  try {
    cotacoes.value = (await api.get('/cotacoes' + query({ situacao: situacao.value, size: 100 }))).conteudo
  } catch (e) {
    erro.value = e.message
  } finally {
    carregando.value = false
  }
}

onMounted(carregar)
</script>

<template>
  <div class="cabecalho">
    <div>
      <h1>Minhas cotações</h1>
      <p class="secundario">Acompanhe as propostas recebidas e escolha a empresa.</p>
    </div>
    <RouterLink to="/cotacoes/nova" class="botao">Nova cotação</RouterLink>
  </div>

  <div class="cartao">
    <div class="acoes" style="margin-top: 0">
      <label class="linha">
        Situação
        <select v-model="situacao" @change="carregar">
          <option value="">Todas</option>
          <option v-for="(r, s) in rotulos.situacaoCotacao" :key="s" :value="s">{{ r }}</option>
        </select>
      </label>
    </div>

    <div v-if="erro" class="erro">{{ erro }}</div>
    <p v-else-if="carregando" class="vazio">Carregando…</p>
    <p v-else-if="!cotacoes.length" class="vazio">
      Nenhuma cotação ainda. <RouterLink to="/cotacoes/nova">Crie a primeira</RouterLink>.
    </p>
    <div v-else class="tabela-rolagem">
      <table>
        <thead>
          <tr><th>#</th><th>Serviço</th><th>Região</th><th>Situação</th><th>Propostas até</th><th>Criada em</th><th></th></tr>
        </thead>
        <tbody>
          <tr v-for="c in cotacoes" :key="c.id">
            <td>{{ c.id }}</td>
            <td>{{ rotulos.tipoServico[c.tipoServico] }} · {{ rotulos.tipoImovel[c.tipoImovel] }}</td>
            <td>{{ c.regiao.cidade }}/{{ c.regiao.uf }}</td>
            <td><span class="selo" :class="c.situacao">{{ rotulos.situacaoCotacao[c.situacao] }}</span></td>
            <td>{{ dataHora(c.prazoPropostasAte) }}</td>
            <td>{{ dataHora(c.criadoEm) }}</td>
            <td><RouterLink :to="`/cotacoes/${c.id}`">Ver propostas</RouterLink></td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>
