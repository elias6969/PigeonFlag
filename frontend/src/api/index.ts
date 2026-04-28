import { request } from './client'
import type {
  ApiKeyCreatedView,
  ApiKeyView,
  AuthResponse,
  EnvironmentView,
  EvaluateResponse,
  FeatureFlag,
  FlagRule,
  Project,
} from './types'

export const api = {
  auth: {
    register: (input: { email: string; password: string; displayName?: string }) =>
      request<AuthResponse>('/api/v1/auth/register', { body: input, token: null }),
    login: (input: { email: string; password: string }) =>
      request<AuthResponse>('/api/v1/auth/login', { body: input, token: null }),
  },

  projects: {
    list: () => request<Project[]>('/api/v1/admin/projects'),
    get: (projectId: number) => request<Project>(`/api/v1/admin/projects/${projectId}`),
    create: (input: { name: string; description?: string }) =>
      request<Project>('/api/v1/admin/projects', { body: input }),
    update: (projectId: number, input: { name?: string; description?: string }) =>
      request<Project>(`/api/v1/admin/projects/${projectId}`, { method: 'PATCH', body: input }),
    remove: (projectId: number) =>
      request<void>(`/api/v1/admin/projects/${projectId}`, { method: 'DELETE' }),
  },

  environments: {
    list: (projectId: number) =>
      request<EnvironmentView[]>(`/api/v1/admin/projects/${projectId}/environments`),
    create: (projectId: number, input: { name: string }) =>
      request<EnvironmentView>(`/api/v1/admin/projects/${projectId}/environments`, { body: input }),
    remove: (projectId: number, environmentId: number) =>
      request<void>(`/api/v1/admin/projects/${projectId}/environments/${environmentId}`,
        { method: 'DELETE' }),
  },

  apiKeys: {
    list: (projectId: number, environmentId: number) =>
      request<ApiKeyView[]>(`/api/v1/admin/projects/${projectId}/environments/${environmentId}/api-keys`),
    create: (projectId: number, environmentId: number, input: { name: string }) =>
      request<ApiKeyCreatedView>(
        `/api/v1/admin/projects/${projectId}/environments/${environmentId}/api-keys`,
        { body: input }),
    revoke: (projectId: number, environmentId: number, apiKeyId: number) =>
      request<void>(
        `/api/v1/admin/projects/${projectId}/environments/${environmentId}/api-keys/${apiKeyId}`,
        { method: 'DELETE' }),
  },

  flags: {
    list: (projectId: number, environmentId: number) =>
      request<FeatureFlag[]>(`/api/v1/admin/projects/${projectId}/environments/${environmentId}/flags`),
    create: (projectId: number, environmentId: number, input: {
      flagKey: string
      description?: string
      defaultEnabled: boolean
      rules: FlagRule[]
    }) => request<FeatureFlag>(
      `/api/v1/admin/projects/${projectId}/environments/${environmentId}/flags`,
      { body: input }),
    update: (projectId: number, environmentId: number, flagId: number, input: {
      description?: string
      defaultEnabled?: boolean
      rules?: FlagRule[]
      archived?: boolean
    }) => request<FeatureFlag>(
      `/api/v1/admin/projects/${projectId}/environments/${environmentId}/flags/${flagId}`,
      { method: 'PATCH', body: input }),
    remove: (projectId: number, environmentId: number, flagId: number) =>
      request<void>(
        `/api/v1/admin/projects/${projectId}/environments/${environmentId}/flags/${flagId}`,
        { method: 'DELETE' }),
  },

  evaluate: (apiKey: string, input: {
    flagKey: string
    userId?: string
    attributes?: Record<string, string>
  }) => request<EvaluateResponse>('/api/v1/evaluate', {
    body: input,
    token: null,
    headers: { 'X-API-Key': apiKey },
  }),
}

export type { ApiKeyCreatedView, ApiKeyView, AuthResponse, EnvironmentView, EvaluateResponse,
  FeatureFlag, FlagRule, Project }
