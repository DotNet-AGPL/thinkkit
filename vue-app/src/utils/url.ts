import { appConfig } from '@/config'

export function buildApiUrl(path: string): string {
  const cleanPath = path.startsWith('/') ? path : '/' + path
  return appConfig.apiBase + cleanPath
}

export function buildHostUrl(path: string): string {
  const clean = path.replace(/^\//, '')
  if (import.meta.env.DEV) return '/' + clean
  return appConfig.pathBase + clean
}
