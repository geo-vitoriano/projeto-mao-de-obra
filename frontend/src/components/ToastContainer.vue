<script setup>
import { toasts, removerToast } from '../toast'
import { CheckCircle2, AlertCircle, Info, X } from 'lucide-vue-next'

const estilos = {
  sucesso: 'bg-emerald-950 text-emerald-50 border-emerald-700/60',
  erro: 'bg-rose-950 text-rose-50 border-rose-700/60',
  info: 'bg-slate-900 text-slate-50 border-slate-700'
}
</script>

<template>
  <div
    aria-live="polite"
    class="pointer-events-none fixed right-4 bottom-4 z-50 flex w-full max-w-sm flex-col gap-2.5 px-2 sm:px-0"
  >
    <TransitionGroup
      enter-active-class="transition duration-200 ease-out"
      enter-from-class="translate-y-2 opacity-0"
      enter-to-class="translate-y-0 opacity-100"
      leave-active-class="transition duration-150 ease-in"
      leave-from-class="translate-y-0 opacity-100"
      leave-to-class="translate-y-2 opacity-0"
    >
      <div
        v-for="t in toasts"
        :key="t.id"
        class="pointer-events-auto flex items-start gap-3 rounded-xl border px-4 py-3 text-sm shadow-lg"
        :class="estilos[t.tipo] || estilos.info"
      >
        <CheckCircle2 v-if="t.tipo === 'sucesso'" class="mt-0.5 h-5 w-5 shrink-0 text-emerald-400" />
        <AlertCircle v-else-if="t.tipo === 'erro'" class="mt-0.5 h-5 w-5 shrink-0 text-rose-400" />
        <Info v-else class="mt-0.5 h-5 w-5 shrink-0 text-amber-400" />
        <p class="flex-1 leading-snug">{{ t.mensagem }}</p>
        <button
          type="button"
          class="rounded-md p-0.5 opacity-70 transition hover:opacity-100"
          aria-label="Fechar aviso"
          @click="removerToast(t.id)"
        >
          <X class="h-4 w-4" />
        </button>
      </div>
    </TransitionGroup>
  </div>
</template>
