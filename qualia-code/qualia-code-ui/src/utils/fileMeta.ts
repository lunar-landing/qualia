/**
 * 文件元信息工具（平移旧 file-viewer.js 的扩展名映射）：
 * 扩展名 → hljs 语言 / 文件图标，以及文件大小格式化
 */

/** 扩展名 → hljs 语言（未命中或 hljs 未注册时按纯文本渲染） */
export const LANG_MAP: Record<string, string> = {
  js: 'javascript', mjs: 'javascript', cjs: 'javascript', jsx: 'javascript',
  ts: 'typescript', tsx: 'typescript',
  java: 'java', py: 'python', go: 'go', rs: 'rust', rb: 'ruby', php: 'php',
  c: 'c', h: 'c', cpp: 'cpp', cc: 'cpp', hpp: 'cpp', cs: 'csharp', kt: 'kotlin', swift: 'swift',
  html: 'xml', htm: 'xml', xml: 'xml', vue: 'xml', svg: 'xml',
  css: 'css', scss: 'scss', less: 'less',
  json: 'json', md: 'markdown', yml: 'yaml', yaml: 'yaml',
  sh: 'bash', bash: 'bash', bat: 'dos', cmd: 'dos', ps1: 'powershell',
  sql: 'sql', gradle: 'groovy', properties: 'properties', ini: 'ini', toml: 'ini',
}

const FILE_ICONS: Record<string, string> = {
  js: 'fa-file-code', ts: 'fa-file-code', jsx: 'fa-file-code', tsx: 'fa-file-code',
  html: 'fa-file-code', css: 'fa-file-code', scss: 'fa-file-code',
  json: 'fa-file-code', xml: 'fa-file-code', yml: 'fa-file-code', yaml: 'fa-file-code',
  md: 'fa-file-alt', txt: 'fa-file-alt',
  java: 'fa-file-code', py: 'fa-file-code', go: 'fa-file-code', rs: 'fa-file-code',
  gradle: 'fa-file-code', properties: 'fa-cog',
  png: 'fa-file-image', jpg: 'fa-file-image', jpeg: 'fa-file-image', gif: 'fa-file-image', svg: 'fa-file-image',
  pptx: 'fa-file-powerpoint', ppt: 'fa-file-powerpoint',
}

export function extOf(name: string): string {
  const dot = String(name || '').lastIndexOf('.')
  return dot < 0 ? '' : name.slice(dot + 1).toLowerCase()
}

export function fileIcon(name: string): string {
  return FILE_ICONS[extOf(name)] || 'fa-file-alt'
}

/** 代码类扩展名（变更清单类型色块取蓝色，与 html/css/md 等具名类别区分） */
const CODE_EXTS = new Set([
  'ts', 'tsx', 'js', 'jsx', 'mjs', 'cjs', 'vue', 'java', 'py', 'go', 'rs', 'rb', 'php',
  'c', 'h', 'cpp', 'cc', 'hpp', 'cs', 'kt', 'swift', 'scala', 'dart', 'lua', 'sql',
  'sh', 'bash', 'ps1', 'gradle', 'groovy',
])

const IMG_EXTS = new Set(['png', 'jpg', 'jpeg', 'gif', 'webp', 'ico', 'bmp', 'tiff', 'svg'])

export interface FileTypeMeta {
  /** 色块文字：具名类别缩写（</> · MD · CSS · IMG…）或扩展名前 3 位 */
  label: string
  /** 取色类名，沿用附件 chip / 资料树同源的 .icon-* 词汇 */
  cls: string
}

/**
 * 扩展名 → 类型色块（变更清单卡片用）：具名类别优先，代码类回落扩展名前 3 位字母，
 * 未知扩展仍显其前 3 位走灰，无扩展名归 TXT。色块底色由 .icon-* 的 currentColor 派生。
 */
export function fileTypeMeta(name: string): FileTypeMeta {
  const ext = extOf(name)
  if (ext === 'html' || ext === 'htm') return { label: '</>', cls: 'icon-html' }
  if (ext === 'md' || ext === 'markdown') return { label: 'MD', cls: 'icon-md' }
  if (ext === 'css' || ext === 'scss' || ext === 'less') return { label: 'CSS', cls: 'icon-css' }
  if (IMG_EXTS.has(ext)) return { label: 'IMG', cls: 'icon-img' }
  if (ext === 'pdf') return { label: 'PDF', cls: 'icon-pdf' }
  if (ext === 'doc' || ext === 'docx') return { label: 'DOC', cls: 'icon-word' }
  if (ext === 'xls' || ext === 'xlsx' || ext === 'csv') return { label: 'XLS', cls: 'icon-excel' }
  if (CODE_EXTS.has(ext)) return { label: ext.slice(0, 3).toUpperCase(), cls: 'icon-code' }
  if (ext) return { label: ext.slice(0, 3).toUpperCase(), cls: 'icon-text' }
  return { label: 'TXT', cls: 'icon-text' }
}

export function fmtSize(n?: number): string {
  if (n == null) return ''
  if (n >= 1024 * 1024) return (n / 1024 / 1024).toFixed(1) + ' MB'
  if (n >= 1024) return (n / 1024).toFixed(1) + ' KB'
  return n + ' B'
}
