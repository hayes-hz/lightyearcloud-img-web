<script setup>
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { imageApi, metaApi } from '../api'
import { getToken } from '../api/request'
import { useAuth } from '../composables/useAuth'
import { useToast } from '../composables/useToast'
import { prepareUpload } from '../utils/image'
import { absoluteUrl, formatBytes, MAX_BATCH, MAX_SIZE } from '../utils/format'
import AppIcon from '../components/AppIcon.vue'

const router = useRouter()
const auth = useAuth()
const { success, error, info } = useToast()

const fileInput = ref(null)
const cards = ref([])
const stats = ref({ totalImages: 0, totalSize: 0, usedToday: 0, quota: 0 })
const dragOver = ref(false)
const opts = reactive({
  compress: true,
  isPrivate: false,
  watermark: false,
  text: localStorage.getItem('ly_wm') || ''
})

const busy = computed(() => cards.value.filter((c) => c.state === 'loading').length)
const progress = computed(() => {
  if (!cards.value.length) return 0
  const done = cards.value.filter((c) => c.state !== 'loading').length
  return Math.round((done / cards.value.length) * 100)
})

onMounted(() => {
  refreshStats()
  window.addEventListener('paste', onPaste)
  window.addEventListener('dragenter', onDragEnter)
  window.addEventListener('dragover', onDragOver)
  window.addEventListener('dragleave', onDragLeave)
  window.addEventListener('drop', onDrop)
})

onUnmounted(() => {
  window.removeEventListener('paste', onPaste)
  window.removeEventListener('dragenter', onDragEnter)
  window.removeEventListener('dragover', onDragOver)
  window.removeEventListener('dragleave', onDragLeave)
  window.removeEventListener('drop', onDrop)
})

async function refreshStats() {
  try {
    stats.value = await metaApi.stats()
  } catch (e) {
    /* 未登录或后端未启动时静默，页面其他操作会给出提示 */
  }
}

function onWatermarkInput() {
  localStorage.setItem('ly_wm', opts.text)
}

/* ---------- 选文件：点击 / 拖放 / 粘贴 ---------- */
function pick() {
  fileInput.value?.click()
}

function onPicked(e) {
  enqueue(Array.from(e.target.files || []))
  e.target.value = ''
}

function hasFiles(e) {
  return e.dataTransfer && Array.from(e.dataTransfer.types || []).includes('Files')
}

function onDragEnter(e) {
  if (!hasFiles(e)) return
  e.preventDefault()
  dragOver.value = true
}

function onDragOver(e) {
  if (hasFiles(e)) e.preventDefault()
}

function onDragLeave(e) {
  if (e.relatedTarget === null) dragOver.value = false
}

function onDrop(e) {
  e.preventDefault()
  dragOver.value = false
  if (e.dataTransfer?.files?.length) enqueue(Array.from(e.dataTransfer.files))
}

function onPaste(e) {
  const tag = (e.target?.tagName || '').toUpperCase()
  if (['INPUT', 'TEXTAREA', 'SELECT'].includes(tag) || e.target?.isContentEditable) return
  const items = e.clipboardData?.items
  if (!items) return
  const files = []
  for (const it of items) {
    if (it.kind === 'file' && it.type.startsWith('image/')) {
      const f = it.getAsFile()
      if (f) files.push(f)
    }
  }
  if (files.length) {
    e.preventDefault()
    enqueue(files)
  }
}

/** 校验并生成上传卡片（后端未登录会 401，这里提前拦截以保留用户已选文件）。 */
function enqueue(files) {
  let list = files.filter((f) => f.type.startsWith('image/'))
  if (!list.length) return error('未检测到图片文件')

  const tooBig = list.filter((f) => f.size > MAX_SIZE)
  tooBig.forEach((f) => error(`「${f.name}」超过 20MB，已跳过`))
  list = list.filter((f) => f.size <= MAX_SIZE)
  if (!list.length) return

  if (list.length > MAX_BATCH) {
    info(`单次最多 ${MAX_BATCH} 张，已截取前 ${MAX_BATCH} 张`)
    list = list.slice(0, MAX_BATCH)
  }

  if (!getToken()) {
    info('请先登录后再上传')
    return router.push({ name: 'login', query: { redirect: '/upload' } })
  }

  const created = list.map((file) => ({
    id: `${Date.now()}_${Math.random().toString(36).slice(2, 8)}`,
    file,
    name: file.name,
    state: 'loading',
    previewUrl: '',
    size: file.size,
    origSize: file.size,
    width: 0,
    height: 0,
    watermarked: false,
    isPrivate: opts.isPrivate,
    record: null,
    error: ''
  }))
  cards.value.unshift(...created)
  created.forEach(uploadOne)
}

/* ---------- 单张上传：处理 → 提交 → 卡片状态 ---------- */
async function uploadOne(card) {
  card.state = 'loading'
  card.error = ''
  try {
    const text = opts.text.trim() || auth.state.user?.username || 'LightyearCloud'
    const prepared = await prepareUpload(card.file, {
      compress: opts.compress,
      watermark: opts.watermark,
      text
    })
    card.previewUrl = prepared.previewUrl
    card.size = prepared.size
    card.origSize = prepared.origSize
    card.width = prepared.width
    card.height = prepared.height
    card.watermarked = prepared.watermarked

    card.record = await imageApi.upload(prepared.file, {
      isPrivate: card.isPrivate,
      compressed: prepared.compressed
    })
    card.state = 'success'
    refreshStats()
  } catch (e) {
    card.state = 'error'
    card.error = e.message
  }
}

async function removeCard(card) {
  if (card.record) {
    if (!confirm('删除这张图片？删除后不可恢复。')) return
    try {
      await imageApi.remove(card.record.id)
      success('图片已删除')
      refreshStats()
    } catch (e) {
      return error(e.message)
    }
  }
  drop(card)
}

function drop(card) {
  if (card.previewUrl) URL.revokeObjectURL(card.previewUrl)
  cards.value = cards.value.filter((c) => c.id !== card.id)
}

function clearAll() {
  cards.value.forEach((c) => c.previewUrl && URL.revokeObjectURL(c.previewUrl))
  cards.value = []
}

async function copyLink(card) {
  const url = absoluteUrl(card.record?.url)
  try {
    await navigator.clipboard.writeText(url)
    success('直链已复制')
  } catch (e) {
    error('复制失败，请手动复制：' + url)
  }
}
</script>

<template>
  <div class="max-w-3xl mx-auto fade-in">
    <div class="text-center mb-8">
      <h1 class="text-3xl font-bold text-white mb-2">图片托管，光速分享</h1>
      <p class="text-gray-400 text-sm">支持批量上传、智能压缩、水印与永久外链</p>
    </div>

    <!-- 上传区 -->
    <div
      class="glass rounded-2xl p-8 sm:p-12 text-center cursor-pointer border-dashed transition-colors"
      :class="dragOver ? 'border-brand-500 bg-brand-500/5' : 'border-white/10'"
      @click="pick"
    >
      <input ref="fileInput" type="file" multiple accept="image/*" class="hidden" @change="onPicked" />
      <div class="w-14 h-14 mx-auto mb-4 rounded-2xl bg-brand-500/10 border border-brand-500/20 flex items-center justify-center">
        <AppIcon name="upload" :size="26" class="text-brand-400" />
      </div>
      <h3 class="text-lg font-semibold text-white mb-2">点击、拖拽或 Ctrl + V 粘贴上传</h3>
      <p class="text-sm text-gray-500">JPG / PNG / WEBP / GIF / SVG · 单图最大 20MB · 单次最多 50 张</p>
    </div>

    <!-- 选项 -->
    <div class="mt-6 flex flex-wrap items-center justify-center gap-5 text-sm text-gray-300">
      <label class="flex items-center gap-2 cursor-pointer">
        <input v-model="opts.compress" type="checkbox" class="accent-brand-500" />
        智能压缩
      </label>
      <label class="flex items-center gap-2 cursor-pointer">
        <input v-model="opts.isPrivate" type="checkbox" class="accent-brand-500" />
        私密上传
      </label>
      <label class="flex items-center gap-2 cursor-pointer">
        <input v-model="opts.watermark" type="checkbox" class="accent-brand-500" />
        添加水印
      </label>
    </div>
    <div v-if="opts.watermark" class="mt-3 flex justify-center">
      <input
        v-model="opts.text"
        maxlength="20"
        placeholder="水印文字（默认使用账号名）"
        class="w-full max-w-sm px-3 py-2 rounded-lg bg-dark-700 border border-white/10 text-sm text-white outline-none focus:border-brand-500"
        @input="onWatermarkInput"
      />
    </div>

    <!-- 进度 -->
    <div v-if="busy" class="mt-8">
      <div class="flex justify-between text-sm mb-2">
        <span class="text-gray-300">正在上传 {{ busy }} 张…</span>
        <span class="text-brand-400">{{ progress }}%</span>
      </div>
      <div class="h-2 bg-dark-700 rounded-full overflow-hidden">
        <div class="h-full bg-gradient-to-r from-brand-500 to-brand-600 transition-all" :style="{ width: progress + '%' }"></div>
      </div>
    </div>

    <!-- 结果卡片 -->
    <div v-if="cards.length" class="mt-8">
      <div class="flex items-center justify-between mb-3">
        <span class="text-sm text-gray-300">本次上传结果（{{ cards.length }}）</span>
        <button class="text-xs text-gray-400 hover:text-red-400" @click="clearAll">清空结果</button>
      </div>
      <div class="space-y-3">
        <div
          v-for="c in cards"
          :key="c.id"
          class="glass rounded-xl p-4 flex flex-col sm:flex-row gap-4 sm:items-center"
        >
          <div class="shrink-0 w-16 h-16 rounded-lg overflow-hidden bg-dark-700 border border-white/10 flex items-center justify-center">
            <div v-if="c.state === 'loading'" class="up-spin"></div>
            <img v-else-if="c.state === 'success'" :src="c.previewUrl" class="w-full h-full object-cover" alt="" />
            <AppIcon v-else name="close" :size="18" class="text-red-400" />
          </div>

          <div class="flex-1 min-w-0">
            <div class="text-sm text-white truncate">{{ c.name }}</div>
            <div v-if="c.state === 'loading'" class="text-xs text-gray-500 mt-0.5">处理中…</div>
            <div v-else-if="c.state === 'success'" class="text-xs text-gray-400 mt-0.5">
              {{ formatBytes(c.size) }}
              <span v-if="c.width"> · {{ c.width }}×{{ c.height }}</span>
              <span v-if="c.origSize > c.size" class="text-green-400">（原图 {{ formatBytes(c.origSize) }}）</span>
              <span v-if="c.isPrivate" class="ml-1.5 px-1.5 py-0.5 rounded-full bg-amber-500/15 text-amber-400">私密</span>
              <span v-if="c.watermarked" class="ml-1.5 px-1.5 py-0.5 rounded-full bg-purple-500/15 text-purple-400">水印</span>
            </div>
            <div v-else class="text-xs text-red-400 mt-0.5">{{ c.error }}</div>
          </div>

          <div class="flex flex-wrap gap-2">
            <template v-if="c.state === 'success'">
              <button class="px-3 py-1.5 rounded-lg bg-brand-600 hover:bg-brand-500 text-white text-xs" @click="copyLink(c)">
                复制直链
              </button>
              <button class="px-3 py-1.5 rounded-lg bg-red-500/10 hover:bg-red-500/20 text-red-400 text-xs" @click="removeCard(c)">
                删除
              </button>
            </template>
            <template v-else-if="c.state === 'error'">
              <button class="px-3 py-1.5 rounded-lg bg-brand-600 hover:bg-brand-500 text-white text-xs" @click="uploadOne(c)">
                重试
              </button>
              <button class="px-3 py-1.5 rounded-lg bg-white/5 hover:bg-white/10 text-gray-300 text-xs" @click="drop(c)">
                移除
              </button>
            </template>
          </div>
        </div>
      </div>
    </div>

    <!-- 统计 -->
    <div class="mt-12 grid grid-cols-2 sm:grid-cols-4 gap-4">
      <div class="glass rounded-xl p-4 text-center">
        <div class="text-2xl font-bold text-white">{{ stats.totalImages }}</div>
        <div class="text-xs text-gray-500 mt-1">已上传图片</div>
      </div>
      <div class="glass rounded-xl p-4 text-center">
        <div class="text-2xl font-bold text-white">{{ formatBytes(stats.totalSize) }}</div>
        <div class="text-xs text-gray-500 mt-1">占用空间</div>
      </div>
      <div class="glass rounded-xl p-4 text-center">
        <div class="text-2xl font-bold text-white">{{ stats.quota ? `${stats.usedToday}/${stats.quota}` : '-' }}</div>
        <div class="text-xs text-gray-500 mt-1">今日额度</div>
      </div>
      <div class="glass rounded-xl p-4 text-center">
        <div class="text-2xl font-bold text-white">20MB</div>
        <div class="text-xs text-gray-500 mt-1">单图上限</div>
      </div>
    </div>

    <!-- 全窗口拖放提示 -->
    <div
      v-if="dragOver"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm pointer-events-none"
    >
      <div class="px-12 py-10 rounded-2xl border-2 border-dashed border-brand-500 bg-brand-500/10 text-center text-white">
        <AppIcon name="upload" :size="42" class="mx-auto mb-3 text-brand-400" />
        <div class="text-lg font-semibold">松开鼠标即可上传</div>
        <div class="text-sm text-gray-300 mt-1">JPG / PNG / WEBP / GIF / SVG · 单次最多 50 张</div>
      </div>
    </div>
  </div>
</template>