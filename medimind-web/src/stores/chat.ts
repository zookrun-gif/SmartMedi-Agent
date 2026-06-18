import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { isMockMode, streamChat } from '@/api/chat'
import { createNewSession, getSessionList } from '@/api/session'
import { loginUser } from '@/api/user'
import type { ChatMessage, ChatReq, ChatSessionItem } from '@/types/chat'

function createId(): string {
  return `${Date.now()}-${Math.random().toString(36).slice(2, 9)}`
}

function initialMessage(content?: string): ChatMessage {
  return {
    id: createId(),
    role: 'system',
    content:
      content ??
      (isMockMode()
        ? '当前为 Mock 模式，可直接对话测试；切换真实接口请设置 VITE_USE_MOCK=false'
        : '请先登录，然后创建或选择一个会话开始咨询'),
    createdAt: Date.now(),
  }
}

export const useChatStore = defineStore('chat', () => {
  const sessionId = ref('')
  const openId = ref('')
  const patientName = ref('')
  const patientPhone = ref('')
  const loggedIn = ref(false)
  const sessions = ref<ChatSessionItem[]>([])
  const messages = ref<ChatMessage[]>([initialMessage()])
  const loading = ref(false)
  const loginLoading = ref(false)
  const sessionLoading = ref(false)
  const abortController = ref<AbortController | null>(null)

  const mockMode = computed(() => isMockMode())
  const currentSession = computed(() => sessions.value.find((item) => item.sessionId === sessionId.value))

  function appendMessage(role: ChatMessage['role'], content: string, streaming = false): ChatMessage {
    const message: ChatMessage = {
      id: createId(),
      role,
      content,
      streaming,
      createdAt: Date.now(),
    }
    messages.value.push(message)
    return message
  }

  function saveLoginState() {
    localStorage.setItem(
      'medimind-login',
      JSON.stringify({
        openId: openId.value,
        patientName: patientName.value,
        patientPhone: patientPhone.value,
      }),
    )
  }

  function loadLoginState() {
    const raw = localStorage.getItem('medimind-login')
    if (!raw) {
      return
    }
    try {
      const saved = JSON.parse(raw) as { openId?: string; patientName?: string; patientPhone?: string }
      if (saved.openId && saved.patientName) {
        openId.value = saved.openId
        patientName.value = saved.patientName
        patientPhone.value = saved.patientPhone ?? ''
        loggedIn.value = true
      }
    } catch {
      localStorage.removeItem('medimind-login')
    }
  }

  async function login(openIdInput: string, patientNameInput: string, patientPhoneInput?: string) {
    const normalizedOpenId = openIdInput.trim()
    const normalizedPatientName = patientNameInput.trim()
    if (!normalizedOpenId || !normalizedPatientName || loginLoading.value) {
      return
    }

    loginLoading.value = true
    try {
      const result = await loginUser(normalizedOpenId, normalizedPatientName, patientPhoneInput?.trim())
      openId.value = result.openId
      patientName.value = result.patientName
      patientPhone.value = result.patientPhone
      loggedIn.value = result.loggedIn
      saveLoginState()
      messages.value = [initialMessage('登录成功，请选择历史会话或新建会话开始咨询')]
      await refreshSessions()
      if (!sessionId.value) {
        await createSession()
      }
    } finally {
      loginLoading.value = false
    }
  }

  function logout() {
    stopStreaming()
    localStorage.removeItem('medimind-login')
    sessionId.value = ''
    openId.value = ''
    patientName.value = ''
    patientPhone.value = ''
    loggedIn.value = false
    sessions.value = []
    messages.value = [initialMessage('已退出登录，请重新登录后再咨询或挂号')]
  }

  async function refreshSessions() {
    if (!loggedIn.value || !openId.value || sessionLoading.value) {
      return
    }
    sessionLoading.value = true
    try {
      sessions.value = await getSessionList(openId.value)
      const latestSession = sessions.value[0]
      if (!sessionId.value && latestSession) {
        selectSession(latestSession)
      }
    } finally {
      sessionLoading.value = false
    }
  }

  function refreshSessionsAfterTitleGenerated() {
    const delays = [300, 1200, 2500]
    for (const delay of delays) {
      window.setTimeout(() => {
        refreshSessions()
      }, delay)
    }
  }

  async function createSession() {
    if (!loggedIn.value || !openId.value || sessionLoading.value) {
      return
    }
    sessionLoading.value = true
    try {
      const session = await createNewSession(openId.value)
      sessions.value = [session, ...sessions.value.filter((item) => item.sessionId !== session.sessionId)]
      selectSession(session)
    } finally {
      sessionLoading.value = false
    }
  }

  function selectSession(session: ChatSessionItem) {
    stopStreaming()
    sessionId.value = session.sessionId
    messages.value = [initialMessage(`已切换到会话：${session.title}`)]
  }

  function stopStreaming() {
    abortController.value?.abort()
    abortController.value = null
    loading.value = false
    const last = messages.value[messages.value.length - 1]
    if (last?.streaming) {
      last.streaming = false
    }
  }

  async function sendMessage(text: string) {
    const trimmed = text.trim()
    if (!trimmed || loading.value) {
      return
    }
    if (!loggedIn.value || !openId.value) {
      appendMessage('assistant', '请先登录后再开始咨询。')
      return
    }
    if (!sessionId.value) {
      await createSession()
    }
    if (!sessionId.value) {
      appendMessage('assistant', '创建会话失败，请稍后重试。')
      return
    }

    appendMessage('user', trimmed)
    const assistantIndex = messages.value.length
    appendMessage('assistant', '', true)
    loading.value = true
    abortController.value = new AbortController()

    const req: ChatReq = {
      sessionId: sessionId.value,
      openId: openId.value,
      message: trimmed,
      patientName: patientName.value || undefined,
      patientPhone: patientPhone.value || undefined,
    }

    const appendToken = (token: string) => {
      const message = messages.value[assistantIndex]
      if (!message) {
        return
      }
      message.content += token
    }

    const finishAssistant = (content?: string) => {
      const message = messages.value[assistantIndex]
      if (!message) {
        return
      }
      if (content !== undefined) {
        message.content = content
      }
      message.streaming = false
    }

    try {
      await streamChat(
        req,
        {
          onToken: appendToken,
          onDone: () => {
            finishAssistant()
            loading.value = false
            abortController.value = null
            refreshSessionsAfterTitleGenerated()
          },
          onError: (message) => {
            finishAssistant(message)
            loading.value = false
            abortController.value = null
          },
        },
        abortController.value.signal,
      )
    } catch (error) {
      if (error instanceof DOMException && error.name === 'AbortError') {
        appendToken('\n\n[已停止生成]')
      } else {
        finishAssistant(
          error instanceof Error ? error.message : '请求失败，请检查后端是否已启动',
        )
      }
      loading.value = false
      abortController.value = null
    } finally {
      const message = messages.value[assistantIndex]
      if (message?.streaming) {
        message.streaming = false
      }
      loading.value = false
    }
  }

  function clearMessages() {
    stopStreaming()
    messages.value = [initialMessage(mockMode.value ? '会话已清空（Mock 模式）' : '会话已清空')]
  }

  loadLoginState()
  if (loggedIn.value) {
    refreshSessions()
  }

  return {
    sessionId,
    openId,
    patientName,
    patientPhone,
    loggedIn,
    sessions,
    messages,
    loading,
    loginLoading,
    sessionLoading,
    mockMode,
    currentSession,
    login,
    logout,
    refreshSessions,
    createSession,
    selectSession,
    appendMessage,
    sendMessage,
    stopStreaming,
    clearMessages,
  }
})
