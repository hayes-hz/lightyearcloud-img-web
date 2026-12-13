<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { metaApi } from '../api'
import { useAuth } from '../composables/useAuth'
import { useToast } from '../composables/useToast'
import { formatBytes } from '../utils/format'

const router = useRouter()
const auth = useAuth()
const { info } = useToast()

const plans = ref([])
const loading = ref(true)

const oneTime = computed(() => plans.value.filter((p) => p.type === 'one_time'))
const subscription = computed(() => plans.value.filter((p) => p.type === 'subscription'))

const PERIOD_LABEL = { day: '日', month: '月', quarter: '季', year: '年', forever: '永久' }

onMounted(async () => {
  try {
    plans.value = await metaApi.plans()
  } catch (e) {
    info('套餐加载失败，请确认后端与数据库已就绪')
  } finally {
    loading.value = false
  }
})

function buy(plan) {
  if (!auth.isLoggedIn()) {
    return router.push({ name: 'login', query: { redirect: '/pricing' } })
  }
  info(`「${plan.name}」支付功能开发中，敬请期待`)
}
</script>

<template>
  <div class="fade-in">
    <div class="text-center mb-8">
      <h1 class="text-3xl font-bold text-white mb-2">套餐价格</h1>
      <p class="text-gray-400 text-sm">按量购买永久额度，或按月 / 季 / 年订阅</p>
    </div>

    <div v-if="loading" class="text-center py-16 text-gray-500">加载中…</div>
    <div v-else-if="!plans.length" class="text-center py-16 text-gray-500">
      暂无套餐数据，请先导入 sql/光年云图数据库初始化脚本.sql
    </div>

    <template v-else>
      <h2 class="text-lg font-semibold text-white mb-4">按量套餐</h2>
      <div class="grid md:grid-cols-3 gap-6 mb-10">
        <div
          v-for="p in oneTime"
          :key="p.id"
          class="glass rounded-2xl p-6 flex flex-col"
          :class="p.name.includes('专业') ? 'border-brand-500/50' : ''"
        >
          <h3 class="text-lg font-semibold text-white mb-1">{{ p.name }}</h3>
          <p class="text-sm text-brand-400 mb-4">{{ p.quota.toLocaleString() }} 次{{ PERIOD_LABEL[p.quotaPeriod] || '' }}额度</p>
          <div class="text-3xl font-bold text-white mb-5">¥{{ p.price }}</div>
          <ul class="space-y-2 text-sm text-gray-400 mb-6 flex-1">
            <li>单图最大 {{ formatBytes(p.maxFileSize) }}</li>
            <li>单次最多 {{ p.maxBatchSize }} 张</li>
            <li>网页 + API 双端上传</li>
          </ul>
          <button class="w-full py-2.5 rounded-lg bg-brand-600 hover:bg-brand-500 text-white text-sm" @click="buy(p)">
            购买
          </button>
        </div>
      </div>

      <h2 class="text-lg font-semibold text-white mb-4">按时间套餐</h2>
      <div class="grid md:grid-cols-3 gap-6">
        <div v-for="p in subscription" :key="p.id" class="glass rounded-2xl p-6 flex flex-col">
          <h3 class="text-lg font-semibold text-white mb-1">{{ p.name }}</h3>
          <p class="text-sm text-brand-400 mb-4">{{ p.quota.toLocaleString() }} 次 / {{ PERIOD_LABEL[p.quotaPeriod] || '' }}</p>
          <div class="text-3xl font-bold text-white mb-5">
            ¥{{ p.price }}<span class="text-sm text-gray-500 font-normal">/{{ PERIOD_LABEL[p.quotaPeriod] || '' }}</span>
          </div>
          <ul class="space-y-2 text-sm text-gray-400 mb-6 flex-1">
            <li>单图最大 {{ formatBytes(p.maxFileSize) }}</li>
            <li>单次最多 {{ p.maxBatchSize }} 张</li>
            <li>有效期内叠加每日免费额度</li>
          </ul>
          <button class="w-full py-2.5 rounded-lg bg-white/5 hover:bg-white/10 text-white text-sm" @click="buy(p)">
            订阅
          </button>
        </div>
      </div>
    </template>
  </div>
</template>