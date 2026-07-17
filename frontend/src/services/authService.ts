import axios, { AxiosError } from 'axios'
import type { ApiResponse, LoginCredentials, SignupData, TokenResponse, User } from '../types/auth'

const API_BASE_URL = import.meta.env.VITE_API_URL || '/api'

const api = axios.create({
  baseURL: `${API_BASE_URL}/auth`,
  headers: {
    'Content-Type': 'application/json',
  },
})

// Request interceptor to attach access token
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('accessToken')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// Response interceptor for token refresh
api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError<ApiResponse<unknown>>) => {
    const originalRequest = error.config

    if (error.response?.status === 401 && originalRequest) {
      const refreshToken = localStorage.getItem('refreshToken')
      if (refreshToken) {
        try {
          const response = await axios.post<ApiResponse<TokenResponse>>(
            `${API_BASE_URL}/auth/refresh-token`,
            { refreshToken }
          )
          const { access_token, refresh_token } = response.data.data
          localStorage.setItem('accessToken', access_token)
          localStorage.setItem('refreshToken', refresh_token)
          originalRequest.headers.Authorization = `Bearer ${access_token}`
          return api(originalRequest)
        } catch (refreshError) {
          localStorage.removeItem('accessToken')
          localStorage.removeItem('refreshToken')
          window.location.href = '/login'
          return Promise.reject(refreshError)
        }
      }
    }

    return Promise.reject(error)
  }
)

export const authService = {
  async login(credentials: LoginCredentials): Promise<TokenResponse> {
    const response = await api.post<ApiResponse<TokenResponse>>('/login', credentials)
    if (!response.data.success) {
      throw new Error(response.data.message || 'Login failed')
    }
    return response.data.data
  },

  async signup(data: SignupData): Promise<TokenResponse> {
    const response = await api.post<ApiResponse<TokenResponse>>('/signup', {
      firstName: data.firstName,
      lastName: data.lastName,
      username: data.username,
      email: data.email,
      phone: data.phone,
      password: data.password,
      confirmPassword: data.confirmPassword,
      role: data.role,
      agreedToTerms: data.agreedToTerms,
    })
    if (!response.data.success) {
      throw new Error(response.data.message || 'Signup failed')
    }
    return response.data.data
  },

  async logout(): Promise<void> {
    const refreshToken = localStorage.getItem('refreshToken')
    if (refreshToken) {
      await api.post('/logout', {}, {
        headers: { 'X-Refresh-Token': refreshToken },
      })
    }
    localStorage.removeItem('accessToken')
    localStorage.removeItem('refreshToken')
  },

  async getProfile(): Promise<User> {
    const response = await api.get<ApiResponse<User>>('/profile')
    if (!response.data.success) {
      throw new Error(response.data.message || 'Failed to fetch profile')
    }
    return response.data.data
  },

  async forgotPassword(email: string): Promise<void> {
    await api.post('/forgot-password', { email })
  },

  async resetPassword(token: string, password: string, confirmPassword: string): Promise<void> {
    await api.post('/reset-password', { token, password, confirmPassword })
  },

  storeTokens(accessToken: string, refreshToken: string): void {
    localStorage.setItem('accessToken', accessToken)
    localStorage.setItem('refreshToken', refreshToken)
  },

  getAccessToken(): string | null {
    return localStorage.getItem('accessToken')
  },

  isAuthenticated(): boolean {
    return !!this.getAccessToken()
  },
}
