export interface ChatReq {
  sessionId: string
  openId: string
  message: string
  patientName?: string
  patientPhone?: string
}

export type ChatRole = 'user' | 'assistant' | 'system'

export interface ChatMessage {
  id: string
  role: ChatRole
  content: string
  streaming?: boolean
  createdAt: number
}

export interface ChatStreamCallbacks {
  onToken: (token: string) => void
  onDone: () => void
  onError: (message: string) => void
}

export interface ChatSessionItem {
  sessionId: string
  openId: string
  title: string
  createTime: string
  updateTime: string
}

export interface LoginResult {
  loggedIn: boolean
  openId: string
  patientName: string
  patientPhone: string
  message: string
}
