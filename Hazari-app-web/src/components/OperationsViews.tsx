import React, { useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  Building2,
  Check,
  CheckCircle2,
  ChevronRight,
  Contact,
  Download,
  Edit3,
  ExternalLink,
  Eye,
  Globe,
  LocateFixed,
  LogOut,
  MapPin,
  Moon,
  Plus,
  Send,
  Shield,
  Sun,
  Trash2,
  X,
} from 'lucide-react';
import {
  Company,
  DEFAULT_DISCORD_WEBHOOK_CONFIG,
  DEFAULT_ROLE_CONFIGS,
  DiscordWebhookConfig,
  ROLE_COLOR_PALETTE,
  RoleConfig,
  StaffMember,
  UserProfile,
} from '../types';
import {
  APP_LANGUAGES,
  copyForLanguage,
  languageOptionFor,
} from '../localization';
import {
  DISCORD_URL,
  buildAttendanceCsv,
  buildGeoFenceLogReport,
  buildSalarySlipSummary,
  computeCompanySummary,
  computeStaffSummary,
  downloadTextFile,
  formatInr,
  formatRelativeAgo,
  haversineMeters,
  isValidMobile10,
  maskMobileForUi,
  normalizeMobileDigits,
  roleBaseLevelFor,
  roleColorHexFor,
} from '../utils';
import { supportsBrowserContactPicker } from './CoreViews';
import { Modal, StatChip } from './ui';

// --- Geo-Fence / Locations View ---

export const LocationsView: React.FC<{
  company: Company;
  canManage: boolean;
  isAdmin: boolean;
  selfStaffId: string;
  busy: boolean;
  onSaveGeoFence: (lat: number, lng: number, radiusMeters: number) => Promise<boolean>;
  onReportSelfLocation: (
    staffId: string,
    lat: number,
    lng: number,
    accuracyMeters: number,
    distanceMeters: number,
    insideSite: boolean
  ) => Promise<boolean>;
  onRequestStaffLocation: (staffId: string) => Promise<boolean>;
}> = ({
  company,
  canManage,
  isAdmin,
  selfStaffId,
  busy,
  onSaveGeoFence,
  onReportSelfLocation,
  onRequestStaffLocation,
}) => {
  const [lat, setLat] = useState(String(company.geoFence.lat));
  const [lng, setLng] = useState(String(company.geoFence.lng));
  const [radius, setRadius] = useState(String(company.geoFence.radiusMeters));
  const [checkResult, setCheckResult] = useState<{
    distance: number;
    inside: boolean;
    accuracy: number;
  } | null>(null);
  const [geoError, setGeoError] = useState('');
  const [selectedStaff, setSelectedStaff] = useState<StaffMember | null>(null);

  useEffect(() => {
    setLat(String(company.geoFence.lat));
    setLng(String(company.geoFence.lng));
    setRadius(String(company.geoFence.radiusMeters));
  }, [company.geoFence.lat, company.geoFence.lng, company.geoFence.radiusMeters]);

  const readGps = (mode: 'fill' | 'test') => {
    setGeoError('');
    if (!navigator.geolocation) {
      setGeoError('Geolocation is not available in this browser.');
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        const curLat = Number(pos.coords.latitude.toFixed(6));
        const curLng = Number(pos.coords.longitude.toFixed(6));
        if (mode === 'fill') {
          setLat(String(curLat));
          setLng(String(curLng));
        } else {
          const dist = haversineMeters(
            curLat,
            curLng,
            Number(lat) || company.geoFence.lat,
            Number(lng) || company.geoFence.lng
          );
          const rad = Math.max(20, Number(radius) || 150);
          const inside = dist <= rad;
          const accuracy = Math.round(pos.coords.accuracy || 0);
          setCheckResult({
            distance: dist,
            inside,
            accuracy,
          });
          if (selfStaffId) {
            void onReportSelfLocation(
              selfStaffId,
              curLat,
              curLng,
              accuracy,
              Math.round(dist),
              inside
            );
          }
        }
      },
      (err) => {
        setGeoError(err.message || 'Location permission denied.');
      },
      { enableHighAccuracy: true, timeout: 10000 }
    );
  };

  const liveSelectedLoc = selectedStaff
    ? company.staffLocations?.[selectedStaff.id]
    : undefined;
  const hasSelectedCoords = Boolean(
    liveSelectedLoc &&
      liveSelectedLoc.updatedAtMs > 0 &&
      (liveSelectedLoc.lat !== 0 || liveSelectedLoc.lng !== 0)
  );
  const pendingFreshRequest = Boolean(
    liveSelectedLoc &&
      liveSelectedLoc.requestedAtMs > liveSelectedLoc.updatedAtMs
  );

  return (
    <div className="space-y-4">
      <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 shadow-sm space-y-4">
        <div className="flex items-start justify-between gap-3">
          <div>
            <h2 className="text-base font-extrabold text-slate-900 dark:text-white flex items-center gap-2">
              <MapPin className="h-5 w-5 text-brand-600" /> Factory Geo-Fence Zone
            </h2>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
              Workers must be within the radius to pass location verification.
            </p>
          </div>
          <a
            href={`https://www.google.com/maps?q=${encodeURIComponent(
              `${lat},${lng}`
            )}`}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex items-center gap-1 rounded-lg border border-slate-200 dark:border-slate-700 px-3 py-1.5 text-xs font-semibold text-brand-600 dark:text-blue-400 hover:bg-slate-50 dark:hover:bg-slate-800"
          >
            Map <ExternalLink className="h-3.5 w-3.5" />
          </a>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
          <div>
            <label className="block text-xs font-semibold mb-1">Latitude</label>
            <input
              type="number"
              step="0.000001"
              value={lat}
              onChange={(e) => setLat(e.target.value)}
              disabled={!canManage}
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm font-mono"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold mb-1">Longitude</label>
            <input
              type="number"
              step="0.000001"
              value={lng}
              onChange={(e) => setLng(e.target.value)}
              disabled={!canManage}
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm font-mono"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold mb-1">Radius (meters)</label>
            <input
              type="number"
              min="20"
              max="5000"
              value={radius}
              onChange={(e) => setRadius(e.target.value)}
              disabled={!canManage}
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm font-mono"
            />
          </div>
        </div>

        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => readGps('test')}
            className="tap-target inline-flex items-center gap-2 rounded-xl border border-emerald-300 dark:border-emerald-800 bg-emerald-50 dark:bg-emerald-950/40 text-emerald-700 dark:text-emerald-300 font-bold text-xs px-4 py-2.5"
          >
            <LocateFixed className="h-4 w-4" /> Test Live GPS Distance
          </button>
          {canManage && (
            <>
              <button
                type="button"
                onClick={() => readGps('fill')}
                className="tap-target inline-flex items-center gap-2 rounded-xl border border-slate-300 dark:border-slate-700 text-slate-700 dark:text-slate-200 font-semibold text-xs px-4 py-2.5"
              >
                Use Current GPS
              </button>
              <button
                type="button"
                disabled={busy}
                onClick={() =>
                  onSaveGeoFence(
                    Number(lat) || 28.9942,
                    Number(lng) || 77.1276,
                    Math.max(20, Number(radius) || 150)
                  )
                }
                className="tap-target rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-xs px-5 py-2.5 disabled:opacity-60"
              >
                {busy ? 'Saving...' : 'Save Geo-Fence'}
              </button>
            </>
          )}
        </div>

        {geoError && (
          <div className="rounded-xl bg-rose-50 dark:bg-rose-950/50 border border-rose-200 dark:border-rose-900 px-3.5 py-2.5 text-xs text-rose-700 dark:text-rose-300">
            {geoError}
          </div>
        )}

        {checkResult && (
          <div
            className={`rounded-xl border p-4 text-sm font-semibold ${
              checkResult.inside
                ? 'bg-emerald-50 border-emerald-200 text-emerald-800 dark:bg-emerald-950/40 dark:border-emerald-900 dark:text-emerald-200'
                : 'bg-rose-50 border-rose-200 text-rose-800 dark:bg-rose-950/40 dark:border-rose-900 dark:text-rose-200'
            }`}
          >
            {checkResult.inside ? 'INSIDE SITE' : 'OUTSIDE SITE'} — Distance:{' '}
            <span className="font-mono">{checkResult.distance}m</span> (Allowed:{' '}
            {radius}m, GPS accuracy ±{checkResult.accuracy}m)
          </div>
        )}
      </div>

      {/* Field Staff Current Location Viewer (Strictly Admin & Developer ONLY) */}
      {isAdmin && (
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 shadow-sm space-y-3">
          <div>
            <h3 className="text-sm font-extrabold text-slate-900 dark:text-white flex items-center gap-2">
              <LocateFixed className="h-4 w-4 text-emerald-600" /> Field Staff Current Locations
            </h3>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
              Admin / Developer only — click any staff member to view latest GPS coordinates and open in Google Maps.
            </p>
          </div>
          {company.staff.length === 0 ? (
            <p className="text-xs text-slate-500 py-3">No staff members added yet.</p>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
              {company.staff.map((st) => {
                const loc = company.staffLocations?.[st.id];
                const hasFix = Boolean(loc && loc.updatedAtMs > 0);
                const roleColor = roleColorHexFor(company, st.role);
                return (
                  <button
                    key={st.id}
                    type="button"
                    onClick={() => setSelectedStaff(st)}
                    className="w-full text-left rounded-xl border border-slate-200 dark:border-slate-800 hover:border-brand-500 p-3.5 flex items-center justify-between gap-2 transition"
                  >
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-2 flex-wrap">
                        <span className="text-sm font-bold text-slate-900 dark:text-white truncate">
                          {st.name}
                        </span>
                        <span
                          className="rounded-md px-1.5 py-0.5 text-[10px] font-bold"
                          style={{
                            color: roleColor,
                            backgroundColor: `${roleColor}1F`,
                          }}
                        >
                          {st.role}
                        </span>
                      </div>
                      <div
                        className={`text-xs mt-1 flex items-center gap-1 ${
                          hasFix && loc?.insideSite
                            ? 'text-emerald-600 dark:text-emerald-400'
                            : hasFix
                            ? 'text-amber-600 dark:text-amber-400'
                            : 'text-slate-500'
                        }`}
                      >
                        <MapPin className="h-3.5 w-3.5 shrink-0" />
                        {hasFix && loc
                          ? `${loc.insideSite ? 'Inside' : 'Outside'}${
                              loc.distanceMeters >= 0 ? ` • ${loc.distanceMeters}m` : ''
                            } • ${formatRelativeAgo(loc.updatedAtMs)}`
                          : 'No location recorded yet'}
                      </div>
                    </div>
                    <ChevronRight className="h-4 w-4 text-slate-400 shrink-0" />
                  </button>
                );
              })}
            </div>
          )}
        </div>
      )}

      {isAdmin && selectedStaff && (
        <Modal
          title={`${selectedStaff.name} — Current Location`}
          onClose={() => setSelectedStaff(null)}
        >
          <div className="space-y-3">
            <div
              className="text-xs font-bold inline-flex items-center gap-1.5 rounded-full px-2.5 py-1"
              style={{
                color: roleColorHexFor(company, selectedStaff.role),
                backgroundColor: `${roleColorHexFor(company, selectedStaff.role)}1F`,
              }}
            >
              {selectedStaff.role}
            </div>

            {hasSelectedCoords && liveSelectedLoc ? (
              <>
                <div
                  className={`rounded-xl border p-4 space-y-1.5 ${
                    liveSelectedLoc.insideSite
                      ? 'bg-emerald-50 border-emerald-200 dark:bg-emerald-950/40 dark:border-emerald-900'
                      : 'bg-amber-50 border-amber-200 dark:bg-amber-950/40 dark:border-amber-900'
                  }`}
                >
                  <div
                    className={`text-sm font-extrabold ${
                      liveSelectedLoc.insideSite
                        ? 'text-emerald-700 dark:text-emerald-300'
                        : 'text-amber-700 dark:text-amber-300'
                    }`}
                  >
                    {liveSelectedLoc.insideSite
                      ? 'Inside Plant Geo-Fence'
                      : 'Outside Plant (Field)'}
                  </div>
                  <div className="text-xs font-mono text-slate-800 dark:text-slate-200">
                    Coords: {liveSelectedLoc.lat}, {liveSelectedLoc.lng}
                  </div>
                  {liveSelectedLoc.distanceMeters >= 0 && (
                    <div className="text-xs text-slate-600 dark:text-slate-300">
                      Distance: {liveSelectedLoc.distanceMeters}m
                      {liveSelectedLoc.accuracyMeters > 0
                        ? ` (Accuracy ±${liveSelectedLoc.accuracyMeters}m)`
                        : ''}
                    </div>
                  )}
                  <div className="text-[11px] text-slate-500 dark:text-slate-400">
                    Updated: {formatRelativeAgo(liveSelectedLoc.updatedAtMs)}
                    {liveSelectedLoc.updatedTime
                      ? ` (${liveSelectedLoc.updatedTime})`
                      : ''}
                    {liveSelectedLoc.source ? ` • ${liveSelectedLoc.source}` : ''}
                  </div>
                </div>
                <a
                  href={`https://www.google.com/maps?q=${encodeURIComponent(
                    `${liveSelectedLoc.lat},${liveSelectedLoc.lng}`
                  )}`}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="tap-target w-full inline-flex items-center justify-center gap-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-xs px-4 py-3"
                >
                  <ExternalLink className="h-4 w-4" /> Open in Google Maps
                </a>
              </>
            ) : (
              <div className="rounded-xl bg-slate-100 dark:bg-slate-800 p-4 text-xs text-slate-600 dark:text-slate-300">
                No GPS fix has been uploaded by {selectedStaff.name} yet. Tap
                Request Fresh Location below so their phone sends its latest
                coordinates on next sync or geofence event.
              </div>
            )}

            {pendingFreshRequest && (
              <p className="text-xs font-semibold text-indigo-600 dark:text-indigo-400">
                Fresh location request sent — waiting for device update.
              </p>
            )}

            <button
              type="button"
              disabled={busy}
              onClick={() => void onRequestStaffLocation(selectedStaff.id)}
              className="tap-target w-full inline-flex items-center justify-center gap-2 rounded-xl border border-emerald-300 dark:border-emerald-800 text-emerald-700 dark:text-emerald-300 font-bold text-xs px-4 py-3 disabled:opacity-60"
            >
              <LocateFixed className="h-4 w-4" /> Request Fresh Location
            </button>
          </div>
        </Modal>
      )}
    </div>
  );
};

// --- Reports View (Summary + Clickable Staff Breakdown + File View/Export) ---

export const ReportsView: React.FC<{
  company: Company;
  selectedDate: string;
  onOpenStaff: (staffId: string) => void;
}> = ({ company, selectedDate, onOpenStaff }) => {
  const [preview, setPreview] = useState<{ title: string; content: string } | null>(
    null
  );
  const summary = useMemo(
    () => computeCompanySummary(company, selectedDate),
    [company, selectedDate]
  );

  const exportItems = [
    {
      title: 'Attendance Register (CSV)',
      file: `${company.id}_attendance.csv`,
      mime: 'text/csv',
      build: () => buildAttendanceCsv(company),
    },
    {
      title: 'Salary Slip Summary (TXT)',
      file: `${company.id}_salary_summary.txt`,
      mime: 'text/plain',
      build: () => buildSalarySlipSummary(company),
    },
    {
      title: 'Geo-Fence & Selfie Logs (CSV)',
      file: `${company.id}_geo_logs.csv`,
      mime: 'text/csv',
      build: () => buildGeoFenceLogReport(company),
    },
  ];

  return (
    <div className="space-y-4">
      {/* Top Company Total Summary */}
      <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 sm:p-5 shadow-sm">
        <h2 className="text-sm font-extrabold text-slate-900 dark:text-white mb-3">
          Company Report Summary
        </h2>
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
          <StatChip label="Total Staff" value={summary.totalStaff} tone="brand" />
          <StatChip label="Present (P)" value={summary.present} tone="emerald" />
          <StatChip label="Half Day (H)" value={summary.halfDay} tone="amber" />
          <StatChip label="1½ Shift" value={summary.oneHalf} tone="teal" />
          <StatChip label="Double (D)" value={summary.doubleShift} tone="indigo" />
          <StatChip label="Absent (A)" value={summary.absent} tone="rose" />
          <StatChip label="Total OT" value={`${summary.otHours}h`} tone="neutral" />
          <StatChip
            label="Total Fine"
            value={formatInr(summary.totalFine)}
            tone="rose"
          />
          <StatChip
            label="Total Advance"
            value={formatInr(summary.totalAdvance)}
            tone="amber"
          />
        </div>
        <div className="mt-3 rounded-xl bg-emerald-50 dark:bg-emerald-950/40 border border-emerald-200 dark:border-emerald-900 px-4 py-3 flex items-center justify-between">
          <span className="text-xs font-bold uppercase tracking-wider text-emerald-800 dark:text-emerald-200">
            Total Net Payable
          </span>
          <span className="text-xl font-extrabold font-mono text-emerald-700 dark:text-emerald-300">
            {formatInr(summary.totalPayable)}
          </span>
        </div>
      </div>

      {/* Clickable Staff Breakdown */}
      <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 sm:p-5 shadow-sm">
        <div className="flex items-center justify-between mb-3">
          <h3 className="text-sm font-extrabold text-slate-900 dark:text-white">
            Staff Breakdown (tap for full report)
          </h3>
          <span className="text-xs text-slate-500">{company.staff.length} staff</span>
        </div>
        {company.staff.length === 0 ? (
          <p className="text-xs text-slate-500 py-4 text-center">
            No staff members in this company yet.
          </p>
        ) : (
          <div className="space-y-2">
            {company.staff.map((st) => {
              const s = computeStaffSummary(company, st);
              return (
                <button
                  key={st.id}
                  type="button"
                  onClick={() => onOpenStaff(st.id)}
                  className="w-full text-left rounded-xl border border-slate-200 dark:border-slate-800 hover:border-brand-500 p-3.5 flex items-center justify-between gap-3 transition"
                >
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-2">
                      <span className="font-bold text-sm text-slate-900 dark:text-white truncate">
                        {st.name}
                      </span>
                      <span className="text-[11px] text-slate-500 truncate">
                        {st.role}
                      </span>
                    </div>
                    <div className="mt-1.5 flex flex-wrap gap-1.5 text-[11px] font-bold">
                      <span className="rounded bg-emerald-50 dark:bg-emerald-950/40 text-emerald-700 dark:text-emerald-300 px-2 py-0.5">
                        P:{s.present}
                      </span>
                      <span className="rounded bg-amber-50 dark:bg-amber-950/40 text-amber-700 dark:text-amber-300 px-2 py-0.5">
                        H:{s.halfDay}
                      </span>
                      <span className="rounded bg-teal-50 dark:bg-teal-950/40 text-teal-700 dark:text-teal-300 px-2 py-0.5">
                        1½:{s.oneHalf}
                      </span>
                      <span className="rounded bg-indigo-50 dark:bg-indigo-950/40 text-indigo-700 dark:text-indigo-300 px-2 py-0.5">
                        D:{s.doubleShift}
                      </span>
                      <span className="rounded bg-rose-50 dark:bg-rose-950/40 text-rose-700 dark:text-rose-300 px-2 py-0.5">
                        A:{s.absent}
                      </span>
                      <span className="rounded bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-300 px-2 py-0.5">
                        OT:{s.otHours}h
                      </span>
                    </div>
                  </div>
                  <div className="flex items-center gap-2 shrink-0">
                    <span className="font-mono font-extrabold text-sm text-emerald-700 dark:text-emerald-400">
                      {formatInr(s.netPayable)}
                    </span>
                    <ChevronRight className="h-4 w-4 text-slate-400" />
                  </div>
                </button>
              );
            })}
          </div>
        )}
      </div>

      {/* Export / View Files */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
        {exportItems.map((item) => (
          <div
            key={item.file}
            className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 flex flex-col justify-between gap-3"
          >
            <div className="text-sm font-bold text-slate-900 dark:text-white">
              {item.title}
            </div>
            <div className="flex gap-2">
              <button
                type="button"
                onClick={() =>
                  setPreview({ title: item.title, content: item.build() || 'Empty.' })
                }
                className="tap-target flex-1 inline-flex items-center justify-center gap-1.5 rounded-xl border border-slate-300 dark:border-slate-700 text-xs font-bold hover:bg-slate-50 dark:hover:bg-slate-800"
              >
                <Eye className="h-3.5 w-3.5" /> View
              </button>
              <button
                type="button"
                onClick={() => downloadTextFile(item.file, item.build(), item.mime)}
                className="tap-target flex-1 inline-flex items-center justify-center gap-1.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-xs font-bold"
              >
                <Download className="h-3.5 w-3.5" /> Export
              </button>
            </div>
          </div>
        ))}
      </div>

      {preview && (
        <Modal
          title={preview.title}
          onClose={() => setPreview(null)}
          maxWidthClass="max-w-3xl"
        >
          <pre className="rounded-xl bg-slate-950 text-slate-100 text-xs p-4 overflow-x-auto max-h-[60vh] font-mono whitespace-pre-wrap">
            {preview.content}
          </pre>
        </Modal>
      )}
    </div>
  );
};

// --- Approvals View ---

export const ApprovalsView: React.FC<{
  company: Company;
  canManage: boolean;
  busy: boolean;
  onDecide: (approvalId: string, status: 'Approved' | 'Rejected') => void;
}> = ({ company, canManage, busy, onDecide }) => (
  <div className="space-y-3">
    {company.approvals.length === 0 ? (
      <div className="rounded-2xl border border-dashed border-slate-300 dark:border-slate-700 p-8 text-center text-sm text-slate-500">
        No approval requests right now.
      </div>
    ) : (
      company.approvals.map((ap) => (
        <div
          key={ap.id}
          className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 flex flex-wrap items-center justify-between gap-3"
        >
          <div>
            <div className="text-sm font-bold text-slate-900 dark:text-white">
              {ap.staffName} • {ap.type}
            </div>
            <div className="text-xs text-slate-500 dark:text-slate-400">
              {ap.amount} • {ap.date} {ap.note ? `• ${ap.note}` : ''}
            </div>
          </div>
          {canManage && ap.status === 'Pending' ? (
            <div className="flex gap-2">
              <button
                type="button"
                disabled={busy}
                onClick={() => onDecide(ap.id, 'Approved')}
                className="tap-target rounded-xl bg-emerald-600 text-white text-xs font-bold px-3.5 py-2"
              >
                Approve
              </button>
              <button
                type="button"
                disabled={busy}
                onClick={() => onDecide(ap.id, 'Rejected')}
                className="tap-target rounded-xl bg-rose-600 text-white text-xs font-bold px-3.5 py-2"
              >
                Reject
              </button>
            </div>
          ) : (
            <span className="rounded-full bg-slate-100 dark:bg-slate-800 px-3 py-1 text-xs font-bold">
              {ap.status}
            </span>
          )}
        </div>
      ))
    )}
  </div>
);

// --- Admins & Moderators View ---

export const AdminsView: React.FC<{
  company: Company;
  canAdmin: boolean;
  busy: boolean;
  onAddAdmin: (name: string, phone: string, role: string) => Promise<boolean>;
  onUpdateAdmin: (id: string, name: string, phone: string, role: string) => Promise<boolean>;
  onRemoveAdmin: (id: string, role: 'Admin' | 'Moderator') => Promise<boolean>;
}> = ({ company, canAdmin, busy, onAddAdmin, onUpdateAdmin, onRemoveAdmin }) => {
  const managerRoleOptions = useMemo(() => {
    const all =
      company.customRoles && company.customRoles.length > 0
        ? company.customRoles
        : DEFAULT_ROLE_CONFIGS;
    const mgr = all.filter(
      (r) => r.baseLevel === 'Admin' || r.baseLevel === 'Moderator'
    );
    return mgr.length > 0 ? mgr : all;
  }, [company.customRoles]);

  const [name, setName] = useState('');
  const [phone, setPhone] = useState('');
  const [role, setRole] = useState<string>('Moderator');
  const [err, setErr] = useState('');

  const [editing, setEditing] = useState<{
    id: string;
    name: string;
    phone: string;
    role: string;
    isCreator: boolean;
    isProtectedPhone: boolean;
  } | null>(null);
  const [editErr, setEditErr] = useState('');

  useEffect(() => {
    if (!managerRoleOptions.some((r) => r.name === role)) {
      setRole(managerRoleOptions[0]?.name || 'Moderator');
    }
  }, [managerRoleOptions, role]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    if (!name.trim()) {
      setErr('Name is required.');
      return;
    }
    if (!isValidMobile10(phone)) {
      setErr('Mandatory valid 10-digit mobile number is required.');
      return;
    }
    const ok = await onAddAdmin(name.trim(), normalizeMobileDigits(phone), role);
    if (ok) {
      setName('');
      setPhone('');
    }
  };

  const handleSaveEdit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editing) return;
    setEditErr('');
    if (!editing.name.trim()) {
      setEditErr('Name is required.');
      return;
    }
    if (!editing.isProtectedPhone && !isValidMobile10(editing.phone)) {
      setEditErr('Valid 10-digit mobile number is required.');
      return;
    }
    const ok = await onUpdateAdmin(
      editing.id,
      editing.name.trim(),
      editing.isProtectedPhone ? 'Protected' : normalizeMobileDigits(editing.phone),
      editing.role
    );
    if (ok) {
      setEditing(null);
    }
  };

  const handlePick = async () => {
    const nav = navigator as Navigator & {
      contacts?: {
        select: (
          p: string[],
          o?: { multiple?: boolean }
        ) => Promise<Array<{ name?: string[]; tel?: string[] }>>;
      };
    };
    if (!nav.contacts?.select) {
      setErr('Phonebook picker not supported on this browser.');
      return;
    }
    try {
      const res = await nav.contacts.select(['name', 'tel'], { multiple: false });
      const first = res?.[0];
      if (first?.name?.[0] && !name.trim()) setName(first.name[0]);
      if (first?.tel?.[0]) setPhone(normalizeMobileDigits(first.tel[0]));
      setErr('');
    } catch {
      // cancelled
    }
  };

  return (
    <div className="space-y-4">
      {canAdmin && (
        <form
          onSubmit={handleSubmit}
          className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 sm:p-5 space-y-3"
        >
          <div className="flex items-center justify-between gap-2">
            <h2 className="text-sm font-extrabold text-slate-900 dark:text-white flex items-center gap-2">
              <Plus className="h-4 w-4 text-brand-600" /> Add Admin / Moderator
            </h2>
            {supportsBrowserContactPicker() && (
              <button
                type="button"
                onClick={handlePick}
                className="inline-flex items-center gap-1.5 text-xs font-bold text-brand-600 dark:text-blue-400 hover:underline"
              >
                <Contact className="h-4 w-4" /> Phonebook
              </button>
            )}
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
            <input
              type="text"
              placeholder="Full Name *"
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
            />
            <input
              type="tel"
              inputMode="numeric"
              maxLength={12}
              placeholder="10-Digit Mobile *"
              value={phone}
              onChange={(e) => setPhone(e.target.value.replace(/\D/g, '').slice(0, 12))}
              className="rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm font-mono"
            />
            <select
              value={role}
              onChange={(e) => setRole(e.target.value)}
              className="rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
            >
              {managerRoleOptions.map((rc) => (
                <option key={rc.id} value={rc.name}>
                  {rc.name} ({rc.baseLevel})
                </option>
              ))}
            </select>
          </div>
          {err && <p className="text-xs text-rose-600">{err}</p>}
          <button
            type="submit"
            disabled={busy}
            className="tap-target rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-xs px-5 py-2.5 disabled:opacity-60"
          >
            {busy ? 'Saving...' : `Add as ${role}`}
          </button>
        </form>
      )}

      {(['Admin', 'Moderator'] as const).map((group) => {
        const list = group === 'Admin' ? company.admins : company.moderators;
        return (
          <div
            key={group}
            className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 space-y-2.5"
          >
            <h3 className="text-sm font-extrabold text-slate-900 dark:text-white flex items-center gap-2">
              <Shield className="h-4 w-4 text-brand-600" /> {group}s ({list.length})
            </h3>
            {list.length === 0 ? (
              <p className="text-xs text-slate-500">No {group.toLowerCase()}s added.</p>
            ) : (
              list.map((u) => {
                const isCreator =
                  group === 'Admin' &&
                  Boolean(company.creatorUid && u.uid === company.creatorUid);
                const isProtectedPhone =
                  (u.phone || '').toLowerCase() === 'protected';
                const locked = isCreator || (group === 'Admin' && list.length <= 1);
                const roleColor = roleColorHexFor(company, u.role);
                return (
                  <div
                    key={u.id}
                    onClick={() => {
                      if (!canAdmin) return;
                      setEditErr('');
                      setEditing({
                        id: u.id,
                        name: u.name,
                        phone: isProtectedPhone ? 'Protected' : u.phone,
                        role: u.role,
                        isCreator,
                        isProtectedPhone,
                      });
                    }}
                    className={`flex items-center justify-between gap-2 rounded-xl border border-slate-100 dark:border-slate-800 px-3.5 py-3 ${
                      canAdmin
                        ? 'cursor-pointer hover:border-brand-400 transition'
                        : ''
                    }`}
                  >
                    <div className="min-w-0 flex-1">
                      <div className="text-sm font-bold flex items-center gap-2 flex-wrap">
                        <span style={{ color: roleColor }}>{u.name}</span>
                        <span
                          className="rounded-md px-2 py-0.5 text-[10px] font-bold"
                          style={{
                            color: roleColor,
                            backgroundColor: `${roleColor}1F`,
                          }}
                        >
                          {u.role}
                        </span>
                        {isCreator && (
                          <span className="rounded-full bg-amber-100 text-amber-800 dark:bg-amber-950/60 dark:text-amber-300 px-2 py-0.5 text-[10px] font-extrabold">
                            Creator
                          </span>
                        )}
                      </div>
                      <div className="text-xs font-mono text-slate-500 mt-0.5">
                        {maskMobileForUi(u.phone)}
                      </div>
                    </div>
                    <div className="flex items-center gap-1 shrink-0">
                      {canAdmin && (
                        <button
                          type="button"
                          onClick={(e) => {
                            e.stopPropagation();
                            setEditErr('');
                            setEditing({
                              id: u.id,
                              name: u.name,
                              phone: isProtectedPhone ? 'Protected' : u.phone,
                              role: u.role,
                              isCreator,
                              isProtectedPhone,
                            });
                          }}
                          className="tap-target rounded-xl text-brand-600 dark:text-blue-400 hover:bg-slate-100 dark:hover:bg-slate-800 px-2.5 text-xs font-bold inline-flex items-center gap-1"
                          aria-label={`Edit ${u.name}`}
                        >
                          <Edit3 className="h-4 w-4" />
                        </button>
                      )}
                      {canAdmin && !locked && (
                        <button
                          type="button"
                          disabled={busy}
                          onClick={(e) => {
                            e.stopPropagation();
                            void onRemoveAdmin(u.id, group);
                          }}
                          className="tap-target rounded-xl text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/40 px-3 text-xs font-bold inline-flex items-center gap-1"
                        >
                          <Trash2 className="h-4 w-4" /> Remove
                        </button>
                      )}
                      {locked && (
                        <span className="text-[11px] font-semibold text-slate-400">
                          Protected
                        </span>
                      )}
                    </div>
                  </div>
                );
              })
            )}
          </div>
        );
      })}

      {canAdmin && editing && (
        <Modal
          title="Edit Admin / Moderator"
          onClose={() => setEditing(null)}
        >
          <form onSubmit={handleSaveEdit} className="space-y-3">
            <div>
              <label className="block text-xs font-semibold mb-1">Full Name *</label>
              <input
                type="text"
                value={editing.name}
                onChange={(e) =>
                  setEditing((prev) =>
                    prev ? { ...prev, name: e.target.value } : prev
                  )
                }
                className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold mb-1">
                {editing.isProtectedPhone
                  ? 'Mobile (Protected)'
                  : '10-Digit Mobile *'}
              </label>
              <input
                type="tel"
                disabled={editing.isProtectedPhone}
                value={editing.phone}
                onChange={(e) =>
                  setEditing((prev) =>
                    prev
                      ? {
                          ...prev,
                          phone: e.target.value.replace(/\D/g, '').slice(0, 12),
                        }
                      : prev
                  )
                }
                className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm font-mono disabled:opacity-60"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold mb-1">Role</label>
              <select
                value={editing.role}
                onChange={(e) =>
                  setEditing((prev) =>
                    prev ? { ...prev, role: e.target.value } : prev
                  )
                }
                className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
              >
                {managerRoleOptions
                  .filter(
                    (rc) =>
                      !editing.isCreator ||
                      roleBaseLevelFor(company, rc.name) === 'Admin'
                  )
                  .map((rc) => (
                    <option key={rc.id} value={rc.name}>
                      {rc.name} ({rc.baseLevel})
                    </option>
                  ))}
              </select>
              {editing.isCreator && (
                <p className="text-[11px] text-slate-500 mt-1">
                  Company creator stays in Admin permission level.
                </p>
              )}
            </div>
            {editErr && <p className="text-xs text-rose-600">{editErr}</p>}
            <div className="flex gap-2 pt-1">
              <button
                type="button"
                onClick={() => setEditing(null)}
                className="tap-target flex-1 rounded-xl border border-slate-300 dark:border-slate-700 text-xs font-bold py-2.5"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={busy}
                className="tap-target flex-1 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-xs font-bold py-2.5 disabled:opacity-60"
              >
                {busy ? 'Saving...' : 'Save Changes'}
              </button>
            </div>
          </form>
        </Modal>
      )}
    </div>
  );
};

// --- Audit Logs View ---

export const LogsView: React.FC<{ company: Company }> = ({ company }) => (
  <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 space-y-2">
    <h2 className="text-sm font-extrabold text-slate-900 dark:text-white mb-2">
      Audit Logs ({company.logs.length})
    </h2>
    {company.logs.length === 0 ? (
      <p className="text-xs text-slate-500 py-6 text-center">No audit entries yet.</p>
    ) : (
      company.logs.map((l) => (
        <div
          key={l.id}
          className="border-b border-slate-100 dark:border-slate-800 pb-2.5 last:border-0 text-xs"
        >
          <div className="flex items-center justify-between gap-2">
            <span className="font-bold text-slate-900 dark:text-white">{l.action}</span>
            <span className="font-mono text-[11px] text-slate-400">
              {l.date} • {l.time}
            </span>
          </div>
          <div className="text-slate-600 dark:text-slate-400 mt-0.5">
            {l.target} — {l.note} (by {l.actor})
          </div>
        </div>
      ))
    )}
  </div>
);

// --- Settings View (Companies List + Edit + 10s Delete Countdown + Support + Webhook) ---

export const SettingsView: React.FC<{
  profile: UserProfile;
  canAdmin: boolean;
  companies: Company[];
  activeCompany: Company;
  darkMode: boolean;
  lang: string;
  busy: boolean;
  onToggleDark: () => void;
  onChangeLang: (langId: string) => void;
  onOpenCompany: (company: Company) => void;
  onCreateCompany: () => void;
  onUpdateCompany: (
    companyId: string,
    name: string,
    location: string,
    shifts: string
  ) => Promise<boolean>;
  onDeleteCompany: (companyId: string) => Promise<boolean>;
  onSaveRoleConfig: (editingId: string | null, config: RoleConfig) => Promise<boolean>;
  onDeleteRoleConfig: (roleId: string) => Promise<boolean>;
  onSaveWebhookConfig: (config: DiscordWebhookConfig) => Promise<boolean>;
  onSendWebhookTest: (
    url: string,
    label: string,
    useEmbed: boolean,
    colorHex: string
  ) => Promise<void>;
  onSignOut: () => void;
}> = ({
  profile,
  canAdmin,
  companies,
  activeCompany,
  darkMode,
  lang,
  busy,
  onToggleDark,
  onChangeLang,
  onOpenCompany,
  onCreateCompany,
  onUpdateCompany,
  onDeleteCompany,
  onSaveRoleConfig,
  onDeleteRoleConfig,
  onSaveWebhookConfig,
  onSendWebhookTest,
  onSignOut,
}) => {
  const copy = useMemo(() => copyForLanguage(lang), [lang]);
  const currentLang = useMemo(() => languageOptionFor(lang), [lang]);
  const [selected, setSelected] = useState<Company | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<Company | null>(null);
  const [langExpanded, setLangExpanded] = useState(false);
  const [rolesExpanded, setRolesExpanded] = useState(false);
  const [showRoleForm, setShowRoleForm] = useState(false);
  const [editingRoleId, setEditingRoleId] = useState<string | null>(null);
  const [editingRoleIsSystem, setEditingRoleIsSystem] = useState(false);
  const [rName, setRName] = useState('');
  const [rBase, setRBase] = useState<'Admin' | 'Moderator' | 'Staff'>('Staff');
  const [rColor, setRColor] = useState('#2563EB');
  const [webhookExpanded, setWebhookExpanded] = useState(false);
  const [whConfig, setWhConfig] = useState<DiscordWebhookConfig>(
    () => activeCompany.discordWebhook || DEFAULT_DISCORD_WEBHOOK_CONFIG
  );

  useEffect(() => {
    setWhConfig({
      ...DEFAULT_DISCORD_WEBHOOK_CONFIG,
      ...(activeCompany.discordWebhook || {}),
    });
  }, [activeCompany.id, activeCompany.discordWebhook]);

  const setWh = <K extends keyof DiscordWebhookConfig>(
    key: K,
    val: DiscordWebhookConfig[K]
  ) => setWhConfig((prev) => ({ ...prev, [key]: val }));

  const canEdit = (c: Company) =>
    Boolean(profile.isOwner || c.roleForUser === 'Admin' || c.creatorUid === profile.uid);
  const canDelete = (c: Company) =>
    Boolean(profile.isOwner || (c.creatorUid && c.creatorUid === profile.uid));

  const colorPresets = [
    { hex: '#2563EB', label: 'Blue' },
    { hex: '#10B981', label: 'Green' },
    { hex: '#6366F1', label: 'Indigo' },
    { hex: '#F59E0B', label: 'Amber' },
    { hex: '#EF4444', label: 'Red' },
    { hex: '#475569', label: 'Slate' },
  ];

  const renderToggleRow = (
    label: string,
    checked: boolean,
    onChange: (next: boolean) => void
  ) => (
    <label className="flex items-center justify-between gap-3 py-1.5 cursor-pointer select-none">
      <span className="text-xs font-medium text-slate-700 dark:text-slate-200">{label}</span>
      <input
        type="checkbox"
        checked={checked}
        onChange={(e) => onChange(e.target.checked)}
        className="h-4 w-4 accent-brand-600 rounded"
      />
    </label>
  );

  return (
    <div className="space-y-4">
      {/* Companies Management List */}
      <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 sm:p-5 space-y-3">
        <div className="flex items-center justify-between gap-2">
          <h2 className="text-sm font-extrabold text-slate-900 dark:text-white flex items-center gap-2">
            <Building2 className="h-4 w-4 text-brand-600" /> {copy.companies} ({companies.length})
          </h2>
          <button
            type="button"
            onClick={onCreateCompany}
            className="text-xs font-bold text-brand-600 dark:text-blue-400 hover:underline inline-flex items-center gap-1"
          >
            <Plus className="h-3.5 w-3.5" /> New
          </button>
        </div>
        <div className="space-y-2">
          {companies.map((c) => (
            <button
              key={c.id}
              type="button"
              onClick={() => setSelected(c)}
              className={`w-full text-left rounded-xl border p-3.5 flex items-center justify-between gap-2 transition ${
                c.id === activeCompany.id
                  ? 'border-brand-500 bg-brand-50/40 dark:bg-brand-950/20'
                  : 'border-slate-200 dark:border-slate-800 hover:border-brand-400'
              }`}
            >
              <div className="min-w-0">
                <div className="text-sm font-bold text-slate-900 dark:text-white flex items-center gap-2 truncate">
                  {c.name}
                  {c.id === activeCompany.id && (
                    <span className="rounded-full bg-emerald-100 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-300 px-2 py-0.5 text-[10px] font-bold">
                      Active
                    </span>
                  )}
                </div>
                <div className="text-xs text-slate-500 dark:text-slate-400">
                  {c.location || 'No location'} • {c.roleForUser} • {c.staff.length} Staff
                </div>
              </div>
              <ChevronRight className="h-4 w-4 text-slate-400 shrink-0" />
            </button>
          ))}
        </div>
      </div>

      {/* Collapsible 12-Language Selector (matches Android APK) */}
      <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 overflow-hidden">
        <button
          type="button"
          onClick={() => setLangExpanded((v) => !v)}
          className="w-full p-4 sm:p-5 flex items-center justify-between gap-3 text-left hover:bg-slate-50 dark:hover:bg-slate-800/40 transition"
        >
          <div className="flex items-center gap-3">
            <Globe className="h-4 w-4 text-brand-600 shrink-0" />
            <div>
              <div className="text-sm font-bold text-slate-900 dark:text-white">
                {copy.language}
              </div>
              <div className="text-xs text-slate-500">
                {currentLang.native} ({currentLang.label})
                {currentLang.rtl ? ' • RTL' : ''}
              </div>
            </div>
          </div>
          <ChevronRight
            className={`h-4 w-4 text-slate-400 transition-transform ${
              langExpanded ? 'rotate-90' : ''
            }`}
          />
        </button>
        {langExpanded && (
          <div className="border-t border-slate-100 dark:border-slate-800 p-3 grid grid-cols-2 sm:grid-cols-3 gap-2">
            {APP_LANGUAGES.map((opt) => {
              const active = opt.id === lang;
              return (
                <button
                  key={opt.id}
                  type="button"
                  onClick={() => {
                    onChangeLang(opt.id);
                    setLangExpanded(false);
                  }}
                  className={`tap-target rounded-xl border px-3 py-2 text-left transition ${
                    active
                      ? 'border-brand-500 bg-brand-50 dark:bg-brand-950/30 text-brand-700 dark:text-blue-300'
                      : 'border-slate-200 dark:border-slate-700 hover:border-brand-400'
                  }`}
                >
                  <div className="text-xs font-bold">{opt.native}</div>
                  <div className="text-[10px] text-slate-500 dark:text-slate-400">
                    {opt.label}
                    {opt.rtl ? ' • RTL' : ''}
                  </div>
                </button>
              );
            })}
          </div>
        )}
      </div>

      {/* Appearance & Support */}
      <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 sm:p-5 space-y-3">
        <div className="flex items-center justify-between">
          <div>
            <div className="text-sm font-bold text-slate-900 dark:text-white">
              {copy.appearance}
            </div>
            <div className="text-xs text-slate-500">
              {darkMode ? 'Dark Mode' : 'Light Mode'}
            </div>
          </div>
          <button
            type="button"
            onClick={onToggleDark}
            className="tap-target inline-flex items-center gap-2 rounded-xl border border-slate-300 dark:border-slate-700 px-4 py-2 text-xs font-bold"
          >
            {darkMode ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            Toggle
          </button>
        </div>

        {canAdmin && (
          <div className="border-t border-slate-100 dark:border-slate-800 pt-3 flex items-center justify-between gap-3">
            <div>
              <div className="text-sm font-bold text-slate-900 dark:text-white">
                {copy.discordSupport}
              </div>
              <div className="text-xs text-slate-500">Open official help server directly</div>
            </div>
            <a
              href={DISCORD_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="tap-target inline-flex items-center gap-1.5 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold px-4 py-2.5"
            >
              Support <ExternalLink className="h-3.5 w-3.5" />
            </a>
          </div>
        )}
      </div>

      {/* Roles & Color Customization (Admin / Developer ONLY) */}
      {canAdmin && (() => {
        const rolesList =
          activeCompany.customRoles && activeCompany.customRoles.length > 0
            ? activeCompany.customRoles
            : DEFAULT_ROLE_CONFIGS;
        return (
          <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 overflow-hidden">
            <button
              type="button"
              onClick={() => setRolesExpanded((v) => !v)}
              className="w-full p-4 sm:p-5 flex items-center justify-between gap-3 text-left hover:bg-slate-50 dark:hover:bg-slate-800/40 transition"
            >
              <div className="flex items-center gap-3">
                <Shield className="h-4 w-4 text-purple-600 shrink-0" />
                <div>
                  <div className="text-sm font-bold text-slate-900 dark:text-white">
                    Roles & Colors
                  </div>
                  <div className="text-xs text-slate-500">
                    {rolesList.length} roles • Customize role badges & name colors
                  </div>
                </div>
              </div>
              <ChevronRight
                className={`h-4 w-4 text-slate-400 transition-transform ${
                  rolesExpanded ? 'rotate-90' : ''
                }`}
              />
            </button>

            {rolesExpanded && (
              <div className="border-t border-slate-100 dark:border-slate-800 p-4 space-y-3">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-semibold text-slate-500">
                    Built-in & Custom Roles
                  </span>
                  <button
                    type="button"
                    onClick={() => {
                      setEditingRoleId(null);
                      setEditingRoleIsSystem(false);
                      setRName('');
                      setRBase('Staff');
                      setRColor('#2563EB');
                      setShowRoleForm(true);
                    }}
                    className="inline-flex items-center gap-1 text-xs font-bold text-purple-600 dark:text-purple-400 hover:underline"
                  >
                    <Plus className="h-3.5 w-3.5" /> New Role
                  </button>
                </div>

                {showRoleForm && (
                  <div className="rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800/50 p-3.5 space-y-3">
                    <input
                      type="text"
                      disabled={editingRoleIsSystem}
                      value={rName}
                      onChange={(e) => setRName(e.target.value)}
                      placeholder="Role Name (e.g. Supervisor)"
                      className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-2 text-sm disabled:opacity-60"
                    />
                    {!editingRoleIsSystem && (
                      <div className="grid grid-cols-3 gap-2">
                        {(['Admin', 'Moderator', 'Staff'] as const).map((lvl) => (
                          <button
                            key={lvl}
                            type="button"
                            onClick={() => setRBase(lvl)}
                            className={`rounded-lg py-2 text-xs font-bold border transition ${
                              rBase === lvl
                                ? 'bg-brand-600 text-white border-brand-600'
                                : 'bg-white dark:bg-slate-900 border-slate-300 dark:border-slate-700 text-slate-700 dark:text-slate-200'
                            }`}
                          >
                            {lvl}
                          </button>
                        ))}
                      </div>
                    )}
                    <div>
                      <div className="text-[11px] font-semibold text-slate-500 mb-2">
                        Role Color
                      </div>
                      <div className="grid grid-cols-6 gap-2">
                        {ROLE_COLOR_PALETTE.map((c) => {
                          const selected =
                            rColor.toLowerCase() === c.hex.toLowerCase();
                          return (
                            <button
                              key={c.hex}
                              type="button"
                              title={c.label}
                              onClick={() => setRColor(c.hex)}
                              className="h-9 w-full rounded-full flex items-center justify-center transition ring-offset-2 dark:ring-offset-slate-900"
                              style={{
                                backgroundColor: c.hex,
                                boxShadow: selected
                                  ? `0 0 0 2px #fff, 0 0 0 4px ${c.hex}`
                                  : undefined,
                              }}
                            >
                              {selected && <Check className="h-4 w-4 text-white" />}
                            </button>
                          );
                        })}
                      </div>
                    </div>
                    <div
                      className="rounded-lg px-3 py-2 text-xs font-bold flex items-center gap-2"
                      style={{
                        color: rColor,
                        backgroundColor: `${rColor}1F`,
                      }}
                    >
                      <span
                        className="h-2.5 w-2.5 rounded-full"
                        style={{ backgroundColor: rColor }}
                      />
                      Preview: {rName.trim() || 'Sample Member'}
                    </div>
                    <div className="flex gap-2">
                      <button
                        type="button"
                        onClick={() => {
                          setShowRoleForm(false);
                          setEditingRoleId(null);
                        }}
                        className="tap-target flex-1 rounded-xl border border-slate-300 dark:border-slate-700 text-xs font-bold py-2"
                      >
                        Cancel
                      </button>
                      <button
                        type="button"
                        disabled={busy || !rName.trim()}
                        onClick={async () => {
                          const ok = await onSaveRoleConfig(editingRoleId, {
                            id: editingRoleId || '',
                            name: rName.trim(),
                            colorHex: rColor,
                            baseLevel: rBase,
                            isSystem: editingRoleIsSystem,
                          });
                          if (ok) {
                            setShowRoleForm(false);
                            setEditingRoleId(null);
                            setRName('');
                          }
                        }}
                        className="tap-target flex-1 rounded-xl bg-purple-600 hover:bg-purple-700 text-white text-xs font-bold py-2 disabled:opacity-60"
                      >
                        {busy ? 'Saving...' : 'Save Role'}
                      </button>
                    </div>
                  </div>
                )}

                <div className="space-y-2">
                  {rolesList.map((rc) => (
                    <div
                      key={rc.id}
                      className="flex items-center justify-between gap-2 rounded-xl border border-slate-200 dark:border-slate-800 px-3.5 py-2.5"
                    >
                      <div className="flex items-center gap-2.5 min-w-0">
                        <span
                          className="h-3.5 w-3.5 rounded-full shrink-0"
                          style={{ backgroundColor: rc.colorHex }}
                        />
                        <div className="min-w-0">
                          <div
                            className="text-sm font-bold truncate"
                            style={{ color: rc.colorHex }}
                          >
                            {rc.name}
                          </div>
                          <div className="text-[11px] text-slate-500">
                            Base: {rc.baseLevel}
                            {rc.isSystem ? ' • Built-in' : ' • Custom'}
                          </div>
                        </div>
                      </div>
                      <div className="flex items-center gap-1 shrink-0">
                        <button
                          type="button"
                          onClick={() => {
                            setEditingRoleId(rc.id);
                            setEditingRoleIsSystem(Boolean(rc.isSystem));
                            setRName(rc.name);
                            setRBase(rc.baseLevel);
                            setRColor(rc.colorHex);
                            setShowRoleForm(true);
                          }}
                          className="tap-target rounded-lg text-brand-600 dark:text-blue-400 hover:bg-slate-100 dark:hover:bg-slate-800 p-2"
                          aria-label={`Edit ${rc.name}`}
                        >
                          <Edit3 className="h-4 w-4" />
                        </button>
                        {!rc.isSystem && (
                          <button
                            type="button"
                            disabled={busy}
                            onClick={() => void onDeleteRoleConfig(rc.id)}
                            className="tap-target rounded-lg text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/40 p-2"
                            aria-label={`Delete ${rc.name}`}
                          >
                            <Trash2 className="h-4 w-4" />
                          </button>
                        )}
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>
        );
      })()}

      {/* Dual Discord Webhook Configuration (Admin / Developer only — exact Android APK parity) */}
      {canAdmin && (
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 overflow-hidden">
          <button
            type="button"
            onClick={() => setWebhookExpanded((v) => !v)}
            className="w-full p-4 sm:p-5 flex items-center justify-between gap-3 text-left hover:bg-slate-50 dark:hover:bg-slate-800/40 transition"
          >
            <div>
              <div className="text-sm font-bold text-slate-900 dark:text-white flex items-center gap-2">
                <Send className="h-4 w-4 text-indigo-600" /> {copy.discordWebhook}
              </div>
              <div className="text-xs text-slate-500">
                Report: {whConfig.reportEnabled ? 'ON' : 'OFF'} • Logs:{' '}
                {whConfig.enabled ? 'ON' : 'OFF'} (Dual channels + Embeds)
              </div>
            </div>
            <ChevronRight
              className={`h-4 w-4 text-slate-400 transition-transform ${
                webhookExpanded ? 'rotate-90' : ''
              }`}
            />
          </button>

          {webhookExpanded && (
            <div className="border-t border-slate-100 dark:border-slate-800 p-4 sm:p-5 space-y-5">
              {/* SECTION 1 (TOP): DAILY REPORT WEBHOOK */}
              <div className="rounded-xl border border-emerald-200 dark:border-emerald-900/70 bg-emerald-50/40 dark:bg-emerald-950/20 p-4 space-y-3">
                <div className="flex items-center justify-between gap-3">
                  <div>
                    <div className="text-sm font-extrabold text-emerald-800 dark:text-emerald-300">
                      1. Daily Report Webhook
                    </div>
                    <div className="text-[11px] text-slate-500 dark:text-slate-400">
                      Channel for &quot;-&gt; webhook&quot; daily attendance reports
                    </div>
                  </div>
                  <label className="inline-flex items-center gap-2 text-xs font-bold cursor-pointer">
                    <input
                      type="checkbox"
                      checked={whConfig.reportEnabled}
                      onChange={(e) => setWh('reportEnabled', e.target.checked)}
                      className="h-4 w-4 accent-emerald-600"
                    />
                    {whConfig.reportEnabled ? 'ON' : 'OFF'}
                  </label>
                </div>

                <input
                  type="url"
                  value={whConfig.reportWebhookUrl}
                  onChange={(e) => setWh('reportWebhookUrl', e.target.value)}
                  placeholder="https://discord.com/api/webhooks/..."
                  className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-2.5 text-xs font-mono"
                />

                <button
                  type="button"
                  disabled={busy || !whConfig.reportWebhookUrl.trim()}
                  onClick={() =>
                    void onSendWebhookTest(
                      whConfig.reportWebhookUrl,
                      'Daily Report',
                      whConfig.reportUseEmbed,
                      whConfig.reportEmbedColorHex
                    )
                  }
                  className="tap-target w-full inline-flex items-center justify-center gap-1.5 rounded-xl border border-emerald-600 text-emerald-700 dark:text-emerald-300 text-xs font-bold px-4 py-2.5 disabled:opacity-50"
                >
                  <Send className="h-3.5 w-3.5" /> Send Test Report
                </button>

                <div className="border-t border-emerald-200/70 dark:border-emerald-900/50 pt-3 space-y-2">
                  <div className="text-xs font-extrabold uppercase tracking-wider text-slate-600 dark:text-slate-300">
                    Embed Style Settings
                  </div>
                  {renderToggleRow('Send as Rich Embed Card', whConfig.reportUseEmbed, (v) =>
                    setWh('reportUseEmbed', v)
                  )}
                  <input
                    type="text"
                    value={whConfig.reportTitle}
                    onChange={(e) => setWh('reportTitle', e.target.value)}
                    placeholder="Custom Report Title"
                    className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-2 text-xs"
                  />
                  <div className="grid grid-cols-3 sm:grid-cols-6 gap-1.5 pt-1">
                    {colorPresets.map((p) => {
                      const active =
                        whConfig.reportEmbedColorHex.toLowerCase() === p.hex.toLowerCase();
                      return (
                        <button
                          key={p.hex}
                          type="button"
                          onClick={() => setWh('reportEmbedColorHex', p.hex)}
                          className={`rounded-lg border px-2 py-2 flex flex-col items-center gap-1 text-[10px] font-bold transition ${
                            active
                              ? 'border-slate-900 dark:border-white bg-white dark:bg-slate-800 shadow-sm'
                              : 'border-slate-200 dark:border-slate-700 opacity-80'
                          }`}
                        >
                          <span
                            className="h-3.5 w-3.5 rounded"
                            style={{ backgroundColor: p.hex }}
                          />
                          {p.label}
                        </button>
                      );
                    })}
                  </div>
                </div>

                <div className="border-t border-emerald-200/70 dark:border-emerald-900/50 pt-2 divide-y divide-emerald-100/70 dark:divide-emerald-900/40">
                  {renderToggleRow(
                    'Include Summary Counts (P/H/1½/D/A)',
                    whConfig.reportIncludeSummary,
                    (v) => setWh('reportIncludeSummary', v)
                  )}
                  {renderToggleRow(
                    'Include Staff-by-Staff List',
                    whConfig.reportIncludeStaffList,
                    (v) => setWh('reportIncludeStaffList', v)
                  )}
                  {renderToggleRow(
                    'Absent / Unmarked Staff Only',
                    whConfig.reportIncludeAbsentOnly,
                    (v) => setWh('reportIncludeAbsentOnly', v)
                  )}
                  {renderToggleRow(
                    'Include In / Out Times',
                    whConfig.reportIncludeInOutTime,
                    (v) => setWh('reportIncludeInOutTime', v)
                  )}
                  {renderToggleRow(
                    'Include OT Hours & Fines',
                    whConfig.reportIncludeOtFine,
                    (v) => setWh('reportIncludeOtFine', v)
                  )}
                  {renderToggleRow(
                    'Include Attendance Notes',
                    whConfig.reportIncludeNotes,
                    (v) => setWh('reportIncludeNotes', v)
                  )}
                  {renderToggleRow(
                    'Include Footer (Sender & Time)',
                    whConfig.reportIncludeFooter,
                    (v) => setWh('reportIncludeFooter', v)
                  )}
                  {renderToggleRow(
                    'Ping @everyone with Report',
                    whConfig.reportMentionEveryone,
                    (v) => setWh('reportMentionEveryone', v)
                  )}
                </div>
              </div>

              {/* SECTION 2 (BOTTOM): LIVE LOGS WEBHOOK */}
              <div className="rounded-xl border border-indigo-200 dark:border-indigo-900/70 bg-indigo-50/40 dark:bg-indigo-950/20 p-4 space-y-3">
                <div className="flex items-center justify-between gap-3">
                  <div>
                    <div className="text-sm font-extrabold text-indigo-800 dark:text-indigo-300">
                      2. Live Logs Webhook
                    </div>
                    <div className="text-[11px] text-slate-500 dark:text-slate-400">
                      Separate channel for live event alerts
                    </div>
                  </div>
                  <label className="inline-flex items-center gap-2 text-xs font-bold cursor-pointer">
                    <input
                      type="checkbox"
                      checked={whConfig.enabled}
                      onChange={(e) => setWh('enabled', e.target.checked)}
                      className="h-4 w-4 accent-indigo-600"
                    />
                    {whConfig.enabled ? 'ON' : 'OFF'}
                  </label>
                </div>

                <input
                  type="url"
                  value={whConfig.webhookUrl}
                  onChange={(e) => setWh('webhookUrl', e.target.value)}
                  placeholder="https://discord.com/api/webhooks/..."
                  className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-2.5 text-xs font-mono"
                />

                <button
                  type="button"
                  disabled={busy || !whConfig.webhookUrl.trim()}
                  onClick={() =>
                    void onSendWebhookTest(
                      whConfig.webhookUrl,
                      'Logs',
                      whConfig.logsUseEmbed,
                      '#6366F1'
                    )
                  }
                  className="tap-target w-full inline-flex items-center justify-center gap-1.5 rounded-xl border border-indigo-600 text-indigo-700 dark:text-indigo-300 text-xs font-bold px-4 py-2.5 disabled:opacity-50"
                >
                  <Send className="h-3.5 w-3.5" /> Send Test Log
                </button>

                <div className="border-t border-indigo-200/70 dark:border-indigo-900/50 pt-2 divide-y divide-indigo-100/70 dark:divide-indigo-900/40">
                  {renderToggleRow(
                    'Attendance Changes (P/H/1½/D/A)',
                    whConfig.notifyAttendance,
                    (v) => setWh('notifyAttendance', v)
                  )}
                  {renderToggleRow(
                    'Geo-Fence Entry / Exit',
                    whConfig.notifyGeoFence,
                    (v) => setWh('notifyGeoFence', v)
                  )}
                  {renderToggleRow(
                    'Leave & Advance Approvals',
                    whConfig.notifyApprovals,
                    (v) => setWh('notifyApprovals', v)
                  )}
                  {renderToggleRow(
                    'Plant Broadcast Messages',
                    whConfig.notifyBroadcasts,
                    (v) => setWh('notifyBroadcasts', v)
                  )}
                  {renderToggleRow(
                    'Staff Added / Updated',
                    whConfig.notifyStaffChanges,
                    (v) => setWh('notifyStaffChanges', v)
                  )}
                  {renderToggleRow(
                    'Work & Pending Jobs',
                    whConfig.notifyWorkTasks,
                    (v) => setWh('notifyWorkTasks', v)
                  )}
                  {renderToggleRow(
                    'Format Logs as Embed Cards',
                    whConfig.logsUseEmbed,
                    (v) => setWh('logsUseEmbed', v)
                  )}
                  {renderToggleRow(
                    'Include Actor Name',
                    whConfig.includeActorName,
                    (v) => setWh('includeActorName', v)
                  )}
                  {renderToggleRow(
                    'Include Date & Time',
                    whConfig.includeTimestamp,
                    (v) => setWh('includeTimestamp', v)
                  )}
                </div>
              </div>

              <button
                type="button"
                disabled={busy}
                onClick={async () => {
                  await onSaveWebhookConfig(whConfig);
                }}
                className="tap-target w-full rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-xs font-extrabold py-3 disabled:opacity-50"
              >
                Save Both Webhook Settings
              </button>
            </div>
          )}
        </div>
      )}

      <button
        type="button"
        onClick={onSignOut}
        className="tap-target w-full inline-flex items-center justify-center gap-2 rounded-2xl border border-rose-300 dark:border-rose-900 text-rose-600 dark:text-rose-400 font-bold text-sm py-3 hover:bg-rose-50 dark:hover:bg-rose-950/30"
      >
        <LogOut className="h-4 w-4" /> Sign Out
      </button>

      {selected && (
        <CompanyManageModal
          company={selected}
          isActive={selected.id === activeCompany.id}
          canEdit={canEdit(selected)}
          canDelete={canDelete(selected)}
          busy={busy}
          onClose={() => setSelected(null)}
          onOpen={() => {
            onOpenCompany(selected);
            setSelected(null);
          }}
          onSave={async (n, l, sh) => {
            const ok = await onUpdateCompany(selected.id, n, l, sh);
            if (ok) setSelected(null);
          }}
          onRequestDelete={() => {
            const target = selected;
            setSelected(null);
            setDeleteTarget(target);
          }}
        />
      )}

      {deleteTarget && (
        <DeleteCompanyCountdownModal
          company={deleteTarget}
          busy={busy}
          onClose={() => setDeleteTarget(null)}
          onConfirmDelete={async () => {
            const ok = await onDeleteCompany(deleteTarget.id);
            if (ok) setDeleteTarget(null);
          }}
        />
      )}
    </div>
  );
};

const CompanyManageModal: React.FC<{
  company: Company;
  isActive: boolean;
  canEdit: boolean;
  canDelete: boolean;
  busy: boolean;
  onClose: () => void;
  onOpen: () => void;
  onSave: (name: string, location: string, shifts: string) => void;
  onRequestDelete: () => void;
}> = ({
  company,
  isActive,
  canEdit,
  canDelete,
  busy,
  onClose,
  onOpen,
  onSave,
  onRequestDelete,
}) => {
  const [editing, setEditing] = useState(false);
  const [name, setName] = useState(company.name);
  const [location, setLocation] = useState(company.location);
  const [shifts, setShifts] = useState(company.shifts);

  return (
    <Modal
      title={company.name}
      subtitle={`Role: ${company.roleForUser} • ${company.staff.length} Staff • ${company.admins.length} Admins`}
      onClose={onClose}
    >
      {!editing ? (
        <div className="space-y-4">
          <div className="rounded-xl bg-slate-50 dark:bg-slate-800/70 p-3.5 text-xs space-y-1.5">
            <div>
              <span className="text-slate-500">Location:</span>{' '}
              <strong>{company.location || 'Not set'}</strong>
            </div>
            <div>
              <span className="text-slate-500">Shifts:</span>{' '}
              <strong>{company.shifts}</strong>
            </div>
            <div>
              <span className="text-slate-500">Geo-Fence:</span>{' '}
              <strong className="font-mono">
                {company.geoFence.radiusMeters}m radius
              </strong>
            </div>
          </div>

          {!isActive && (
            <button
              type="button"
              onClick={onOpen}
              className="tap-target w-full rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-sm py-3"
            >
              Open Company
            </button>
          )}

          <div className="grid grid-cols-2 gap-2.5">
            <button
              type="button"
              disabled={!canEdit}
              onClick={() => setEditing(true)}
              className="tap-target inline-flex items-center justify-center gap-1.5 rounded-xl border border-slate-300 dark:border-slate-700 font-bold text-sm disabled:opacity-40"
            >
              <Edit3 className="h-4 w-4" /> Edit
            </button>
            <button
              type="button"
              disabled={!canDelete}
              onClick={onRequestDelete}
              className="tap-target inline-flex items-center justify-center gap-1.5 rounded-xl bg-rose-600 hover:bg-rose-700 text-white font-bold text-sm disabled:opacity-40"
            >
              <Trash2 className="h-4 w-4" /> Delete
            </button>
          </div>
          {!canDelete && (
            <p className="text-[11px] text-slate-500">
              Only the company creator can permanently delete this company.
            </p>
          )}
        </div>
      ) : (
        <form
          className="space-y-3"
          onSubmit={(e) => {
            e.preventDefault();
            if (!name.trim()) return;
            onSave(name.trim(), location.trim(), shifts.trim() || 'Day / Night');
          }}
        >
          <div>
            <label className="block text-xs font-semibold mb-1">Company Name</label>
            <input
              type="text"
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold mb-1">Location</label>
            <input
              type="text"
              value={location}
              onChange={(e) => setLocation(e.target.value)}
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold mb-1">Shifts</label>
            <input
              type="text"
              value={shifts}
              onChange={(e) => setShifts(e.target.value)}
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3 py-2.5 text-sm"
            />
          </div>
          <div className="flex gap-2 pt-1">
            <button
              type="button"
              onClick={() => setEditing(false)}
              className="tap-target flex-1 rounded-xl border border-slate-300 dark:border-slate-700 font-semibold text-sm inline-flex items-center justify-center gap-1"
            >
              <X className="h-4 w-4" /> Cancel
            </button>
            <button
              type="submit"
              disabled={busy || !name.trim()}
              className="tap-target flex-1 rounded-xl bg-brand-600 text-white font-bold text-sm inline-flex items-center justify-center gap-1 disabled:opacity-50"
            >
              <Check className="h-4 w-4" /> Save
            </button>
          </div>
        </form>
      )}
    </Modal>
  );
};

const DeleteCompanyCountdownModal: React.FC<{
  company: Company;
  busy: boolean;
  onClose: () => void;
  onConfirmDelete: () => void;
}> = ({ company, busy, onClose, onConfirmDelete }) => {
  const [secondsLeft, setSecondsLeft] = useState(10);
  const [confirmed, setConfirmed] = useState(false);

  useEffect(() => {
    if (secondsLeft <= 0) return;
    const t = window.setTimeout(() => setSecondsLeft((s) => s - 1), 1000);
    return () => window.clearTimeout(t);
  }, [secondsLeft]);

  return (
    <Modal
      title="Delete Company Permanently?"
      subtitle={company.name}
      onClose={onClose}
      maxWidthClass="max-w-md"
    >
      <div className="space-y-4">
        <div className="rounded-xl bg-rose-50 dark:bg-rose-950/50 border border-rose-200 dark:border-rose-900 p-4 flex items-start gap-3">
          <AlertTriangle className="h-5 w-5 text-rose-600 shrink-0 mt-0.5" />
          <p className="text-xs text-rose-800 dark:text-rose-200 leading-relaxed">
            <strong>Warning:</strong> Deleting <strong>{company.name}</strong> removes
            all staff, attendance, advances, and logs from Firestore permanently.
            This action cannot be undone.
          </p>
        </div>

        <label
          className={`flex items-start gap-2.5 rounded-xl border p-3 text-xs font-medium ${
            secondsLeft > 0
              ? 'border-slate-200 dark:border-slate-800 opacity-50 cursor-not-allowed'
              : 'border-rose-300 dark:border-rose-800 cursor-pointer'
          }`}
        >
          <input
            type="checkbox"
            disabled={secondsLeft > 0}
            checked={confirmed}
            onChange={(e) => setConfirmed(e.target.checked)}
            className="mt-0.5 h-4 w-4 rounded border-slate-300 text-rose-600"
          />
          <span>
            I understand that all records for {company.name} will be permanently deleted.
          </span>
        </label>

        <div className="text-center text-xs font-mono font-bold text-slate-500">
          {secondsLeft > 0 ? (
            <>Please wait {secondsLeft}s before confirming...</>
          ) : (
            <span className="text-emerald-600 inline-flex items-center gap-1">
              <CheckCircle2 className="h-4 w-4" /> Confirmation unlocked
            </span>
          )}
        </div>

        <div className="flex gap-2">
          <button
            type="button"
            onClick={onClose}
            className="tap-target flex-1 rounded-xl border border-slate-300 dark:border-slate-700 font-semibold text-sm"
          >
            Cancel
          </button>
          <button
            type="button"
            disabled={busy || secondsLeft > 0 || !confirmed}
            onClick={onConfirmDelete}
            className="tap-target flex-1 rounded-xl bg-rose-600 hover:bg-rose-700 text-white font-bold text-sm disabled:opacity-40"
          >
            {secondsLeft > 0 ? `Delete (${secondsLeft}s)` : 'Delete Permanently'}
          </button>
        </div>
      </div>
    </Modal>
  );
};
