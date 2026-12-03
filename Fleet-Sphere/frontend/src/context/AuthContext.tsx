import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { api } from '../lib/api'
import type { AuthResponse, User } from '../types'

interface AuthContextValue {
  user: User | null
  loading: boolean
  login: (email: string, password: string) => Promise<User>
  logout: () => void
  refresh: () => Promise<void>
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(() => {
    const raw = localStorage.getItem('fleetsphere_user')
    return raw ? (JSON.parse(raw) as User) : null
  })
  const [loading, setLoading] = useState(Boolean(localStorage.getItem('fleetsphere_token')))

  const refresh = async () => {
    if (!localStorage.getItem('fleetsphere_token')) {
      setUser(null)
      setLoading(false)
      return
    }
    try {
      const response = await api.get<User>('/api/auth/me')
      setUser(response.data)
      localStorage.setItem('fleetsphere_user', JSON.stringify(response.data))
    } catch {
      localStorage.removeItem('fleetsphere_token')
      localStorage.removeItem('fleetsphere_user')
      setUser(null)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void refresh()
  }, [])

  const login = async (email: string, password: string) => {
    const response = await api.post<AuthResponse>('/api/auth/login', { email, password })
    localStorage.setItem('fleetsphere_token', response.data.accessToken)
    localStorage.setItem('fleetsphere_user', JSON.stringify(response.data.user))
    setUser(response.data.user)
    return response.data.user
  }

  const logout = () => {
    localStorage.removeItem('fleetsphere_token')
    localStorage.removeItem('fleetsphere_user')
    setUser(null)
  }

  const value = useMemo(() => ({ user, loading, login, logout, refresh }), [user, loading])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth must be used inside AuthProvider')
  return context
}
