import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api'
import type { Project } from '../api'
import { Modal } from '../ui/Modal'
import { useToast } from '../ui/useToast'
import { describeError } from '../ui/errorMessage'

export function ProjectsPage() {
  const [projects, setProjects] = useState<Project[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [createOpen, setCreateOpen] = useState(false)
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const toast = useToast()

  useEffect(() => {
    api.projects.list()
      .then(setProjects)
      .catch(err => setError(describeError(err, 'Could not load projects')))
  }, [])

  async function onCreate(e: FormEvent) {
    e.preventDefault()
    setSubmitting(true)
    try {
      const project = await api.projects.create({
        name,
        description: description || undefined,
      })
      setProjects(prev => prev ? [project, ...prev] : [project])
      toast.push(`Project "${project.name}" created`, 'success')
      setCreateOpen(false)
      setName('')
      setDescription('')
    } catch (err) {
      toast.push(describeError(err, 'Could not create project'), 'error')
    } finally {
      setSubmitting(false)
    }
  }

  async function onDelete(project: Project) {
    if (!confirm(`Delete project "${project.name}"? This removes its environments and flags.`)) {
      return
    }
    try {
      await api.projects.remove(project.id)
      setProjects(prev => prev?.filter(p => p.id !== project.id) ?? null)
      toast.push('Project deleted', 'success')
    } catch (err) {
      toast.push(describeError(err, 'Could not delete project'), 'error')
    }
  }

  return (
    <>
      <div className="page-header">
        <div>
          <h1>Projects</h1>
          <p className="muted">A project bundles your flags across environments.</p>
        </div>
        <button className="primary" onClick={() => setCreateOpen(true)}>New project</button>
      </div>

      {error && <div className="error-text">{error}</div>}
      {!projects && !error && <p className="muted">Loading...</p>}

      {projects && projects.length === 0 && (
        <div className="empty">
          <p>No projects yet.</p>
          <p>Create one to start defining feature flags.</p>
        </div>
      )}

      {projects && projects.length > 0 && (
        <div className="list">
          {projects.map(p => (
            <div key={p.id} className="list-item">
              <div className="meta">
                <span className="name">
                  <Link to={`/projects/${p.id}`}>{p.name}</Link>
                </span>
                <span className="sub">
                  <code>{p.slug}</code>
                  {p.description ? ` - ${p.description}` : ''}
                </span>
              </div>
              <div className="actions">
                <Link to={`/projects/${p.id}`} className="btn">Open</Link>
                <button className="danger" onClick={() => onDelete(p)}>Delete</button>
              </div>
            </div>
          ))}
        </div>
      )}

      <Modal open={createOpen} title="Create project" onClose={() => setCreateOpen(false)}>
        <form onSubmit={onCreate}>
          <label>
            Name
            <input
              required maxLength={120}
              value={name} onChange={e => setName(e.target.value)}
              autoFocus
            />
          </label>
          <label>
            Description <span className="hint">(optional)</span>
            <textarea
              rows={3} maxLength={500}
              value={description} onChange={e => setDescription(e.target.value)}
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
