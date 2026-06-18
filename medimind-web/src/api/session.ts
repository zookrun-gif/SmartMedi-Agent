import type { ChatSessionItem } from '@/types/chat'

function useMock(): boolean {
  return import.meta.env.VITE_USE_MOCK === 'true'
}

async function postJson<T>(path: string, body: unknown): Promise<T> {
  const baseUrl = import.meta.env.VITE_API_BASE_URL ?? ''
  const response = await fetch(`${baseUrl}${path}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
  if (!response.ok) {
    throw new Error(`请求失败：HTTP ${response.status}`)
  }
  return response.json() as Promise<T>
}

export async function createNewSession(openId: string): Promise<ChatSessionItem> {
  if (useMock()) {
    const now = new Date().toISOString()
    return {
      sessionId: `sess_mock_${Date.now()}`,
      openId,
      title: '新对话',
      createTime: now,
      updateTime: now,
    }
  }
  return postJson<ChatSessionItem>('/api/wechat/session/new', { openId })
}

export async function getSessionList(openId: string): Promise<ChatSessionItem[]> {
  if (useMock()) {
    return []
  }
  return postJson<ChatSessionItem[]>('/api/wechat/session/list', { openId })
}
