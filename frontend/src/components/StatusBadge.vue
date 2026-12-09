<script setup>
import { computed } from 'vue'

const props = defineProps({
  tipo: { type: String, required: true },
  texto: { type: String, required: true }
})

const classes = computed(() => {
  const mapa = {
    ABERTA: 'bg-amber-50 text-amber-800 ring-amber-600/20',
    CONCLUIDA: 'bg-emerald-50 text-emerald-800 ring-emerald-600/20',
    ATIVA: 'bg-emerald-50 text-emerald-800 ring-emerald-600/20',
    RECOMENDADA: 'bg-emerald-600 text-white ring-emerald-700/20',
    CANCELADA: 'bg-rose-50 text-rose-800 ring-rose-600/20',
    RETIRADA: 'bg-rose-50 text-rose-800 ring-rose-600/20',
    VENCIDA: 'bg-rose-50 text-rose-800 ring-rose-600/20',
    EXPIRADA: 'bg-slate-100 text-slate-700 ring-slate-500/20',
    INATIVA: 'bg-slate-100 text-slate-700 ring-slate-500/20',
    SUBSTITUIDA: 'bg-slate-100 text-slate-600 ring-slate-500/20',
    INFO: 'bg-teal-50 text-teal-800 ring-teal-600/20'
  }
  return mapa[props.tipo] || 'bg-slate-100 text-slate-700 ring-slate-500/20'
})
</script>

<template>
  <span
    class="inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1 ring-inset"
    :class="classes"
  >
    <slot />
    {{ texto }}
  </span>
</template>
