export interface DepartmentItem {
  id: number
  deptCode: string
  deptName: string
  description?: string
  location?: string
}

export interface AppointmentSlotItem {
  slotId: number
  doctorId: number
  doctorName: string
  deptId: number
  deptName: string
  appointmentDate: string
  timeSlot: string
  availableQuota: number
  feeCents: number
}

export interface DateOption {
  label: string
  value: string
}

export interface BookingSelection {
  department?: DepartmentItem
  date?: string
  slot?: AppointmentSlotItem
}

export interface HoldSlotResult {
  success: boolean
  message: string
  bookingNo?: string | null
  slotId?: number | null
  doctorName?: string | null
  deptName?: string | null
  appointmentDate?: string | null
  timeSlot?: string | null
  feeCents?: number | null
}

export interface HoldSlotReq {
  doctorId: number
  appointmentDate: string
  timeSlot: string
  userId: string
  patientName: string
  patientPhone?: string
}

export interface ConfirmBookingReq {
  bookingNo: string
  userId: string
}
