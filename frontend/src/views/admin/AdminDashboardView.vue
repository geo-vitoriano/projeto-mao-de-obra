<script setup>
import { computed, onMounted, ref } from 'vue'
import { api, query } from '../../api'
import { numero, dataHora, rotulos, diasAFrente } from '../../formatos'
import { configCotacoesPorMes } from '../../graficos'
import Grafico from '../../components/Grafico.vue'

const filtro = ref({ de: diasAFrente(-90), ate: diasAFrente(0), regiaoId: '' })
const regioes = ref([])
const painel = ref(null)
const erro = ref('')

const graficoMeses = computed(() => configCotacoesPorMes(painel.value?.cotacoesPorMes ?? []))

async function carregar() {
  erro.value = ''
  try {
    painel.value = await api.get('/admin/dashboard' + query(filtro.value))
  } catch (e) {
    erro.value = e.message
  }
}

onMounted(async () => {
  try {
    regioes.value = await api.get('/regioes')
  } catch {
    /* o filtro por região é opcional */
  }
  await carregar()
})
</script>

<template>
  <div class="cabecalho">
    <div>
      <h1>Dashboard</h1>
      <p class="secundario">Uso do sistema no período, sem dados pessoais dos clientes.</p>
    </div>
  </div>

  <div class="cartao">
    <form class="acoes" style="margin-top: 0" @submit.prevent="carregar">
      <label class="linha">De <input v-model="filtro.de" type="date" required /></label>
      <label class="linha">Até <input v-model="filtro.ate" type="date" required /></label>
      <select v-model="filtro.regiaoId">
        <option value="">Todas as regiões</option>
        <option v-for="r in regioes" :key="r.id" :value="r.id">{{ r.cidade }}/{{ r.uf }}</option>
      </select>
      <button>Atualizar</button>
    </form>
  </div>

  <div v-if="erro" class="erro">{{ erro }}</div>
  <template v-if="painel">
    <div class="indicadores">
      <div class="indicador"><div class="rotulo">Cotações no período</div><div class="valor">{{ painel.totalCotacoes }}</div></div>
      <div class="indicador"><div class="rotulo">Propostas por cotação</div><div class="valor">{{ numero(painel.mediaPropostasPorCotacao) }}</div></div>
      <div class="indicador">
        <div class="rotulo">Taxa de conversão</div>
        <div class="valor">{{ painel.taxaConversao === null ? '—' : numero(painel.taxaConversao) + '%' }}</div>
        <div class="rotulo">concluídas ÷ finalizadas</div>
      </div>
      <div class="indicador">
        <div class="rotulo">Posição média da escolhida</div>
        <div class="valor">{{ painel.posicaoMediaEscolhida === null ? '—' : numero(painel.posicaoMediaEscolhida) + 'º' }}</div>
        <div class="rotulo">no ranking da indicação</div>
      </div>
    </div>

    <div class="grade">
      <div class="cartao">
        <h3>Cotações por mês e situação</h3>
        <p v-if="!painel.cotacoesPorMes.length" class="vazio">Sem cotações no período.</p>
        <Grafico v-else :configuracao="graficoMeses" descricao="Quantidade de cotações por mês, por situação" />
      </div>
      <div class="cartao">
        <h3>Por situação</h3>
        <table>
          <tbody>
            <tr v-for="(r, s) in rotulos.situacaoCotacao" :key="s">
              <td><span class="selo" :class="s">{{ r }}</span></td>
              <td class="num">{{ painel.totalPorSituacao[s] ?? 0 }}</td>
            </tr>
          </tbody>
        </table>
        <h3 style="margin-top: 18px">Por região</h3>
        <p v-if="!painel.mediaPropostasPorRegiao.length" class="vazio">Sem dados.</p>
        <table v-else>
          <thead><tr><th>Região</th><th class="num">Cotações</th><th class="num">Propostas/cotação</th></tr></thead>
          <tbody>
            <tr v-for="r in painel.mediaPropostasPorRegiao" :key="r.regiaoId">
              <td>{{ r.cidade }}/{{ r.uf }}</td>
              <td class="num">{{ r.cotacoes }}</td>
              <td class="num">{{ numero(r.mediaPropostas) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
    <p class="secundario pequeno">Calculado em {{ dataHora(painel.geradoEm) }}.</p>
  </template>
</template>
