import { reactive } from 'vue'

/** 全局轻提示队列（对应原型的 toast）。 */
const state = reactive({ items: [] })

let seed = 0

export function useToast() {
  function show(message, type = 'info', duration = 2600) {
    const id = ++seed
    state.items.push({ id, message, type })
    setTimeout(() => {
      const idx = state.items.findIndex((t) => t.id === id)
      if (idx >= 0) state.items.splice(idx, 1)
    }, duration)
  }

  return {
    toasts: state.items,
    toast: show,
    success: (m) => show(m, 'success'),
    error: (m) => show(m, 'error'),
    info: (m) => show(m, 'info')
  }
}