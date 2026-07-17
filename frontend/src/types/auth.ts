export interface User {
  id: number
  first_name: string
  last_name: string
  username: string
  email: string
  phone: string
  role: 'CUSTOMER' | 'SELLER' | 'ADMIN'
  is_verified: boolean
  is_active: boolean
  created_at: string
  last_login_at: string | null
}

export interface LoginCredentials {
  email: string
  password: string
  rememberMe?: boolean
}

export interface SignupData {
  firstName: string
  lastName: string
  username: string
  email: string
  phone: string
  password: string
  confirmPassword: string
  role: 'CUSTOMER' | 'SELLER' | 'ADMIN'
  agreedToTerms: boolean
}

export interface TokenResponse {
  access_token: string
  refresh_token: string
  token_type: string
  expires_in: number
  refresh_expires_in: number
  remember_me: boolean
  user: User
  issued_at: string
}

export interface ApiResponse<T> {
  success: boolean
  message: string | null
  data: T
  errors: string[] | null
  timestamp: string
  path: string | null
}
