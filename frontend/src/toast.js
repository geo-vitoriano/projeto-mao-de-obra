import { reactive } from 'vue'

let proximoId = 1

export const toasts = reactive([])

export function mostrarToast(mensagem, tipo = 'sucesso', duracaoMs = 4500) {
  const id = proximoId++
  toasts.push({ id, mensagem, tipo })
  if (duracaoMs > 0) {
    setTimeout(() => removerToast(id), duracaoMs)
  }
}

export function removerToast(id) {
  const idx = toasts.findIndex((t) => t.id === id)
  if (idx !== -1) toasts.splice(idx, 1)
}
