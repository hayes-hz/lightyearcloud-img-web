import request from './request'

/** 鉴权相关接口。 */
export const authApi = {
  register: (payload) => request('/api/auth/register', { method: 'POST', body: payload }),
  login: (payload) => request('/api/auth/login', { method: 'POST', body: payload }),
  me: () => request('/api/auth/me')
}

/** 图片接口：上传（单张）/ 列表 / 详情 / 改名 / 删除 / 批量。 */
export const imageApi = {
  upload: (file, { isPrivate = false, compressed = false, albumId = null } = {}) => {
    const form = new FormData()
    form.append('file', file)
    form.append('private', String(isPrivate))
    form.append('compressed', String(compressed))
    if (albumId) form.append('albumId', String(albumId))
    return request('/api/images/upload', { method: 'POST', body: form, isForm: true })
  },

  list: ({ albumId = null, visibility = '', search = '', sort = 'newest', page = 1, size = 30 } = {}) => {
    const q = new URLSearchParams({ sort, page: String(page), size: String(size) })
    if (albumId) q.set('albumId', String(albumId))
    if (visibility) q.set('visibility', visibility)
    if (search) q.set('search', search)
    return request(`/api/images?${q.toString()}`)
  },

  get: (id) => request(`/api/images/${id}`),

  /** 传 albumId = 0 表示移回「默认」分类。 */
  update: (id, patch) => request(`/api/images/${id}`, { method: 'PATCH', body: patch }),

  remove: (id) => request(`/api/images/${id}`, { method: 'DELETE' }),

  batchDelete: (ids) => request('/api/images/batch-delete', { method: 'POST', body: { ids } }),

  batchMove: (ids, albumId) => request('/api/images/batch-move', { method: 'POST', body: { ids, albumId } })
}

/** 分类（相册）接口。 */
export const albumApi = {
  list: () => request('/api/albums'),
  create: (name) => request('/api/albums', { method: 'POST', body: { name } }),
  remove: (id) => request(`/api/albums/${id}`, { method: 'DELETE' })
}

/** 套餐与统计。 */
export const metaApi = {
  plans: () => request('/api/plans'),
  stats: () => request('/api/stats')
}