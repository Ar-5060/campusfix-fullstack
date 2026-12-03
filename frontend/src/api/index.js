import client from './client'

/** Removes empty values so the URL stays clean: { q: '', status: [] } -> {} */
function clean(params = {}) {
  return Object.fromEntries(
    Object.entries(params).filter(([, v]) => v !== '' && v != null && !(Array.isArray(v) && v.length === 0)),
  )
}

export const complaintsApi = {
  list: (params) => client.get('/complaints', { params: clean(params), paramsSerializer: { indexes: null } }),
  get: (id) => client.get(`/complaints/${id}`),
  create: (body) => client.post('/complaints', body),
  update: (id, body) => client.put(`/complaints/${id}`, body),
  assign: (id, body) => client.patch(`/complaints/${id}/assign`, body),
  changeStatus: (id, body) => client.patch(`/complaints/${id}/status`, body),
  history: (id) => client.get(`/complaints/${id}/history`),
}

export const dashboardApi = {
  summary: () => client.get('/dashboard/summary'),
}

export const usersApi = {
  list: (params) => client.get('/users', { params: clean(params) }),
  create: (body) => client.post('/users', body),
  update: (id, body) => client.put(`/users/${id}`, body),
  deactivate: (id) => client.delete(`/users/${id}`),
}

export const departmentsApi = {
  list: () => client.get('/departments'),
  create: (body) => client.post('/departments', body),
  update: (id, body) => client.put(`/departments/${id}`, body),
  remove: (id) => client.delete(`/departments/${id}`),
}

export const categoriesApi = {
  list: (params) => client.get('/categories', { params: clean(params) }),
  create: (body) => client.post('/categories', body),
  update: (id, body) => client.put(`/categories/${id}`, body),
  deactivate: (id) => client.delete(`/categories/${id}`),
}
