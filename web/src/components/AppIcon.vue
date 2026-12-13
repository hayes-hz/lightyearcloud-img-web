<script setup>
/**
 * 内联 SVG 图标组件：不依赖图标 CDN，打包后离线可用（Electron / 小程序 WebView 同样适用）。
 * 用法：<AppIcon name="upload" class="w-5 h-5" />
 */
const props = defineProps({
  name: { type: String, required: true },
  size: { type: [Number, String], default: 16 }
})

const PATHS = {
  upload: 'M12 16V4m0 0L7 9m5-5 5 5M4 17v2a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-2',
  image: 'M4 5h16v14H4zM4 15l4-4 4 4 3-3 5 5',
  gallery: 'M4 5h7v7H4zM13 5h7v7h-7zM4 14h7v5H4zM13 14h7v5h-7z',
  user: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM4 21c0-3.3 3.6-6 8-6s8 2.7 8 6',
  trash: 'M4 7h16M9 7V5h6v2M6 7l1 13h10l1-13M10 11v6M14 11v6',
  copy: 'M9 9h10v10H9zM5 15V5h10',
  check: 'M4 12l5 5L20 6',
  close: 'M6 6l12 12M18 6L6 18',
  left: 'M15 5l-7 7 7 7',
  right: 'M9 5l7 7-7 7',
  lock: 'M7 11V8a5 5 0 0 1 10 0v3M5 11h14v10H5z',
  folder: 'M3 6h6l2 2h10v11H3z',
  search: 'M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16zM21 21l-4.3-4.3',
  eye: 'M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6-10-6-10-6zM12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z',
  logout: 'M15 12H4m4-4-4 4 4 4M14 4h5v16h-5',
  plus: 'M12 5v14M5 12h14',
  download: 'M12 4v12m0 0-5-5m5 5 5-5M5 20h14',
  edit: 'M4 20h4L20 8l-4-4L4 16v4zM14 6l4 4',
  cash: 'M3 6h18v12H3zM12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z'
}
</script>

<template>
  <svg
    :width="size"
    :height="size"
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    stroke-width="1.8"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
  >
    <path :d="PATHS[props.name] || PATHS.image" />
  </svg>
</template>