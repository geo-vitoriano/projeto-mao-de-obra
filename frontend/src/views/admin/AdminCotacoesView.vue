<script setup>
import { onMounted, ref } from 'vue'
import { api, query } from '../../api'
import { rotulos, dataHora } from '../../formatos'

const cotacoes = ref([])
const situacao = ref('ABERTA')
const erro = ref('')

async function carregar() {
  erro.value = ''
  try {
    cotacoes.value = (await api.get('/admin/cotacoes' + query({ situacao: situacao.value, size: 100 }))).conteudo
  } catch (e) {
    erro.value = e.message
  }
}

onMounted(carregar)
</script>

<template>
  <div class="cabecalho">
    <div>
      <h1>Cotações</h1>
      <p class="secundario">Abra uma cotação para registrar as propostas que as empresas enviaram.</p>
    </div>
  </div>

  <div class="cartao">
    <div class="acoes" style="margin-top: 0">
      <label class="linha">Situação
        <select v-model="situacao" @change="carregar">
          <option value="">Todas</option>
          <option v-for="(r, s) in rotulos.situacaoCotacao" :key="s" :value="s">{{ r }}</option>
        </select>
      </label>
    </div>
    <div v-if="erro" class="erro">{{ erro }}</div>
    <p v-else-if="!cotacoes.length" class="vazio">Nenhuma cotação nesta situação.</p>
    <div v-else class="tabela-rolagem">
      <table>
        <thead><tr><th>#</th><th>Serviço</th><th>Região</th><th>Situação</th><th>Propostas até</th><th>Criada em</th><th></th></tr></thead>
        <tbody>
          <tr v-for="c in cotacoes" :key="c.id">
            <td>{{ c.id }}</td>
            <td>{{ rotulos.tipoServico[c.tipoServico] }} · {{ rotulos.tipoImovel[c.tipoImovel] }}</td>
            <td>{{ c.regiao.cidade }}/{{ c.regiao.uf }}</td>
            <td><span class="selo" :class="c.situacao">{{ rotulos.situacaoCotacao[c.situacao] }}</span></td>
            <td>{{ dataHora(c.prazoPropostasAte) }}</td>
            <td>{{ dataHora(c.criadoEm) }}</td>
            <td><RouterLink :to="`/admin/cotacoes/${c.id}`">Propostas</RouterLink></td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>
