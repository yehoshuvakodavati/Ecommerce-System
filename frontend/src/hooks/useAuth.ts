import { useState, useEffect, useCallback } from 'react'
import { authService } from '../services/authService'
import type { User } from '../types/auth'

export function useAuth() {
  const [user, setUser] = useState<User | null>(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    const loadUser = async () => {
      if (authService.isAuthenticated()) {
        try {
          const profile = await authService.getProfile()
          setUser(profile)
        } catch (error) {
          console.error('Failed to load user:', error)
          await authService.logout()
        }
      }
      setLoading(false)
    }

    loadUser()
  }, [])

  const logout = useCallback(async () => {
    await authService.logout()
    setUser(null)
    window.location.href = '/login'
  }, [])

  return { user, loading, logout, isAuthenticated: !!user }
}
