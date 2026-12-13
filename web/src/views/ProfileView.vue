<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { metaApi } from '../api'
import { useAuth } from '../composables/useAuth'
import { formatBytes, formatTime } from '../utils/format'

const router = useRouter()
const auth = useAuth()

const stats = ref({ totalImages: 0, totalSize: 0, usedToday: 0, quota: 0 })
const plans = ref([])
const loadError = ref('')

const user = computed(() => auth.state.user || {})
const xp = computed(() => Number(user.value.xp) || 0)
const nextXp = computed(() => Math.max(10, Math.ceil((xp.value + 1) / 10) * 10))
const xpPercent = computed(() => Math.min(100, Math.round((xp.value / nextXp.value) * 100)))
const quotaPercent = computed(() => {
  const q = Number(stats.value.quota) || 0
  if (!q) return 0
  return Math.min(100, Math.round((stats.value.usedToday / q) * 100))
})

onMounted(async () => {
  try {
    const [s, p] = await Promise.all([metaApi.stats(), metaApi.plans()])
    stats.value = s
    plans.value = p
  } catch (e) {
    loadError.value = e.message
  }
})

function logout() {
  auth.logout()
  router.push({ name: 'login' })
}
</script>

<template>
  <div class="max-w-4xl mx-auto fade-in">
    <h1 class="text-2xl font-bold text-white mb-6">个人中心</h1>

    <p v-if="loadError" class="mb-4 px-4 py-3 rounded-xl bg-red-500/10 border border-red-500/20 text-sm text-red-400">
      {{ loadError }}
    </p>

    <!-- 账号信息 -->
    <div class="glass rounded-2xl p-6 mb-6">
      <div class="flex items-center gap-5">
        <div class="w-16 h-16 rounded-full bg-gradient-to-br from-brand-500 to-brand-700 flex items-center justify-center text-2xl text-white font-semibold">
          {{ user.username?.slice(0, 1)?.toUpperCase() || 'U' }}
        </div>
        <div class="min-w-0 flex-1">
          <div class="text-xl font-bold text-white truncate">{{ user.username || '未登录' }}</div>
          <div class="text-sm text-gray-400 mt-1">
            {{ user.email || '未绑定邮箱' }} · 注册于 {{ formatTime(user.createdAt) }}
          </div>
        </div>
        <div class="flex flex-col items-end gap-2">
          <span class="px-3 py-1 rounded-full bg-brand-600/20 text-brand-400 text-sm">{{ user.levelName || '新手' }}</span>
          <span class="px-3 py-1 rounded-full bg-purple-500/20 text-purple-400 text-sm">经验 {{ xp }}</span>
        </div>
      </div>
      <div class="mt-4">
        <div class="flex justify-end text-xs text-gray-400 mb-1.5">{{ xp }} / {{ nextXp }} 经验</div>
        <div class="h-2 rounded-full bg-white/5 overflow-hidden">
          <div class="h-full bg-gradient-to-r from-brand-500 to-brand-600" :style="{ width: xpPercent + '%' }"></div>
        </div>
      </div>
    </div>

    <div class="grid md:grid-cols-2 gap-6">
      <!-- 用量统计 -->
      <div class="glass rounded-2xl p-6">
        <h3 class="text-lg font-semibold text-white mb-4">用量统计</h3>
        <div class="space-y-3 text-sm">
          <div class="flex justify-between"><span class="text-gray-400">已上传图片</span><span class="text-white">{{ stats.totalImages }} 张</span></div>
          <div class="flex justify-between"><span class="text-gray-400">占用空间</span><span class="text-white">{{ formatBytes(stats.totalSize) }}</span></div>
          <div class="flex justify-between"><span class="text-gray-400">今日已用额度</span><span class="text-white">{{ stats.usedToday }} 次</span></div>
          <div class="flex justify-between"><span class="text-gray-400">每日额度上限</span><span class="text-white">{{ stats.quota }} 次</span></div>
        </div>
        <div class="mt-4">
          <div class="flex justify-between text-xs text-gray-400 mb-1.5">
            <span>额度使用率</span><span>{{ quotaPercent }}%</span>
          </div>
          <div class="h-2 rounded-full bg-white/5 overflow-hidden">
            <div class="h-full bg-gradient-to-r from-brand-500 to-brand-600" :style="{ width: quotaPercent + '%' }"></div>
          </div>
        </div>
      </div>

      <!-- 套餐 -->
      <div class="glass rounded-2xl p-6">
        <h3 class="text-lg font-semibold text-white mb-4">套餐信息</h3>
        <div class="space-y-3 text-sm">
          <div class="flex justify-between"><span class="text-gray-400">当前套餐</span><span class="text-white">免费版</span></div>
          <div class="flex justify-between"><span class="text-gray-400">上传额度</span><span class="text-white">{{ stats.quota }} 次/日</span></div>
          <div class="flex justify-between"><span class="text-gray-400">到期时间</span><span class="text-white">永久</span></div>
          <div class="flex justify-between"><span class="text-gray-400">可选套餐</span><span class="text-white">{{ plans.length }} 个</span></div>
        </div>
        <button class="w-full mt-4 py-2.5 rounded-lg bg-brand-600 hover:bg-brand-500 text-white text-sm" @click="router.push('/pricing')">
          前往价格页
        </button>
      </div>

      <!-- 账号操作 -->
      <div class="glass rounded-2xl p-6 md:col-span-2">
        <h3 class="text-lg font-semibold text-white mb-4">账号操作</h3>
        <div class="flex flex-wrap gap-3">
          <button class="px-4 py-2 rounded-lg bg-white/5 hover:bg-white/10 text-white text-sm" @click="router.push('/gallery')">
            管理我的图库
          </button>
          <button class="px-4 py-2 rounded-lg bg-white/5 hover:bg-white/10 text-white text-sm" @click="router.push('/upload')">
            继续上传
          </button>
          <button class="px-4 py-2 rounded-lg bg-red-500/10 hover:bg-red-500/20 text-red-400 text-sm" @click="logout">
            退出登录
          </button>
        </div>
      </div>
    </div>
  </div>
</template>