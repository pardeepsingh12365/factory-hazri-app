export type AccessRole = 'developer' | 'admin' | 'moderator' | 'staff';

export type AppScreen =
  | 'home'
  | 'attendance'
  | 'staff'
  | 'profile'
  | 'self'
  | 'locations'
  | 'reports'
  | 'approvals'
  | 'admins'
  | 'logs'
  | 'settings';

export type GateStep =
  | 'loading'
  | 'config_missing'
  | 'offline'
  | 'auth'
  | 'verify_profile'
  | 'create_company'
  | 'select_company'
  | 'app';

export type AttendanceStatus = 'P' | 'H' | 'D' | 'A' | '';

export interface UserProfile {
  uid: string;
  name: string;
  email: string;
  emailVerified: boolean;
  phone: string;
  role: AccessRole;
  companyId: string;
  updatedAt?: number;
  isOwner?: boolean;
}

export interface GeoFenceConfig {
  lat: number;
  lng: number;
  radiusMeters: number;
  insideSite: boolean;
}

export interface AttendanceTemplate {
  id: string;
  name: string;
  autoPresent: boolean;
  autoAbsent: boolean;
  selfieBased: boolean;
  locationBased: boolean;
  trackInOut: boolean;
  allowPreviousDays: boolean;
  maxBackdatedDays: number;
  shiftStart: string;
  shiftEnd: string;
}

export interface AdvanceEntry {
  id: string;
  date: string;
  amount: number;
  note: string;
  addedBy: string;
}

export interface StaffMember {
  id: string;
  uid: string;
  name: string;
  phone: string;
  role: string;
  dept: string;
  salaryType: 'salary' | 'daily' | 'contract';
  salary: number;
  shiftStart: string;
  shiftEnd: string;
  templateId: string;
  geoEnabled: boolean;
  selfieRequired: boolean;
  trackInOut: boolean;
  advances: AdvanceEntry[];
}

export interface AttendanceRecord {
  status: AttendanceStatus;
  ot: number;
  fine: number;
  note: string;
  entryTime: string;
  exitTime: string;
  selfiePath: string;
  selfieMode: string;
  by: string;
  time: string;
}

export interface AdminUser {
  id: string;
  uid: string;
  name: string;
  phone: string;
  role: string;
}

export interface ApprovalRequest {
  id: string;
  staffId: string;
  staffName: string;
  type: string;
  amount: string;
  date: string;
  note: string;
  status: 'Pending' | 'Approved' | 'Rejected' | string;
}

export interface AuditLogEntry {
  id: string;
  action: string;
  target: string;
  actor: string;
  date: string;
  time: string;
  note: string;
}

export interface Company {
  id: string;
  name: string;
  location: string;
  creatorUid: string;
  geoFence: GeoFenceConfig;
  templates: AttendanceTemplate[];
  activeTemplateId: string;
  roleForUser: 'Admin' | 'Moderator' | 'Staff';
  shifts: string;
  staff: StaffMember[];
  attendance: Record<string, Record<string, AttendanceRecord>>;
  admins: AdminUser[];
  moderators: AdminUser[];
  approvals: ApprovalRequest[];
  logs: AuditLogEntry[];
}

export interface StaffSummary {
  staffId: string;
  present: number;
  absent: number;
  doubleShift: number;
  halfDay: number;
  otHours: number;
  units: number;
  earned: number;
  otPay: number;
  fine: number;
  advance: number;
  netPayable: number;
}

export interface CompanySummary {
  totalStaff: number;
  markedToday: number;
  present: number;
  absent: number;
  doubleShift: number;
  halfDay: number;
  otHours: number;
  totalEarned: number;
  totalOtPay: number;
  totalFine: number;
  totalAdvance: number;
  totalPayable: number;
}

export interface ToastNotice {
  id: number;
  message: string;
  tone: 'success' | 'error' | 'info';
}
