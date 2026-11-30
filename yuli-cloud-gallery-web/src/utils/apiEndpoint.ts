/** HTTP 请求与协作连接共用 API 根路径，默认经当前站点反向代理。 */
export const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/+$/, '')

export function pictureEditUrl(pictureId: string | number): string {
  const url = new URL(apiBaseUrl + '/ws/picture/edit', window.location.origin)
  url.protocol = url.protocol === 'https:' ? 'wss:' : 'ws:'
  url.searchParams.set('pictureId', String(pictureId))
  return url.href
}
