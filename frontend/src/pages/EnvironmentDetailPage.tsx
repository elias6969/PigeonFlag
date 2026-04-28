import { useEffect, useMemo, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '../api'
import type { ApiKeyView, EnvironmentView, FeatureFlag, FlagRule, Project } from '../api'
import { Modal } from '../ui/Modal'
import { useToast } from '../ui/useToast'
import { describeError } from '../ui/errorMessage'
import { RuleEditor } from './RuleEditor'

type Tab = 'flags' | 'keys'

export function EnvironmentDetailPage() {
  const params = useParams<{ projectId: string; environmentId: string }>()
  const projectId = Number(params.projectId)
  const environmentId = Number(params.environmentId)
  const toast = useToast()

  const [tab, setTab] = useState<Tab>('flags')
  const [project, setProject] = useState<Project | null>(null)
  const [environment, setEnvironment] = useState<EnvironmentView | null>(null)
  const [flags, setFlags] = useState<FeatureFlag[] | null>(null)
  const [keys, setKeys] = useState<ApiKeyView[] | null>(null)
  const [error, setError] = useState<string | null>(null)

  // dialogs
  const [editingFlag, setEditingFlag] = useState<FeatureFlag | 'new' | null>(null)
  const [keyDialog, setKeyDialog] = useState(false)
  const [createdKey, setCreatedKey] = useState<{ name: string; token: string } | null>(null)

  useEffect(() => {
    let cancelled = false
    Promise.all([
      api.projects.get(projectId),
      api.environments.list(projectId),
      api.flags.list(projectId, environmentId),
      api.apiKeys.list(projectId, environmentId),
    ])
      .then(([proj, envs, fl, ks]) => {
        if (cancelled) return
        setProject(proj)
        setEnvironment(envs.find(e => e.id === environmentId) ?? null)
        setFlags(fl)
        setKeys(ks)
        setError(null)
      })
      .catch(err => {
        if (cancelled) return
        setError(describeError(err, 'Could not load environment'))
      })
    return () => { cancelled = true }
  }, [projectId, environmentId])

  return (
    <>
      <div className="page-header">
        <div>
          <div className="crumbs">
            <Link to="/">Projects</Link> /{' '}
            <Link to={`/projects/${projectId}`}>{project?.name ?? '...'}</Link> /{' '}
            {environment?.name ?? '...'}
          </div>
          <h1>{environment?.name ?? 'Environment'}</h1>
          {environment && <p className="muted">Slug <code>{environment.slug}</code></p>}
        </div>
      </div>

      {error && <div className="error-text">{error}</div>}

      <div className="tabs">
        <button className={tab === 'flags' ? 'active' : ''} onClick={() => setTab('flags')}>
          Feature flags{flags ? ` (${flags.length})` : ''}
        </button>
        <button className={tab === 'keys' ? 'active' : ''} onClick={() => setTab('keys')}>
          API keys{keys ? ` (${keys.length})` : ''}
        </button>
      </div>

      {tab === 'flags' && (
        <FlagsTab
          flags={flags}
          projectId={projectId}
          environmentId={environmentId}
          onEdit={f => setEditingFlag(f)}
          onCreate={() => setEditingFlag('new')}
          onChanged={updated => setFlags(updated)}
        />
      )}

      {tab === 'keys' && (
        <KeysTab
          keys={keys}
          projectId={projectId}
          environmentId={environmentId}
          onCreate={() => setKeyDialog(true)}
          onChanged={updated => setKeys(updated)}
        />
      )}

      {editingFlag !== null && (
        <FlagDialog
          flag={editingFlag === 'new' ? null : editingFlag}
          projectId={projectId}
          environmentId={environmentId}
          onClose={() => setEditingFlag(null)}
          onSaved={(saved, created) => {
            setEditingFlag(null)
            setFlags(prev => {
              if (!prev) return prev
              if (created) return [saved, ...prev]
              return prev.map(f => f.id === saved.id ? saved : f)
            })
            toast.push(created ? 'Flag created' : 'Flag updated', 'success')
          }}
        />
      )}

      {keyDialog && (
        <CreateKeyDialog
          projectId={projectId}
          environmentId={environmentId}
          onClose={() => setKeyDialog(false)}
          onCreated={(view, token) => {
            setKeys(prev => prev ? [view, ...prev] : [view])
            setCreatedKey({ name: view.name, token })
            setKeyDialog(false)
          }}
        />
      )}

      {createdKey && (
        <NewKeyBanner
          name={createdKey.name}
          token={createdKey.token}
          onDismiss={() => setCreatedKey(null)}
        />
      )}
    </>
  )
}

function FlagsTab({
  flags, projectId, environmentId, onEdit, onCreate, onChanged,
}: {
  flags: FeatureFlag[] | null
  projectId: number
  environmentId: number
  onEdit: (f: FeatureFlag) => void
  onCreate: () => void
  onChanged: (updated: FeatureFlag[]) => void
}) {
  const toast = useToast()

  async function toggleDefault(flag: FeatureFlag) {
    try {
      const updated = await api.flags.update(projectId, environmentId, flag.id, {
        defaultEnabled: !flag.defaultEnabled,
      })
      onChanged((flags ?? []).map(f => f.id === updated.id ? updated : f))
    } catch (err) {
      toast.push(describeError(err), 'error')
    }
  }

  async function archive(flag: FeatureFlag) {
    try {
      const updated = await api.flags.update(projectId, environmentId, flag.id, {
        archived: !flag.archived,
      })
      onChanged((flags ?? []).map(f => f.id === updated.id ? updated : f))
    } catch (err) {
      toast.push(describeError(err), 'error')
    }
  }

  async function remove(flag: FeatureFlag) {
    if (!confirm(`Delete flag "${flag.flagKey}"?`)) return
    try {
      await api.flags.remove(projectId, environmentId, flag.id)
      onChanged((flags ?? []).filter(f => f.id !== flag.id))
      toast.push('Flag deleted', 'success')
    } catch (err) {
      toast.push(describeError(err), 'error')
    }
  }

  return (
    <>
      <div className="toolbar">
        <p className="muted">Flags evaluated in this environment.</p>
        <button className="primary" onClick={onCreate}>New flag</button>
      </div>

      {!flags && <p className="muted">Loading...</p>}
      {flags && flags.length === 0 && (
        <div className="empty">
          <p>No flags yet. Create one to start gating features.</p>
        </div>
      )}
      {flags && flags.length > 0 && (
        <div className="list">
          {flags.map(f => (
            <div key={f.id} className="list-item">
              <div className="meta">
                <span className="name"><code>{f.flagKey}</code></span>
                <span className="sub">
                  {f.archived
                    ? <span className="badge warn">archived</span>
                    : <span className={`badge ${f.defaultEnabled ? 'on' : 'off'}`}>
                        default: {f.defaultEnabled ? 'on' : 'off'}
                      </span>}
                  {' '}
                  <span className="badge">{f.rules.length} rule{f.rules.length === 1 ? '' : 's'}</span>
                  {f.description && <> - {f.description}</>}
                </span>
              </div>
              <div className="actions">
                <button onClick={() => toggleDefault(f)} disabled={f.archived}>
                  {f.defaultEnabled ? 'Disable default' : 'Enable default'}
                </button>
                <button onClick={() => onEdit(f)}>Edit</button>
                <button onClick={() => archive(f)}>{f.archived ? 'Unarchive' : 'Archive'}</button>
                <button className="danger" onClick={() => remove(f)}>Delete</button>
              </div>
            </div>
          ))}
        </div>
      )}
    </>
  )
}

function KeysTab({
  keys, projectId, environmentId, onCreate, onChanged,
}: {
  keys: ApiKeyView[] | null
  projectId: number
  environmentId: number
  onCreate: () => void
  onChanged: (updated: ApiKeyView[]) => void
}) {
  const toast = useToast()

  async function revoke(key: ApiKeyView) {
    if (!confirm(`Revoke key "${key.name}"? Apps using it will start receiving 401.`)) return
    try {
      await api.apiKeys.revoke(projectId, environmentId, key.id)
      const fresh = await api.apiKeys.list(projectId, environmentId)
      onChanged(fresh)
      toast.push('Key revoked', 'success')
    } catch (err) {
      toast.push(describeError(err), 'error')
    }
  }

  return (
    <>
      <div className="toolbar">
        <p className="muted">
          API keys authenticate evaluation calls. We store only a hash; the
          token below is shown once at creation.
        </p>
        <button className="primary" onClick={onCreate}>Create key</button>
      </div>

      {!keys && <p className="muted">Loading...</p>}
      {keys && keys.length === 0 && (
        <div className="empty">No API keys yet. Create one to call the evaluate API.</div>
      )}
      {keys && keys.length > 0 && (
        <div className="list">
          {keys.map(k => (
            <div key={k.id} className="list-item">
              <div className="meta">
                <span className="name">{k.name}</span>
                <span className="sub">
                  <code>{k.prefix}***{k.last4}</code>{' '}
                  {k.revokedAt
                    ? <span className="badge off">revoked</span>
                    : <span className="badge on">active</span>}
                  {' '}
                  {k.lastUsedAt ? `last used ${new Date(k.lastUsedAt).toLocaleString()}` : 'never used'}
                </span>
              </div>
              <div className="actions">
                {!k.revokedAt && <button className="danger" onClick={() => revoke(k)}>Revoke</button>}
              </div>
            </div>
          ))}
        </div>
      )}
    </>
  )
}

function FlagDialog({
  flag, projectId, environmentId, onClose, onSaved,
}: {
  flag: FeatureFlag | null
  projectId: number
  environmentId: number
  onClose: () => void
  onSaved: (saved: FeatureFlag, created: boolean) => void
}) {
  const isNew = flag === null
  const [flagKey, setFlagKey] = useState(flag?.flagKey ?? '')
  const [description, setDescription] = useState(flag?.description ?? '')
  const [defaultEnabled, setDefaultEnabled] = useState(flag?.defaultEnabled ?? false)
  const [rules, setRules] = useState<FlagRule[]>(flag?.rules ?? [])
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const title = useMemo(() => isNew ? 'New flag' : `Edit ${flag?.flagKey}`, [isNew, flag])

  async function onSubmit(e: FormEvent) {
    e.preventDefault()
    setSubmitting(true)
    setError(null)
    try {
      let saved: FeatureFlag
      if (isNew) {
        saved = await api.flags.create(projectId, environmentId, {
          flagKey,
          description: description || undefined,
          defaultEnabled,
          rules,
        })
      } else {
        saved = await api.flags.update(projectId, environmentId, flag!.id, {
          description: description || undefined,
          defaultEnabled,
          rules,
        })
      }
      onSaved(saved, isNew)
    } catch (err) {
      setError(describeError(err, 'Could not save flag'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <Modal open title={title} onClose={onClose}>
      <form onSubmit={onSubmit}>
        {error && <div className="error-text">{error}</div>}
        <label>
          Flag key <span className="hint">(lowercase letters, digits, . _ -)</span>
          <input
            required pattern="^[a-z0-9][a-z0-9._-]*$" maxLength={120}
            value={flagKey}
            disabled={!isNew}
            onChange={e => setFlagKey(e.target.value)}
            placeholder="checkout-v2"
          />
        </label>
        <label>
          Description <span className="hint">(optional)</span>
          <input
            maxLength={500}
            value={description}
            onChange={e => setDescription(e.target.value)}
          />
        </label>
        <label className="row">
          <input
            type="checkbox"
            checked={defaultEnabled}
            onChange={e => setDefaultEnabled(e.target.checked)}
            style={{ width: 'auto' }}
          />
          Default to enabled when no rule matches
        </label>
        <h3 style={{ marginTop: 16 }}>Targeting rules</h3>
        <RuleEditor rules={rules} onChange={setRules} />
        <div className="form-actions">
          <button type="button" onClick={onClose}>Cancel</button>
          <button type="submit" className="primary" disabled={submitting}>
            {submitting ? 'Saving...' : isNew ? 'Create' : 'Save changes'}
          </button>
        </div>
      </form>
    </Modal>
  )
}

function CreateKeyDialog({
  projectId, environmentId, onClose, onCreated,
}: {
  projectId: number
  environmentId: number
  onClose: () => void
  onCreated: (view: ApiKeyView, token: string) => void
}) {
  const [name, setName] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)

  async function onSubmit(e: FormEvent) {
    e.preventDefault()
    setSubmitting(true)
    setError(null)
    try {
      const created = await api.apiKeys.create(projectId, environmentId, { name })
      onCreated(created.key, created.token)
    } catch (err) {
      setError(describeError(err, 'Could not create key'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <Modal open title="Create API key" onClose={onClose}>
      <form onSubmit={onSubmit}>
        {error && <div className="error-text">{error}</div>}
        <label>
          Key name
          <input
            required maxLength={120} autoFocus
            placeholder="server, mobile, ci"
            value={name} onChange={e => setName(e.target.value)}
          />
        </label>
        <div className="form-actions">
          <button type="button" onClick={onClose}>Cancel</button>
          <button type="submit" className="primary" disabled={submitting}>
            {submitting ? 'Creating...' : 'Create'}
          </button>
        </div>
      </form>
    </Modal>
  )
}

function NewKeyBanner({ name, token, onDismiss }: { name: string; token: string; onDismiss: () => void }) {
  const toast = useToast()
  return (
    <div className="token-banner">
      <strong>Save this API token now.</strong> It will not be shown again.
      <code>{token}</code>
      <div className="form-actions">
        <button onClick={() => {
          navigator.clipboard.writeText(token).then(() => toast.push('Copied to clipboard', 'success'))
        }}>Copy</button>
        <button className="primary" onClick={onDismiss}>I have saved key "{name}"</button>
      </div>
    </div>
  )
}
