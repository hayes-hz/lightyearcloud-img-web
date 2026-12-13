<script setup>
import { computed, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import AppIcon from './components/AppIcon.vue'
import { useAuth } from './composables/useAuth'
import { useToast } from './composables/useToast'

const router = useRouter()
const route = useRoute()
const auth = useAuth()
const { toasts } = useToast()

const navItems = [
  { name: 'upload', label: '上传', icon: 'upload' },
  { name: 'gallery', label: '图库', icon: 'gallery' },
  { name: 'pricing', label: '价格', icon: 'cash' },
  { name: 'profile', label: '我的', icon: 'user' }
]

const isLoggedIn = computed(() => !!auth.state.user)

onMounted(async () => {
  await auth.restore()
  window.addEventListener('ly:unauthorized', onUnauthorized)
})

onUnmounted(() => window.removeEventListener('ly:unauthorized', onUnauthorized))

function onUnauthorized() {
  if (route.name !== 'login') router.push({ name: 'login' })
}

function go(name) {
  if (name === 'login') return router.push({ name: 'login' })
  router.push({ name })
}

function logout() {
  auth.logout()
  router.push({ name: 'login' })
}
</script>

<template>
  <div class="min-h-screen flex flex-col">
    <!-- 顶部导航 -->
    <header class="sticky top-0 z-40 glass border-b border-white/10">
      <div class="max-w-7xl mx-auto px-4 h-16 flex items-center justify-between">
        <button class="flex items-center gap-2.5" @click="go('upload')">
          <span class="w-9 h-9 rounded-xl bg-gradient-to-br from-brand-500 to-brand-700 flex items-center justify-center">
            <AppIcon name="image" :size="18" class="text-white" />
          </span>
          <span class="text-left leading-tight">
            <span class="block font-semibold text-white">光年云图</span>
            <span class="block text-[11px] text-gray-500">LightyearCloud</span>
          </span>
        </button>

        <nav class="flex items-center gap-1">
          <button
            v-for="item in navItems"
            :key="item.name"
            class="px-3 py-2 rounded-lg text-sm flex items-center gap-1.5 transition-colors"
            :class="route.name === item.name ? 'bg-brand-600 text-white' : 'text-gray-300 hover:bg-white/5'"
            @click="go(item.name)"
          >
            <AppIcon :name="item.icon" :size="15" />
            <span class="hidden sm:inline">{{ item.label }}</span>
          </button>
        </nav>

        <div class="flex items-center gap-3">
          <template v-if="isLoggedIn">
            <span class="hidden sm:flex items-center gap-2 text-sm text-gray-300">
              <span class="w-7 h-7 rounded-full bg-gradient-to-br from-brand-500 to-brand-700 flex items-center justify-center text-[11px] text-white">
                {{ auth.state.user.username?.slice(0, 1)?.toUpperCase() }}
              </span>
              {{ auth.state.user.username }}
              <span class="px-2 py-0.5 rounded-full text-[11px]" :class="'bg-white/10 text-gray-300'">
                {{ auth.state.user.levelName }}
              </span>
            </span>
            <button class="p-2 rounded-lg text-gray-400 hover:bg-white/5" title="退出登录" @click="logout">
              <AppIcon name="logout" :size="18" />
            </button>
          </template>
          <button
            v-else
            class="px-3 py-2 rounded-lg bg-brand-600 hover:bg-brand-500 text-white text-sm"
            @click="go('login')"
          >
            登录 / 注册
          </button>
        </div>
      </div>
    </header>

    <main class="flex-1 max-w-7xl w-full mx-auto px-4 py-8">
      <router-view />
    </main>

    <footer class="border-t border-white/10 py-5 text-center text-xs text-gray-500">
      光年云图 LightyearCloud <span class="text-brand-400">v0.6.0</span> · 源码工程版（Spring Boot + Vue 3）
    </footer>

    <!-- 轻提示 -->
    <div class="fixed top-20 left-1/2 -translate-x-1/2 z-50 space-y-2 pointer-events-none">
      <div
        v-for="t in toasts"
        :key="t.id"
        class="px-4 py-2.5 rounded-xl text-sm border backdrop-blur-md fade-in"
        :class="{
          'border-green-500/30 text-green-400 bg-green-500/10': t.type === 'success',
          'border-red-500/30 text-red-400 bg-red-500/10': t.type === 'error',
          'border-brand-500/30 text-brand-400 bg-brand-500/10': t.type === 'info'
        }"
      >
        {{ t.message }}
      </div>
    </div>
  </div>
</template>