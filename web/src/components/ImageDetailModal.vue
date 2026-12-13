<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { imageApi } from '../api'
import { useToast } from '../composables/useToast'
import { absoluteUrl, formatBytes, formatTime } from '../utils/format'
import AppIcon from './AppIcon.vue'

/**
 * 图片详情（灯箱）：左右翻页、重命名、移动分类、私密切换、复制直链、下载、删除。
 */
const props = defineProps({
  images: { type: Array, required: true },
  index: { type: Number, required: true },
  albums: { type: Array, default: () => [] }
})
const emit = defineEmits(['close', 'navigate', 'changed', 'deleted'])

const { success, error } = useToast()
const saving = ref(false)

const current = computed(() => props.images[props.index] || null)
const form = reactive({ name: '', albumId: '0', isPrivate: false })

watch(
  current,
  (img) => {
    if (!img) return
    form.name = img.name
    form.albumId = img.albumId || '0'
    form.isPrivate = !!img.isPrivate
  },
  { immediate: true }
)

async function save() {
  if (!current.value) return
  if (!form.name.trim()) return error('文件名不能为空')
  saving.value = true
  try {
    await imageApi.update(current.value.id, {
      name: form.name.trim(),
      albumId: Number(form.albumId),
      isPrivate: form.isPrivate
    })
    success('修改已保存')
    emit('changed')
  } catch (e) {
    error(e.message)
  } finally {
    saving.value = false
  }
}

async function remove() {
  if (!current.value) return
  if (!confirm(`删除「${current.value.name}」？删除后不可恢复。`)) return
  try {
    await imageApi.remove(current.value.id)
    success('图片已删除')
    emit('deleted', current.value.id)
  } catch (e) {
    error(e.message)
  }
}

async function copyUrl() {
  const url = absoluteUrl(current.value?.url)
  try {
    await navigator.clipboard.writeText(url)
    success('直链已复制')
  } catch (e) {
    error('复制失败：' + url)
  }
}

function download() {
  const a = document.createElement('a')
  a.href = absoluteUrl(current.value?.url)
  a.download = current.value?.name || 'image'
  a.target = '_blank'
  a.click()
}
</script>

<template>
  <div v-if="current" class="fixed inset-0 z-40 bg-black/80 backdrop-blur-sm flex items-center justify-center p-4" @click.self="emit('close')">
    <div class="glass rounded-2xl max-w-3xl w-full max-h-[90vh] overflow-y-auto p-6 relative">
      <button class="absolute top-4 right-4 w-8 h-8 rounded-full bg-white/5 hover:bg-white/10 flex items-center justify-center z-10" @click="emit('close')">
        <AppIcon name="close" :size="16" />
      </button>

      <div class="grid md:grid-cols-2 gap-6">
        <!-- 图片舞台 -->
        <div class="relative rounded-xl overflow-hidden bg-dark-900 flex items-center justify-center min-h-[220px]">
          <img :src="absoluteUrl(current.url)" :alt="current.name" class="max-w-full max-h-[50vh] object-contain" />
          <button
            class="absolute left-2 top-1/2 -translate-y-1/2 w-9 h-9 rounded-full bg-black/50 hover:bg-brand-500 text-white flex items-center justify-center disabled:opacity-25"
            :disabled="index <= 0"
            title="上一张（←）"
            @click="emit('navigate', -1)"
          >
            <AppIcon name="left" :size="16" />
          </button>
          <button
            class="absolute right-2 top-1/2 -translate-y-1/2 w-9 h-9 rounded-full bg-black/50 hover:bg-brand-500 text-white flex items-center justify-center disabled:opacity-25"
            :disabled="index >= images.length - 1"
            title="下一张（→）"
            @click="emit('navigate', 1)"
          >
            <AppIcon name="right" :size="16" />
          </button>
        </div>

        <!-- 信息与管理 -->
        <div>
          <h3 class="text-lg font-semibold text-white break-all pr-8 mb-1">
            {{ current.name }}
            <span v-if="images.length > 1" class="text-xs text-gray-500 font-normal">（{{ index + 1 }}/{{ images.length }}）</span>
          </h3>
          <div class="space-y-1.5 text-sm text-gray-400 mb-4">
            <p>尺寸：<span class="text-white">{{ current.width || '?' }}×{{ current.height || '?' }}</span></p>
            <p>大小：<span class="text-white">{{ formatBytes(current.size) }}</span></p>
            <p>时间：<span class="text-white">{{ formatTime(current.createdAt) }}</span></p>
            <p>类型：<span class="text-white">{{ current.type }}<span v-if="current.compressed" class="text-green-400"> · 已压缩</span></span></p>
          </div>

          <div class="space-y-2.5 mb-4 p-3 rounded-xl bg-white/5 border border-white/10">
            <div>
              <label class="text-xs text-gray-500">文件名</label>
              <input v-model="form.name" class="mt-1 w-full bg-dark-700 border border-white/10 rounded-lg px-3 py-2 text-xs text-white outline-none focus:border-brand-500" />
            </div>
            <div class="flex items-center gap-2">
              <select v-model="form.albumId" class="flex-1 bg-dark-700 border border-white/10 rounded-lg px-2 py-2 text-xs text-white outline-none focus:border-brand-500">
                <option value="0">默认</option>
                <option v-for="a in albums" :key="a.id" :value="a.id">{{ a.name }}</option>
              </select>
              <label class="flex items-center gap-1.5 text-xs text-gray-400 whitespace-nowrap cursor-pointer">
                <input v-model="form.isPrivate" type="checkbox" class="accent-brand-500" />
                私密
              </label>
            </div>
            <button
              class="w-full py-2 rounded-lg bg-brand-600 hover:bg-brand-500 disabled:opacity-60 text-white text-xs"
              :disabled="saving"
              @click="save"
            >
              {{ saving ? '保存中…' : '保存修改' }}
            </button>
          </div>

          <div class="space-y-3">
            <div>
              <label class="text-xs text-gray-500">直链（URL）</label>
              <div class="flex gap-2 mt-1">
                <input :value="absoluteUrl(current.url)" readonly class="flex-1 bg-dark-700 border border-white/10 rounded-lg px-3 py-2 text-xs text-white" />
                <button class="px-3 py-2 rounded-lg bg-brand-600 hover:bg-brand-500 text-white text-xs" @click="copyUrl">
                  <AppIcon name="copy" :size="14" />
                </button>
              </div>
            </div>
            <div class="flex gap-2 pt-1">
              <button class="flex-1 py-2 rounded-lg bg-red-500/10 hover:bg-red-500/20 text-red-400 text-sm border border-red-500/20" @click="remove">
                删除
              </button>
              <button class="flex-1 py-2 rounded-lg bg-white/5 hover:bg-white/10 text-white text-sm border border-white/10" @click="download">
                下载
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>