export interface AppConfig {
  pathBase: string
  apiBase: string
  appBase: string
}

declare global {
  interface Window {
    __APP_CONFIG__?: Partial<AppConfig>
  }
}

export {}
