<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { albumApi, imageApi } from '../api'
import { useToast } from '../composables/useToast'
import { absoluteUrl, formatBytes, formatTime } from '../utils/format'
import AppIcon from '../components/AppIcon.vue'
import ImageDetailModal from '../components/ImageDetailModal.vue'

const { success, error, info } = useToast()

const images = ref([])
const albums = ref([])
const loading = ref(false)
const filters = ref({ albumId: '', visibility: '', search: '', sort: 'newest', page: 1, size: 60 })
const total = ref(0)
const view = ref('grid')
const selected = ref(new Set())
const detailIndex = ref(-1)

const selectedCount = computed(() => selected.value.size)
const allChecked = computed(() => images.value.length > 0 && images.value.every((i) => selected.value.has(i.id)))

onMounted(async () => {
  await Promise.all([loadAlbums(), loadImages()])
  window.addEventListener('keydown', onKeydown)
})

onUnmounted(() => window.removeEventListener('keydown', onKeydown))

async function loadAlbums() {
  try {
    albums.value = await albumApi.list()
  } catch (e) {
    /* 未登录时静默 */
  }
}

async function loadImages() {
  loading.value = true
  try {
    const res = await imageApi.list({
      albumId: filters.value.albumId || null,
      visibility: filters.value.visibility,
      search: filters.value.search.trim(),
      sort: filters.value.sort,
      page: filters.value.page,
      size: filters.value.size
    })
    images.value = res.list
    total.value = res.total
    // 清理已不在当前列表中的选中项
    const ids = new Set(res.list.map((i) => i.id))
    selected.value = new Set([...selected.value].filter((id) => ids.has(id)))
  } catch (e) {
    error(e.message)
  } finally {
    loading.value = false
  }
}

watch(filters, loadImages, { deep: true })

function onKeydown(e) {
  if (detailIndex.value < 0) return
  const tag = (e.target?.tagName || '').toUpperCase()
  if (['INPUT', 'TEXTAREA', 'SELECT'].includes(tag)) return
  if (e.key === 'Escape') detailIndex.value = -1
  if (e.key === 'ArrowLeft') navigate(-1)
  if (e.key === 'ArrowRight') navigate(1)
}

function navigate(delta) {
  const next = detailIndex.value + delta
  if (next < 0 || next >= images.value.length) return
  detailIndex.value = next
}

function toggleSelect(id) {
  const s = new Set(selected.value)
  s.has(id) ? s.delete(id) : s.add(id)
  selected.value = s
}

function toggleAll() {
  selected.value = allChecked.value ? new Set() : new Set(images.value.map((i) => i.id))
}

async function batchDelete() {
  if (!selectedCount.value) return
  if (!confirm(`确定删除选中的 ${selectedCount.value} 张图片？删除后不可恢复。`)) return
  try {
    const n = await imageApi.batchDelete([...selected.value])
    success(`已删除 ${n.deleted} 张图片`)
    selected.value = new Set()
    await Promise.all([loadImages(), loadAlbums()])
  } catch (e) {
    error(e.message)
  }
}

async function batchMove(albumId) {
  if (!selectedCount.value || !albumId) return
  try {
    const n = await imageApi.batchMove([...selected.value], Number(albumId))
    success(`已移动 ${n.moved} 张图片`)
    selected.value = new Set()
    await Promise.all([loadImages(), loadAlbums()])
  } catch (e) {
    error(e.message)
  }
}

async function createAlbum() {
  const name = prompt('输入分类名称：')
  if (!name) return
  try {
    await albumApi.create(name)
    success('分类已创建')
    await loadAlbums()
  } catch (e) {
    error(e.message)
  }
}

async function removeAlbum() {
  const id = filters.value.albumId
  if (!id) return info('请先在下拉框选择要删除的分类')
  if (!confirm('删除该分类？分类下的图片会回到「默认」，图片本身不会被删除。')) return
  try {
    await albumApi.remove(id)
    success('分类已删除')
    filters.value.albumId = ''
    await Promise.all([loadAlbums(), loadImages()])
  } catch (e) {
    error(e.message)
  }
}

async function onChanged() {
  await Promise.all([loadImages(), loadAlbums()])
}

async function onDeleted() {
  detailIndex.value = -1
  await Promise.all([loadImages(), loadAlbums()])
}

async function copyLink(img) {
  try {
    await navigator.clipboard.writeText(absoluteUrl(img.url))
    success('直链已复制')
  } catch (e) {
    error('复制失败：' + absoluteUrl(img.url))
  }
}
</script>

<template>
  <div class="fade-in pb-24">
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4 mb-6">
      <h1 class="text-2xl font-bold text-white">我的图库 <span class="text-sm text-gray-500 font-normal">共 {{ total }} 张</span></h1>

      <div class="flex flex-wrap gap-2">
        <div class="relative">
          <AppIcon name="search" :size="15" class="absolute left-3 top-1/2 -translate-y-1/2 text-gray-500" />
          <input
            v-model="filters.search"
            placeholder="搜索文件名 / 分类"
            class="pl-9 pr-3 py-2 w-44 rounded-lg bg-dark-700 border border-white/10 text-sm text-white outline-none focus:border-brand-500"
          />
        </div>
        <select v-model="filters.albumId" class="px-3 py-2 rounded-lg bg-dark-700 border border-white/10 text-sm text-white outline-none">
          <option value="">全部分类</option>
          <option v-for="a in albums" :key="a.id" :value="a.id">{{ a.name }}（{{ a.count }}）</option>
        </select>
        <select v-model="filters.visibility" class="px-3 py-2 rounded-lg bg-dark-700 border border-white/10 text-sm text-white outline-none">
          <option value="">全部可见性</option>
          <option value="public">公开</option>
          <option value="private">私密</option>
        </select>
        <select v-model="filters.sort" class="px-3 py-2 rounded-lg bg-dark-700 border border-white/10 text-sm text-white outline-none">
          <option value="newest">最新上传</option>
          <option value="oldest">最早上传</option>
          <option value="name-asc">文件名 A-Z</option>
          <option value="name-desc">文件名 Z-A</option>
          <option value="size-smallest">体积最小</option>
          <option value="size-largest">体积最大</option>
        </select>
        <button class="px-3 py-2 rounded-lg bg-white/5 hover:bg-white/10 border border-white/10 text-sm" @click="createAlbum">
          新建分类
        </button>
        <button v-if="filters.albumId" class="px-3 py-2 rounded-lg bg-red-500/10 hover:bg-red-500/20 text-red-400 border border-red-500/20 text-sm" @click="removeAlbum">
          删除分类
        </button>
        <button
          class="px-3 py-2 rounded-lg text-sm"
          :class="view === 'grid' ? 'bg-brand-600 text-white' : 'bg-white/5 hover:bg-white/10'"
          @click="view = 'grid'"
        >
          网格
        </button>
        <button
          class="px-3 py-2 rounded-lg text-sm"
          :class="view === 'list' ? 'bg-brand-600 text-white' : 'bg-white/5 hover:bg-white/10'"
          @click="view = 'list'"
        >
          列表
        </button>
      </div>
    </div>

    <div v-if="loading" class="text-center py-20 text-gray-500">加载中…</div>

    <div v-else-if="!images.length" class="text-center py-20">
      <div class="w-20 h-20 mx-auto rounded-full bg-white/5 flex items-center justify-center mb-4">
        <AppIcon name="image" :size="30" class="text-gray-500" />
      </div>
      <p class="text-gray-400">图库为空，去上传第一张图片吧</p>
    </div>

    <!-- 网格视图 -->
    <div v-else-if="view === 'grid'" class="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-4">
      <div
        v-for="(img, idx) in images"
        :key="img.id"
        class="glass rounded-xl overflow-hidden cursor-pointer group relative"
      >
        <div class="aspect-square bg-dark-900 relative overflow-hidden">
          <div
            class="absolute top-2 left-2 w-5 h-5 rounded-md border flex items-center justify-center z-10 transition-opacity"
            :class="selected.has(img.id) ? 'bg-brand-500 border-brand-500 opacity-100' : 'border-white/40 bg-black/40 opacity-0 group-hover:opacity-100'"
            @click.stop="toggleSelect(img.id)"
          >
            <AppIcon v-if="selected.has(img.id)" name="check" :size="12" class="text-white" />
          </div>
          <span v-if="img.isPrivate" class="absolute top-2 right-2 px-2 py-0.5 rounded-full bg-amber-500/90 text-white text-[10px] z-10">
            私密
          </span>
          <img
            :src="absoluteUrl(img.url)"
            class="w-full h-full object-cover transition-transform duration-500 group-hover:scale-110"
            loading="lazy"
            :alt="img.name"
            @click="detailIndex = idx"
          />
          <div class="absolute inset-x-0 bottom-0 p-2 bg-gradient-to-t from-black/80 to-transparent opacity-0 group-hover:opacity-100 transition-opacity pointer-events-none">
            <div class="text-xs text-white truncate">{{ img.name }}</div>
          </div>
        </div>
        <div class="p-2.5 flex items-center justify-between gap-2">
          <span class="text-xs text-gray-500 truncate">{{ img.folder }} · {{ formatBytes(img.size) }}</span>
          <button class="text-brand-400 hover:text-brand-300 shrink-0" title="复制直链" @click.stop="copyLink(img)">
            <AppIcon name="copy" :size="14" />
          </button>
        </div>
      </div>
    </div>

    <!-- 列表视图 -->
    <div v-else class="glass rounded-xl overflow-hidden">
      <div class="hidden sm:grid grid-cols-[36px_60px_1fr_110px_100px_120px_170px] gap-3 px-4 py-3 text-xs text-gray-400 bg-white/5">
        <span><input type="checkbox" class="accent-brand-500" :checked="allChecked" @change="toggleAll" /></span>
        <span>预览</span><span>文件名</span><span>尺寸</span><span>大小</span><span>分类</span><span>操作</span>
      </div>
      <div
        v-for="(img, idx) in images"
        :key="img.id"
        class="grid grid-cols-[36px_1fr_auto] sm:grid-cols-[36px_60px_1fr_110px_100px_120px_170px] gap-3 px-4 py-3 items-center border-t border-white/5 hover:bg-white/[0.03] cursor-pointer"
        @click="detailIndex = idx"
      >
        <span @click.stop>
          <input type="checkbox" class="accent-brand-500" :checked="selected.has(img.id)" @change="toggleSelect(img.id)" />
        </span>
        <img :src="absoluteUrl(img.url)" class="w-11 h-11 rounded-lg object-cover bg-dark-900" loading="lazy" alt="" />
        <div class="min-w-0">
          <div class="text-sm text-white truncate">
            {{ img.name }}
            <AppIcon v-if="img.isPrivate" name="lock" :size="11" class="inline text-amber-400" />
          </div>
          <div class="text-xs text-gray-500 sm:hidden">{{ formatBytes(img.size) }} · {{ img.folder }}</div>
        </div>
        <div class="hidden sm:block text-xs text-gray-400">{{ img.width || '?' }}×{{ img.height || '?' }}</div>
        <div class="hidden sm:block text-xs text-gray-400">{{ formatBytes(img.size) }}</div>
        <div class="hidden sm:block text-xs">
          <span class="px-2 py-0.5 rounded-full bg-brand-500/12 text-brand-400">{{ img.folder }}</span>
        </div>
        <div class="hidden sm:flex gap-1.5" @click.stop>
          <button class="px-2.5 py-1 rounded-md bg-white/5 hover:bg-white/10 text-xs" @click="copyLink(img)">复制</button>
          <button class="px-2.5 py-1 rounded-md bg-white/5 hover:bg-white/10 text-xs" @click="detailIndex = idx">详情</button>
        </div>
      </div>
    </div>

    <!-- 批量操作条 -->
    <div
      v-if="selectedCount"
      class="fixed bottom-6 left-1/2 -translate-x-1/2 z-30 glass rounded-2xl px-4 py-3 flex items-center gap-3 text-sm border border-brand-500/30 shadow-2xl"
    >
      <span class="text-gray-300">已选 <b class="text-brand-400">{{ selectedCount }}</b> 张</span>
      <span class="w-px h-5 bg-white/10"></span>
      <select class="px-2 py-1.5 rounded-lg bg-dark-700 border border-white/10 text-xs text-white" @change="batchMove($event.target.value); $event.target.value = ''">
        <option value="">移动到分类…</option>
        <option value="0">默认</option>
        <option v-for="a in albums" :key="a.id" :value="a.id">{{ a.name }}</option>
      </select>
      <button class="px-3 py-1.5 rounded-lg bg-red-500/10 hover:bg-red-500/20 text-red-400 text-xs border border-red-500/20" @click="batchDelete">
        批量删除
      </button>
      <button class="px-3 py-1.5 rounded-lg bg-white/5 hover:bg-white/10 text-gray-300 text-xs" @click="selected = new Set()">
        取消选择
      </button>
    </div>

    <!-- 详情灯箱 -->
    <ImageDetailModal
      v-if="detailIndex >= 0"
      :images="images"
      :index="detailIndex"
      :albums="albums"
      @close="detailIndex = -1"
      @navigate="navigate"
      @changed="onChanged"
      @deleted="onDeleted"
    />
  </div>
</template>