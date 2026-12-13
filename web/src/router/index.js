import { createRouter, createWebHashHistory } from 'vue-router'
import { getToken } from '../api/request'

/**
 * 采用 hash 路由：无需服务端额外配置，且 Electron（file://）与各端 WebView 打包后同样可用，
 * 对「同一套源码跨平台」更友好。若部署为纯 Web 需要无 # 的地址，可换 createWebHistory。
 */
const routes = [
  { path: '/', redirect: '/upload' },
  { path: '/login', name: 'login', component: () => import('../views/LoginView.vue'), meta: { public: true } },
  { path: '/upload', name: 'upload', component: () => import('../views/UploadView.vue') },
  { path: '/gallery', name: 'gallery', component: () => import('../views/GalleryView.vue') },
  { path: '/pricing', name: 'pricing', component: () => import('../views/PricingView.vue'), meta: { public: true } },
  { path: '/profile', name: 'profile', component: () => import('../views/ProfileView.vue') },
  { path: '/:pathMatch(.*)*', redirect: '/upload' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

// 简单的登录守卫：除标记 public 的页面外都需要 token
router.beforeEach((to) => {
  if (to.meta.public) return true
  if (getToken()) return true
  return { name: 'login', query: { redirect: to.fullPath } }
})

export default router