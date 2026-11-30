import { configuredUrl } from '@/utils/configuredUrl'

export const CLOUD_DRIVE_URL = configuredUrl(import.meta.env.VITE_CLOUD_DRIVE_URL)?.href
export const SUPPORT_URL = configuredUrl(import.meta.env.VITE_SUPPORT_URL)?.href
