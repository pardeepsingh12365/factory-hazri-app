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

export type AttendanceStatus = 'P' | 'H' | '1.5' | 'D' | 'A' | '';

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

export interface DiscordWebhookConfig {
  // Logs Webhook (live event alerts channel — bottom section)
  enabled: boolean;
  webhookUrl: string;
  logsUseEmbed: boolean;
  notifyAttendance: boolean;
  notifyGeoFence: boolean;
  notifyApprovals: boolean;
  notifyBroadcasts: boolean;
  notifyStaffChanges: boolean;
  notifyWorkTasks: boolean;
  includeActorName: boolean;
  includeTimestamp: boolean;
  // Report Webhook (daily hazri report channel — top section)
  reportEnabled: boolean;
  reportWebhookUrl: string;
  reportUseEmbed: boolean;
  reportEmbedColorHex: string;
  reportTitle: string;
  reportIncludeSummary: boolean;
  reportIncludeStaffList: boolean;
  reportIncludeOtFine: boolean;
  reportIncludeInOutTime: boolean;
  reportIncludeNotes: boolean;
  reportIncludeAbsentOnly: boolean;
  reportIncludeFooter: boolean;
  reportMentionEveryone: boolean;
}

export const DEFAULT_DISCORD_WEBHOOK_CONFIG: DiscordWebhookConfig = {
  enabled: false,
  webhookUrl: '',
  logsUseEmbed: true,
  notifyAttendance: true,
  notifyGeoFence: true,
  notifyApprovals: true,
  notifyBroadcasts: true,
  notifyStaffChanges: false,
  notifyWorkTasks: false,
  includeActorName: true,
  includeTimestamp: true,
  reportEnabled: false,
  reportWebhookUrl: '',
  reportUseEmbed: true,
  reportEmbedColorHex: '#2563EB',
  reportTitle: 'Daily Attendance Report',
  reportIncludeSummary: true,
  reportIncludeStaffList: true,
  reportIncludeOtFine: true,
  reportIncludeInOutTime: true,
  reportIncludeNotes: false,
  reportIncludeAbsentOnly: false,
  reportIncludeFooter: true,
  reportMentionEveryone: false,
};

export interface StaffLocation {
  lat: number;
  lng: number;
  accuracyMeters: number;
  distanceMeters: number;
  insideSite: boolean;
  updatedAtMs: number;
  updatedTime: string;
  source: string;
  requestedAtMs: number;
}

export interface RoleConfig {
  id: string;
  name: string;
  colorHex: string;
  baseLevel: 'Admin' | 'Moderator' | 'Staff';
  isSystem?: boolean;
}

export const ROLE_COLOR_PALETTE: Array<{ hex: string; label: string }> = [
  { hex: '#2563EB', label: 'Blue' },
  { hex: '#4F46E5', label: 'Indigo' },
  { hex: '#7C3AED', label: 'Purple' },
  { hex: '#C026D3', label: 'Fuchsia' },
  { hex: '#DB2777', label: 'Pink' },
  { hex: '#E11D48', label: 'Rose' },
  { hex: '#EA580C', label: 'Orange' },
  { hex: '#D97706', label: 'Amber' },
  { hex: '#059669', label: 'Emerald' },
  { hex: '#0D9488', label: 'Teal' },
  { hex: '#0284C7', label: 'Sky' },
  { hex: '#475569', label: 'Slate' },
];

export const DEFAULT_ROLE_CONFIGS: RoleConfig[] = [
  { id: 'role_admin', name: 'Admin', colorHex: '#7C3AED', baseLevel: 'Admin', isSystem: true },
  { id: 'role_moderator', name: 'Moderator', colorHex: '#2563EB', baseLevel: 'Moderator', isSystem: true },
  { id: 'role_staff', name: 'Staff', colorHex: '#059669', baseLevel: 'Staff', isSystem: true },
];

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
  discordWebhook?: DiscordWebhookConfig;
  staffLocations?: Record<string, StaffLocation>;
  customRoles?: RoleConfig[];
}

export interface StaffSummary {
  staffId: string;
  present: number;
  absent: number;
  oneHalf: number;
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
  oneHalf: number;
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
