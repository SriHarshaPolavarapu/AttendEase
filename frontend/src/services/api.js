
const API_BASE_URL = 'http://localhost:8080/api'

const TOKEN_KEY = 'attendease_token'
const USER_KEY = 'attendease_user'

// Get saved token
export function getToken() {
  return localStorage.getItem(TOKEN_KEY)
}

// Get saved admin profile
export function getCurrentUser() {
  const user = localStorage.getItem(USER_KEY)
  return user ? JSON.parse(user) : null
}

// Save login session
export function saveSession(data) {
  localStorage.setItem(TOKEN_KEY, data.token)

  localStorage.setItem(
    USER_KEY,
    JSON.stringify({
      userId: data.userId,
      fullName: data.fullName,
      email: data.email,
      role: data.role
    })
  )
}

// Clear login session
export function logout() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

// Admin login
export async function login(email, password) {
  const response = await fetch(`${API_BASE_URL}/auth/login`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({ email, password })
  })

  const data = await response.json()

  if (!response.ok) {
    throw new Error(data.message || 'Invalid email or password')
  }

  saveSession(data)
  return data
}

// Common API request handler
async function apiRequest(endpoint, options = {}) {
  const token = getToken()

  const response = await fetch(`${API_BASE_URL}${endpoint}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(token && {
        Authorization: `Bearer ${token}`
      }),
      ...options.headers
    }
  })

  if (response.status === 401 || response.status === 403) {
    throw new Error(
      'Your session is invalid or expired. Please log in again.'
    )
  }

  if (!response.ok) {
    const message = await response.text()
    throw new Error(message || `API request failed: ${response.status}`)
  }

  if (response.status === 204) {
    return null
  }

  const text = await response.text()
  return text ? JSON.parse(text) : null
}

// Paysheets
export async function getPaysheets() {
  return apiRequest('/paysheets')
}

export async function getPaysheetItems(id) {
  return apiRequest(`/paysheets/${id}/items`)
}

// Workers
export async function getWorkers() {
  return apiRequest('/workers')
}

export async function createWorker(worker) {
  return apiRequest('/workers', {
    method: 'POST',
    body: JSON.stringify(worker)
  })
}

// Contractors
export async function getContractors() {
  return apiRequest('/contractors')
}

export async function createContractor(contractor) {
  return apiRequest('/contractors', {
    method: 'POST',
    body: JSON.stringify(contractor)
  })
}

// Attendance
export async function getAttendance() {
  return apiRequest('/attendance')
}

// Punch Records
export async function getPunches() {
  return apiRequest('/punches')
}

export async function createPunch(punch) {
  return apiRequest('/punches', {
    method: 'POST',
    body: JSON.stringify(punch)
  })
}

// Register another admin
export async function registerAdmin({
  fullName,
  email,
  password
}) {
  const token = getToken()

  const response = await fetch(`${API_BASE_URL}/auth/register`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(token && {
        Authorization: `Bearer ${token}`
      })
    },
    body: JSON.stringify({
      fullName,
      email,
      password
    })
  })

  const data = await response.text()

  if (!response.ok) {
    throw new Error(data || `Registration failed: ${response.status}`)
  }

  return data
}
