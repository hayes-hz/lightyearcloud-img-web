<script setup>
import { reactive, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuth } from '../composables/useAuth'
import { useToast } from '../composables/useToast'
import AppIcon from '../components/AppIcon.vue'

const router = useRouter()
const route = useRoute()
const auth = useAuth()
const { success, error } = useToast()

const mode = ref('login')
const loading = ref(false)
const form = reactive({ username: '', password: '', email: '' })

async function submit() {
  if (!form.username.trim() || !form.password) {
    return error('请填写用户名与密码')
  }
  if (mode.value === 'register' && form.password.length < 6) {
    return error('密码至少 6 位')
  }
  loading.value = true
  try {
    if (mode.value === 'login') {
      await auth.login({ username: form.username.trim(), password: form.password })
      success('登录成功')
    } else {
      await auth.register({
        username: form.username.trim(),
        password: form.password,
        email: form.email.trim() || null
      })
      success('注册成功，已自动登录')
    }
    router.push(route.query.redirect || '/upload')
  } catch (e) {
    error(e.message)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="max-w-md mx-auto mt-6 fade-in">
    <div class="glass rounded-2xl p-7">
      <h1 class="text-2xl font-bold text-white mb-1">
        {{ mode === 'login' ? '欢迎回来' : '创建账号' }}
      </h1>
      <p class="text-sm text-gray-400 mb-6">
        {{ mode === 'login' ? '登录后可上传图片并管理你的图库' : '注册即赠免费版额度：100 次 / 日' }}
      </p>

      <div class="inline-flex rounded-lg bg-white/5 border border-white/10 p-1 gap-1 mb-6">
        <button
          class="px-4 py-1.5 rounded-md text-sm transition-colors"
          :class="mode === 'login' ? 'bg-brand-600 text-white' : 'text-gray-400 hover:text-white'"
          @click="mode = 'login'"
        >
          登录
        </button>
        <button
          class="px-4 py-1.5 rounded-md text-sm transition-colors"
          :class="mode === 'register' ? 'bg-brand-600 text-white' : 'text-gray-400 hover:text-white'"
          @click="mode = 'register'"
        >
          注册
        </button>
      </div>

      <form class="space-y-4" @submit.prevent="submit">
        <div>
          <label class="block text-sm text-gray-400 mb-1.5">用户名</label>
          <input
            v-model="form.username"
            class="w-full px-3 py-2.5 rounded-lg bg-dark-700 border border-white/10 text-white text-sm outline-none focus:border-brand-500"
            placeholder="3~50 位，用于登录"
            autocomplete="username"
          />
        </div>
        <div>
          <label class="block text-sm text-gray-400 mb-1.5">密码</label>
          <input
            v-model="form.password"
            type="password"
            class="w-full px-3 py-2.5 rounded-lg bg-dark-700 border border-white/10 text-white text-sm outline-none focus:border-brand-500"
            placeholder="至少 6 位"
            autocomplete="current-password"
            @keyup.enter="submit"
          />
        </div>
        <div v-if="mode === 'register'">
          <label class="block text-sm text-gray-400 mb-1.5">邮箱（选填）</label>
          <input
            v-model="form.email"
            class="w-full px-3 py-2.5 rounded-lg bg-dark-700 border border-white/10 text-white text-sm outline-none focus:border-brand-500"
            placeholder="用于找回密码"
          />
        </div>
        <button
          type="submit"
          :disabled="loading"
          class="w-full py-2.5 rounded-lg bg-brand-600 hover:bg-brand-500 disabled:opacity-60 text-white text-sm font-medium flex items-center justify-center gap-2"
        >
          <span v-if="loading" class="up-spin"></span>
          <AppIcon v-else :name="mode === 'login' ? 'user' : 'plus'" :size="16" />
          {{ loading ? '处理中…' : mode === 'login' ? '登录' : '注册并登录' }}
        </button>
      </form>

      <p class="text-xs text-gray-500 mt-5 text-center">
        演示环境：数据保存在你自己的 MySQL 中，可先用下方「价格」页了解套餐额度。
      </p>
    </div>
  </div>
</template>