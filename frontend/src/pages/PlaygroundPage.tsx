import { useState } from 'react'
import type { FormEvent } from 'react'
import { api } from '../api'
import type { EvaluateResponse } from '../api'
import { describeError } from '../ui/errorMessage'

export function PlaygroundPage() {
  const [apiKey, setApiKey] = useState('')
  const [flagKey, setFlagKey] = useState('')
  const [userId, setUserId] = useState('')
  const [attributes, setAttributes] = useState('')
  const [result, setResult] = useState<EvaluateResponse | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  async function onSubmit(e: FormEvent) {
    e.preventDefault()
    setSubmitting(true)
    setResult(null)
    setError(null)
    try {
      const parsed = parseAttributes(attributes)
      const response = await api.evaluate(apiKey, {
        flagKey,
        userId: userId || undefined,
        attributes: parsed,
      })
      setResult(response)
    } catch (err) {
      setError(describeError(err, 'Could not evaluate'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <>
      <div className="page-header">
        <div>
          <h1>Evaluate playground</h1>
          <p className="muted">
            Mirror what your application would do: paste an API key, give a
            user id, and see what the evaluation engine returns.
          </p>
        </div>
      </div>

      <div className="grid" style={{ gridTemplateColumns: '1fr 1fr', gap: 24 }}>
        <form className="card" onSubmit={onSubmit}>
          <label>
            API key <span className="hint">(from an environment in the dashboard)</span>
            <input
              required value={apiKey}
              onChange={e => setApiKey(e.target.value)}
              placeholder="pgnf_..."
            />
          </label>
          <label>
            Flag key
            <input
              required value={flagKey}
              onChange={e => setFlagKey(e.target.value)}
              placeholder="checkout-v2"
            />
          </label>
          <label>
            User id <span className="hint">(optional, used by user list / percentage rules)</span>
            <input
              value={userId}
              onChange={e => setUserId(e.target.value)}
              placeholder="alice"
            />
          </label>
          <label>
            Attributes <span className="hint">(one per line, key=value)</span>
            <textarea
              rows={4}
              value={attributes}
              onChange={e => setAttributes(e.target.value)}
              placeholder={'plan=pro\ncountry=DE'}
            />
          </label>
          <div className="form-actions">
            <button type="submit" className="primary" disabled={submitting}>
              {submitting ? 'Evaluating...' : 'Evaluate flag'}
            </button>
          </div>
          {error && <div className="error-text" style={{ marginTop: 12 }}>{error}</div>}
        </form>

        <div className="card">
          <h3>Result</h3>
          {!result && !error && <p className="muted">Submit the form to see the result.</p>}
          {result && (
            <>
              <div className="playground-result">
                <span className={`badge ${result.enabled ? 'on' : 'off'}`}>
                  {result.enabled ? 'enabled' : 'disabled'}
                </span>
                <span className="muted">because</span>
                <code>{humanReason(result.reason)}</code>
              </div>
              <h3 style={{ marginTop: 16 }}>Raw response</h3>
              <pre>{JSON.stringify(result, null, 2)}</pre>
            </>
          )}
        </div>
      </div>
    </>
  )
}

function parseAttributes(input: string): Record<string, string> {
  const out: Record<string, string> = {}
  for (const line of input.split('\n')) {
    const trimmed = line.trim()
    if (!trimmed) continue
    const eq = trimmed.indexOf('=')
    if (eq === -1) continue
    out[trimmed.slice(0, eq).trim()] = trimmed.slice(eq + 1).trim()
  }
  return out
}

function humanReason(reason: EvaluateResponse['reason']): string {
  switch (reason) {
    case 'FLAG_NOT_FOUND': return 'flag not found'
    case 'FLAG_ARCHIVED': return 'flag archived'
    case 'DEFAULT': return 'default'
    case 'USER_LIST_MATCH': return 'user list match'
    case 'ATTRIBUTE_MATCH': return 'attribute match'
    case 'PERCENTAGE_ROLLOUT': return 'percentage rollout'
  }
}
