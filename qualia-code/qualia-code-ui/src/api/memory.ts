import { http } from './http'
import type { Memory, MemoryLink, MemoryListResult, MemoryScope, MemoryType } from '@/types'

/** 全部记忆（含停用与其他项目）+ 本机项目作用域清单，图谱数据源 */
export function listMemories(): Promise<MemoryListResult> {
  return http.get('/api/memories')
}

/** 新建（scope 空 = global；校验失败 400，ApiError.message 透传原因） */
export function createMemory(payload: {
  content: string
  type: MemoryType
  scope?: MemoryScope
  source?: string
  links?: MemoryLink[]
}): Promise<Memory> {
  return http.post('/api/memories', payload)
}

/** 修改内容/类型/作用域/关联（均可选；links 传入则整体替换） */
export function updateMemory(
  id: string,
  patch: { content?: string; type?: MemoryType; scope?: MemoryScope; links?: MemoryLink[] },
): Promise<Memory> {
  return http.put(`/api/memories/${encodeURIComponent(id)}`, patch)
}

/** 启停（停用 = 从可见集过滤，数据保留可翻案） */
export function setMemoryEnabled(id: string, enabled: boolean): Promise<Memory> {
  return http.patch(`/api/memories/${encodeURIComponent(id)}/enabled`, { enabled })
}

export function deleteMemory(id: string): Promise<{ success: boolean }> {
  return http.delete(`/api/memories/${encodeURIComponent(id)}`)
}
