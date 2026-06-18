import type {
  AppointmentSlotItem,
  ConfirmBookingReq,
  DepartmentItem,
  HoldSlotReq,
  HoldSlotResult,
} from '@/types/booking'

function formatLocalDate(date: Date): string {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const MOCK_DEPARTMENTS: DepartmentItem[] = [
  { id: 1, deptCode: 'INTERNAL', deptName: '内科', description: '常见内科疾病诊疗', location: '门诊楼2层' },
  { id: 2, deptCode: 'SURGERY', deptName: '外科', description: '普外及微创手术', location: '门诊楼3层' },
  { id: 3, deptCode: 'PEDIATRICS', deptName: '儿科', description: '儿童常见病诊疗', location: '门诊楼1层' },
]

function tomorrow(): string {
  const date = new Date()
  date.setDate(date.getDate() + 1)
  return formatLocalDate(date)
}

const MOCK_SLOTS: AppointmentSlotItem[] = [
  {
    slotId: 1,
    doctorId: 1001,
    doctorName: '张医生',
    deptId: 1,
    deptName: '内科',
    appointmentDate: tomorrow(),
    timeSlot: '08:00-09:00',
    availableQuota: 10,
    feeCents: 1500,
  },
  {
    slotId: 2,
    doctorId: 1001,
    doctorName: '张医生',
    deptId: 1,
    deptName: '内科',
    appointmentDate: tomorrow(),
    timeSlot: '09:00-10:00',
    availableQuota: 10,
    feeCents: 1500,
  },
]

function useMock(): boolean {
  return import.meta.env.VITE_USE_MOCK === 'true'
}

async function postJson<T>(path: string, body?: unknown): Promise<T> {
  const baseUrl = import.meta.env.VITE_API_BASE_URL ?? ''
  const response = await fetch(`${baseUrl}${path}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: body === undefined ? undefined : JSON.stringify(body),
  })
  if (!response.ok) {
    throw new Error(`请求失败：HTTP ${response.status}`)
  }
  return response.json() as Promise<T>
}

export async function listDepartments(): Promise<DepartmentItem[]> {
  if (useMock()) {
    return MOCK_DEPARTMENTS
  }
  return postJson<DepartmentItem[]>('/api/booking/departments')
}

export async function listSlots(deptId: number, appointmentDate: string): Promise<AppointmentSlotItem[]> {
  if (useMock()) {
    return MOCK_SLOTS.filter((slot) => slot.deptId === deptId && slot.appointmentDate === appointmentDate)
  }
  return postJson<AppointmentSlotItem[]>('/api/booking/slots', {
    deptId,
    appointmentDate,
  })
}

export function buildDateOptions(): { label: string; value: string }[] {
  const formatter = new Intl.DateTimeFormat('zh-CN', { month: 'numeric', day: 'numeric', weekday: 'short' })
  return [0, 1, 2].map((offset) => {
    const date = new Date()
    date.setDate(date.getDate() + offset)
    const value = formatLocalDate(date)
    const prefix = offset === 0 ? '今天' : offset === 1 ? '明天' : '后天'
    return { label: `${prefix} ${formatter.format(date)}`, value }
  })
}

export async function holdSlot(req: HoldSlotReq): Promise<HoldSlotResult> {
  if (useMock()) {
    return {
      success: true,
      message: '号源预占成功（Mock）',
      bookingNo: `BK${Date.now()}`,
      slotId: 1,
      doctorName: '张医生',
      deptName: '内科',
      appointmentDate: req.appointmentDate,
      timeSlot: req.timeSlot,
      feeCents: 1500,
    }
  }
  const baseUrl = import.meta.env.VITE_API_BASE_URL ?? ''
  const response = await fetch(`${baseUrl}/api/booking/hold`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(req),
  })
  if (!response.ok) {
    throw new Error(`锁号失败：HTTP ${response.status}`)
  }
  return response.json() as Promise<HoldSlotResult>
}

export async function confirmBooking(req: ConfirmBookingReq): Promise<HoldSlotResult> {
  if (useMock()) {
    return {
      success: true,
      message: '挂号确认成功（Mock）',
      bookingNo: req.bookingNo,
      slotId: 1,
      doctorName: '张医生',
      deptName: '内科',
      appointmentDate: tomorrow(),
      timeSlot: '08:00-09:00',
      feeCents: 1500,
    }
  }
  return postJson<HoldSlotResult>('/api/booking/confirm', req)
}

export function formatHoldResult(result: HoldSlotResult): string {
  if (!result.success) {
    return result.message
  }
  return [
    result.message,
    `预约单号：${result.bookingNo}`,
    `医生：${result.doctorName}（${result.deptName}）`,
    `就诊时间：${result.appointmentDate} ${result.timeSlot}`,
    `挂号费：${((result.feeCents ?? 0) / 100).toFixed(2)} 元`,
  ].join('\n')
}

export function buildSelectionMessage(
  department: DepartmentItem,
  date: string,
  slot: AppointmentSlotItem,
  patientName: string,
  patientPhone?: string,
): string {
  return [
    '我想预占以下号源，稍后再确认挂号：',
    `科室：${department.deptName}（科室ID=${department.id}）`,
    `日期：${date}`,
    `医生：${slot.doctorName}（医生ID=${slot.doctorId}）`,
    `时段：${slot.timeSlot}`,
    `号源ID：${slot.slotId}`,
    `就诊人：${patientName}`,
    patientPhone ? `手机号：${patientPhone}` : '',
  ]
    .filter(Boolean)
    .join('\n')
}
