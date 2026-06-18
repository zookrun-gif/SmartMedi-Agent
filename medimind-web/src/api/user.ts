import type { LoginResult } from '@/types/chat'

function useMock(): boolean {
  return import.meta.env.VITE_USE_MOCK === 'true'
}

export async function loginUser(openId: string, patientName: string, patientPhone?: string): Promise<LoginResult> {
  if (useMock()) {
    return {
      loggedIn: true,
      openId,
      patientName,
      patientPhone: patientPhone ?? '',
      message: '登录成功（Mock）',
    }
  }

  const baseUrl = import.meta.env.VITE_API_BASE_URL ?? ''
  const response = await fetch(`${baseUrl}/api/user/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ openId, patientName, patientPhone }),
  })
  if (!response.ok) {
    throw new Error(`登录失败：HTTP ${response.status}`)
  }
  return response.json() as Promise<LoginResult>
}
