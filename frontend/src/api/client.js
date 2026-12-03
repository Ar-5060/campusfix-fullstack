import axios from 'axios'

export const USER_STORAGE_KEY = 'campusfix.user'

const client = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1',
  headers: { 'Content-Type': 'application/json' },
  timeout: 60000, // free-tier backend may need time to wake up
})

// Send the acting user on every request (demo identity, see docs/02-srs.md)
client.interceptors.request.use((config) => {
  const user = JSON.parse(localStorage.getItem(USER_STORAGE_KEY) || 'null')
  if (user) config.headers['X-User-Id'] = user.id
  return config
})

// Turn every error into ONE shape: { status, code, message, fieldErrors }
client.interceptors.response.use(
  (res) => res.data,
  (err) => {
    const api = err.response?.data
    return Promise.reject({
      status: err.response?.status ?? 0,
      code: api?.code ?? 'NETWORK_ERROR',
      message: api?.message ?? 'Cannot reach the server. Is the backend running?',
      fieldErrors: api?.fieldErrors ?? [],
    })
  },
)

export default client
