import { appConfig } from '@/config'
import type { AppConfig } from '@/config/types'

export function useAppConfig(): AppConfig {
  return appConfig
}
