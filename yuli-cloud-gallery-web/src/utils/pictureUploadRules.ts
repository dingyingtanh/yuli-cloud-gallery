const publicFormats = ['jpg', 'jpeg', 'png', 'webp']
const spaceFormats = [...publicFormats, 'gif']

/** 与单图上传保持同一套格式和容量边界。 */
export function pictureUploadRules(inSpace: boolean) {
  const formats = inSpace ? spaceFormats : publicFormats
  const maxSizeMb = inSpace ? 10 : 5
  const formatHint = inSpace ? 'JPG、PNG、WebP、GIF' : 'JPG、PNG、WebP'
  function validate(file: File) {
    const extension = file.name.split('.').pop()?.toLowerCase() ?? ''
    if (!formats.includes(extension)) return '请选择 ' + formatHint + ' 图片'
    if (!file.size || file.size > maxSizeMb * 1024 * 1024) return '请选择非空且不超过 ' + maxSizeMb + ' MB 的图片'
    return ''
  }
  return { accept: formats.map((format) => '.' + format).join(','), maxSizeMb, formatHint, validate }
}
