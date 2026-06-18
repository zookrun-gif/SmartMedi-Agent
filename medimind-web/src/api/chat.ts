import { mockStreamChat } from '@/mock/chat.mock'
import type { ChatReq, ChatStreamCallbacks } from '@/types/chat'
import { consumeSseStream } from '@/utils/sse'

const CHAT_STREAM_PATH = '/api/wechat/chat/stream'

function useMock(): boolean {
  return import.meta.env.VITE_USE_MOCK === 'true'
}

async function realStreamChat(
  req: ChatReq,
  callbacks: ChatStreamCallbacks,
  signal?: AbortSignal,
): Promise<void> {
  const baseUrl = import.meta.env.VITE_API_BASE_URL ?? ''
  const response = await fetch(`${baseUrl}${CHAT_STREAM_PATH}`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'text/event-stream',
    },
    body: JSON.stringify(req),
    signal,
  })

  if (!response.ok) {
    throw new Error(`请求失败：HTTP ${response.status}`)
  }
  if (!response.body) {
    throw new Error('响应体为空，无法读取 SSE 流')
  }

  await consumeSseStream(
    response.body,
    {
      onEvent: (event, data) => {
        if (event === 'error') {
          callbacks.onError(data)
          return
        }
        if (event === 'done' || data === '[DONE]') {
          callbacks.onDone()
          return
        }
        if (event === 'message' && data) {
          callbacks.onToken(data)
        }
      },
    },
    signal,
  )
}

export async function streamChat(
  req: ChatReq,
  callbacks: ChatStreamCallbacks,
  signal?: AbortSignal,
): Promise<void> {
  if (useMock()) {
    return mockStreamChat(req, callbacks, signal)
  }
  return realStreamChat(req, callbacks, signal)
}

export function isMockMode(): boolean {
  return useMock()
}
