import { useContext } from 'react'
import { ToastContext } from './toastContextValue'
import type { ToastApi } from './toastContextValue'

export function useToast(): ToastApi {
  const ctx = useContext(ToastContext)
  if (!ctx) throw new Error('useToast must be used inside ToastProvider')
  return ctx
}
