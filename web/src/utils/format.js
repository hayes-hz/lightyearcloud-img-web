/** 通用格式化与转义工具。 */

export function formatBytes(bytes) {
  const n = Number(bytes) || 0
  if (n >= 1024 * 1024 * 1024) return (n / 1024 / 1024 / 1024).toFixed(2) + ' GB'
  if (n >= 1024 * 1024) return (n / 1024 / 1024).toFixed(2) + ' MB'
  if (n >= 1024) return (n / 1024).toFixed(1) + ' KB'
  return n + ' B'
}

export function formatTime(value) {
  if (!value) return '-'
  const d = new Date(String(value).replace(' ', 'T'))
  if (Number.isNaN(d.getTime())) return String(value)
  return d.toLocaleString('zh-CN', { hour12: false })
}

/** 后端返回的是相对直链（/files/xxx），补齐为可分享的绝对地址。 */
export function absoluteUrl(url) {
  if (!url) return ''
  return /^https?:\/\//i.test(url) ? url : window.location.origin + url
}

export const MAX_BATCH = 50
export const MAX_SIZE = 20 * 1024 * 1024

export const ACCEPT_TYPES = ['image/jpeg', 'image/png', 'image/webp', 'image/gif', 'image/svg+xml']