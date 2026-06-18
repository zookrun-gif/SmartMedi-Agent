import type { ChatReq, ChatStreamCallbacks } from '@/types/chat'

const MOCK_REPLIES: Array<{ match: (msg: string) => boolean; reply: string }> = [
  {
    match: (msg) => /预约|挂号|号源/.test(msg),
    reply:
      '好的，我已为您查询到张医生明天 08:00-09:00 时段仍有号源。' +
      '请确认就诊人姓名和手机号，我将为您预占号源（Mock 模拟数据）。',
  },
  {
    match: (msg) => /诊断|吃什么药|什么病|症状/.test(msg),
    reply:
      '本服务不能替代医生面诊，无法提供诊断或用药建议。' +
      '根据您描述的情况，建议您预约内科线下门诊，由医生进一步评估。',
  },
  {
    match: () => true,
    reply:
      '您好，我是医院数字分诊护士，可以帮您了解科室信息并协助预约挂号。' +
      '请告诉我您的症状或想预约的科室（当前为 Mock 模式）。',
  },
]

function pickReply(message: string): string {
  return MOCK_REPLIES.find((item) => item.match(message))!.reply
}

function delay(ms: number, signal?: AbortSignal): Promise<void> {
  return new Promise((resolve, reject) => {
    const timer = window.setTimeout(resolve, ms)
    signal?.addEventListener(
      'abort',
      () => {
        window.clearTimeout(timer)
        reject(new DOMException('Aborted', 'AbortError'))
      },
      { once: true },
    )
  })
}

/** 模拟后端 SSE 分片推送 */
export async function mockStreamChat(
  req: ChatReq,
  callbacks: ChatStreamCallbacks,
  signal?: AbortSignal,
): Promise<void> {
  const fullText = pickReply(req.message)
  const chunkSize = 4

  await delay(300, signal)

  for (let i = 0; i < fullText.length; i += chunkSize) {
    await delay(60, signal)
    callbacks.onToken(fullText.slice(i, i + chunkSize))
  }

  callbacks.onDone()
}
