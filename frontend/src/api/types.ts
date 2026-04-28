export interface AuthUser {
  id: number
  email: string
  displayName: string | null
}

export interface AuthResponse {
  token: string
  expiresInSeconds: number
  user: AuthUser
}

export interface Project {
  id: number
  name: string
  slug: string
  description: string | null
  createdAt: string
  updatedAt: string
}

export interface EnvironmentView {
  id: number
  projectId: number
  name: string
  slug: string
  createdAt: string
}

export interface ApiKeyView {
  id: number
  name: string
  prefix: string
  last4: string
  createdAt: string
  lastUsedAt: string | null
  revokedAt: string | null
}

export interface ApiKeyCreatedView {
  key: ApiKeyView
  token: string
}

export type FlagRule =
  | { type: 'user_list'; userIds: string[]; enabled: boolean }
  | { type: 'attribute'; attribute: string; equals: string; enabled: boolean }
  | { type: 'percentage'; percentage: number }

export interface FeatureFlag {
  id: number
  flagKey: string
  description: string | null
  defaultEnabled: boolean
  rules: FlagRule[]
  archived: boolean
  createdAt: string
  updatedAt: string
}

export interface EvaluateResponse {
  flagKey: string
  enabled: boolean
  reason:
    | 'FLAG_NOT_FOUND'
    | 'FLAG_ARCHIVED'
    | 'DEFAULT'
    | 'USER_LIST_MATCH'
    | 'ATTRIBUTE_MATCH'
    | 'PERCENTAGE_ROLLOUT'
}
