<script setup>
import { onMounted, onUnmounted } from 'vue'
import { AlertTriangle, CheckCircle2, X } from 'lucide-vue-next'

const props = defineProps({
  aberto: { type: Boolean, default: false },
  titulo: { type: String, required: true },
  descricao: { type: String, default: '' },
  textoConfirmar: { type: String, default: 'Confirmar' },
  textoCancelar: { type: String, default: 'Cancelar' },
  variante: { type: String, default: 'primaria' }, // 'primaria' | 'perigo'
  ocupado: { type: Boolean, default: false }
})

const emit = defineEmits(['confirmar', 'cancelar'])

function aoTeclar(e) {
  if (e.key === 'Escape' && props.aberto && !props.ocupado) emit('cancelar')
}

onMounted(() => window.addEventListener('keydown', aoTeclar))
onUnmounted(() => window.removeEventListener('keydown', aoTeclar))
</script>

<template>
  <Teleport to="body">
    <div
      v-if="aberto"
      class="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-xs"
      @click.self="!ocupado && emit('cancelar')"
    >
      <div
        role="dialog"
        aria-modal="true"
        class="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-2xl"
      >
        <div class="flex items-start gap-3.5">
          <div
            class="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl"
            :class="variante === 'perigo' ? 'bg-rose-100 text-rose-600' : 'bg-emerald-100 text-emerald-700'"
          >
            <AlertTriangle v-if="variante === 'perigo'" class="h-5 w-5" />
            <CheckCircle2 v-else class="h-5 w-5" />
          </div>
          <div class="flex-1">
            <h3 class="text-base font-semibold text-slate-900">{{ titulo }}</h3>
            <p v-if="descricao" class="mt-1.5 text-sm leading-relaxed text-slate-600">{{ descricao }}</p>
            <slot />
          </div>
          <button
            type="button"
            class="rounded-lg p-1 text-slate-400 transition hover:bg-slate-100 hover:text-slate-600"
            :disabled="ocupado"
            aria-label="Fechar"
            @click="emit('cancelar')"
          >
            <X class="h-4 w-4" />
          </button>
        </div>

        <div class="mt-6 flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
          <button
            type="button"
            class="inline-flex items-center justify-center rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm font-medium text-slate-700 transition hover:bg-slate-50 disabled:opacity-50"
            :disabled="ocupado"
            @click="emit('cancelar')"
          >
            {{ textoCancelar }}
          </button>
          <button
            type="button"
            class="inline-flex items-center justify-center rounded-xl px-4 py-2.5 text-sm font-semibold text-white shadow-xs transition disabled:opacity-50"
            :class="
              variante === 'perigo'
                ? 'bg-rose-600 hover:bg-rose-700'
                : 'bg-emerald-600 hover:bg-emerald-700'
            "
            :disabled="ocupado"
            @click="emit('confirmar')"
          >
            {{ ocupado ? 'Processando…' : textoConfirmar }}
          </button>
        </div>
      </div>
    </div>
  </Teleport>
</template>
