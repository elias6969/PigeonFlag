import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '../api'
import type { EnvironmentView, Project } from '../api'
import { Modal } from '../ui/Modal'
import { useToast } from '../ui/useToast'
import { describeError } from '../ui/errorMessage'

export function ProjectDetailPage() {
  const params = useParams<{ projectId: string }>()
  const projectId = Number(params.projectId)
  const [project, setProject] = useState<Project | null>(null)
  const [environments, setEnvironments] = useState<EnvironmentView[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [createOpen, setCreateOpen] = useState(false)
  const [name, setName] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const toast = useToast()

  useEffect(() => {
    let cancelled = false
    Promise.all([api.projects.get(projectId), api.environments.list(projectId)])
      .then(([p, envs]) => {
        if (cancelled) return
        setProject(p)
        setEnvironments(envs)
        setError(null)
      })
      .catch(err => {
        if (cancelled) return
        setError(describeError(err, 'Could not load project'))
      })
    return () => { cancelled = true }
  }, [projectId])

  async function onCreateEnv(e: FormEvent) {
    e.preventDefault()
    setSubmitting(true)
    try {
      const created = await api.environments.create(projectId, { name })
      setEnvironments(prev => prev ? [...prev, created] : [created])
      toast.push(`Environment "${created.name}" created`, 'success')
      setCreateOpen(false)
      setName('')
    } catch (err) {
      toast.push(describeError(err, 'Could not create environment'), 'error')
    } finally {
      setSubmitting(false)
    }
  }

  async function onDeleteEnv(env: EnvironmentView) {
    if (!confirm(`Delete environment "${env.name}"? Flags and keys inside will be removed.`)) return
    try {
      await api.environments.remove(projectId, env.id)
      setEnvironments(prev => prev?.filter(e => e.id !== env.id) ?? null)
      toast.push('Environment deleted', 'success')
    } catch (err) {
      toast.push(describeError(err, 'Could not delete environment'), 'error')
    }
  }

  return (
    <>
      <div className="page-header">
        <div>
          <div className="crumbs"><Link to="/">Projects</Link> / {project?.name ?? '...'}</div>
          <h1>{project?.name ?? 'Project'}</h1>
          {project?.description && <p className="muted">{project.description}</p>}
        </div>
        <button className="primary" onClick={() => setCreateOpen(true)}>New environment</button>
      </div>

      {error && <div className="error-text">{error}</div>}
      {!environments && !error && <p className="muted">Loading...</p>}

      {environments && environments.length === 0 && (
        <div className="empty">No environments yet. Create one to add flags.</div>
      )}

      {environments && environments.length > 0 && (
        <div className="grid grid-2">
          {environments.map(env => (
            <div key={env.id} className="card">
              <h3>{env.name}</h3>
              <p className="muted"><code>{env.slug}</code></p>
              <div className="form-actions">
                <button className="danger" onClick={() => onDeleteEnv(env)}>Delete</button>
                <Link
                  to={`/projects/${projectId}/environments/${env.id}`}
                  className="btn primary"
                >Open</Link>
              </div>
            </div>
          ))}
        </div>
      )}

      <Modal open={createOpen} title="New environment" onClose={() => setCreateOpen(false)}>
        <form onSubmit={onCreateEnv}>
          <label>
            Name
            <input
              required maxLength={120}
              value={name} onChange={e => setName(e.target.value)}
              autoFocus placeholder="e.g. preview"
            />
          </label>
          <div className="form-actions">
            <button type="button" onClick={() => setCreateOpen(false)}>Cancel</button>
            <button type="submit" className="primary" disabled={submitting}>
              {submitting ? 'Creating...' : 'Create'}
            </button>
          </div>
        </form>
      </Modal>
    </>
  )
}
