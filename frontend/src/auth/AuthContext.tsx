import { useCallback, useEffect, useMemo, useState } from 'react'
import type { ReactNode } from 'react'
import { api } from '../api'
import { getStoredToken, setStoredToken } from '../api/client'
import type { AuthUser } from '../api/types'
import { AuthContext } from './authContextValue'
import type { AuthState } from './authContextValue'

const USER_STORAGE_KEY = 'pigeonflag.user'

function readStoredUser(): AuthUser | null {
  const raw = localStorage.getItem(USER_STORAGE_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw) as AuthUser
  } catch {
    return null
  }
}

function writeStoredUser(user: AuthUser | null): void {
  if (user) {
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(user))
  } else {
    localStorage.removeItem(USER_STORAGE_KEY)
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState<string | null>(getStoredToken())
  const [user, setUser] = useState<AuthUser | null>(readStoredUser())
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    setStoredToken(token)
  }, [token])

  useEffect(() => {
    writeStoredUser(user)
  }, [user])

  const login = useCallback(async (email: string, password: string) => {
    setLoading(true)
    try {
      const response = await api.auth.login({ email, password })
      setToken(response.token)
      setUser(response.user)
    } finally {
      setLoading(false)
    }
  }, [])

  const register = useCallback(async (email: string, password: string, displayName?: string) => {
    setLoading(true)
    try {
      const response = await api.auth.register({ email, password, displayName })
      setToken(response.token)
      setUser(response.user)
    } finally {
      setLoading(false)
    }
  }, [])

  const logout = useCallback(() => {
    setToken(null)
    setUser(null)
  }, [])

  const value = useMemo<AuthState>(
    () => ({ user, token, loading, login, register, logout }),
    [user, token, loading, login, register, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
