<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import {
  buildDateOptions,
  buildSelectionMessage,
  confirmBooking as confirmHeldBookingApi,
  formatHoldResult,
  holdSlot,
  listDepartments,
  listSlots,
} from '@/api/booking'
import { useChatStore } from '@/stores/chat'
import type { AppointmentSlotItem, BookingSelection, DepartmentItem, HoldSlotResult } from '@/types/booking'

const chatStore = useChatStore()
const input = ref('')
const listRef = ref<HTMLElement | null>(null)
const loginOpenId = ref(chatStore.openId || 'mock-openid-001')
const loginPatientName = ref(chatStore.patientName || '张三')
const loginPatientPhone = ref(chatStore.patientPhone || '13800138000')

const departments = ref<DepartmentItem[]>([])
const slots = ref<AppointmentSlotItem[]>([])
const selection = ref<BookingSelection>({})
const dateOptions = buildDateOptions()
const loadingDepartments = ref(false)
const loadingSlots = ref(false)
const holding = ref(false)
const confirming = ref(false)
const pendingHold = ref<HoldSlotResult | null>(null)
const guideExpanded = ref(false)
const loadError = ref('')

const quickPrompts = [
  '头疼不舒服，应该挂什么科？',
  '我想预约明天的号',
  '儿科在几楼？',
]

const canSend = computed(() => input.value.trim().length > 0 && !chatStore.loading)
const canShowHoldBox = computed(
  () =>
    chatStore.loggedIn &&
    selection.value.department &&
    selection.value.date &&
    selection.value.slot &&
    !pendingHold.value,
)
const canConfirmBooking = computed(
  () =>
    canShowHoldBox.value &&
    !holding.value &&
    !confirming.value &&
    !chatStore.loading,
)
const canCompleteBooking = computed(
  () =>
    chatStore.loggedIn &&
    pendingHold.value?.success &&
    Boolean(pendingHold.value.bookingNo) &&
    !confirming.value &&
    !chatStore.loading,
)

async function scrollToBottom() {
  await nextTick()
  if (listRef.value) {
    listRef.value.scrollTop = listRef.value.scrollHeight
  }
}

watch(
  () => chatStore.messages.map((m) => m.content).join(''),
  () => {
    scrollToBottom()
  },
)

async function loadDepartments() {
  loadingDepartments.value = true
  loadError.value = ''
  try {
    departments.value = await listDepartments()
  } catch (error) {
    loadError.value = error instanceof Error ? error.message : '加载科室失败'
  } finally {
    loadingDepartments.value = false
  }
}

async function selectDepartment(department: DepartmentItem) {
  selection.value = { department, date: selection.value.date, slot: undefined }
  pendingHold.value = null
  if (selection.value.date) {
    await loadSlots()
  }
}

async function selectDate(date: string) {
  selection.value = { ...selection.value, date, slot: undefined }
  pendingHold.value = null
  if (selection.value.department) {
    await loadSlots()
  }
}

async function loadSlots() {
  const department = selection.value.department
  const date = selection.value.date
  if (!department || !date) {
    slots.value = []
    return
  }

  loadingSlots.value = true
  loadError.value = ''
  try {
    slots.value = await listSlots(department.id, date)
  } catch (error) {
    slots.value = []
    loadError.value = error instanceof Error ? error.message : '加载号源失败'
  } finally {
    loadingSlots.value = false
  }
}

function selectSlot(slot: AppointmentSlotItem) {
  selection.value = { ...selection.value, slot }
  pendingHold.value = null
}

function resetSelection() {
  selection.value = {}
  slots.value = []
  pendingHold.value = null
}

async function holdSelectedSlot() {
  const { department, date, slot } = selection.value
  if (!department || !date || !slot || holding.value) {
    return
  }
  if (!chatStore.loggedIn) {
    const message = '请先登录后再确认预约挂号。'
    chatStore.appendMessage('assistant', message)
    loadError.value = message
    return
  }

  const userText = buildSelectionMessage(
    department,
    date,
    slot,
    chatStore.patientName,
    chatStore.patientPhone,
  )
  chatStore.appendMessage('user', userText)

  holding.value = true
  loadError.value = ''
  try {
    const result = await holdSlot({
      doctorId: slot.doctorId,
      appointmentDate: date,
      timeSlot: slot.timeSlot,
      userId: chatStore.openId,
      patientName: chatStore.patientName,
      patientPhone: chatStore.patientPhone || undefined,
    })
    chatStore.appendMessage('assistant', formatHoldResult(result))
    if (result.success) {
      pendingHold.value = result
      await loadSlots()
    }
  } catch (error) {
    const message = error instanceof Error ? error.message : '锁号失败，请稍后重试'
    chatStore.appendMessage('assistant', message)
    loadError.value = message
  } finally {
    holding.value = false
    scrollToBottom()
  }
}

async function confirmHeldBooking() {
  const bookingNo = pendingHold.value?.bookingNo
  if (!bookingNo || confirming.value) {
    return
  }
  if (!chatStore.loggedIn) {
    const message = '请先登录后再确认挂号。'
    chatStore.appendMessage('assistant', message)
    loadError.value = message
    return
  }

  confirming.value = true
  loadError.value = ''
  try {
    const result = await confirmHeldBookingApi({
      bookingNo,
      userId: chatStore.openId,
    })
    chatStore.appendMessage('assistant', formatHoldResult(result))
    if (result.success) {
      pendingHold.value = null
      resetSelection()
    } else {
      loadError.value = result.message
    }
  } catch (error) {
    const message = error instanceof Error ? error.message : '确认挂号失败，请稍后重试'
    chatStore.appendMessage('assistant', message)
    loadError.value = message
  } finally {
    confirming.value = false
    scrollToBottom()
  }
}

async function handleSend() {
  if (!canSend.value) {
    return
  }
  const text = input.value
  input.value = ''
  await chatStore.sendMessage(text)
}

function handleQuickPrompt(text: string) {
  input.value = text
}

async function handleLogin() {
  loadError.value = ''
  try {
    await chatStore.login(loginOpenId.value, loginPatientName.value, loginPatientPhone.value)
  } catch (error) {
    loadError.value = error instanceof Error ? error.message : '登录失败'
  }
}

function handleLogout() {
  chatStore.logout()
  loginOpenId.value = 'mock-openid-001'
  loginPatientName.value = '张三'
  loginPatientPhone.value = '13800138000'
}

onMounted(() => {
  loadDepartments()
  chatStore.refreshSessions()
})
</script>

<template>
  <div class="chat-page">
    <header class="chat-header">
      <div>
        <h1>MediMind 数字分诊</h1>
        <p>点选预约 · 适合老年用户 · 数据来自医院数据库</p>
      </div>
      <span class="mode-badge" :class="{ mock: chatStore.mockMode }">
        {{ chatStore.mockMode ? 'Mock 模式' : '真实 API' }}
      </span>
    </header>

    <div class="workspace">
      <main class="chat-main">
        <section class="chat-panel">
          <div class="chat-panel-title">
            <div>
              <h2>对话</h2>
              <p>优先用自然语言咨询，预约操作会在下方提示确认。</p>
            </div>
            <button type="button" class="ghost" :disabled="chatStore.loading" @click="chatStore.clearMessages">
              清空
            </button>
          </div>

          <section ref="listRef" class="message-list">
            <article
              v-for="message in chatStore.messages"
              :key="message.id"
              class="message"
              :class="message.role"
            >
              <div class="bubble">
                <span class="role">{{ message.role }}</span>
                <p>{{ message.content }}<span v-if="message.streaming" class="cursor">▍</span></p>
              </div>
            </article>
          </section>

          <section v-if="pendingHold?.success" class="booking-action-bar">
            <div>
              <strong>待确认挂号</strong>
              <span>预约单号：{{ pendingHold.bookingNo }}</span>
            </div>
            <button type="button" class="primary" :disabled="!canCompleteBooking" @click="confirmHeldBooking">
              {{ confirming ? '确认中...' : '确认挂号' }}
            </button>
          </section>

          <section class="quick-prompts">
            <button
              v-for="prompt in quickPrompts"
              :key="prompt"
              type="button"
              :disabled="chatStore.loading"
              @click="handleQuickPrompt(prompt)"
            >
              {{ prompt }}
            </button>
          </section>

          <footer class="composer">
            <textarea
              v-model="input"
              rows="4"
              placeholder="请输入您的问题，例如：头疼应该挂什么科？"
              :disabled="chatStore.loading"
              @keydown.enter.exact.prevent="handleSend"
            />
            <div class="actions">
              <button
                v-if="chatStore.loading"
                type="button"
                class="danger"
                @click="chatStore.stopStreaming"
              >
                停止
              </button>
              <button type="button" class="primary send-btn" :disabled="!canSend" @click="handleSend">
                发送
              </button>
            </div>
          </footer>
        </section>
      </main>

      <aside class="side-panel">
        <section class="login-card">
          <div class="login-title">
            <div>
              <h2>用户</h2>
              <p>{{ chatStore.loggedIn ? `已登录：${chatStore.openId}` : '登录后才能确认预约挂号' }}</p>
            </div>
            <button v-if="chatStore.loggedIn" type="button" class="ghost" @click="handleLogout">退出</button>
          </div>
          <div v-if="!chatStore.loggedIn" class="login-form">
            <label>
              OpenID
              <input v-model="loginOpenId" :disabled="chatStore.loginLoading" />
            </label>
            <label>
              就诊人
              <input v-model="loginPatientName" :disabled="chatStore.loginLoading" />
            </label>
            <label>
              手机号
              <input v-model="loginPatientPhone" :disabled="chatStore.loginLoading" />
            </label>
            <button type="button" class="primary" :disabled="chatStore.loginLoading" @click="handleLogin">
              {{ chatStore.loginLoading ? '登录中...' : '登录' }}
            </button>
          </div>
        </section>

        <section v-if="chatStore.loggedIn" class="context-card">
          <label>
            OpenID
            <input v-model="chatStore.openId" disabled />
          </label>
          <label>
            就诊人
            <input v-model="chatStore.patientName" :disabled="!chatStore.loggedIn || chatStore.loading" />
          </label>
          <label>
            手机号
            <input v-model="chatStore.patientPhone" :disabled="!chatStore.loggedIn || chatStore.loading" />
          </label>
          <label class="full">
            Session
            <input :value="chatStore.sessionId" readonly />
          </label>
        </section>

        <section v-if="chatStore.loggedIn" class="session-card">
          <div class="session-title">
            <div>
              <h2>历史会话</h2>
              <p>最近对话</p>
            </div>
            <button type="button" class="primary" :disabled="chatStore.sessionLoading" @click="chatStore.createSession">
              新对话
            </button>
          </div>
          <div v-if="chatStore.sessionLoading" class="hint">正在加载会话...</div>
          <div v-else-if="chatStore.sessions.length === 0" class="hint">暂无历史会话，请新建会话</div>
          <div v-else class="session-list">
            <button
              v-for="session in chatStore.sessions"
              :key="session.sessionId"
              type="button"
              class="session-item"
              :class="{ active: chatStore.sessionId === session.sessionId }"
              @click="chatStore.selectSession(session)"
            >
              <strong>{{ session.title }}</strong>
              <span>{{ new Date(session.updateTime).toLocaleString() }}</span>
            </button>
          </div>
        </section>

        <section class="guide-card">
          <div class="guide-title">
            <div>
              <h2>引导式预约</h2>
              <p>默认收起，需要点选预约时展开。</p>
            </div>
            <div class="guide-actions">
              <button v-if="guideExpanded" type="button" class="ghost" @click="resetSelection">重选</button>
              <button type="button" class="primary" @click="guideExpanded = !guideExpanded">
                {{ guideExpanded ? '收起' : '展开' }}
              </button>
            </div>
          </div>

          <p v-if="!guideExpanded" class="guide-tip">
            已折叠。聊天里也可以直接说“我要预约明天内科”。
          </p>

          <div v-if="guideExpanded" class="guide-body">
            <p class="guide-tip">不用打字，按步骤点选即可。科室和号源均从数据库实时查询。</p>

            <div class="step-block">
              <h3>第 1 步：选择科室</h3>
              <div v-if="loadingDepartments" class="hint">正在加载科室...</div>
              <div v-else class="option-grid">
                <button
                  v-for="dept in departments"
                  :key="dept.id"
                  type="button"
                  class="option-btn"
                  :class="{ active: selection.department?.id === dept.id }"
                  @click="selectDepartment(dept)"
                >
                  <strong>{{ dept.deptName }}</strong>
                  <span>{{ dept.location || '院内门诊' }}</span>
                </button>
              </div>
            </div>

            <div class="step-block">
              <h3>第 2 步：选择日期</h3>
              <div class="option-grid date-grid">
                <button
                  v-for="date in dateOptions"
                  :key="date.value"
                  type="button"
                  class="option-btn"
                  :class="{ active: selection.date === date.value }"
                  :disabled="!selection.department"
                  @click="selectDate(date.value)"
                >
                  {{ date.label }}
                </button>
              </div>
            </div>

            <div class="step-block">
              <h3>第 3 步：选择医生时段</h3>
              <div v-if="!selection.department || !selection.date" class="hint">请先选择科室和日期</div>
              <div v-else-if="loadingSlots" class="hint">正在查询号源...</div>
              <div v-else-if="slots.length === 0" class="hint">该日暂无号源，请换一天或换科室</div>
              <div v-else class="option-grid slot-grid">
                <button
                  v-for="slot in slots"
                  :key="slot.slotId"
                  type="button"
                  class="option-btn slot-btn"
                  :class="{ active: selection.slot?.slotId === slot.slotId }"
                  @click="selectSlot(slot)"
                >
                  <strong>{{ slot.doctorName }} · {{ slot.timeSlot }}</strong>
                  <span>剩余 {{ slot.availableQuota }} 个 · ¥{{ (slot.feeCents / 100).toFixed(2) }}</span>
                </button>
              </div>
            </div>

            <div v-if="canShowHoldBox" class="confirm-box">
              <p>
                已选：<strong>{{ selection.department?.deptName }}</strong> /
                <strong>{{ selection.date }}</strong> /
                <strong>{{ selection.slot?.doctorName }} {{ selection.slot?.timeSlot }}</strong>
              </p>
              <button type="button" class="primary" :disabled="!canConfirmBooking" @click="holdSelectedSlot">
                {{ holding ? '预占中...' : '预占号源' }}
              </button>
            </div>

            <div v-if="pendingHold?.success" class="confirm-box final-confirm-box">
              <p>
                预约单号：<strong>{{ pendingHold.bookingNo }}</strong>
                <span>{{ pendingHold.message }}</span>
              </p>
              <button type="button" class="primary" :disabled="!canCompleteBooking" @click="confirmHeldBooking">
                {{ confirming ? '确认中...' : '确认挂号' }}
              </button>
            </div>
          </div>

          <p v-if="loadError" class="error-text">{{ loadError }}</p>
        </section>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.chat-page {
  max-width: 1280px;
  margin: 0 auto;
  padding: 24px 16px 32px;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.chat-header h1 {
  margin: 0;
  font-size: 1.5rem;
  color: #0f766e;
}

.chat-header p {
  margin: 4px 0 0;
  color: #64748b;
  font-size: 0.9rem;
}

.mode-badge {
  padding: 6px 12px;
  border-radius: 999px;
  font-size: 0.8rem;
  font-weight: 600;
  background: #dbeafe;
  color: #1d4ed8;
  white-space: nowrap;
}

.mode-badge.mock {
  background: #fef3c7;
  color: #b45309;
}

.workspace {
  display: grid;
  grid-template-columns: minmax(680px, 1fr) 320px;
  gap: 18px;
  align-items: stretch;
}

.chat-main {
  min-width: 0;
}

.chat-panel {
  height: calc(100vh - 138px);
  min-height: 620px;
  border: 1px solid #dbeafe;
  border-radius: 20px;
  background: #fff;
  box-shadow: 0 18px 45px rgb(15 23 42 / 8%);
  padding: 18px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.chat-panel-title {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.chat-panel-title h2 {
  margin: 0;
  color: #0f172a;
  font-size: 1.2rem;
}

.chat-panel-title p {
  margin: 4px 0 0;
  color: #64748b;
  font-size: 0.9rem;
}

.side-panel {
  display: flex;
  flex-direction: column;
  gap: 14px;
  position: sticky;
  top: 16px;
  max-height: calc(100vh - 32px);
  overflow-y: auto;
}

.login-card,
.session-card,
.context-card,
.guide-card {
  border: 1px solid #e2e8f0;
  border-radius: 16px;
  background: #fff;
  padding: 16px;
}

.login-title,
.session-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.login-title h2,
.session-title h2,
.guide-title h2 {
  margin: 0;
  font-size: 1.05rem;
  color: #0f172a;
}

.login-title p,
.session-title p,
.guide-title p {
  margin: 4px 0 0;
  color: #64748b;
  font-size: 0.85rem;
}

.login-form {
  margin-top: 12px;
  display: grid;
  grid-template-columns: 1fr;
  gap: 12px;
}

.login-form label {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 0.8rem;
  color: #475569;
}

.login-form input {
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  padding: 8px 10px;
  font-size: 0.9rem;
}

.session-list {
  margin-top: 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: 260px;
  overflow-y: auto;
}

.session-item {
  width: 100%;
  border: 1px solid #cbd5e1;
  border-radius: 12px;
  background: #f8fafc;
  padding: 10px 12px;
  cursor: pointer;
  text-align: left;
}

.session-item.active {
  border-color: #0f766e;
  background: #ecfdf5;
}

.session-item strong {
  display: block;
  color: #0f172a;
  font-size: 0.9rem;
}

.session-item span {
  display: block;
  margin-top: 4px;
  color: #64748b;
  font-size: 0.75rem;
}

.guide-card {
  border-color: #99f6e4;
  background: #f0fdfa;
}

.guide-title {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.guide-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

.guide-tip {
  margin: 8px 0 0;
  color: #475569;
  font-size: 0.9rem;
}

.guide-body {
  margin-top: 12px;
}

.step-block {
  margin-top: 16px;
}

.step-block h3 {
  margin: 0 0 10px;
  font-size: 0.95rem;
  color: #134e4a;
}

.option-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 10px;
}

.date-grid {
  grid-template-columns: 1fr;
}

.option-btn {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;
  padding: 12px;
  border: 2px solid #cbd5e1;
  border-radius: 12px;
  background: #fff;
  cursor: pointer;
  text-align: left;
}

.option-btn strong {
  color: #0f172a;
  font-size: 0.95rem;
}

.option-btn span {
  color: #64748b;
  font-size: 0.8rem;
}

.option-btn.active {
  border-color: #0f766e;
  background: #ecfdf5;
}

.option-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.hint {
  color: #64748b;
  font-size: 0.9rem;
}

.confirm-box {
  margin-top: 16px;
  padding: 12px;
  border-radius: 12px;
  background: #fff;
  border: 1px solid #5eead4;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.confirm-box p {
  margin: 0;
  color: #334155;
}

.final-confirm-box {
  background: #ecfdf5;
}

.final-confirm-box span {
  display: block;
  margin-top: 4px;
  color: #0f766e;
  font-size: 0.85rem;
}

.error-text {
  margin: 12px 0 0;
  color: #dc2626;
  font-size: 0.9rem;
}

.context-card {
  display: grid;
  grid-template-columns: 1fr;
  gap: 12px;
  background: #f8fafc;
}

.context-card label {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 0.8rem;
  color: #475569;
}

.context-card label.full {
  grid-column: auto;
}

.context-card input {
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  padding: 8px 10px;
  font-size: 0.9rem;
}

.message-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  border: 1px solid #e2e8f0;
  border-radius: 16px;
  padding: 20px;
  background: #f8fafc;
}

.message {
  display: flex;
  margin-bottom: 12px;
}

.message.user {
  justify-content: flex-end;
}

.message.assistant,
.message.system {
  justify-content: flex-start;
}

.bubble {
  max-width: 78%;
  padding: 12px 16px;
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 8px 20px rgb(15 23 42 / 6%);
}

.message.user .bubble {
  background: #0f766e;
  color: #fff;
}

.message.system .bubble {
  background: #fff7ed;
  border: 1px dashed #fdba74;
}

.role {
  display: block;
  font-size: 0.7rem;
  opacity: 0.7;
  margin-bottom: 4px;
  text-transform: uppercase;
}

.bubble p {
  margin: 0;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
}

.cursor {
  animation: blink 1s step-end infinite;
}

@keyframes blink {
  50% {
    opacity: 0;
  }
}

.booking-action-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  border: 1px solid #5eead4;
  border-radius: 14px;
  background: #ecfdf5;
  padding: 12px 14px;
}

.booking-action-bar strong,
.booking-action-bar span {
  display: block;
}

.booking-action-bar strong {
  color: #0f172a;
  font-size: 0.95rem;
}

.booking-action-bar span {
  margin-top: 4px;
  color: #0f766e;
  font-size: 0.85rem;
}

.quick-prompts {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.quick-prompts button {
  border: 1px solid #cbd5e1;
  background: #fff;
  color: #334155;
  border-radius: 999px;
  padding: 6px 12px;
  font-size: 0.85rem;
  cursor: pointer;
}

.composer {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.composer textarea {
  width: 100%;
  resize: vertical;
  min-height: 112px;
  border: 2px solid #99f6e4;
  border-radius: 16px;
  padding: 14px;
  font-size: 1rem;
  font-family: inherit;
  outline: none;
}

.composer textarea:focus {
  border-color: #0f766e;
  box-shadow: 0 0 0 3px rgb(15 118 110 / 12%);
}

.actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.actions button,
.guide-title .ghost,
.guide-actions .ghost,
.guide-actions .primary,
.login-title .ghost,
.login-form .primary,
.session-title .primary,
.booking-action-bar .primary,
.confirm-box .primary {
  border: none;
  border-radius: 10px;
  padding: 10px 16px;
  font-size: 0.9rem;
  cursor: pointer;
}

.actions button:disabled,
.login-form .primary:disabled,
.session-title .primary:disabled,
.guide-actions .primary:disabled,
.booking-action-bar .primary:disabled,
.confirm-box .primary:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.send-btn {
  min-width: 96px;
}

.ghost {
  background: #e2e8f0;
  color: #334155;
}

.primary {
  background: #0f766e;
  color: #fff;
}

.danger {
  background: #dc2626;
  color: #fff;
}

@media (max-width: 960px) {
  .workspace {
    grid-template-columns: 1fr;
  }

  .side-panel {
    position: static;
  }

  .chat-panel {
    height: auto;
    min-height: auto;
  }

  .message-list {
    min-height: 420px;
    max-height: 55vh;
  }

  .confirm-box {
    flex-direction: column;
    align-items: stretch;
  }

  .booking-action-bar {
    flex-direction: column;
    align-items: stretch;
  }
}

@media (max-width: 640px) {
  .chat-page {
    padding: 16px 10px 24px;
  }

  .chat-header {
    flex-direction: column;
  }

  .chat-panel {
    padding: 12px;
  }

  .bubble {
    max-width: 92%;
  }
}
</style>
