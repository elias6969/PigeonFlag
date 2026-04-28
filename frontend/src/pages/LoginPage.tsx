import { useState } from 'react'
import type { FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { describeError } from '../ui/errorMessage'

export function LoginPage() {
  const { token, login, loading } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)

  if (token) return <Navigate to="/" replace />

  async function onSubmit(e: FormEvent) {
    e.preventDefault()
    setError(null)
    try {
      await login(email, password)
      navigate('/')
    } catch (err) {
      setError(describeError(err, 'Could not sign in'))
    }
  }

  return (
    <div className="auth-shell">
      <form className="auth-card" onSubmit={onSubmit}>
        <h1>Welcome back</h1>
        <p className="subtitle">Sign in to manage your feature flags.</p>
        {error && <div className="error-text">{error}</div>}
        <label>
          Email
          <input
            type="email" autoComplete="email" required
            value={email} onChange={e => setEmail(e.target.value)}
          />
        </label>
        <label>
          Password
          <input
            type="password" autoComplete="current-password" required
            value={password} onChange={e => setPassword(e.target.value)}
          />
        </label>
        <div className="form-actions">
          <button type="submit" className="primary" disabled={loading}>
            {loading ? 'Signing in...' : 'Sign in'}
          </button>
        </div>
        <p className="switch">
          New here? <Link to="/register">Create an account</Link>
        </p>
      </form>
    </div>
  )
}
