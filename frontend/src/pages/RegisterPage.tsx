import { useState } from 'react'
import type { FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { describeError } from '../ui/errorMessage'

export function RegisterPage() {
  const { token, register, loading } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [displayName, setDisplayName] = useState('')
  const [error, setError] = useState<string | null>(null)

  if (token) return <Navigate to="/" replace />

  async function onSubmit(e: FormEvent) {
    e.preventDefault()
    setError(null)
    try {
      await register(email, password, displayName || undefined)
      navigate('/')
    } catch (err) {
      setError(describeError(err, 'Could not create your account'))
    }
  }

  return (
    <div className="auth-shell">
      <form className="auth-card" onSubmit={onSubmit}>
        <h1>Create your account</h1>
        <p className="subtitle">Spin up a new PigeonFlag workspace in seconds.</p>
        {error && <div className="error-text">{error}</div>}
        <label>
          Email
          <input
            type="email" autoComplete="email" required
            value={email} onChange={e => setEmail(e.target.value)}
          />
        </label>
        <label>
          Display name <span className="hint">(optional)</span>
          <input
            type="text" autoComplete="name"
            value={displayName} onChange={e => setDisplayName(e.target.value)}
          />
        </label>
        <label>
          Password <span className="hint">(at least 8 characters)</span>
          <input
            type="password" autoComplete="new-password" minLength={8} required
            value={password} onChange={e => setPassword(e.target.value)}
          />
        </label>
        <div className="form-actions">
          <button type="submit" className="primary" disabled={loading}>
            {loading ? 'Creating...' : 'Create account'}
          </button>
        </div>
        <p className="switch">
          Already have an account? <Link to="/login">Sign in</Link>
        </p>
      </form>
    </div>
  )
}
