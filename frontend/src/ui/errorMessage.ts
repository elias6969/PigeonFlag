import { ApiError } from '../api/client'

export function describeError(err: unknown, fallback = 'Something went wrong'): string {
  if (err instanceof ApiError) {
    if (err.details && Object.keys(err.details).length > 0) {
      const first = Object.entries(err.details)[0]
      return `${err.message}: ${first[0]} ${first[1]}`
    }
    return err.message
  }
  if (err instanceof Error) return err.message
  return fallback
}
