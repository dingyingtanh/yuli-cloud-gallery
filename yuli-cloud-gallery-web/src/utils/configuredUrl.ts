// 仅接受可公开给浏览器使用的 HTTP(S) 地址。
export function configuredUrl(value?: string): URL | undefined {
  if (!value?.trim()) return
  try {
    const url = new URL(value)
    if (['http:', 'https:'].includes(url.protocol) && !url.username && !url.password) {
      return url
    }
  } catch {
    // 地址无效时按未启用此项处理。
  }
}
