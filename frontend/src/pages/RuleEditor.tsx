import type { FlagRule } from '../api'

interface RuleEditorProps {
  rules: FlagRule[]
  onChange: (rules: FlagRule[]) => void
}

export function RuleEditor({ rules, onChange }: RuleEditorProps) {
  function update(index: number, next: FlagRule) {
    onChange(rules.map((r, i) => (i === index ? next : r)))
  }

  function remove(index: number) {
    onChange(rules.filter((_, i) => i !== index))
  }

  function add(type: FlagRule['type']) {
    let next: FlagRule
    switch (type) {
      case 'user_list':
        next = { type, userIds: [], enabled: true }
        break
      case 'attribute':
        next = { type, attribute: '', equals: '', enabled: true }
        break
      case 'percentage':
        next = { type, percentage: 50 }
        break
    }
    onChange([...rules, next])
  }

  return (
    <div>
      <p className="muted">
        Rules run in order. The first match wins; if none match, the flag falls
        back to its default value.
      </p>

      {rules.map((rule, index) => (
        <div key={index} className="rule-row">
          <span className="badge">{index + 1}</span>
          {rule.type === 'user_list' && (
            <>
              <span>If user is in</span>
              <input
                placeholder="alice, bob, u-123"
                value={rule.userIds.join(', ')}
                onChange={e => update(index, {
                  ...rule,
                  userIds: e.target.value.split(',').map(s => s.trim()).filter(Boolean),
                })}
              />
              <span>serve</span>
              <select
                value={rule.enabled ? 'on' : 'off'}
                onChange={e => update(index, { ...rule, enabled: e.target.value === 'on' })}
              >
                <option value="on">enabled</option>
                <option value="off">disabled</option>
              </select>
            </>
          )}
          {rule.type === 'attribute' && (
            <>
              <span>If</span>
              <input
                placeholder="plan"
                value={rule.attribute}
                onChange={e => update(index, { ...rule, attribute: e.target.value })}
              />
              <span>equals</span>
              <input
                placeholder="pro"
                value={rule.equals}
                onChange={e => update(index, { ...rule, equals: e.target.value })}
              />
              <span>serve</span>
              <select
                value={rule.enabled ? 'on' : 'off'}
                onChange={e => update(index, { ...rule, enabled: e.target.value === 'on' })}
              >
                <option value="on">enabled</option>
                <option value="off">disabled</option>
              </select>
            </>
          )}
          {rule.type === 'percentage' && (
            <>
              <span>Roll out to</span>
              <input
                type="number" min={0} max={100}
                value={rule.percentage}
                onChange={e => update(index, {
                  ...rule,
                  percentage: Math.max(0, Math.min(100, Number(e.target.value) || 0)),
                })}
                style={{ flex: '0 0 90px' }}
              />
              <span>% of users</span>
            </>
          )}
          <button type="button" className="ghost danger" onClick={() => remove(index)}>Remove</button>
        </div>
      ))}

      <div className="form-actions" style={{ justifyContent: 'flex-start' }}>
        <button type="button" onClick={() => add('user_list')}>+ User list</button>
        <button type="button" onClick={() => add('attribute')}>+ Attribute match</button>
        <button type="button" onClick={() => add('percentage')}>+ Percentage rollout</button>
      </div>
    </div>
  )
}
