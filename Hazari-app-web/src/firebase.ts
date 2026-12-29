import { FirebaseApp, getApps, initializeApp } from 'firebase/app';
import {
  Auth,
  GoogleAuthProvider,
  browserLocalPersistence,
  createUserWithEmailAndPassword,
  getAuth,
  getRedirectResult,
  sendEmailVerification,
  sendPasswordResetEmail,
  setPersistence,
  signInWithEmailAndPassword,
  signInWithPopup,
  signInWithRedirect,
  signOut,
  updateProfile,
  User,
} from 'firebase/auth';
import {
  Firestore,
  collection,
  deleteDoc,
  doc,
  getDocFromServer,
  getDocsFromServer,
  initializeFirestore,
  memoryLocalCache,
  setDoc,
} from 'firebase/firestore';
import {
  AccessRole,
  AdminUser,
  AttendanceRecord,
  AttendanceTemplate,
  AuditLogEntry,
  Company,
  DEFAULT_ROLE_CONFIGS,
  RoleConfig,
  StaffLocation,
  StaffMember,
  UserProfile,
} from './types';
import {
  GOOGLE_WEB_CLIENT_ID_DEFAULT,
  defaultNamedTemplates,
  isOwnerEmail,
  isOwnerMobile,
  normalizeAccessRole,
  normalizeMobileDigits,
} from './utils';

export const FIREBASE_PROJECT_ID = 'hazari-app-cd06a';
export const FIREBASE_AUTH_DOMAIN = 'hazari-app-cd06a.firebaseapp.com';
export const FIREBASE_MESSAGING_SENDER_ID = '824496595711';
export const FIREBASE_APP_ID = '1:824496595711:web:25593f12c2dca36b6de2ca';
export const FIREBASE_MEASUREMENT_ID = 'G-N9CF1E7HM9';

export const FIRESTORE_USERS_COLLECTION = 'users';
export const FIRESTORE_COMPANIES_COLLECTION = 'hazari_companies';

function sanitizeEnvValue(raw?: string): string {
  const trimmed = (raw || '').trim();
  if (!trimmed || trimmed.startsWith('YOUR_') || trimmed.startsWith('MY_')) {
    return '';
  }
  return trimmed;
}

export const FIREBASE_API_KEY = sanitizeEnvValue(import.meta.env.VITE_FIREBASE_API_KEY);
export const GOOGLE_WEB_CLIENT_ID =
  sanitizeEnvValue(import.meta.env.VITE_GOOGLE_WEB_CLIENT_ID) ||
  GOOGLE_WEB_CLIENT_ID_DEFAULT;

export const isFirebaseConfigured = FIREBASE_API_KEY.length > 0;

let firebaseApp: FirebaseApp | null = null;
let firebaseAuth: Auth | null = null;
let firebaseDb: Firestore | null = null;

if (isFirebaseConfigured) {
  const config = {
    apiKey: FIREBASE_API_KEY,
    authDomain: FIREBASE_AUTH_DOMAIN,
    projectId: FIREBASE_PROJECT_ID,
    messagingSenderId: FIREBASE_MESSAGING_SENDER_ID,
    appId: FIREBASE_APP_ID,
    measurementId: FIREBASE_MEASUREMENT_ID,
  };
  firebaseApp = getApps().length ? getApps()[0] : initializeApp(config);
  firebaseAuth = getAuth(firebaseApp);
  // Strict persistent auth session ONLY (no localStorage/IndexedDB cache for Firestore data).
  setPersistence(firebaseAuth, browserLocalPersistence).catch(() => {
    // Browser may block storage in private mode; error surfaces during sign-in.
  });
  // Memory-only cache prevents any stale IndexedDB Firestore cache across sessions.
  firebaseDb = initializeFirestore(firebaseApp, {
    localCache: memoryLocalCache(),
  });
}

export const auth = firebaseAuth;
export const db = firebaseDb;

export class NoInternetError extends Error {
  constructor(message = 'No Internet connection. Please connect and retry.') {
    super(message);
    this.name = 'NoInternetError';
  }
}

export function isOfflineError(err: unknown): boolean {
  if (!navigator.onLine) return true;
  if (err instanceof NoInternetError) return true;
  const msg = String((err as { message?: string })?.message || '').toLowerCase();
  const code = String((err as { code?: string })?.code || '').toLowerCase();
  return (
    code === 'unavailable' ||
    code === 'failed-precondition' ||
    code === 'auth/network-request-failed' ||
    msg.includes('offline') ||
    msg.includes('network') ||
    msg.includes('failed to fetch') ||
    msg.includes('client is offline') ||
    msg.includes('could not reach cloud firestore')
  );
}

export function assertOnline(): void {
  if (typeof navigator !== 'undefined' && !navigator.onLine) {
    throw new NoInternetError('No Internet connection detected. Connect to internet and try again.');
  }
  if (!isFirebaseConfigured || !auth || !db) {
    throw new Error(
      'VITE_FIREBASE_API_KEY is missing. Configure it in .env and rebuild the web app.'
    );
  }
}

export function formatFirebaseError(err: unknown): string {
  if (err instanceof NoInternetError) return err.message;
  const e = err as { code?: string; message?: string };
  if (isOfflineError(err)) {
    return `No Internet: ${e?.message || 'Unable to reach Firebase server.'}`;
  }
  if (e?.code && e?.message) return `[${e.code}] ${e.message}`;
  return e?.message || 'Unexpected Firebase server error.';
}

export async function signInWithGoogleChooser(): Promise<User | null> {
  assertOnline();
  const provider = new GoogleAuthProvider();
  provider.setCustomParameters({ prompt: 'select_account' });
  try {
    const cred = await signInWithPopup(auth!, provider);
    return cred.user;
  } catch (err) {
    const code = String((err as { code?: string })?.code || '');
    if (
      code === 'auth/popup-blocked' ||
      code === 'auth/operation-not-supported-in-this-environment'
    ) {
      await signInWithRedirect(auth!, provider);
      return null;
    }
    throw err;
  }
}

export async function signInWithEmailPass(email: string, password: string): Promise<User> {
  assertOnline();
  const cred = await signInWithEmailAndPassword(auth!, email.trim().toLowerCase(), password);
  return cred.user;
}

export async function signUpWithEmailPass(
  name: string,
  email: string,
  password: string
): Promise<User> {
  assertOnline();
  const cred = await createUserWithEmailAndPassword(auth!, email.trim().toLowerCase(), password);
  if (name.trim()) {
    await updateProfile(cred.user, { displayName: name.trim() }).catch(() => {});
  }
  await sendEmailVerification(cred.user).catch(() => {});
  return cred.user;
}

export async function resetPasswordEmail(email: string): Promise<void> {
  assertOnline();
  await sendPasswordResetEmail(auth!, email.trim().toLowerCase());
}

export async function resolveGoogleRedirectResult(): Promise<User | null> {
  if (!auth) return null;
  try {
    const res = await getRedirectResult(auth);
    return res?.user || null;
  } catch (err) {
    if (isOfflineError(err)) throw new NoInternetError();
    throw err;
  }
}

export async function triggerEmailVerification(user: User): Promise<void> {
  assertOnline();
  await sendEmailVerification(user);
}

export async function reloadAuthUserFromServer(user: User): Promise<User> {
  assertOnline();
  await user.reload();
  // Force refresh token so Firestore security rules see updated email_verified claim.
  await user.getIdToken(true);
  return auth?.currentUser || user;
}

export async function signOutUser(): Promise<void> {
  if (!auth) return;
  await signOut(auth);
}

// --- Firestore: users/{uid} (SERVER-ONLY) ---

export async function fetchUserProfileFromServer(uid: string): Promise<UserProfile | null> {
  assertOnline();
  try {
    const ref = doc(db!, FIRESTORE_USERS_COLLECTION, uid);
    const snap = await getDocFromServer(ref);
    if (!snap.exists()) return null;
    const d = snap.data() || {};
    const phone = normalizeMobileDigits(String(d.phone || ''));
    const email = String(d.email || '');
    const owner = (await isOwnerEmail(email)) || (await isOwnerMobile(phone));
    const roleRaw = String(d.role || 'staff');
    return {
      uid: String(d.uid || uid),
      name: String(d.name || ''),
      email,
      emailVerified: Boolean(d.emailVerified),
      phone,
      role: owner ? 'developer' : normalizeAccessRole(roleRaw),
      companyId: String(d.companyId || ''),
      updatedAt: Number(d.updatedAt || 0),
      isOwner: owner,
    };
  } catch (err) {
    if (isOfflineError(err)) throw new NoInternetError();
    throw err;
  }
}

export async function saveUserProfileToServer(profile: {
  uid: string;
  name: string;
  email: string;
  emailVerified: boolean;
  phone: string;
  role: AccessRole;
  companyId: string;
}): Promise<void> {
  assertOnline();
  try {
    const ref = doc(db!, FIRESTORE_USERS_COLLECTION, profile.uid);
    await setDoc(
      ref,
      {
        uid: profile.uid,
        name: profile.name.trim(),
        email: profile.email.trim(),
        emailVerified: Boolean(profile.emailVerified),
        phone: normalizeMobileDigits(profile.phone),
        role: normalizeAccessRole(profile.role),
        companyId: profile.companyId || '',
        updatedAt: Date.now(),
      },
      { merge: true }
    );
  } catch (err) {
    if (isOfflineError(err)) throw new NoInternetError();
    throw err;
  }
}

// --- Firestore: hazari_companies/{companyId} (SERVER-ONLY, Android APK Compatible) ---

function parseCompanyObject(raw: Record<string, unknown>, docId: string): Company {
  const g = (raw.geoFence || {}) as Record<string, unknown>;
  const templatesRaw = Array.isArray(raw.templates) ? raw.templates : [];
  const templates: AttendanceTemplate[] = templatesRaw.length
    ? templatesRaw.map((t: Record<string, unknown>, idx: number) => ({
        id: String(t.id || `tpl_${idx}`),
        name: String(t.name || `Template ${idx + 1}`),
        autoPresent: Boolean(t.autoPresent),
        autoAbsent: Boolean(t.autoAbsent),
        selfieBased: Boolean(t.selfieBased),
        locationBased: t.locationBased !== false,
        trackInOut: t.trackInOut !== false,
        allowPreviousDays: true,
        maxBackdatedDays: 3650,
        shiftStart: String(t.shiftStart || '09:00'),
        shiftEnd: String(t.shiftEnd || '18:00'),
      }))
    : defaultNamedTemplates();

  const staff: StaffMember[] = Array.isArray(raw.staff)
    ? raw.staff.map((s: Record<string, unknown>, idx: number) => ({
        id: String(s.id || `s_${idx}`),
        uid: String(s.uid || ''),
        name: String(s.name || 'Staff'),
        phone: String(s.phone || ''),
        role: String(s.role || 'Operator'),
        dept: String(s.dept || 'Production'),
        salaryType: (['salary', 'daily', 'contract'].includes(String(s.salaryType))
          ? String(s.salaryType)
          : 'salary') as 'salary' | 'daily' | 'contract',
        salary: Number(s.salary || 0),
        shiftStart: String(s.shiftStart || '09:00'),
        shiftEnd: String(s.shiftEnd || '18:00'),
        templateId: String(s.templateId || ''),
        geoEnabled: s.geoEnabled !== false,
        selfieRequired: Boolean(s.selfieRequired),
        trackInOut: s.trackInOut !== false,
        advances: Array.isArray(s.advances)
          ? s.advances.map((a: Record<string, unknown>, ai: number) => ({
              id: String(a.id || `adv_${ai}`),
              date: String(a.date || ''),
              amount: Number(a.amount || 0),
              note: String(a.note || ''),
              addedBy: String(a.addedBy || ''),
            }))
          : [],
      }))
    : [];

  const attendance: Record<string, Record<string, AttendanceRecord>> = {};
  if (raw.attendance && typeof raw.attendance === 'object') {
    Object.entries(raw.attendance as Record<string, Record<string, Record<string, unknown>>>).forEach(
      ([dt, dayMap]) => {
        if (!dayMap || typeof dayMap !== 'object') return;
        attendance[dt] = {};
        Object.entries(dayMap).forEach(([sid, rec]) => {
          if (!rec || typeof rec !== 'object') return;
          attendance[dt][sid] = {
            status: (String(rec.status || '') as AttendanceRecord['status']) || '',
            ot: Number(rec.ot || 0),
            fine: Number(rec.fine || 0),
            note: String(rec.note || ''),
            entryTime: String(rec.entryTime || ''),
            exitTime: String(rec.exitTime || ''),
            selfiePath: String(rec.selfiePath || rec.selfieUrl || ''),
            selfieMode: String(rec.selfieMode || ''),
            by: String(rec.by || ''),
            time: String(rec.time || ''),
          };
        });
      }
    );
  }

  const parseAdmins = (arr: unknown, fallbackRole: string): AdminUser[] =>
    Array.isArray(arr)
      ? arr.map((a: Record<string, unknown>, idx: number) => ({
          id: String(a.id || `${fallbackRole.toLowerCase()}_${idx}`),
          uid: String(a.uid || ''),
          name: String(a.name || fallbackRole),
          phone: String(a.phone || ''),
          role: String(a.role || fallbackRole),
        }))
      : [];

  const roleRaw = String(raw.roleForUser || 'Staff').toLowerCase();
  const roleForUser: Company['roleForUser'] =
    roleRaw === 'admin' ? 'Admin' : roleRaw === 'moderator' ? 'Moderator' : 'Staff';

  return {
    id: docId || String(raw.id || ''),
    name: String(raw.name || 'Company'),
    location: String(raw.location || ''),
    creatorUid: String(raw.creatorUid || ''),
    geoFence: {
      lat: Number(g.lat ?? 28.9942),
      lng: Number(g.lng ?? 77.1276),
      radiusMeters: Number(g.radiusMeters ?? 150),
      insideSite: Boolean(g.insideSite),
    },
    templates,
    activeTemplateId: String(raw.activeTemplateId || templates[0].id),
    roleForUser,
    shifts: String(raw.shifts || 'Day / Night'),
    staff,
    attendance,
    admins: parseAdmins(raw.admins, 'Admin'),
    moderators: parseAdmins(raw.moderators, 'Moderator'),
    approvals: Array.isArray(raw.approvals)
      ? raw.approvals.map((ap: Record<string, unknown>, idx: number) => ({
          id: String(ap.id || `ap_${idx}`),
          staffId: String(ap.staffId || ''),
          staffName: String(ap.staffName || ''),
          type: String(ap.type || 'Advance Request'),
          amount: String(ap.amount || ''),
          date: String(ap.date || ''),
          note: String(ap.note || ''),
          status: String(ap.status || 'Pending'),
        }))
      : [],
    logs: Array.isArray(raw.logs)
      ? raw.logs.map((l: Record<string, unknown>, idx: number) => ({
          id: String(l.id || `l_${idx}`),
          action: String(l.action || ''),
          target: String(l.target || ''),
          actor: String(l.actor || ''),
          date: String(l.date || ''),
          time: String(l.time || ''),
          note: String(l.note || ''),
        }))
      : [],
    discordWebhook:
      raw.discordWebhook && typeof raw.discordWebhook === 'object'
        ? (() => {
            const dw = raw.discordWebhook as Record<string, unknown>;
            return {
              enabled: Boolean(dw.enabled),
              webhookUrl: String(dw.webhookUrl || ''),
              logsUseEmbed: dw.logsUseEmbed !== false,
              notifyAttendance: dw.notifyAttendance !== false,
              notifyGeoFence: dw.notifyGeoFence !== false,
              notifyApprovals: dw.notifyApprovals !== false,
              notifyBroadcasts: dw.notifyBroadcasts !== false,
              notifyStaffChanges: Boolean(dw.notifyStaffChanges),
              notifyWorkTasks: Boolean(dw.notifyWorkTasks),
              includeActorName: dw.includeActorName !== false,
              includeTimestamp: dw.includeTimestamp !== false,
              reportEnabled: Boolean(dw.reportEnabled),
              reportWebhookUrl: String(dw.reportWebhookUrl || ''),
              reportUseEmbed: dw.reportUseEmbed !== false,
              reportEmbedColorHex: String(dw.reportEmbedColorHex || '#2563EB'),
              reportTitle: String(dw.reportTitle || 'Daily Attendance Report'),
              reportIncludeSummary: dw.reportIncludeSummary !== false,
              reportIncludeStaffList: dw.reportIncludeStaffList !== false,
              reportIncludeOtFine: dw.reportIncludeOtFine !== false,
              reportIncludeInOutTime: dw.reportIncludeInOutTime !== false,
              reportIncludeNotes: Boolean(dw.reportIncludeNotes),
              reportIncludeAbsentOnly: Boolean(dw.reportIncludeAbsentOnly),
              reportIncludeFooter: dw.reportIncludeFooter !== false,
              reportMentionEveryone: Boolean(dw.reportMentionEveryone),
            };
          })()
        : undefined,
    staffLocations:
      raw.staffLocations && typeof raw.staffLocations === 'object'
        ? (() => {
            const out: Record<string, StaffLocation> = {};
            Object.entries(
              raw.staffLocations as Record<string, Record<string, unknown>>
            ).forEach(([sid, lo]) => {
              if (!lo || typeof lo !== 'object') return;
              out[sid] = {
                lat: Number(lo.lat || 0),
                lng: Number(lo.lng || 0),
                accuracyMeters: Number(lo.accuracyMeters || 0),
                distanceMeters: Number(lo.distanceMeters ?? -1),
                insideSite: Boolean(lo.insideSite),
                updatedAtMs: Number(lo.updatedAtMs || 0),
                updatedTime: String(lo.updatedTime || ''),
                source: String(lo.source || ''),
                requestedAtMs: Number(lo.requestedAtMs || 0),
              };
            });
            return out;
          })()
        : {},
    customRoles:
      Array.isArray(raw.customRoles) && raw.customRoles.length > 0
        ? (raw.customRoles as Array<Record<string, unknown>>).map((r, idx) => ({
            id: String(r.id || `role_${idx}`),
            name: String(r.name || `Role ${idx + 1}`),
            colorHex: String(r.colorHex || '#2563EB'),
            baseLevel: (['Admin', 'Moderator', 'Staff'].includes(String(r.baseLevel))
              ? String(r.baseLevel)
              : 'Staff') as RoleConfig['baseLevel'],
            isSystem: Boolean(r.isSystem),
          }))
        : DEFAULT_ROLE_CONFIGS,
  };
}

function decodeCompanyDoc(docId: string, data: Record<string, unknown>): Company | null {
  const payloadJson = typeof data.payloadJson === 'string' ? data.payloadJson.trim() : '';
  if (payloadJson) {
    try {
      const parsed = JSON.parse(payloadJson);
      const first = Array.isArray(parsed) ? parsed[0] : parsed;
      if (first && typeof first === 'object') {
        const company = parseCompanyObject(first as Record<string, unknown>, docId);
        if (!company.creatorUid && typeof data.creatorUid === 'string') {
          company.creatorUid = data.creatorUid;
        }
        return company;
      }
    } catch {
      // Fall through to top-level fields if payloadJson is malformed.
    }
  }
  if (!data.name) return null;
  return parseCompanyObject(data, docId);
}

export function resolveLiveCompanyRole(
  company: Company,
  uid: string,
  normalizedPhone: string,
  isOwner: boolean
): 'Admin' | 'Moderator' | 'Staff' | null {
  if (isOwner) return 'Admin';
  if (company.creatorUid && uid && company.creatorUid === uid) return 'Admin';

  const phoneMatches = (raw: string) => {
    const clean = normalizeMobileDigits(raw);
    return Boolean(normalizedPhone && clean && clean === normalizedPhone);
  };

  const inAdmins = company.admins.some(
    (ad) => (ad.uid && uid && ad.uid === uid) || phoneMatches(ad.phone)
  );
  if (inAdmins) return 'Admin';

  const inMods = company.moderators.some(
    (md) => (md.uid && uid && md.uid === uid) || phoneMatches(md.phone)
  );
  if (inMods) return 'Moderator';

  const inStaff = company.staff.some(
    (st) => (st.uid && uid && st.uid === uid) || phoneMatches(st.phone)
  );
  if (inStaff) return 'Staff';

  return null;
}

export function findMatchingStaffId(
  company: Company,
  uid: string,
  normalizedPhone: string
): string {
  const byUid = company.staff.find((s) => s.uid && uid && s.uid === uid);
  if (byUid) return byUid.id;
  if (!normalizedPhone) return '';
  const byPhone = company.staff.find(
    (s) => normalizeMobileDigits(s.phone) === normalizedPhone
  );
  return byPhone?.id || '';
}

export async function fetchAllCompaniesFromServer(): Promise<Company[]> {
  assertOnline();
  try {
    const colRef = collection(db!, FIRESTORE_COMPANIES_COLLECTION);
    const snap = await getDocsFromServer(colRef);
    const list: Company[] = [];
    snap.forEach((docSnap) => {
      const parsed = decodeCompanyDoc(docSnap.id, docSnap.data() as Record<string, unknown>);
      if (parsed) list.push(parsed);
    });
    return list;
  } catch (err) {
    if (isOfflineError(err)) throw new NoInternetError();
    throw err;
  }
}

export async function fetchCompanyByIdFromServer(companyId: string): Promise<Company | null> {
  assertOnline();
  try {
    const ref = doc(db!, FIRESTORE_COMPANIES_COLLECTION, companyId);
    const snap = await getDocFromServer(ref);
    if (!snap.exists()) return null;
    return decodeCompanyDoc(snap.id, snap.data() as Record<string, unknown>);
  } catch (err) {
    if (isOfflineError(err)) throw new NoInternetError();
    throw err;
  }
}

export async function saveCompanyToServer(company: Company): Promise<void> {
  assertOnline();
  try {
    const ref = doc(db!, FIRESTORE_COMPANIES_COLLECTION, company.id);
    // Keep exact payloadJson array format compatible with Android StateJsonCodec.
    const payloadJson = JSON.stringify([company], null, 2);
    await setDoc(ref, {
      payloadJson,
      creatorUid: company.creatorUid || '',
      name: company.name,
      updatedAt: Date.now(),
    });
  } catch (err) {
    if (isOfflineError(err)) throw new NoInternetError();
    throw err;
  }
}

export async function deleteCompanyFromServer(companyId: string): Promise<void> {
  assertOnline();
  try {
    const ref = doc(db!, FIRESTORE_COMPANIES_COLLECTION, companyId);
    await deleteDoc(ref);
  } catch (err) {
    if (isOfflineError(err)) throw new NoInternetError();
    throw err;
  }
}

export async function sendDiscordWebhookPayload(
  webhookUrl: string,
  payload: Record<string, unknown>
): Promise<void> {
  assertOnline();
  const clean = webhookUrl.trim();
  if (
    !clean.startsWith('https://discord.com/api/webhooks/') &&
    !clean.startsWith('https://discordapp.com/api/webhooks/')
  ) {
    throw new Error('Enter a valid Discord webhook URL.');
  }
  const res = await fetch(clean, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  });
  if (!res.ok) {
    throw new Error(`Discord returned HTTP ${res.status}`);
  }
}

export async function sendDiscordWebhookTest(
  webhookUrl: string,
  message: string,
  useEmbed = true,
  label = 'Logs',
  colorHex = '#2563EB'
): Promise<void> {
  const colorInt = parseInt(colorHex.replace('#', ''), 16);
  const payload = useEmbed
    ? {
        embeds: [
          {
            title: `Factory Hazri • ${label} Test`,
            description: message.slice(0, 1900),
            color: Number.isFinite(colorInt) ? colorInt & 0xffffff : 0x2563eb,
          },
        ],
      }
    : { content: message.slice(0, 1900) };
  await sendDiscordWebhookPayload(webhookUrl, payload);
}

export function appendLog(
  logs: AuditLogEntry[],
  action: string,
  target: string,
  actor: string,
  note: string,
  date: string,
  time: string
): AuditLogEntry[] {
  const entry: AuditLogEntry = {
    id: `log_${Date.now().toString(36)}`,
    action,
    target,
    actor,
    date,
    time,
    note,
  };
  return [entry, ...(logs || [])].slice(0, 150);
}
