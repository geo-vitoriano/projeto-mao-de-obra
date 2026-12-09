<script setup>
import { HardHat, TrendingDown, Clock, ShieldCheck, Award } from 'lucide-vue-next'

defineProps({
  titulo: { type: String, required: true },
  subtitulo: { type: String, required: true }
})
</script>

<template>
  <div class="grid min-h-screen grid-cols-1 lg:grid-cols-12">
    <!-- Painel institucional (Split-screen esquerdo) -->
    <aside class="relative flex flex-col justify-between overflow-hidden bg-slate-900 px-6 py-8 text-white lg:col-span-5 lg:px-12 lg:py-12">
      <div class="pointer-events-none absolute -top-24 -right-24 h-72 w-72 rounded-full bg-amber-500/15 blur-3xl" />
      <div class="pointer-events-none absolute -bottom-24 -left-24 h-72 w-72 rounded-full bg-teal-500/15 blur-3xl" />

      <div class="relative z-10">
        <div class="inline-flex items-center gap-2.5">
          <div class="flex h-10 w-10 items-center justify-center rounded-xl bg-amber-500 text-slate-950 shadow-md shadow-amber-500/20">
            <HardHat class="h-5 w-5" />
          </div>
          <div>
            <span class="block text-lg font-bold tracking-tight text-white">Mão de Obra</span>
            <span class="block text-xs text-slate-400">Cotação inteligente de obras</span>
          </div>
        </div>

        <h1 class="mt-8 text-2xl font-bold tracking-tight text-white sm:text-3xl lg:mt-14 lg:text-4xl lg:leading-tight">
          Compare propostas de construção e reforma com critérios objetivos.
        </h1>
        <p class="mt-3 text-sm leading-relaxed text-slate-300 lg:mt-4 lg:text-base">
          Reunimos empresas da sua região, aplicamos uma regra transparente de indicação e ajudamos você a economizar sem abrir mão do prazo.
        </p>

        <div class="mt-8 hidden space-y-4 lg:block">
          <div class="flex items-start gap-3">
            <div class="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-amber-500/15 text-amber-400">
              <TrendingDown class="h-4 w-4" />
            </div>
            <div>
              <p class="text-sm font-semibold text-white">Preço detalhado</p>
              <p class="text-xs text-slate-400">Comparação transparente entre material e mão de obra.</p>
            </div>
          </div>
          <div class="flex items-start gap-3">
            <div class="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-teal-500/15 text-teal-400">
              <Clock class="h-4 w-4" />
            </div>
            <div>
              <p class="text-sm font-semibold text-white">Prazo e pagamento flexível</p>
              <p class="text-xs text-slate-400">Ajuste os pesos conforme a prioridade da sua obra.</p>
            </div>
          </div>
          <div class="flex items-start gap-3">
            <div class="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-emerald-500/15 text-emerald-400">
              <Award class="h-4 w-4" />
            </div>
            <div>
              <p class="text-sm font-semibold text-white">Indicação imparcial</p>
              <p class="text-xs text-slate-400">Ranking automático destacando a melhor proposta para você.</p>
            </div>
          </div>
        </div>
      </div>

      <div class="relative z-10 mt-8 hidden items-center gap-2 border-t border-slate-800 pt-6 text-xs text-slate-400 lg:flex">
        <ShieldCheck class="h-4 w-4 text-teal-400" />
        <span>Plataforma segura · Projeto Final Pós-Graduação Engenharia de Software com DevOps (UNIFOR)</span>
      </div>
    </aside>

    <!-- Painel do formulário (Split-screen direito) -->
    <section class="flex items-center justify-center bg-slate-50 px-4 py-10 sm:px-8 lg:col-span-7">
      <div class="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
        <div class="mb-6">
          <h2 class="text-2xl font-bold tracking-tight text-slate-900">{{ titulo }}</h2>
          <p class="mt-1.5 text-sm text-slate-500">{{ subtitulo }}</p>
        </div>
        <slot />
      </div>
    </section>
  </div>
</template>
