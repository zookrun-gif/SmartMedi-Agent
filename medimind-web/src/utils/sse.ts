/**
 * 解析 Spring WebFlux ServerSentEvent 文本流（event + data 行）。
 */
export async function consumeSseStream(
  body: ReadableStream<Uint8Array>,
  callbacks: {
    onEvent: (event: string, data: string) => void
  },
  signal?: AbortSignal,
): Promise<void> {
  const reader = body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  let currentEvent = 'message'
  let currentData: string[] = []

  const flushEvent = () => {
    if (currentData.length === 0) {
      return
    }
    callbacks.onEvent(currentEvent, currentData.join('\n'))
    currentData = []
    currentEvent = 'message'
  }

  try {
    while (true) {
      if (signal?.aborted) {
        throw new DOMException('Aborted', 'AbortError')
      }

      const { done, value } = await reader.read()
      if (done) {
        flushEvent()
        break
      }

      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split('\n')
      buffer = lines.pop() ?? ''

      for (const rawLine of lines) {
        const line = rawLine.replace(/\r$/, '')
        if (line === '') {
          flushEvent()
          continue
        }
        if (line.startsWith('event:')) {
          currentEvent = line.slice(6).trim()
        } else if (line.startsWith('data:')) {
          currentData.push(line.slice(5).trimStart())
        }
      }
    }
  } finally {
    reader.releaseLock()
  }
}
