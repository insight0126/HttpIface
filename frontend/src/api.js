export const AUTH_EXPIRED = 'httpiface-auth-expired'

export class ApiError extends Error {
  constructor(message, status) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

async function request(path, options = {}) {
  const { skipAuthRedirect = false, headers, ...rest } = options
  const res = await fetch(path, {
    credentials: 'include',
    ...rest,
    headers: {
      'Content-Type': 'application/json',
      ...headers,
    },
  })
  if (!res.ok) {
    let message = `HTTP ${res.status}`
    try {
      const body = await res.json()
      if (body.message) message = body.message
    } catch {
      // ignore
    }
    if (res.status === 401 && !skipAuthRedirect) {
      window.dispatchEvent(new Event(AUTH_EXPIRED))
    }
    throw new ApiError(message, res.status)
  }
  if (res.status === 204) return null
  return res.json()
}

export const api = {
  health: () => request('/api/health', { skipAuthRedirect: true }),
  me: () => request('/api/auth/me', { skipAuthRedirect: true }),
  login: (username, password) =>
    request('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ username, password }),
      skipAuthRedirect: true,
    }),
  logout: () => request('/api/auth/logout', { method: 'POST', skipAuthRedirect: true }),
  changePassword: (oldPassword, newPassword) =>
    request('/api/auth/password', {
      method: 'POST',
      body: JSON.stringify({ oldPassword, newPassword }),
    }),
  listUsers: () => request('/api/users'),
  createUser: (payload) =>
    request('/api/users', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  patchUser: (id, payload) =>
    request(`/api/users/${id}`, {
      method: 'PATCH',
      body: JSON.stringify(payload),
    }),
  send: (payload, saveHistory = true) =>
    request(`/api/http/send?saveHistory=${saveHistory}`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  listCollections: () => request('/api/collections'),
  createCollection: (name, description = '') =>
    request('/api/collections', {
      method: 'POST',
      body: JSON.stringify({ name, description }),
    }),
  deleteCollection: (id) => request(`/api/collections/${id}`, { method: 'DELETE' }),
  listFolders: (collectionId) => request(`/api/collections/${collectionId}/folders`),
  createFolder: (collectionId, name) =>
    request(`/api/collections/${collectionId}/folders`, {
      method: 'POST',
      body: JSON.stringify({ name }),
    }),
  renameFolder: (folderId, name) =>
    request(`/api/collections/folders/${folderId}`, {
      method: 'PUT',
      body: JSON.stringify({ name }),
    }),
  deleteFolder: (folderId) =>
    request(`/api/collections/folders/${folderId}`, { method: 'DELETE' }),
  listRequests: (collectionId) => request(`/api/collections/${collectionId}/requests`),
  getRequest: (requestId) => request(`/api/collections/requests/${requestId}`),
  saveRequest: (collectionId, dto, requestId = null, folderId = null) => {
    const folderQuery = `folderId=${folderId == null ? 0 : folderId}`
    if (requestId) {
      return request(`/api/collections/${collectionId}/requests/${requestId}?${folderQuery}`, {
        method: 'PUT',
        body: JSON.stringify(dto),
      })
    }
    return request(`/api/collections/${collectionId}/requests?${folderQuery}`, {
      method: 'POST',
      body: JSON.stringify(dto),
    })
  },
  deleteRequest: (requestId) =>
    request(`/api/collections/requests/${requestId}`, { method: 'DELETE' }),
  importCollection: (payload) =>
    request('/api/import-export/import', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  exportCollection: async (collectionId, format = 'postman') => {
    const res = await fetch(
      `/api/import-export/collections/${collectionId}/export?format=${encodeURIComponent(format)}`,
      { credentials: 'include' },
    )
    if (!res.ok) {
      let message = `HTTP ${res.status}`
      try {
        const body = await res.json()
        if (body.message) message = body.message
      } catch {
        // ignore
      }
      if (res.status === 401) {
        window.dispatchEvent(new Event(AUTH_EXPIRED))
      }
      throw new ApiError(message, res.status)
    }
    const disposition = res.headers.get('Content-Disposition') || ''
    const matched = /filename="([^"]+)"/.exec(disposition)
    const fileName = matched?.[1] || `collection-${collectionId}.postman_collection.json`
    const json = await res.json()
    return { fileName, json }
  },
  listHistory: () => request('/api/history'),
  getHistory: (id) => request(`/api/history/${id}`),
  clearHistory: () => request('/api/history', { method: 'DELETE' }),
}

export const emptyPair = () => ({
  key: '',
  value: '',
  enabled: true,
  type: 'text',
  fileName: null,
  fileBase64: null,
})

export const emptyRequest = () => ({
  name: 'Untitled Request',
  method: 'GET',
  url: 'https://httpbin.org/get',
  headers: [emptyPair()],
  query: [emptyPair()],
  body: {
    type: 'NONE',
    raw: '{\n  \n}',
    rawLanguage: 'json',
    urlencoded: [emptyPair()],
    formData: [emptyPair()],
  },
})

const clonePairs = (rows) =>
  (rows?.length ? rows : [emptyPair()]).map((row) => ({ ...emptyPair(), ...row }))

export const cloneRequest = (src = {}) => {
  const base = emptyRequest()
  return {
    ...base,
    ...src,
    headers: clonePairs(src.headers),
    query: clonePairs(src.query),
    body: {
      ...base.body,
      ...(src.body || {}),
      urlencoded: clonePairs(src.body?.urlencoded),
      formData: clonePairs(src.body?.formData),
    },
  }
}
