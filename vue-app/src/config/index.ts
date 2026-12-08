import type { AppConfig } from './types'
import { DEFAULT_APP_CONFIG } from './defaults'

function normalizeBasePath(path: string): string {
  if (!path) return '/'
  return path.endsWith('/') ? path : path + '/'
}

function loadConfig(): AppConfig {
  const runtime = window.__APP_CONFIG__ ?? {}

  const pathBase = runtime.pathBase ?? DEFAULT_APP_CONFIG.pathBase

  return {
    pathBase: normalizeBasePath(pathBase),
    apiBase: (
      runtime.apiBase ??
      import.meta.env.VITE_API_BASE_URL ??
      DEFAULT_APP_CONFIG.apiBase
    ).replace(/\/$/, ''),
    appBase: normalizeBasePath(
      runtime.appBase ?? (runtime as any).basePath ?? DEFAULT_APP_CONFIG.appBase
    ),
  }
}

export const appConfig: AppConfig = loadConfig()
