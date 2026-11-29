/** 长期记忆（对齐后端 MemoryService 视图模型，fastjson 直序列化 public 字段） */

/** 关系边：指向另一条记忆 id，rel 为动词短语（图谱浮标签用） */
export interface MemoryLink {
  to: string
  rel: string
}

/** 封闭二类型 */
export type MemoryType = 'preference' | 'project'

/** 全局作用域标识；其余 scope 值为工作区绝对路径 */
export type MemoryScope = 'global' | string

export interface Memory {
  id: string
  type: MemoryType
  scope: MemoryScope
  content: string
  /** 来源标注（对话主题 / 手动录入），仅展示审计 */
  source: string
  links: MemoryLink[]
  /** false = 不注入提示词，数据保留 */
  enabled: boolean
  createdAt: number
  /** 毫秒时间戳；图谱半径分层依据（越近枢纽 = 越新） */
  modifiedAt: number
}

/** GET /api/memories 响应：全量记忆（含停用与其他项目）+ 本机已用过的项目作用域 */
export interface MemoryListResult {
  memories: Memory[]
  projectScopes: string[]
}
