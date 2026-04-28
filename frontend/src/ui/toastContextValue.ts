import { createContext } from 'react'

export type ToastVariant = 'info' | 'success' | 'error'

export interface ToastApi {
  push: (message: string, variant?: ToastVariant) => void
}

export const ToastContext = createContext<ToastApi | undefined>(undefined)
