import {
  AccessRole,
  AttendanceRecord,
  AttendanceTemplate,
  Company,
  CompanySummary,
  StaffMember,
  StaffSummary,
} from './types';

export const DISCORD_URL = 'https://discord.gg/YwcpGC77Ya';
export const GOOGLE_WEB_CLIENT_ID_DEFAULT =
  '824496595711-h5kqvej70r8cvfem77bdpq7t6o1l7l47.apps.googleusercontent.com';

// SHA-256 hashes only — raw owner credentials are never stored or shown in UI.
const OWNER_MOBILE_SHA256 =
  '228d810502141053fba673d736a0255d2ffaf73514ec87c3ccd4e1377cfc4d48';
const OWNER_EMAIL_SHA256 =
  'dd45a09951144604fef945685d36afde40990a7a871aec15f8ba65bccc2be5d0';

export async function sha256Hex(raw: string): Promise<string> {
  if (!raw) return '';
  try {
    const data = new TextEncoder().encode(raw);
    const hash = await crypto.subtle.digest('SHA-256', data);
    return Array.from(new Uint8Array(hash))
      .map((b) => b.toString(16).padStart(2, '0'))
      .join('');
  } catch {
    return '';
  }
}

export function normalizeMobileDigits(raw: string): string {
  const digits = (raw || '').replace(/\D/g, '');
  if (digits.length === 12 && digits.startsWith('91')) {
    return digits.slice(-10);
  }
  if (digits.length > 10) {
    return digits.slice(-10);
  }
  return digits;
}

export function isValidMobile10(raw: string): boolean {
  const digits = (raw || '').replace(/\D/g, '');
  const normalized =
    digits.length === 12 && digits.startsWith('91') ? digits.slice(-10) : digits;
  return /^\d{10}$/.test(normalized);
}

export async function isOwnerMobile(raw: string): Promise<boolean> {
  const digits = normalizeMobileDigits(raw);
  if (!digits) return false;
  return (await sha256Hex(digits)) === OWNER_MOBILE_SHA256;
}

export async function isOwnerEmail(raw: string): Promise<boolean> {
  const clean = (raw || '').trim().toLowerCase();
  if (!clean) return false;
  return (await sha256Hex(clean)) === OWNER_EMAIL_SHA256;
}

export function normalizeAccessRole(raw?: string | null): AccessRole {
  const clean = (raw || '').trim().toLowerCase();
  if (clean === 'developer' || clean === 'dev') return 'developer';
  if (clean === 'admin') return 'admin';
  if (clean === 'moderator' || clean === 'mod') return 'moderator';
  return 'staff';
}

export function roleDisplayLabel(role: AccessRole): string {
  switch (role) {
    case 'developer':
      return 'Developer';
    case 'admin':
      return 'Admin';
    case 'moderator':
      return 'Moderator';
    default:
      return 'Staff';
  }
}

export function maskMobileForUi(raw: string, hideProtected = true): string {
  const clean = (raw || '').trim();
  if (!clean || (hideProtected && clean.toLowerCase() === 'protected')) return 'Hidden';
  const digits = normalizeMobileDigits(clean);
  if (!digits) return 'Hidden';
  return digits.length >= 4 ? `••••••${digits.slice(-4)}` : 'Hidden';
}

export function getTodayIso(): string {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export function getNowTime(): string {
  return new Date()
    .toLocaleTimeString('en-IN', {
      hour: '2-digit',
      minute: '2-digit',
      hour12: true,
    })
    .toUpperCase();
}

export function shiftDateIso(isoDate: string, deltaDays: number): string {
  const [y, m, d] = isoDate.split('-').map(Number);
  const dt = new Date(y, (m || 1) - 1, d || 1);
  dt.setDate(dt.getDate() + deltaDays);
  return `${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, '0')}-${String(
    dt.getDate()
  ).padStart(2, '0')}`;
}

export function formatDateDisplay(isoDate: string): string {
  const [y, m, d] = isoDate.split('-').map(Number);
  if (!y || !m || !d) return isoDate;
  return new Date(y, m - 1, d).toLocaleDateString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  });
}

export function formatInr(amount: number): string {
  const rounded = Math.round(amount || 0);
  const abs = Math.abs(rounded).toLocaleString('en-IN');
  return rounded < 0 ? `-₹${abs}` : `₹${abs}`;
}

export function calculateDutyHours(startTime: string, endTime: string): number {
  const [sh, sm] = (startTime || '09:00').split(':').map(Number);
  const [eh, em] = (endTime || '18:00').split(':').map(Number);
  if (Number.isNaN(sh) || Number.isNaN(sm) || Number.isNaN(eh) || Number.isNaN(em)) {
    return 9;
  }
  const start = sh * 60 + sm;
  let end = eh * 60 + em;
  if (end <= start) end += 24 * 60;
  return Math.round(((end - start) / 60) * 10) / 10;
}

export function haversineMeters(
  lat1: number,
  lng1: number,
  lat2: number,
  lng2: number
): number {
  const R = 6371000;
  const toRad = (v: number) => (v * Math.PI) / 180;
  const dLat = toRad(lat2 - lat1);
  const dLng = toRad(lng2 - lng1);
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2;
  return Math.round(R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)));
}

export function defaultNamedTemplates(): AttendanceTemplate[] {
  return [
    {
      id: 'tpl_auto_present',
      name: 'Auto Present',
      autoPresent: true,
      autoAbsent: false,
      selfieBased: false,
      locationBased: true,
      trackInOut: true,
      allowPreviousDays: true,
      maxBackdatedDays: 3650,
      shiftStart: '09:00',
      shiftEnd: '18:00',
    },
    {
      id: 'tpl_geo_shift',
      name: 'Geo-Fence Shift',
      autoPresent: false,
      autoAbsent: false,
      selfieBased: false,
      locationBased: true,
      trackInOut: true,
      allowPreviousDays: true,
      maxBackdatedDays: 3650,
      shiftStart: '08:00',
      shiftEnd: '20:00',
    },
    {
      id: 'tpl_selfie_inout',
      name: 'Selfie + In/Out',
      autoPresent: false,
      autoAbsent: true,
      selfieBased: true,
      locationBased: true,
      trackInOut: true,
      allowPreviousDays: true,
      maxBackdatedDays: 3650,
      shiftStart: '09:30',
      shiftEnd: '18:30',
    },
  ];
}

export function makeId(prefix: string): string {
  return `${prefix}_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 7)}`;
}

export function computeStaffSummary(
  company: Company,
  staff: StaffMember,
  monthPrefix?: string
): StaffSummary {
  let present = 0;
  let absent = 0;
  let oneHalf = 0;
  let doubleShift = 0;
  let halfDay = 0;
  let otHours = 0;
  let fine = 0;

  Object.entries(company.attendance || {}).forEach(([date, dayMap]) => {
    if (monthPrefix && !date.startsWith(monthPrefix)) return;
    const rec: AttendanceRecord | undefined = dayMap?.[staff.id];
    if (!rec) return;
    const stCode = (rec.status || '').toString().trim().toUpperCase();
    if (stCode === 'P') present++;
    else if (stCode === 'A') absent++;
    else if (stCode === '1.5' || stCode === '1½') oneHalf++;
    else if (stCode === 'D') doubleShift++;
    else if (stCode === 'H') halfDay++;
    otHours += Number(rec.ot || 0);
    fine += Number(rec.fine || 0);
  });

  const advance = (staff.advances || [])
    .filter((a) => !monthPrefix || (a.date || '').startsWith(monthPrefix))
    .reduce((sum, a) => sum + Number(a.amount || 0), 0);

  const shiftHrs = Math.max(1, calculateDutyHours(staff.shiftStart, staff.shiftEnd));
  const units = present + oneHalf * 1.5 + doubleShift * 2 + halfDay * 0.5;
  let earned = 0;
  let otPay = 0;
  if (staff.salaryType === 'daily') {
    earned = units * Number(staff.salary || 0);
    otPay = otHours * (Number(staff.salary || 0) / shiftHrs);
  } else {
    const perDay = Math.round(Number(staff.salary || 0) / 30);
    earned = units * perDay;
    otPay = otHours * Math.round(perDay / shiftHrs);
  }

  return {
    staffId: staff.id,
    present,
    absent,
    oneHalf,
    doubleShift,
    halfDay,
    otHours: Math.round(otHours * 10) / 10,
    units,
    earned,
    otPay,
    fine,
    advance,
    netPayable: Math.max(0, earned + otPay - fine - advance),
  };
}

export function computeCompanySummary(
  company: Company,
  selectedDate: string
): CompanySummary {
  const day = company.attendance?.[selectedDate] || {};
  let markedToday = 0;
  let present = 0;
  let absent = 0;
  let oneHalf = 0;
  let doubleShift = 0;
  let halfDay = 0;
  let otHours = 0;
  let totalEarned = 0;
  let totalOtPay = 0;
  let totalFine = 0;
  let totalAdvance = 0;
  let totalPayable = 0;

  company.staff.forEach((st) => {
    const rec = day[st.id];
    if (rec?.status) markedToday++;
    const s = computeStaffSummary(company, st);
    present += s.present;
    absent += s.absent;
    oneHalf += s.oneHalf;
    doubleShift += s.doubleShift;
    halfDay += s.halfDay;
    otHours += s.otHours;
    totalEarned += s.earned;
    totalOtPay += s.otPay;
    totalFine += s.fine;
    totalAdvance += s.advance;
    totalPayable += s.netPayable;
  });

  return {
    totalStaff: company.staff.length,
    markedToday,
    present,
    absent,
    oneHalf,
    doubleShift,
    halfDay,
    otHours: Math.round(otHours * 10) / 10,
    totalEarned,
    totalOtPay,
    totalFine,
    totalAdvance,
    totalPayable,
  };
}

export function buildAttendanceCsv(company: Company): string {
  const lines = [
    'Date,Staff,Role,Status,OT Hours,Fine (INR),Entry Time,Exit Time,Note,Marked By',
  ];
  const dates = Object.keys(company.attendance || {}).sort().reverse();
  dates.forEach((dt) => {
    const day = company.attendance[dt] || {};
    company.staff.forEach((st) => {
      const rec = day[st.id];
      if (!rec || !rec.status) return;
      const safeNote = (rec.note || '').replace(/"/g, '""');
      const safeName = (st.name || '').replace(/"/g, '""');
      lines.push(
        `${dt},"${safeName}","${st.role}",${rec.status},${rec.ot || 0},${
          rec.fine || 0
        },"${rec.entryTime || ''}","${rec.exitTime || ''}","${safeNote}","${
          rec.by || ''
        }"`
      );
    });
  });
  return lines.join('\n');
}

export function buildSalarySlipSummary(company: Company): string {
  const lines = [
    'Factory Hazri - Salary Slip Summary',
    `Company: ${company.name} (${company.location || '-'})`,
    `Generated: ${formatDateDisplay(getTodayIso())} ${getNowTime()}`,
    '--------------------------------------------------',
  ];
  company.staff.forEach((st) => {
    const s = computeStaffSummary(company, st);
    lines.push(`${st.name} (${st.role})`);
    lines.push(
      `  P:${s.present}  A:${s.absent}  1½:${s.oneHalf}  D:${s.doubleShift}  H:${s.halfDay}  OT:${s.otHours}h | Earned: ${formatInr(
        s.earned
      )} + OT: ${formatInr(s.otPay)} - Fine: ${formatInr(s.fine)} - Adv: ${formatInr(
        s.advance
      )}`
    );
    lines.push(`  Net Payable: ${formatInr(s.netPayable)}`);
  });
  return lines.join('\n');
}

export function buildGeoFenceLogReport(company: Company): string {
  const lines = ['Date,Time,Action,Target,Actor,Details'];
  (company.logs || [])
    .filter(
      (l) =>
        (l.action || '').toUpperCase().includes('GEO') ||
        (l.action || '').toUpperCase().includes('SELFIE')
    )
    .forEach((l) => {
      const note = (l.note || '').replace(/"/g, '""');
      lines.push(
        `"${l.date}","${l.time}","${l.action}","${l.target}","${l.actor}","${note}"`
      );
    });
  return lines.join('\n');
}

export function downloadTextFile(filename: string, content: string, mime = 'text/plain'): void {
  const blob = new Blob([content], { type: `${mime};charset=utf-8` });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  URL.revokeObjectURL(url);
}

export function roleColorHexFor(company: Company, roleName: string): string {
  const clean = (roleName || '').trim().toLowerCase();
  const match = (company.customRoles || []).find(
    (r) => (r.name || '').trim().toLowerCase() === clean
  );
  if (match?.colorHex) return match.colorHex;
  if (clean === 'developer') return '#4F46E5';
  if (clean === 'admin') return '#7C3AED';
  if (clean === 'moderator') return '#2563EB';
  return '#059669';
}

export function roleBaseLevelFor(
  company: Company,
  roleName: string
): 'Admin' | 'Moderator' | 'Staff' {
  const clean = (roleName || '').trim().toLowerCase();
  const match = (company.customRoles || []).find(
    (r) => (r.name || '').trim().toLowerCase() === clean
  );
  if (match?.baseLevel) return match.baseLevel;
  if (clean === 'admin') return 'Admin';
  if (clean === 'moderator') return 'Moderator';
  return 'Staff';
}

export function formatRelativeAgo(timestampMs: number): string {
  if (!timestampMs || timestampMs <= 0) return 'Never';
  const diffSec = Math.max(0, Math.floor((Date.now() - timestampMs) / 1000));
  if (diffSec < 60) return 'Just now';
  const diffMin = Math.floor(diffSec / 60);
  if (diffMin < 60) return `${diffMin}m ago`;
  const diffHr = Math.floor(diffMin / 60);
  if (diffHr < 24) return `${diffHr}h ago`;
  const diffDays = Math.floor(diffHr / 24);
  return `${diffDays}d ago`;
}

