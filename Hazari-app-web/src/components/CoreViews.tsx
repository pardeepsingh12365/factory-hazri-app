import React, { useMemo, useState } from 'react';
import {
  ArrowLeft,
  CalendarDays,
  ChevronLeft,
  ChevronRight,
  Clock,
  Contact,
  Edit3,
  Eye,
  FileBarChart2,
  List,
  MapPin,
  Plus,
  Search,
  Send,
  ShieldCheck,
  Trash2,
  Users,
  Wallet,
} from 'lucide-react';
import {
  AppScreen,
  AttendanceRecord,
  AttendanceStatus,
  Company,
  StaffMember,
} from '../types';
import {
  computeCompanySummary,
  computeStaffSummary,
  formatDateDisplay,
  formatInr,
  getTodayIso,
  isValidMobile10,
  maskMobileForUi,
  normalizeMobileDigits,
  roleColorHexFor,
} from '../utils';
import { Modal, StatChip } from './ui';

type ContactsPickerNavigator = Navigator & {
  contacts?: {
    select: (
      props: string[],
      opts?: { multiple?: boolean }
    ) => Promise<Array<{ name?: string[]; tel?: string[] }>>;
  };
};

async function pickBrowserContact(): Promise<{ name: string; phone: string } | null> {
  const nav = navigator as ContactsPickerNavigator;
  if (!nav.contacts?.select) return null;
  try {
    const picked = await nav.contacts.select(['name', 'tel'], { multiple: false });
    const first = picked?.[0];
    if (!first) return null;
    const rawTel = first.tel?.[0] || '';
    const name = first.name?.[0] || '';
    return { name, phone: normalizeMobileDigits(rawTel) };
  } catch {
    return null;
  }
}

export const supportsBrowserContactPicker = (): boolean =>
  typeof navigator !== 'undefined' &&
  Boolean((navigator as ContactsPickerNavigator).contacts?.select);

// --- Dashboard View ---

export const DashboardView: React.FC<{
  company: Company;
  selectedDate: string;
  canManage: boolean;
  isAdmin: boolean;
  onNavigate: (screen: AppScreen) => void;
}> = ({ company, selectedDate, canManage, isAdmin, onNavigate }) => {
  const summary = useMemo(
    () => computeCompanySummary(company, selectedDate),
    [company, selectedDate]
  );
  const pendingApprovals = useMemo(
    () => company.approvals.filter((a) => a.status === 'Pending').length,
    [company.approvals]
  );

  return (
    <div className="space-y-5">
      <div className="rounded-2xl bg-gradient-to-br from-brand-600 via-brand-700 to-indigo-700 text-white p-5 sm:p-6 shadow-lg">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-blue-100">
              {company.location || 'Factory Workspace'} • {company.shifts}
            </p>
            <h2 className="mt-1 text-2xl font-extrabold">{company.name}</h2>
            <p className="mt-1 text-xs text-blue-100">
              Role: <span className="font-bold text-white">{company.roleForUser}</span> •{' '}
              Today: {formatDateDisplay(selectedDate)}
            </p>
          </div>
          <div className="rounded-xl bg-white/15 backdrop-blur px-3.5 py-2 text-right">
            <div className="text-[11px] text-blue-100 uppercase tracking-wide">
              Total Payable
            </div>
            <div className="text-lg font-extrabold font-mono">
              {formatInr(summary.totalPayable)}
            </div>
          </div>
        </div>
      </div>

      <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
        <StatChip
          label="Total Staff"
          value={summary.totalStaff}
          tone="brand"
          onClick={() => onNavigate('staff')}
        />
        <StatChip
          label="Marked Today"
          value={`${summary.markedToday}/${summary.totalStaff}`}
          tone="emerald"
          onClick={() => onNavigate('attendance')}
        />
        <StatChip
          label="Present (All)"
          value={summary.present}
          tone="emerald"
          onClick={() => onNavigate('reports')}
        />
        <StatChip
          label="Absent (All)"
          value={summary.absent}
          tone="rose"
          onClick={() => onNavigate('reports')}
        />
        <StatChip label="Half Day (H)" value={summary.halfDay} tone="amber" />
        <StatChip label="1½ Shift" value={summary.oneHalf} tone="teal" />
        <StatChip label="Double (D)" value={summary.doubleShift} tone="indigo" />
        <StatChip label="Total OT" value={`${summary.otHours}h`} tone="neutral" />
        <StatChip
          label="Pending Req."
          value={pendingApprovals}
          tone={pendingApprovals > 0 ? 'amber' : 'neutral'}
          onClick={() => onNavigate('approvals')}
        />
      </div>

      <div>
        <h3 className="text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400 mb-3">
          Quick Actions
        </h3>
        <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
          {[
            {
              label: 'Attendance (P/H/1½/D/A)',
              sub: 'Mark daily hazri',
              icon: CalendarDays,
              screen: 'attendance' as AppScreen,
              show: true,
              color: 'text-emerald-600 bg-emerald-50 dark:bg-emerald-950/50',
            },
            {
              label: 'Staff Directory',
              sub: `${company.staff.length} workers`,
              icon: Users,
              screen: 'staff' as AppScreen,
              show: canManage,
              color: 'text-brand-600 bg-brand-50 dark:bg-brand-950/50',
            },
            {
              label: 'Reports & Salary',
              sub: 'Summary & CSV',
              icon: FileBarChart2,
              screen: 'reports' as AppScreen,
              show: canManage,
              color: 'text-indigo-600 bg-indigo-50 dark:bg-indigo-950/50',
            },
            {
              label: 'Geo-Fence Site',
              sub: `${company.geoFence.radiusMeters}m radius`,
              icon: MapPin,
              screen: 'locations' as AppScreen,
              show: canManage,
              color: 'text-amber-600 bg-amber-50 dark:bg-amber-950/50',
            },
            {
              label: 'Admins & Mods',
              sub: `${company.admins.length}A / ${company.moderators.length}M`,
              icon: ShieldCheck,
              screen: 'admins' as AppScreen,
              show: isAdmin,
              color: 'text-rose-600 bg-rose-50 dark:bg-rose-950/50',
            },
            {
              label: 'Audit Logs',
              sub: `${company.logs.length} events`,
              icon: Clock,
              screen: 'logs' as AppScreen,
              show: canManage,
              color: 'text-slate-700 bg-slate-100 dark:bg-slate-800 dark:text-slate-200',
            },
          ]
            .filter((item) => item.show)
            .map((item) => (
              <button
                key={item.label}
                type="button"
                onClick={() => onNavigate(item.screen)}
                className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 text-left hover:border-brand-400 transition shadow-sm"
              >
                <div
                  className={`h-10 w-10 rounded-xl flex items-center justify-center mb-3 ${item.color}`}
                >
                  <item.icon className="h-5 w-5" />
                </div>
                <div className="text-sm font-bold text-slate-900 dark:text-white">
                  {item.label}
                </div>
                <div className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
                  {item.sub}
                </div>
              </button>
            ))}
        </div>
      </div>

      {company.logs.length > 0 && (
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4">
          <div className="flex items-center justify-between mb-3">
            <h3 className="text-sm font-bold text-slate-900 dark:text-white">
              Recent Activity
            </h3>
            {canManage && (
              <button
                type="button"
                onClick={() => onNavigate('logs')}
                className="text-xs font-semibold text-brand-600 dark:text-blue-400 hover:underline"
              >
                View all
              </button>
            )}
          </div>
          <div className="space-y-2">
            {company.logs.slice(0, 5).map((l) => (
              <div
                key={l.id}
                className="flex items-start justify-between gap-2 text-xs border-b border-slate-100 dark:border-slate-800 pb-2 last:border-0 last:pb-0"
              >
                <div className="min-w-0">
                  <span className="font-bold text-slate-800 dark:text-slate-100">
                    {l.action}
                  </span>{' '}
                  <span className="text-slate-500 dark:text-slate-400">
                    • {l.target} ({l.note || l.actor})
                  </span>
                </div>
                <span className="text-[11px] font-mono text-slate-400 shrink-0">
                  {l.time}
                </span>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};

// --- Attendance View (P / H / 1½ / D / A) ---

export const AttendanceView: React.FC<{
  company: Company;
  selectedDate: string;
  canManage: boolean;
  busy: boolean;
  onShiftDate: (delta: number) => void;
  onPickDate: (iso: string) => void;
  onMarkStatus: (staffId: string, status: AttendanceStatus) => void;
  onSaveDetail: (
    staffId: string,
    patch: {
      status: AttendanceStatus;
      ot: number;
      fine: number;
      entryTime: string;
      exitTime: string;
      note: string;
    }
  ) => Promise<boolean>;
  onOpenStaff: (staffId: string) => void;
  onSendReportWebhook?: () => Promise<void>;
}> = ({
  company,
  selectedDate,
  canManage,
  busy,
  onShiftDate,
  onPickDate,
  onMarkStatus,
  onSaveDetail,
  onOpenStaff,
  onSendReportWebhook,
}) => {
  const [query, setQuery] = useState('');
  const [editStaff, setEditStaff] = useState<StaffMember | null>(null);
  const [dStatus, setDStatus] = useState<AttendanceStatus>('P');
  const [dOt, setDOt] = useState('0');
  const [dFine, setDFine] = useState('0');
  const [dEntry, setDEntry] = useState('09:00');
  const [dExit, setDExit] = useState('18:00');
  const [dNote, setDNote] = useState('');

  const todayIso = getTodayIso();
  const isTodayOrFuture = selectedDate >= todayIso;
  const dayMap = company.attendance?.[selectedDate] || {};

  const daySummary = useMemo(() => {
    let marked = 0;
    let p = 0;
    let h = 0;
    let oneHalf = 0;
    let d = 0;
    let a = 0;
    let ot = 0;
    company.staff.forEach((st) => {
      const rec = dayMap[st.id];
      const stCode = (rec?.status || '').toString().trim().toUpperCase();
      if (!stCode) return;
      marked++;
      if (stCode === 'P') p++;
      else if (stCode === 'H') h++;
      else if (stCode === '1.5' || stCode === '1½') oneHalf++;
      else if (stCode === 'D') d++;
      else if (stCode === 'A') a++;
      ot += Number(rec?.ot || 0);
    });
    return { marked, p, h, oneHalf, d, a, ot: Math.round(ot * 10) / 10 };
  }, [company.staff, dayMap]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return company.staff.filter(
      (s) =>
        !q ||
        s.name.toLowerCase().includes(q) ||
        s.role.toLowerCase().includes(q) ||
        s.dept.toLowerCase().includes(q)
    );
  }, [company.staff, query]);

  const openEdit = (st: StaffMember) => {
    const rec = dayMap[st.id];
    setEditStaff(st);
    const rawSt = (rec?.status || '').toString().trim();
    setDStatus((rawSt === '1½' ? '1.5' : (rawSt as AttendanceStatus)) || 'P');
    setDOt(String(rec?.ot ?? 0));
    setDFine(String(rec?.fine ?? 0));
    setDEntry(rec?.entryTime || st.shiftStart || '09:00');
    setDExit(rec?.exitTime || st.shiftEnd || '18:00');
    setDNote(rec?.note || '');
  };

  return (
    <div className="space-y-4">
      {/* Date Stepper (future dates strictly locked) */}
      <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-3 flex items-center justify-between gap-2 shadow-sm">
        <button
          type="button"
          onClick={() => onShiftDate(-1)}
          className="tap-target rounded-xl border border-slate-200 dark:border-slate-700 flex items-center justify-center hover:bg-slate-50 dark:hover:bg-slate-800"
          aria-label="Previous day"
        >
          <ChevronLeft className="h-5 w-5" />
        </button>

        <div className="flex flex-col items-center">
          <input
            type="date"
            max={todayIso}
            value={selectedDate}
            onChange={(e) => {
              const v = e.target.value;
              if (v && v <= todayIso) onPickDate(v);
            }}
            className="text-sm font-bold text-slate-900 dark:text-white bg-transparent text-center cursor-pointer"
          />
          <span className="text-[11px] font-medium text-slate-500 dark:text-slate-400">
            {selectedDate === todayIso
              ? 'Today (future dates locked)'
              : formatDateDisplay(selectedDate)}
          </span>
        </div>

        <button
          type="button"
          disabled={isTodayOrFuture}
          onClick={() => onShiftDate(1)}
          className="tap-target rounded-xl border border-slate-200 dark:border-slate-700 flex items-center justify-center hover:bg-slate-50 dark:hover:bg-slate-800 disabled:opacity-35 disabled:cursor-not-allowed"
          aria-label="Next day"
        >
          <ChevronRight className="h-5 w-5" />
        </button>
      </div>

      {/* Top Total Summary Card */}
      <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 shadow-sm">
        <div className="text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400 mb-2.5">
          Attendance Summary • {formatDateDisplay(selectedDate)}
        </div>
        <div className="grid grid-cols-3 sm:grid-cols-7 gap-2">
          <StatChip
            label="Marked"
            value={`${daySummary.marked}/${company.staff.length}`}
            tone="brand"
          />
          <StatChip label="P" value={daySummary.p} tone="emerald" />
          <StatChip label="H" value={daySummary.h} tone="amber" />
          <StatChip label="1½" value={daySummary.oneHalf} tone="teal" />
          <StatChip label="D" value={daySummary.d} tone="indigo" />
          <StatChip label="A" value={daySummary.a} tone="rose" />
          <StatChip label="OT" value={`${daySummary.ot}h`} tone="neutral" />
        </div>
      </div>

      {/* Search */}
      <div className="relative">
        <Search className="h-4 w-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
        <input
          type="text"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="Search staff by name, role, or department..."
          className="w-full rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 pl-10 pr-4 py-3 text-sm"
        />
      </div>

      {/* Staff Attendance List */}
      {filtered.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 dark:border-slate-700 p-8 text-center text-sm text-slate-500">
          No staff members found. Add staff from the Staff Directory first.
        </div>
      ) : (
        <div className="space-y-2.5">
          {filtered.map((st) => {
            const rec = dayMap[st.id];
            const activeStatus = (rec?.status || '').toString().trim();
            return (
              <div
                key={st.id}
                className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-3.5 sm:p-4 shadow-sm"
              >
                <div className="flex items-center justify-between gap-2">
                  <button
                    type="button"
                    onClick={() => onOpenStaff(st.id)}
                    className="text-left min-w-0 flex-1 hover:opacity-80"
                  >
                    <div className="font-bold text-slate-900 dark:text-white truncate">
                      {st.name}
                    </div>
                    <div className="text-xs text-slate-500 dark:text-slate-400">
                      {st.role} • {st.dept} • {st.shiftStart}-{st.shiftEnd}
                    </div>
                  </button>
                  {canManage && (
                    <button
                      type="button"
                      onClick={() => openEdit(st)}
                      className="tap-target px-2.5 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold text-slate-600 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800 inline-flex items-center gap-1"
                    >
                      <Edit3 className="h-3.5 w-3.5" /> Details
                    </button>
                  )}
                </div>

                <div className="mt-3 grid grid-cols-5 gap-1.5 sm:gap-2">
                  {(['P', 'H', '1.5', 'D', 'A'] as AttendanceStatus[]).map((code) => {
                    const normActive =
                      activeStatus === '1½' ? '1.5' : activeStatus;
                    const active = normActive === code;
                    const cls =
                      code === 'P'
                        ? active
                          ? 'bg-emerald-600 text-white border-emerald-600'
                          : 'bg-emerald-50/70 text-emerald-700 border-emerald-200 dark:bg-emerald-950/30 dark:text-emerald-300 dark:border-emerald-900'
                        : code === 'H'
                        ? active
                          ? 'bg-amber-500 text-white border-amber-500'
                          : 'bg-amber-50/70 text-amber-700 border-amber-200 dark:bg-amber-950/30 dark:text-amber-300 dark:border-amber-900'
                        : code === '1.5'
                        ? active
                          ? 'bg-teal-600 text-white border-teal-600'
                          : 'bg-teal-50/70 text-teal-700 border-teal-200 dark:bg-teal-950/30 dark:text-teal-300 dark:border-teal-900'
                        : code === 'D'
                        ? active
                          ? 'bg-indigo-600 text-white border-indigo-600'
                          : 'bg-indigo-50/70 text-indigo-700 border-indigo-200 dark:bg-indigo-950/30 dark:text-indigo-300 dark:border-indigo-900'
                        : active
                        ? 'bg-rose-600 text-white border-rose-600'
                        : 'bg-rose-50/70 text-rose-700 border-rose-200 dark:bg-rose-950/30 dark:text-rose-300 dark:border-rose-900';

                    const shortLabel = code === '1.5' ? '1½' : code;
                    const fullSuffix =
                      code === 'P'
                        ? ' • Present'
                        : code === 'H'
                        ? ' • Half'
                        : code === '1.5'
                        ? ' • 1.5x'
                        : code === 'D'
                        ? ' • Double'
                        : ' • Absent';
                    return (
                      <button
                        key={code}
                        type="button"
                        disabled={busy || !canManage || selectedDate > todayIso}
                        onClick={() => onMarkStatus(st.id, code)}
                        className={`tap-target rounded-xl border text-xs font-extrabold transition disabled:opacity-50 ${cls}`}
                      >
                        {shortLabel}
                        <span className="hidden sm:inline">{fullSuffix}</span>
                      </button>
                    );
                  })}
                </div>

                {(rec?.ot || rec?.fine || rec?.note || rec?.time) && (
                  <div className="mt-2.5 flex flex-wrap items-center gap-x-3 gap-y-1 text-[11px] text-slate-500 dark:text-slate-400">
                    {Number(rec.ot) > 0 && <span>OT: {rec.ot}h</span>}
                    {Number(rec.fine) > 0 && (
                      <span className="text-rose-600 dark:text-rose-400">
                        Fine: {formatInr(rec.fine)}
                      </span>
                    )}
                    {rec.note && <span>Note: {rec.note}</span>}
                    {rec.time && <span className="ml-auto font-mono">{rec.time}</span>}
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}

      {canManage && company.staff.length > 0 && onSendReportWebhook && (
        <div className="space-y-1.5 pt-2">
          <button
            type="button"
            disabled={busy}
            onClick={() => void onSendReportWebhook()}
            className="tap-target w-full inline-flex items-center justify-center gap-2 rounded-2xl bg-indigo-600 hover:bg-indigo-700 text-white font-extrabold text-sm py-3.5 shadow-sm disabled:opacity-50"
          >
            <Send className="h-4 w-4" /> -&gt; webhook
          </button>
          {!company.discordWebhook?.reportWebhookUrl?.trim() && (
            <p className="text-[11px] text-slate-500 text-center">
              Configure Report Webhook URL in Settings → Discord Webhook
            </p>
          )}
        </div>
      )}

      {editStaff && (
        <Modal
          title={`Attendance Details — ${editStaff.name}`}
          subtitle={formatDateDisplay(selectedDate)}
          onClose={() => setEditStaff(null)}
        >
          <form
            className="space-y-4"
            onSubmit={async (e) => {
              e.preventDefault();
              const ok = await onSaveDetail(editStaff.id, {
                status: dStatus,
                ot: Number(dOt) || 0,
                fine: Number(dFine) || 0,
                entryTime: dEntry,
                exitTime: dExit,
                note: dNote.trim(),
              });
              if (ok) setEditStaff(null);
            }}
          >
            <div>
              <label className="block text-xs font-semibold mb-1.5">Status</label>
              <div className="grid grid-cols-5 gap-2">
                {(['P', 'H', '1.5', 'D', 'A'] as AttendanceStatus[]).map((c) => (
                  <button
                    key={c}
                    type="button"
                    onClick={() => setDStatus(c)}
                    className={`tap-target rounded-xl border text-xs font-bold ${
                      dStatus === c
                        ? c === '1.5'
                          ? 'bg-teal-600 text-white border-teal-600'
                          : 'bg-brand-600 text-white border-brand-600'
                        : 'border-slate-300 dark:border-slate-700'
                    }`}
                  >
                    {c === '1.5' ? '1½' : c}
                  </button>
                ))}
              </div>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-semibold mb-1">OT Hours</label>
                <input
                  type="number"
                  step="0.5"
                  min="0"
                  value={dOt}
                  onChange={(e) => setDOt(e.target.value)}
                  className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold mb-1">Fine (INR)</label>
                <input
                  type="number"
                  min="0"
                  value={dFine}
                  onChange={(e) => setDFine(e.target.value)}
                  className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold mb-1">Entry Time</label>
                <input
                  type="time"
                  value={dEntry}
                  onChange={(e) => setDEntry(e.target.value)}
                  className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold mb-1">Exit Time</label>
                <input
                  type="time"
                  value={dExit}
                  onChange={(e) => setDExit(e.target.value)}
                  className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
                />
              </div>
            </div>
            <div>
              <label className="block text-xs font-semibold mb-1">Note</label>
              <textarea
                rows={2}
                value={dNote}
                onChange={(e) => setDNote(e.target.value)}
                className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
              />
            </div>
            <button
              type="submit"
              disabled={busy}
              className="tap-target w-full rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-sm py-3 disabled:opacity-60"
            >
              {busy ? 'Saving to Server...' : 'Save Attendance Details'}
            </button>
          </form>
        </Modal>
      )}
    </div>
  );
};

// --- Staff Directory View ---

export const StaffListView: React.FC<{
  company: Company;
  canManage: boolean;
  busy: boolean;
  onAddStaff: (staff: Omit<StaffMember, 'id' | 'advances'>) => Promise<boolean>;
  onUpdateStaff: (staff: StaffMember) => Promise<boolean>;
  onDeleteStaff: (staffId: string) => Promise<boolean>;
  onOpenStaff: (staffId: string) => void;
}> = ({
  company,
  canManage,
  busy,
  onAddStaff,
  onUpdateStaff,
  onDeleteStaff,
  onOpenStaff,
}) => {
  const [query, setQuery] = useState('');
  const [showAdd, setShowAdd] = useState(false);
  const [editing, setEditing] = useState<StaffMember | null>(null);
  const [confirmDelete, setConfirmDelete] = useState<StaffMember | null>(null);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return company.staff.filter(
      (s) =>
        !q ||
        s.name.toLowerCase().includes(q) ||
        s.role.toLowerCase().includes(q) ||
        s.dept.toLowerCase().includes(q) ||
        s.phone.includes(q)
    );
  }, [company.staff, query]);

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center gap-2">
        <div className="relative flex-1 min-w-[200px]">
          <Search className="h-4 w-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search staff..."
            className="w-full rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 pl-10 pr-4 py-3 text-sm"
          />
        </div>
        {canManage && (
          <button
            type="button"
            onClick={() => setShowAdd(true)}
            className="tap-target inline-flex items-center gap-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-sm px-4 py-3 shadow-sm"
          >
            <Plus className="h-4 w-4" /> Add Staff
          </button>
        )}
      </div>

      {filtered.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 dark:border-slate-700 p-8 text-center text-sm text-slate-500">
          No staff members yet.
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
          {filtered.map((st) => {
            const sum = computeStaffSummary(company, st);
            return (
              <div
                key={st.id}
                className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 shadow-sm flex flex-col gap-3"
              >
                <div className="flex items-start justify-between gap-2">
                  <button
                    type="button"
                    onClick={() => onOpenStaff(st.id)}
                    className="text-left min-w-0 flex-1 hover:opacity-80"
                  >
                    <div className="font-bold text-slate-900 dark:text-white truncate">
                      {st.name}
                    </div>
                    <div className="text-xs text-slate-500 dark:text-slate-400 flex items-center gap-1.5 flex-wrap mt-0.5">
                      <span
                        className="rounded-md px-1.5 py-0.5 text-[10px] font-bold"
                        style={{
                          color: roleColorHexFor(company, st.role),
                          backgroundColor: `${roleColorHexFor(company, st.role)}1F`,
                        }}
                      >
                        {st.role}
                      </span>
                      <span>• {st.dept}</span>
                    </div>
                    <div className="text-xs font-mono text-slate-500 mt-0.5">
                      {maskMobileForUi(st.phone)} • {formatInr(st.salary)}/
                      {st.salaryType === 'daily' ? 'day' : 'mo'}
                    </div>
                  </button>
                  {canManage && (
                    <div className="flex items-center gap-1">
                      <button
                        type="button"
                        onClick={() => setEditing(st)}
                        aria-label={`Edit ${st.name}`}
                        className="tap-target rounded-xl text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 flex items-center justify-center"
                      >
                        <Edit3 className="h-4 w-4" />
                      </button>
                      <button
                        type="button"
                        onClick={() => setConfirmDelete(st)}
                        aria-label={`Delete ${st.name}`}
                        className="tap-target rounded-xl text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/40 flex items-center justify-center"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </div>
                  )}
                </div>

                <button
                  type="button"
                  onClick={() => onOpenStaff(st.id)}
                  className="grid grid-cols-5 gap-1.5 text-center text-[11px]"
                >
                  <div className="rounded-lg bg-emerald-50 dark:bg-emerald-950/40 text-emerald-700 dark:text-emerald-300 py-1 font-bold">
                    P:{sum.present}
                  </div>
                  <div className="rounded-lg bg-amber-50 dark:bg-amber-950/40 text-amber-700 dark:text-amber-300 py-1 font-bold">
                    H:{sum.halfDay}
                  </div>
                  <div className="rounded-lg bg-teal-50 dark:bg-teal-950/40 text-teal-700 dark:text-teal-300 py-1 font-bold">
                    1½:{sum.oneHalf}
                  </div>
                  <div className="rounded-lg bg-indigo-50 dark:bg-indigo-950/40 text-indigo-700 dark:text-indigo-300 py-1 font-bold">
                    D:{sum.doubleShift}
                  </div>
                  <div className="rounded-lg bg-slate-100 dark:bg-slate-800 text-slate-800 dark:text-slate-100 py-1 font-mono font-bold truncate px-1">
                    {formatInr(sum.netPayable)}
                  </div>
                </button>
              </div>
            );
          })}
        </div>
      )}

      {(showAdd || editing) && (
        <StaffFormModal
          title={editing ? `Edit Staff — ${editing.name}` : 'Add New Staff'}
          initial={editing || undefined}
          busy={busy}
          onClose={() => {
            setShowAdd(false);
            setEditing(null);
          }}
          onSubmit={async (vals) => {
            const ok = editing
              ? await onUpdateStaff({ ...editing, ...vals })
              : await onAddStaff(vals);
            if (ok) {
              setShowAdd(false);
              setEditing(null);
            }
          }}
        />
      )}

      {confirmDelete && (
        <Modal
          title="Delete Staff Member?"
          subtitle="This updates Firestore immediately for all devices."
          onClose={() => setConfirmDelete(null)}
          maxWidthClass="max-w-sm"
        >
          <p className="text-sm text-slate-600 dark:text-slate-300">
            Remove <strong>{confirmDelete.name}</strong> from {company.name}?
          </p>
          <div className="mt-5 flex gap-2">
            <button
              type="button"
              onClick={() => setConfirmDelete(null)}
              className="tap-target flex-1 rounded-xl border border-slate-300 dark:border-slate-700 font-semibold text-sm"
            >
              Cancel
            </button>
            <button
              type="button"
              disabled={busy}
              onClick={async () => {
                const ok = await onDeleteStaff(confirmDelete.id);
                if (ok) setConfirmDelete(null);
              }}
              className="tap-target flex-1 rounded-xl bg-rose-600 hover:bg-rose-700 text-white font-bold text-sm disabled:opacity-60"
            >
              Delete
            </button>
          </div>
        </Modal>
      )}
    </div>
  );
};

const StaffFormModal: React.FC<{
  title: string;
  initial?: StaffMember;
  busy: boolean;
  onClose: () => void;
  onSubmit: (vals: Omit<StaffMember, 'id' | 'advances'>) => void;
}> = ({ title, initial, busy, onClose, onSubmit }) => {
  const [name, setName] = useState(initial?.name || '');
  const [phone, setPhone] = useState(normalizeMobileDigits(initial?.phone || ''));
  const [role, setRole] = useState(initial?.role || 'Operator');
  const [dept, setDept] = useState(initial?.dept || 'Production');
  const [salaryType, setSalaryType] = useState<'salary' | 'daily' | 'contract'>(
    initial?.salaryType || 'salary'
  );
  const [salary, setSalary] = useState(
    initial?.salary && initial.salary > 0 ? String(initial.salary) : ''
  );
  const [shiftStart, setShiftStart] = useState(initial?.shiftStart || '09:00');
  const [shiftEnd, setShiftEnd] = useState(initial?.shiftEnd || '18:00');
  const [geoEnabled, setGeoEnabled] = useState(initial?.geoEnabled ?? true);
  const [error, setError] = useState('');

  const handleContactPick = async () => {
    const picked = await pickBrowserContact();
    if (!picked) {
      setError('Contact picker not supported on this browser.');
      return;
    }
    if (picked.name && !name.trim()) setName(picked.name);
    if (picked.phone) setPhone(picked.phone);
    setError('');
  };

  return (
    <Modal title={title} onClose={onClose}>
      <form
        className="space-y-3.5"
        onSubmit={(e) => {
          e.preventDefault();
          setError('');
          if (!name.trim()) {
            setError('Staff name is required.');
            return;
          }
          if (phone.trim() && !isValidMobile10(phone)) {
            setError('Enter a valid 10-digit mobile number or leave it blank.');
            return;
          }
          onSubmit({
            uid: initial?.uid || '',
            name: name.trim(),
            phone: phone.trim() ? normalizeMobileDigits(phone) : '',
            role: role.trim() || 'Operator',
            dept: dept.trim() || 'Production',
            salaryType,
            salary: salary.trim() ? Math.max(0, Number(salary) || 0) : 0,
            shiftStart,
            shiftEnd,
            templateId: initial?.templateId || '',
            geoEnabled,
            selfieRequired: initial?.selfieRequired || false,
            trackInOut: initial?.trackInOut ?? true,
          });
        }}
      >
        {supportsBrowserContactPicker() && (
          <button
            type="button"
            onClick={handleContactPick}
            className="w-full inline-flex items-center justify-center gap-2 rounded-xl border border-brand-300 dark:border-brand-700 text-brand-700 dark:text-blue-400 text-xs font-bold py-2.5 hover:bg-brand-50 dark:hover:bg-brand-950/30"
          >
            <Contact className="h-4 w-4" /> Pick from Phonebook
          </button>
        )}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <div>
            <label className="block text-xs font-semibold mb-1">Full Name *</label>
            <input
              type="text"
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold mb-1">10-Digit Mobile (Optional)</label>
            <input
              type="tel"
              inputMode="numeric"
              maxLength={12}
              value={phone}
              onChange={(e) => setPhone(e.target.value.replace(/\D/g, '').slice(0, 12))}
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm font-mono"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold mb-1">Role / Trade</label>
            <input
              type="text"
              value={role}
              onChange={(e) => setRole(e.target.value)}
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold mb-1">Department</label>
            <input
              type="text"
              value={dept}
              onChange={(e) => setDept(e.target.value)}
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold mb-1">Salary Type</label>
            <select
              value={salaryType}
              onChange={(e) =>
                setSalaryType(e.target.value as 'salary' | 'daily' | 'contract')
              }
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
            >
              <option value="salary">Monthly Salary</option>
              <option value="daily">Daily Wage</option>
              <option value="contract">Contract</option>
            </select>
          </div>
          <div>
            <label className="block text-xs font-semibold mb-1">Amount (INR, Optional)</label>
            <input
              type="number"
              min="0"
              value={salary}
              onChange={(e) => setSalary(e.target.value)}
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm font-mono"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold mb-1">Shift Start</label>
            <input
              type="time"
              value={shiftStart}
              onChange={(e) => setShiftStart(e.target.value)}
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold mb-1">Shift End</label>
            <input
              type="time"
              value={shiftEnd}
              onChange={(e) => setShiftEnd(e.target.value)}
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
            />
          </div>
        </div>
        <label className="flex items-center gap-2.5 text-xs font-medium text-slate-700 dark:text-slate-300 cursor-pointer pt-1">
          <input
            type="checkbox"
            checked={geoEnabled}
            onChange={(e) => setGeoEnabled(e.target.checked)}
            className="h-4 w-4 rounded border-slate-300 text-brand-600"
          />
          Require geo-fence check for this staff member
        </label>
        {error && (
          <div className="rounded-xl bg-rose-50 dark:bg-rose-950/50 border border-rose-200 dark:border-rose-900 px-3 py-2 text-xs text-rose-700 dark:text-rose-300">
            {error}
          </div>
        )}
        <button
          type="submit"
          disabled={busy}
          className="tap-target w-full rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-sm py-3 disabled:opacity-60"
        >
          {busy ? 'Saving to Firestore...' : initial ? 'Save Changes' : 'Add Staff'}
        </button>
      </form>
    </Modal>
  );
};

// --- Staff Profile & Salary / Advance View ---

export const StaffProfileView: React.FC<{
  company: Company;
  staff: StaffMember;
  canManage: boolean;
  isSelfView: boolean;
  busy: boolean;
  onBack?: () => void;
  onAddAdvance: (staffId: string, amount: number, note: string) => Promise<boolean>;
  onMarkStatusForDate: (
    dateIso: string,
    staffId: string,
    status: AttendanceStatus
  ) => void;
}> = ({
  company,
  staff,
  canManage,
  isSelfView,
  busy,
  onBack,
  onAddAdvance,
  onMarkStatusForDate,
}) => {
  const [tab, setTab] = useState<'attendance' | 'salary' | 'info'>('attendance');
  const [viewMode, setViewMode] = useState<'list' | 'calendar'>('list');
  const [sortAsc, setSortAsc] = useState(false);
  const [calMonthDate, setCalMonthDate] = useState(() => {
    const now = new Date();
    return { year: now.getFullYear(), month: now.getMonth() };
  });
  const [advAmount, setAdvAmount] = useState('');
  const [advNote, setAdvNote] = useState('');

  const summary = useMemo(
    () => computeStaffSummary(company, staff),
    [company, staff]
  );

  const history = useMemo(() => {
    const dates = Object.keys(company.attendance || {}).sort();
    const ordered = sortAsc ? dates : dates.reverse();
    return ordered
      .map((dt) => ({ date: dt, rec: company.attendance[dt]?.[staff.id] }))
      .filter((item) => item.rec?.status);
  }, [company.attendance, staff.id, sortAsc]);

  const calendarData = useMemo(() => {
    const first = new Date(calMonthDate.year, calMonthDate.month, 1);
    const firstDayOfWeek = first.getDay(); // 0=Sun..6=Sat
    const daysInMonth = new Date(calMonthDate.year, calMonthDate.month + 1, 0).getDate();
    const label = first.toLocaleString('en-US', { month: 'long', year: 'numeric' });
    const cells: Array<{ day: number | null; iso: string }> = [];
    for (let i = 0; i < firstDayOfWeek; i++) cells.push({ day: null, iso: `empty_${i}` });
    for (let d = 1; d <= daysInMonth; d++) {
      const mm = String(calMonthDate.month + 1).padStart(2, '0');
      const dd = String(d).padStart(2, '0');
      cells.push({ day: d, iso: `${calMonthDate.year}-${mm}-${dd}` });
    }
    return { label, cells };
  }, [calMonthDate]);

  return (
    <div className="space-y-4">
      {!isSelfView && onBack && (
        <button
          type="button"
          onClick={onBack}
          className="inline-flex items-center gap-1.5 text-xs font-bold text-brand-600 dark:text-blue-400 hover:underline"
        >
          <ArrowLeft className="h-4 w-4" /> Back
        </button>
      )}

      {/* Header */}
      <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 sm:p-5 shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="text-xl font-extrabold text-slate-900 dark:text-white">
              {staff.name}
            </h2>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
              {staff.role} • {staff.dept} • {staff.shiftStart}-{staff.shiftEnd}
            </p>
          </div>
          <div className="rounded-xl bg-emerald-50 dark:bg-emerald-950/40 border border-emerald-200 dark:border-emerald-900 px-3.5 py-2 text-right">
            <div className="text-[11px] font-semibold uppercase text-emerald-700 dark:text-emerald-300">
              Net Payable
            </div>
            <div className="text-lg font-extrabold font-mono text-emerald-800 dark:text-emerald-200">
              {formatInr(summary.netPayable)}
            </div>
          </div>
        </div>

        {/* Top Total Summary Grid */}
        <div className="mt-4 grid grid-cols-3 sm:grid-cols-7 gap-2">
          <StatChip label="P" value={summary.present} tone="emerald" />
          <StatChip label="H" value={summary.halfDay} tone="amber" />
          <StatChip label="1½" value={summary.oneHalf} tone="teal" />
          <StatChip label="D" value={summary.doubleShift} tone="indigo" />
          <StatChip label="A" value={summary.absent} tone="rose" />
          <StatChip label="OT" value={`${summary.otHours}h`} tone="neutral" />
          <StatChip label="Adv" value={formatInr(summary.advance)} tone="brand" />
        </div>
        <div className="mt-2 grid grid-cols-3 gap-2">
          <StatChip label="Earned" value={formatInr(summary.earned)} tone="emerald" />
          <StatChip label="OT Pay" value={formatInr(summary.otPay)} tone="indigo" />
          <StatChip label="Fine" value={formatInr(summary.fine)} tone="rose" />
        </div>
      </div>

      {/* Tab Switcher */}
      <div className="grid grid-cols-3 gap-1.5 rounded-xl bg-slate-200/70 dark:bg-slate-800 p-1">
        {(
          [
            { id: 'attendance', label: 'Daily Hazri' },
            { id: 'salary', label: 'Salary & Adv' },
            { id: 'info', label: 'Profile Info' },
          ] as const
        ).map((t) => (
          <button
            key={t.id}
            type="button"
            onClick={() => setTab(t.id)}
            className={`rounded-lg py-2.5 text-xs font-bold transition ${
              tab === t.id
                ? 'bg-white dark:bg-slate-900 text-slate-900 dark:text-white shadow-sm'
                : 'text-slate-600 dark:text-slate-400'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {tab === 'attendance' && (
        <div className="space-y-3">
          {/* History / View Type Toggle (Eye Icon beside Sort — visible to Managers & Staff) */}
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">
              {viewMode === 'calendar' ? 'Calendar View' : 'History'}
            </span>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() =>
                  setViewMode((m) => (m === 'calendar' ? 'list' : 'calendar'))
                }
                aria-label="Toggle attendance view type"
                className={`tap-target inline-flex items-center gap-1.5 rounded-xl border px-3 py-1.5 text-xs font-bold transition ${
                  viewMode === 'calendar'
                    ? 'border-brand-500 bg-brand-50 text-brand-700 dark:bg-brand-950/30 dark:text-blue-300'
                    : 'border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-200'
                }`}
              >
                {viewMode === 'calendar' ? (
                  <>
                    <List className="h-3.5 w-3.5" /> List
                  </>
                ) : (
                  <>
                    <Eye className="h-3.5 w-3.5" /> Calendar
                  </>
                )}
              </button>
              {viewMode === 'list' && (
                <button
                  type="button"
                  onClick={() => setSortAsc((v) => !v)}
                  className="tap-target inline-flex items-center gap-1 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-1.5 text-xs font-bold text-slate-700 dark:text-slate-200"
                >
                  {sortAsc ? 'Old → New' : 'New → Old'}
                </button>
              )}
            </div>
          </div>

          {viewMode === 'calendar' ? (
            <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-3 sm:p-4 space-y-3 shadow-sm">
              <div className="flex items-center justify-between">
                <button
                  type="button"
                  onClick={() =>
                    setCalMonthDate((prev) =>
                      prev.month === 0
                        ? { year: prev.year - 1, month: 11 }
                        : { year: prev.year, month: prev.month - 1 }
                    )
                  }
                  className="tap-target rounded-xl border border-slate-200 dark:border-slate-700 flex items-center justify-center"
                  aria-label="Previous month"
                >
                  <ChevronLeft className="h-4 w-4" />
                </button>
                <div className="text-sm font-extrabold text-slate-900 dark:text-white">
                  {calendarData.label}
                </div>
                <button
                  type="button"
                  onClick={() =>
                    setCalMonthDate((prev) =>
                      prev.month === 11
                        ? { year: prev.year + 1, month: 0 }
                        : { year: prev.year, month: prev.month + 1 }
                    )
                  }
                  className="tap-target rounded-xl border border-slate-200 dark:border-slate-700 flex items-center justify-center"
                  aria-label="Next month"
                >
                  <ChevronRight className="h-4 w-4" />
                </button>
              </div>

              {/* Weekday Headers (Sun - Sat) */}
              <div className="grid grid-cols-7 gap-1 text-center">
                {['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'].map((day, idx) => (
                  <div
                    key={day}
                    className={`text-[10px] font-extrabold uppercase py-1 ${
                      idx === 0
                        ? 'text-rose-500'
                        : 'text-slate-500 dark:text-slate-400'
                    }`}
                  >
                    {day}
                  </div>
                ))}
              </div>

              {/* Calendar Grid */}
              <div className="grid grid-cols-7 gap-1.5">
                {calendarData.cells.map((cell) => {
                  if (cell.day === null) {
                    return <div key={cell.iso} className="h-12 sm:h-14" />;
                  }
                  const rec = company.attendance?.[cell.iso]?.[staff.id];
                  const rawCode = (rec?.status || '').toString().toUpperCase().trim();
                  const code =
                    rawCode === '1.5' || rawCode === '1½'
                      ? '1½'
                      : rawCode
                      ? rawCode[0]
                      : Number(rec?.fine || 0) > 0
                      ? 'F'
                      : '';
                  const toneClass =
                    code === 'P'
                      ? 'bg-emerald-500/15 border-emerald-500/50 text-emerald-600 dark:text-emerald-300'
                      : code === 'A'
                      ? 'bg-rose-500/15 border-rose-500/50 text-rose-600 dark:text-rose-300'
                      : code === '1½'
                      ? 'bg-teal-500/15 border-teal-500/50 text-teal-600 dark:text-teal-300'
                      : code === 'D'
                      ? 'bg-indigo-500/15 border-indigo-500/50 text-indigo-600 dark:text-indigo-300'
                      : code === 'H'
                      ? 'bg-amber-500/15 border-amber-500/50 text-amber-600 dark:text-amber-300'
                      : code === 'F'
                      ? 'bg-sky-500/15 border-sky-500/50 text-sky-600 dark:text-sky-300'
                      : code === 'L'
                      ? 'bg-pink-500/15 border-pink-500/50 text-pink-600 dark:text-pink-300'
                      : 'bg-slate-50 dark:bg-slate-800/50 border-slate-200 dark:border-slate-700 text-slate-400';

                  return (
                    <div
                      key={cell.iso}
                      title={
                        rec
                          ? `${formatDateDisplay(cell.iso)}: ${code || '—'} | OT: ${rec.ot || 0}h | Fine: ${formatInr(rec.fine || 0)}${rec.note ? ` | ${rec.note}` : ''}`
                          : formatDateDisplay(cell.iso)
                      }
                      className={`relative h-12 sm:h-14 rounded-lg border flex items-center justify-center ${toneClass}`}
                    >
                      {/* Tiny date number in TOP-RIGHT corner */}
                      <span className="absolute top-0.5 right-1 text-[9px] font-mono font-semibold text-slate-500 dark:text-slate-400 leading-none">
                        {cell.day}
                      </span>
                      {code && (
                        <span
                          className={`${
                            code === '1½'
                              ? 'text-xs sm:text-sm'
                              : 'text-sm sm:text-base'
                          } font-black font-mono mt-1`}
                        >
                          {code}
                        </span>
                      )}
                    </div>
                  );
                })}
              </div>

              {/* Legend */}
              <div className="border-t border-slate-100 dark:border-slate-800 pt-2.5 flex flex-wrap items-center justify-evenly gap-2 text-[10px] font-bold text-slate-500 dark:text-slate-400">
                <span className="inline-flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-sm bg-emerald-500" /> P</span>
                <span className="inline-flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-sm bg-rose-500" /> A</span>
                <span className="inline-flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-sm bg-teal-500" /> 1½</span>
                <span className="inline-flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-sm bg-indigo-500" /> D</span>
                <span className="inline-flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-sm bg-amber-500" /> H</span>
                <span className="inline-flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-sm bg-sky-500" /> F</span>
                <span className="inline-flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-sm bg-pink-500" /> L</span>
              </div>
            </div>
          ) : (
            <div className="space-y-2">
              {history.length === 0 ? (
                <div className="rounded-2xl border border-dashed border-slate-300 dark:border-slate-700 p-6 text-center text-sm text-slate-500">
                  No attendance records yet.
                </div>
              ) : (
                history.map(({ date, rec }) => {
                  const rawSt = (rec?.status || '').toString().trim();
                  const st = rawSt === '1½' ? '1.5' : rawSt;
                  const badge =
                    st === 'P'
                      ? 'bg-emerald-600 text-white'
                      : st === 'H'
                      ? 'bg-amber-500 text-white'
                      : st === '1.5'
                      ? 'bg-teal-600 text-white'
                      : st === 'D'
                      ? 'bg-indigo-600 text-white'
                      : 'bg-rose-600 text-white';
                  return (
                    <div
                      key={date}
                      className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-3.5 flex flex-wrap items-center justify-between gap-2"
                    >
                      <div>
                        <div className="text-sm font-bold text-slate-900 dark:text-white">
                          {formatDateDisplay(date)}
                        </div>
                        <div className="text-xs text-slate-500 dark:text-slate-400">
                          OT: {rec?.ot || 0}h • Fine: {formatInr(rec?.fine || 0)}
                          {rec?.note ? ` • ${rec.note}` : ''}
                        </div>
                      </div>
                      <div className="flex items-center gap-1.5">
                        {canManage && date <= getTodayIso() ? (
                          (['P', 'H', '1.5', 'D', 'A'] as AttendanceStatus[]).map((c) => (
                            <button
                              key={c}
                              type="button"
                              disabled={busy}
                              onClick={() => onMarkStatusForDate(date, staff.id, c)}
                              className={`h-9 w-9 rounded-lg text-xs font-extrabold border ${
                                st === c
                                  ? `${badge} border-transparent`
                                  : 'border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300'
                              }`}
                            >
                              {c === '1.5' ? '1½' : c}
                            </button>
                          ))
                        ) : (
                          <span
                            className={`rounded-lg px-3 py-1.5 text-xs font-extrabold ${badge}`}
                          >
                            {st === '1.5' ? '1½' : st}
                          </span>
                        )}
                      </div>
                    </div>
                  );
                })
              )}
            </div>
          )}
        </div>
      )}

      {tab === 'salary' && (
        <div className="space-y-4">
          {canManage && (
            <form
              onSubmit={async (e) => {
                e.preventDefault();
                const amt = Number(advAmount);
                if (!amt || amt <= 0) return;
                const ok = await onAddAdvance(staff.id, amt, advNote.trim());
                if (ok) {
                  setAdvAmount('');
                  setAdvNote('');
                }
              }}
              className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 space-y-3"
            >
              <div className="flex items-center gap-2 text-sm font-bold text-slate-900 dark:text-white">
                <Wallet className="h-4 w-4 text-brand-600" /> Add Advance / Payment
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                <input
                  type="number"
                  min="1"
                  placeholder="Amount (INR)"
                  value={advAmount}
                  onChange={(e) => setAdvAmount(e.target.value)}
                  className="rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm font-mono"
                />
                <input
                  type="text"
                  placeholder="Note (optional)"
                  value={advNote}
                  onChange={(e) => setAdvNote(e.target.value)}
                  className="rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
                />
              </div>
              <button
                type="submit"
                disabled={busy || !Number(advAmount)}
                className="tap-target rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-xs px-4 py-2.5 disabled:opacity-50"
              >
                Save Advance to Firestore
              </button>
            </form>
          )}

          <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 space-y-2">
            <h3 className="text-sm font-bold text-slate-900 dark:text-white">
              Advance History ({staff.advances.length})
            </h3>
            {staff.advances.length === 0 ? (
              <p className="text-xs text-slate-500">No advances recorded yet.</p>
            ) : (
              staff.advances
                .slice()
                .reverse()
                .map((a) => (
                  <div
                    key={a.id}
                    className="flex items-center justify-between border-b border-slate-100 dark:border-slate-800 pb-2 last:border-0 text-xs"
                  >
                    <div>
                      <div className="font-bold text-slate-800 dark:text-slate-100">
                        {a.note || 'Advance Paid'}
                      </div>
                      <div className="text-slate-500">
                        {formatDateDisplay(a.date)} • by {a.addedBy || 'Admin'}
                      </div>
                    </div>
                    <span className="font-mono font-extrabold text-rose-600 dark:text-rose-400">
                      -{formatInr(a.amount)}
                    </span>
                  </div>
                ))
            )}
          </div>
        </div>
      )}

      {tab === 'info' && (
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 space-y-2.5 text-sm">
          {[
            ['Mobile', maskMobileForUi(staff.phone)],
            ['Salary Type', staff.salaryType],
            ['Base Rate', formatInr(staff.salary)],
            ['Shift Timing', `${staff.shiftStart} - ${staff.shiftEnd}`],
            ['Department', staff.dept],
            ['Geo-Fence Required', staff.geoEnabled ? 'Yes' : 'No'],
          ].map(([k, v]) => (
            <div
              key={k}
              className="flex items-center justify-between border-b border-slate-100 dark:border-slate-800 pb-2 last:border-0"
            >
              <span className="text-slate-500 dark:text-slate-400 text-xs font-medium">
                {k}
              </span>
              <span className="font-semibold text-slate-900 dark:text-white text-xs font-mono">
                {v}
              </span>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
