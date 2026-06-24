/** Lifecycle state of a branch. */
export type BranchStatus = 'ACTIVE' | 'INACTIVE';

/** Lifecycle state of an appointment. */
export type AppointmentStatus = 'PENDING' | 'CONFIRMED' | 'CANCELLED';

export interface Branch {
  id: string;
  name: string;
  addressLine: string;
  city: string;
  postalCode: string;
  phone: string;
  openingTime: string;
  closingTime: string;
  slotDurationMinutes: number;
  status: BranchStatus;
}

export interface Slot {
  startTime: string;
  endTime: string;
  available: boolean;
}

export interface Availability {
  branchId: string;
  date: string;
  slotDurationMinutes: number;
  slots: Slot[];
}

export interface Appointment {
  id: string;
  reference: string;
  branchId: string;
  branchName: string;
  customerName: string;
  customerEmail: string;
  customerPhone: string;
  date: string;
  startTime: string;
  endTime: string;
  notes?: string;
  status: AppointmentStatus;
  version: number;
  createdAt: string;
  updatedAt: string;
}

export interface CreateAppointmentRequest {
  branchId: string;
  customerName: string;
  customerEmail: string;
  customerPhone: string;
  date: string;
  startTime: string;
  notes?: string;
}

export interface CancelAppointmentRequest {
  expectedVersion: number;
}

/** Shape of an RFC 7807 problem+json error returned by the API. */
export interface ApiProblem {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
  errors?: { field: string; message: string }[];
}
