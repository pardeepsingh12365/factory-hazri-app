import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { onAuthStateChanged, User } from 'firebase/auth';
import {
  Building2,
  CalendarDays,
  ClipboardCheck,
  ExternalLink,
  FileBarChart2,
  Home,
  LogOut,
  MapPin,
  Menu,
  Moon,
  RefreshCw,
  ScrollText,
  Settings,
  ShieldCheck,
  Sun,
  Users,
  X,
} from 'lucide-react';
import {
  auth,
  deleteCompanyFromServer,
  fetchAllCompaniesFromServer,
  fetchCompanyByIdFromServer,
  fetchUserProfileFromServer,
  findMatchingStaffId,
  formatFirebaseError,
  isFirebaseConfigured,
  isOfflineError,
  reloadAuthUserFromServer,
  resetPasswordEmail,
  resolveGoogleRedirectResult,
  resolveLiveCompanyRole,
  saveCompanyToServer,
  saveUserProfileToServer,
  sendDiscordWebhookPayload,
  sendDiscordWebhookTest,
  signInWithEmailPass,
  signInWithGoogleChooser,
  signOutUser,
  signUpWithEmailPass,
  triggerEmailVerification,
  appendLog,
} from './firebase';
import {
  AccessRole,
  AppScreen,
  AttendanceStatus,
  Company,
  DEFAULT_DISCORD_WEBHOOK_CONFIG,
  DEFAULT_ROLE_CONFIGS,
  DiscordWebhookConfig,
  GateStep,
  RoleConfig,
  StaffLocation,
  StaffMember,
  ToastNotice,
  UserProfile,
} from './types';
import { languageOptionFor } from './localization';
import {
  DISCORD_URL,
  defaultNamedTemplates,
  formatDateDisplay,
  getNowTime,
  getTodayIso,
  isOwnerEmail,
  isOwnerMobile,
  isValidMobile10,
  makeId,
  normalizeAccessRole,
  normalizeMobileDigits,
  roleBaseLevelFor,
  roleDisplayLabel,
  shiftDateIso,
} from './utils';
import {
  AuthScreen,
  CreateCompanyScreen,
  SelectCompanyScreen,
  VerifyProfileScreen,
} from './components/GateScreens';
import {
  AttendanceView,
  DashboardView,
  StaffListView,
  StaffProfileView,
} from './components/CoreViews';
import {
  AdminsView,
  ApprovalsView,
  LocationsView,
  LogsView,
  ReportsView,
  SettingsView,
} from './components/OperationsViews';
import {
  BrandLogo,
  ConfigMissingScreen,
  NoInternetScreen,
  ToastStack,
} from './components/ui';

export function App() {
  const [darkMode, setDarkMode] = useState<boolean>(() =>
    typeof window !== 'undefined' &&
    window.matchMedia?.('(prefers-color-scheme: dark)').matches
  );
  const [lang, setLang] = useState<string>(() => {
    try {
      return localStorage.getItem('hazari_ui_lang') || 'en';
    } catch {
      return 'en';
    }
  });
  useEffect(() => {
    try {
      localStorage.setItem('hazari_ui_lang', lang);
    } catch {
      // ignore storage errors
    }
    const opt = languageOptionFor(lang);
    document.documentElement.dir = opt.rtl ? 'rtl' : 'ltr';
    document.documentElement.lang = lang === 'hi_latn' ? 'en' : lang;
  }, [lang]);
  const [step, setStep] = useState<GateStep>(
    isFirebaseConfigured ? 'loading' : 'config_missing'
  );
  const [offlineMsg, setOfflineMsg] = useState('');
  const [authError, setAuthError] = useState('');
  const [busy, setBusy] = useState(false);

  const [fbUser, setFbUser] = useState<User | null>(null);
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [ownerViewRole, setOwnerViewRole] = useState<AccessRole>('developer');

  const [companies, setCompanies] = useState<Company[]>([]);
  const [activeCompanyId, setActiveCompanyId] = useState('');
  const [screen, setScreen] = useState<AppScreen>('home');
  const [selectedStaffId, setSelectedStaffId] = useState('');
  const [selectedDate, setSelectedDate] = useState<string>(getTodayIso());
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [creatingAdditional, setCreatingAdditional] = useState(false);
  const [toasts, setToasts] = useState<ToastNotice[]>([]);
  const toastCounter = useRef(1);

  const pushToast = useCallback(
    (message: string, tone: ToastNotice['tone'] = 'info') => {
      const id = toastCounter.current++;
      setToasts((prev) => [...prev.slice(-3), { id, message, tone }]);
      window.setTimeout(() => {
        setToasts((prev) => prev.filter((t) => t.id !== id));
      }, 4500);
    },
    []
  );

  useEffect(() => {
    document.documentElement.classList.toggle('dark', darkMode);
  }, [darkMode]);

  // Strict online/offline monitor: blocks stale UI when offline.
  useEffect(() => {
    const onOffline = () => {
      setOfflineMsg(
        'Internet disconnected. Cached local data is disabled — reconnect to continue.'
      );
      setStep('offline');
    };
    const onOnline = () => {
      if (step === 'offline' && fbUser) {
        void hydrateSessionFromServer(fbUser);
      } else if (step === 'offline') {
        setStep('auth');
      }
    };
    window.addEventListener('offline', onOffline);
    window.addEventListener('online', onOnline);
    return () => {
      window.removeEventListener('offline', onOffline);
      window.removeEventListener('online', onOnline);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [step, fbUser]);

  const activeCompany = useMemo(
    () => companies.find((c) => c.id === activeCompanyId) || null,
    [companies, activeCompanyId]
  );

  // Effective role: Firestore `users/{uid}.role` + live company membership (never force STAFF for admin!).
  const effectiveRole: AccessRole = useMemo(() => {
    if (profile?.isOwner) return ownerViewRole;
    if (activeCompany) {
      if (activeCompany.roleForUser === 'Admin') return 'admin';
      if (activeCompany.roleForUser === 'Moderator') return 'moderator';
    }
    return normalizeAccessRole(profile?.role || 'staff');
  }, [profile, ownerViewRole, activeCompany]);

  const canManage =
    effectiveRole === 'developer' ||
    effectiveRole === 'admin' ||
    effectiveRole === 'moderator';
  const isAdmin = effectiveRole === 'developer' || effectiveRole === 'admin';

  const loadCompaniesAndRoute = useCallback(
    async (userProfile: UserProfile, preferredCompanyId?: string) => {
      const all = await fetchAllCompaniesFromServer();
      const normalizedPhone = normalizeMobileDigits(userProfile.phone);

      const matched: Company[] = [];
      for (const comp of all) {
        const liveRole = resolveLiveCompanyRole(
          comp,
          userProfile.uid,
          normalizedPhone,
          Boolean(userProfile.isOwner)
        );
        if (liveRole) {
          matched.push({ ...comp, roleForUser: liveRole });
        }
      }

      setCompanies(matched);
      setCreatingAdditional(false);

      if (matched.length === 0) {
        setActiveCompanyId('');
        setStep('create_company');
        return;
      }

      const pickId = preferredCompanyId || userProfile.companyId;
      const preferred = matched.find((c) => c.id === pickId);

      if (matched.length === 1 || preferred) {
        const target = preferred || matched[0];
        setActiveCompanyId(target.id);
        const derivedRole: AccessRole = userProfile.isOwner
          ? userProfile.role
          : target.roleForUser === 'Admin'
          ? 'admin'
          : target.roleForUser === 'Moderator'
          ? 'moderator'
          : normalizeAccessRole(userProfile.role);

        if (target.roleForUser === 'Staff' && !userProfile.isOwner) {
          const selfId = findMatchingStaffId(target, userProfile.uid, normalizedPhone);
          setSelectedStaffId(selfId);
          setScreen('self');
        } else {
          setScreen('home');
        }
        setProfile({ ...userProfile, role: derivedRole, companyId: target.id });
        setStep('app');
      } else {
        setActiveCompanyId('');
        setStep('select_company');
      }
    },
    []
  );

  const hydrateSessionFromServer = useCallback(
    async (user: User) => {
      if (!navigator.onLine) {
        setOfflineMsg(
          'No Internet connection. Live server verification is required on startup.'
        );
        setStep('offline');
        return;
      }
      setBusy(true);
      setAuthError('');
      try {
        // Always refresh user token/emailVerified claim from server.
        const freshUser = await reloadAuthUserFromServer(user);
        setFbUser(freshUser);

        const serverProfile = await fetchUserProfileFromServer(freshUser.uid);
        const email = freshUser.email || serverProfile?.email || '';
        const phone = normalizeMobileDigits(serverProfile?.phone || '');
        const owner =
          (await isOwnerEmail(email)) || (await isOwnerMobile(phone));

        const mergedProfile: UserProfile = {
          uid: freshUser.uid,
          name: serverProfile?.name || freshUser.displayName || '',
          email,
          emailVerified: Boolean(freshUser.emailVerified),
          phone,
          role: owner
            ? 'developer'
            : normalizeAccessRole(serverProfile?.role || 'staff'),
          companyId: serverProfile?.companyId || '',
          updatedAt: serverProfile?.updatedAt,
          isOwner: owner,
        };
        setProfile(mergedProfile);
        if (owner) setOwnerViewRole('developer');

        const needsVerification =
          !mergedProfile.emailVerified || !isValidMobile10(mergedProfile.phone);

        if (needsVerification) {
          setStep('verify_profile');
          return;
        }

        // Sync emailVerified flag if Google/server reports true.
        if (serverProfile && serverProfile.emailVerified !== mergedProfile.emailVerified) {
          await saveUserProfileToServer({
            uid: mergedProfile.uid,
            name: mergedProfile.name,
            email: mergedProfile.email,
            emailVerified: mergedProfile.emailVerified,
            phone: mergedProfile.phone,
            role: mergedProfile.role,
            companyId: mergedProfile.companyId,
          });
        }

        await loadCompaniesAndRoute(mergedProfile);
      } catch (err) {
        const msg = formatFirebaseError(err);
        if (isOfflineError(err)) {
          setOfflineMsg(msg);
          setStep('offline');
        } else {
          // If auth token was revoked/invalid, clear session and return to Auth.
          const code = String((err as { code?: string })?.code || '');
          if (
            code.includes('user-token-expired') ||
            code.includes('user-disabled') ||
            code.includes('invalid-user-token')
          ) {
            await signOutUser().catch(() => {});
            setFbUser(null);
            setProfile(null);
            setCompanies([]);
            setAuthError('Session expired. Please sign in again.');
            setStep('auth');
          } else {
            setOfflineMsg(msg);
            setStep('offline');
          }
        }
      } finally {
        setBusy(false);
      }
    },
    [loadCompaniesAndRoute]
  );

  // Boot Firebase Auth listener (browserLocalPersistence stays logged in across reloads).
  useEffect(() => {
    if (!isFirebaseConfigured || !auth) {
      setStep('config_missing');
      return;
    }

    let cancelled = false;
    resolveGoogleRedirectResult().catch((err) => {
      if (!cancelled) setAuthError(formatFirebaseError(err));
    });

    const unsub = onAuthStateChanged(auth, (user) => {
      if (cancelled) return;
      if (!user) {
        setFbUser(null);
        setProfile(null);
        setCompanies([]);
        setActiveCompanyId('');
        setStep(navigator.onLine ? 'auth' : 'offline');
        if (!navigator.onLine) {
          setOfflineMsg('No Internet connection detected.');
        }
        return;
      }
      setFbUser(user);
      void hydrateSessionFromServer(user);
    });

    return () => {
      cancelled = true;
      unsub();
    };
  }, [hydrateSessionFromServer]);

  // --- Auth & Gate Actions ---

  const handleGoogleSignIn = async () => {
    setBusy(true);
    setAuthError('');
    try {
      const user = await signInWithGoogleChooser();
      if (user) {
        await hydrateSessionFromServer(user);
      }
    } catch (err) {
      const msg = formatFirebaseError(err);
      if (isOfflineError(err)) {
        setOfflineMsg(msg);
        setStep('offline');
      } else {
        setAuthError(msg);
      }
    } finally {
      setBusy(false);
    }
  };

  const handleEmailSignIn = async (email: string, password: string) => {
    setBusy(true);
    setAuthError('');
    try {
      const user = await signInWithEmailPass(email, password);
      await hydrateSessionFromServer(user);
    } catch (err) {
      const msg = formatFirebaseError(err);
      if (isOfflineError(err)) {
        setOfflineMsg(msg);
        setStep('offline');
      } else {
        setAuthError(msg);
      }
    } finally {
      setBusy(false);
    }
  };

  const handleEmailSignUp = async (name: string, email: string, password: string) => {
    setBusy(true);
    setAuthError('');
    try {
      const user = await signUpWithEmailPass(name, email, password);
      pushToast('Account created! Verification email sent to your inbox.', 'success');
      await hydrateSessionFromServer(user);
    } catch (err) {
      const msg = formatFirebaseError(err);
      if (isOfflineError(err)) {
        setOfflineMsg(msg);
        setStep('offline');
      } else {
        setAuthError(msg);
      }
    } finally {
      setBusy(false);
    }
  };

  const handlePasswordReset = async (email: string) => {
    setBusy(true);
    setAuthError('');
    try {
      await resetPasswordEmail(email);
      pushToast('Password reset link sent to your email!', 'success');
    } catch (err) {
      setAuthError(formatFirebaseError(err));
    } finally {
      setBusy(false);
    }
  };

  const handleSendVerification = async () => {
    if (!fbUser) return;
    setBusy(true);
    setAuthError('');
    try {
      await triggerEmailVerification(fbUser);
      pushToast('Verification email sent! Check your inbox and tap "I\'ve Verified".', 'success');
    } catch (err) {
      setAuthError(formatFirebaseError(err));
      pushToast(formatFirebaseError(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleRecheckVerification = async () => {
    if (!fbUser) return;
    setBusy(true);
    setAuthError('');
    try {
      const fresh = await reloadAuthUserFromServer(fbUser);
      setFbUser(fresh);
      setProfile((prev) =>
        prev ? { ...prev, emailVerified: Boolean(fresh.emailVerified) } : prev
      );
      if (fresh.emailVerified) {
        pushToast('Email verified successfully!', 'success');
      } else {
        pushToast('Email is not verified yet. Check your inbox and click the link.', 'info');
      }
    } catch (err) {
      setAuthError(formatFirebaseError(err));
    } finally {
      setBusy(false);
    }
  };

  const handleSaveProfileAndEnterGate = async (name: string, phone10: string) => {
    if (!fbUser || !profile) return;
    setBusy(true);
    setAuthError('');
    try {
      const fresh = await reloadAuthUserFromServer(fbUser);
      if (!fresh.emailVerified) {
        setAuthError('Email must be verified on the server before continuing.');
        return;
      }
      const owner =
        profile.isOwner ||
        (await isOwnerEmail(fresh.email || '')) ||
        (await isOwnerMobile(phone10));
      const updatedProfile: UserProfile = {
        uid: fresh.uid,
        name,
        email: fresh.email || profile.email,
        emailVerified: true,
        phone: normalizeMobileDigits(phone10),
        role: owner ? 'developer' : profile.role || 'staff',
        companyId: profile.companyId || '',
        isOwner: owner,
      };
      await saveUserProfileToServer(updatedProfile);
      setProfile(updatedProfile);
      await loadCompaniesAndRoute(updatedProfile);
      pushToast('Profile verified and saved to Firestore.', 'success');
    } catch (err) {
      const msg = formatFirebaseError(err);
      if (isOfflineError(err)) {
        setOfflineMsg(msg);
        setStep('offline');
      } else {
        setAuthError(msg);
      }
    } finally {
      setBusy(false);
    }
  };

  const handleCreateCompany = async (name: string, location: string, shifts: string) => {
    if (!fbUser || !profile) return;
    setBusy(true);
    setAuthError('');
    try {
      const newCompanyId = makeId('comp');
      const creatorPhone = normalizeMobileDigits(profile.phone);
      const nowTime = getNowTime();
      const today = getTodayIso();

      const newCompany: Company = {
        id: newCompanyId,
        name,
        location,
        creatorUid: profile.uid,
        geoFence: { lat: 28.9942, lng: 77.1276, radiusMeters: 150, insideSite: false },
        templates: defaultNamedTemplates(),
        activeTemplateId: 'tpl_geo_shift',
        roleForUser: 'Admin',
        shifts,
        staff: [],
        attendance: {},
        admins: [
          {
            id: makeId('ad'),
            uid: profile.uid,
            name: profile.name || 'Creator Admin',
            phone: profile.isOwner ? 'Protected' : creatorPhone,
            role: 'Admin',
          },
        ],
        moderators: [],
        approvals: [],
        logs: appendLog(
          [],
          'COMPANY_CREATED',
          name,
          profile.name || 'Admin',
          'Created via Web Portal',
          today,
          nowTime
        ),
      };

      await saveCompanyToServer(newCompany);
      const nextRole: AccessRole = profile.isOwner ? 'developer' : 'admin';
      await saveUserProfileToServer({
        uid: profile.uid,
        name: profile.name,
        email: profile.email,
        emailVerified: profile.emailVerified,
        phone: creatorPhone,
        role: nextRole,
        companyId: newCompanyId,
      });

      const updatedProfile: UserProfile = {
        ...profile,
        role: nextRole,
        companyId: newCompanyId,
      };
      setProfile(updatedProfile);
      setCompanies((prev) => [newCompany, ...prev]);
      setActiveCompanyId(newCompanyId);
      setCreatingAdditional(false);
      setScreen('home');
      setStep('app');
      pushToast(`Company "${name}" created! You are the Admin.`, 'success');
    } catch (err) {
      const msg = formatFirebaseError(err);
      if (isOfflineError(err)) {
        setOfflineMsg(msg);
        setStep('offline');
      } else {
        setAuthError(msg);
        pushToast(msg, 'error');
      }
    } finally {
      setBusy(false);
    }
  };

  const handleSelectCompany = async (comp: Company) => {
    if (!profile) return;
    setBusy(true);
    try {
      const fresh = await fetchCompanyByIdFromServer(comp.id);
      if (!fresh) {
        pushToast('This company was deleted from the server.', 'error');
        await loadCompaniesAndRoute(profile);
        return;
      }
      const liveRole = resolveLiveCompanyRole(
        fresh,
        profile.uid,
        normalizeMobileDigits(profile.phone),
        Boolean(profile.isOwner)
      );
      if (!liveRole) {
        pushToast('Your access to this company was revoked.', 'error');
        await loadCompaniesAndRoute(profile);
        return;
      }
      const withRole: Company = { ...fresh, roleForUser: liveRole };
      const mappedRole: AccessRole = profile.isOwner
        ? profile.role
        : liveRole === 'Admin'
        ? 'admin'
        : liveRole === 'Moderator'
        ? 'moderator'
        : 'staff';

      await saveUserProfileToServer({
        uid: profile.uid,
        name: profile.name,
        email: profile.email,
        emailVerified: profile.emailVerified,
        phone: profile.phone,
        role: mappedRole,
        companyId: fresh.id,
      });

      setProfile({ ...profile, role: mappedRole, companyId: fresh.id });
      setCompanies((prev) => prev.map((c) => (c.id === fresh.id ? withRole : c)));
      setActiveCompanyId(fresh.id);
      if (liveRole === 'Staff' && !profile.isOwner) {
        setSelectedStaffId(
          findMatchingStaffId(fresh, profile.uid, normalizeMobileDigits(profile.phone))
        );
        setScreen('self');
      } else {
        setScreen('home');
      }
      setStep('app');
    } catch (err) {
      const msg = formatFirebaseError(err);
      if (isOfflineError(err)) {
        setOfflineMsg(msg);
        setStep('offline');
      } else {
        pushToast(msg, 'error');
      }
    } finally {
      setBusy(false);
    }
  };

  const handleSignOut = async () => {
    try {
      await signOutUser();
      setFbUser(null);
      setProfile(null);
      setCompanies([]);
      setActiveCompanyId('');
      setAuthError('');
      setStep('auth');
      pushToast('Signed out successfully.', 'info');
    } catch (err) {
      pushToast(formatFirebaseError(err), 'error');
    }
  };

  // --- Server-Verified Company Mutation Helper (ZERO optimistic local updates!) ---

  const commitCompanyWrite = async (
    companyId: string,
    mutateOnServer: (serverCompany: Company) => Company,
    options: { requireAdmin?: boolean; allowStaff?: boolean; successMsg?: string } = {}
  ): Promise<boolean> => {
    if (!profile) return false;
    if (!navigator.onLine) {
      const msg = 'No Internet connection. Write blocked — nothing saved locally.';
      pushToast(msg, 'error');
      setOfflineMsg(msg);
      return false;
    }
    setBusy(true);
    try {
      const serverCompany = await fetchCompanyByIdFromServer(companyId);
      if (!serverCompany) {
        pushToast('Company no longer exists on server.', 'error');
        await loadCompaniesAndRoute(profile);
        return false;
      }

      const liveRole = resolveLiveCompanyRole(
        serverCompany,
        profile.uid,
        normalizeMobileDigits(profile.phone),
        Boolean(profile.isOwner)
      );

      if (
        !liveRole ||
        (!options.allowStaff && liveRole === 'Staff') ||
        (options.requireAdmin && liveRole !== 'Admin' && !profile.isOwner)
      ) {
        pushToast(
          'Access revoked or downgraded by another admin. Write blocked.',
          'error'
        );
        await loadCompaniesAndRoute(profile);
        return false;
      }

      const mutated = mutateOnServer({ ...serverCompany, roleForUser: liveRole });
      const finalDoc: Company = { ...mutated, id: companyId, roleForUser: liveRole };
      await saveCompanyToServer(finalDoc);

      setCompanies((prev) =>
        prev.map((c) => (c.id === companyId ? finalDoc : c))
      );
      if (options.successMsg) pushToast(options.successMsg, 'success');
      return true;
    } catch (err) {
      const msg = formatFirebaseError(err);
      pushToast(msg, 'error');
      if (isOfflineError(err)) {
        setOfflineMsg(msg);
      }
      return false;
    } finally {
      setBusy(false);
    }
  };

  // --- Attendance, Staff, Admin, Geo, Company Mutations ---

  const handleMarkAttendance = async (
    dateIso: string,
    staffId: string,
    status: AttendanceStatus
  ) => {
    if (!activeCompany || !profile) return;
    if (dateIso > getTodayIso()) {
      pushToast('Future date attendance is not allowed.', 'error');
      return;
    }
    const actor = profile.name || roleDisplayLabel(effectiveRole);
    await commitCompanyWrite(
      activeCompany.id,
      (srv) => {
        const day = { ...(srv.attendance[dateIso] || {}) };
        const prev = day[staffId] || {
          status: '',
          ot: 0,
          fine: 0,
          note: '',
          entryTime: '',
          exitTime: '',
          selfiePath: '',
          selfieMode: '',
          by: '',
          time: '',
        };
        day[staffId] = {
          ...prev,
          status,
          by: actor,
          time: getNowTime(),
        };
        const stName = srv.staff.find((s) => s.id === staffId)?.name || staffId;
        const statusDisp = status === '1.5' ? '1½' : status;
        return {
          ...srv,
          attendance: { ...srv.attendance, [dateIso]: day },
          logs: appendLog(
            srv.logs,
            'ATTENDANCE_MARKED',
            stName,
            actor,
            `${dateIso}: ${statusDisp}`,
            dateIso,
            getNowTime()
          ),
        };
      },
      { successMsg: `Saved ${status === '1.5' ? '1½' : status} to Firestore.` }
    );
  };

  const handleSaveAttendanceDetail = async (
    staffId: string,
    patch: {
      status: AttendanceStatus;
      ot: number;
      fine: number;
      entryTime: string;
      exitTime: string;
      note: string;
    }
  ): Promise<boolean> => {
    if (!activeCompany || !profile) return false;
    if (selectedDate > getTodayIso()) {
      pushToast('Future date attendance is not allowed.', 'error');
      return false;
    }
    const actor = profile.name || roleDisplayLabel(effectiveRole);
    return commitCompanyWrite(
      activeCompany.id,
      (srv) => {
        const day = { ...(srv.attendance[selectedDate] || {}) };
        const prev = day[staffId] || {
          status: '',
          ot: 0,
          fine: 0,
          note: '',
          entryTime: '',
          exitTime: '',
          selfiePath: '',
          selfieMode: '',
          by: '',
          time: '',
        };
        day[staffId] = {
          ...prev,
          ...patch,
          by: actor,
          time: getNowTime(),
        };
        const stName = srv.staff.find((s) => s.id === staffId)?.name || staffId;
        return {
          ...srv,
          attendance: { ...srv.attendance, [selectedDate]: day },
          logs: appendLog(
            srv.logs,
            'ATTENDANCE_DETAIL',
            stName,
            actor,
            `${selectedDate}: ${patch.status === '1.5' ? '1½' : patch.status} OT:${patch.ot}h Fine:${patch.fine}`,
            selectedDate,
            getNowTime()
          ),
        };
      },
      { successMsg: 'Attendance details saved.' }
    );
  };

  const handleAddStaff = async (
    vals: Omit<StaffMember, 'id' | 'advances'>
  ): Promise<boolean> => {
    if (!activeCompany || !profile) return false;
    const actor = profile.name || 'Admin';
    return commitCompanyWrite(
      activeCompany.id,
      (srv) => ({
        ...srv,
        staff: [
          ...srv.staff,
          { ...vals, id: makeId('st'), advances: [] },
        ],
        logs: appendLog(
          srv.logs,
          'STAFF_ADDED',
          vals.name,
          actor,
          vals.role,
          getTodayIso(),
          getNowTime()
        ),
      }),
      { successMsg: `${vals.name} added.` }
    );
  };

  const handleUpdateStaff = async (member: StaffMember): Promise<boolean> => {
    if (!activeCompany || !profile) return false;
    const actor = profile.name || 'Admin';
    return commitCompanyWrite(
      activeCompany.id,
      (srv) => ({
        ...srv,
        staff: srv.staff.map((s) => (s.id === member.id ? member : s)),
        logs: appendLog(
          srv.logs,
          'STAFF_UPDATED',
          member.name,
          actor,
          member.role,
          getTodayIso(),
          getNowTime()
        ),
      }),
      { successMsg: `${member.name} updated.` }
    );
  };

  const handleDeleteStaff = async (staffId: string): Promise<boolean> => {
    if (!activeCompany || !profile) return false;
    const actor = profile.name || 'Admin';
    return commitCompanyWrite(
      activeCompany.id,
      (srv) => {
        const target = srv.staff.find((s) => s.id === staffId)?.name || staffId;
        return {
          ...srv,
          staff: srv.staff.filter((s) => s.id !== staffId),
          logs: appendLog(
            srv.logs,
            'STAFF_DELETED',
            target,
            actor,
            'Removed from staff list',
            getTodayIso(),
            getNowTime()
          ),
        };
      },
      { successMsg: 'Staff removed.' }
    );
  };

  const handleAddAdvance = async (
    staffId: string,
    amount: number,
    note: string
  ): Promise<boolean> => {
    if (!activeCompany || !profile) return false;
    const actor = profile.name || 'Admin';
    return commitCompanyWrite(
      activeCompany.id,
      (srv) => ({
        ...srv,
        staff: srv.staff.map((s) =>
          s.id === staffId
            ? {
                ...s,
                advances: [
                  ...s.advances,
                  {
                    id: makeId('adv'),
                    date: getTodayIso(),
                    amount,
                    note,
                    addedBy: actor,
                  },
                ],
              }
            : s
        ),
        logs: appendLog(
          srv.logs,
          'ADVANCE_ADDED',
          srv.staff.find((s) => s.id === staffId)?.name || staffId,
          actor,
          `₹${amount} ${note}`,
          getTodayIso(),
          getNowTime()
        ),
      }),
      { successMsg: `Advance ₹${amount} saved.` }
    );
  };

  const handleSaveGeoFence = async (
    lat: number,
    lng: number,
    radiusMeters: number
  ): Promise<boolean> => {
    if (!activeCompany || !profile) return false;
    const actor = profile.name || 'Admin';
    return commitCompanyWrite(
      activeCompany.id,
      (srv) => ({
        ...srv,
        geoFence: { ...srv.geoFence, lat, lng, radiusMeters },
        logs: appendLog(
          srv.logs,
          'GEO_FENCE_UPDATED',
          srv.name,
          actor,
          `${lat},${lng} (${radiusMeters}m)`,
          getTodayIso(),
          getNowTime()
        ),
      }),
      { successMsg: 'Geo-fence saved to Firestore.' }
    );
  };

  const handleReportSelfLocation = async (
    staffId: string,
    lat: number,
    lng: number,
    accuracyMeters: number,
    distanceMeters: number,
    insideSite: boolean
  ): Promise<boolean> => {
    if (!activeCompany || !profile || !staffId) return false;
    const nowMs = Date.now();
    const nowTime = getNowTime();
    return commitCompanyWrite(
      activeCompany.id,
      (srv) => {
        const prev = srv.staffLocations?.[staffId];
        const nextLoc: StaffLocation = {
          lat,
          lng,
          accuracyMeters,
          distanceMeters,
          insideSite,
          updatedAtMs: nowMs,
          updatedTime: nowTime,
          source: 'Web',
          requestedAtMs: prev?.requestedAtMs || 0,
        };
        return {
          ...srv,
          staffLocations: {
            ...(srv.staffLocations || {}),
            [staffId]: nextLoc,
          },
        };
      },
      { allowStaff: true }
    );
  };

  const handleRequestStaffLocation = async (staffId: string): Promise<boolean> => {
    if (!activeCompany || !profile || !isAdmin || !staffId) {
      pushToast('Only admins can view or request staff locations.', 'error');
      return false;
    }
    const targetName =
      activeCompany.staff.find((s) => s.id === staffId)?.name || 'Staff';
    const reqMs = Date.now();
    return commitCompanyWrite(
      activeCompany.id,
      (srv) => {
        const prev: StaffLocation = srv.staffLocations?.[staffId] || {
          lat: 0,
          lng: 0,
          accuracyMeters: 0,
          distanceMeters: -1,
          insideSite: false,
          updatedAtMs: 0,
          updatedTime: '',
          source: '',
          requestedAtMs: 0,
        };
        return {
          ...srv,
          staffLocations: {
            ...(srv.staffLocations || {}),
            [staffId]: { ...prev, requestedAtMs: reqMs },
          },
        };
      },
      {
        requireAdmin: true,
        successMsg: `Fresh location requested for ${targetName}.`,
      }
    );
  };

  const handleSaveWebhookConfig = async (
    config: DiscordWebhookConfig
  ): Promise<boolean> => {
    if (!activeCompany || !profile || !isAdmin) {
      pushToast('Only admins can configure Discord webhooks.', 'error');
      return false;
    }
    const isValidUrl = (u: string) => {
      const c = u.trim();
      return (
        c.startsWith('https://discord.com/api/webhooks/') ||
        c.startsWith('https://discordapp.com/api/webhooks/')
      );
    };
    const clean: DiscordWebhookConfig = {
      ...config,
      webhookUrl: config.webhookUrl.trim(),
      reportWebhookUrl: config.reportWebhookUrl.trim(),
      reportTitle: config.reportTitle.trim() || 'Daily Attendance Report',
      reportEmbedColorHex: config.reportEmbedColorHex.trim() || '#2563EB',
    };
    if (clean.enabled && clean.webhookUrl && !isValidUrl(clean.webhookUrl)) {
      pushToast('Logs webhook must be a valid https://discord.com/api/webhooks/... URL', 'error');
      return false;
    }
    if (
      clean.reportEnabled &&
      clean.reportWebhookUrl &&
      !isValidUrl(clean.reportWebhookUrl)
    ) {
      pushToast('Report webhook must be a valid https://discord.com/api/webhooks/... URL', 'error');
      return false;
    }
    const actor = profile.name || 'Admin';
    return commitCompanyWrite(
      activeCompany.id,
      (srv) => ({
        ...srv,
        discordWebhook: clean,
        logs: appendLog(
          srv.logs,
          'WEBHOOK_UPDATED',
          srv.name,
          actor,
          `Report:${clean.reportEnabled ? 'ON' : 'OFF'} Logs:${clean.enabled ? 'ON' : 'OFF'}`,
          getTodayIso(),
          getNowTime()
        ),
      }),
      { successMsg: 'Discord webhook settings saved!' }
    );
  };

  const handleSendDailyReportWebhook = async (): Promise<void> => {
    if (!activeCompany || !profile || !canManage) {
      pushToast('Only admins / managers can send reports.', 'error');
      return;
    }
    const cfg = {
      ...DEFAULT_DISCORD_WEBHOOK_CONFIG,
      ...(activeCompany.discordWebhook || {}),
    };
    const targetUrl = cfg.reportWebhookUrl.trim();
    if (!targetUrl) {
      pushToast('Set Report Webhook URL in Settings → Discord Webhook first.', 'error');
      return;
    }
    const dayMap = activeCompany.attendance?.[selectedDate] || {};
    let p = 0;
    let h = 0;
    let oneHalf = 0;
    let d = 0;
    let a = 0;
    let f = 0;
    let l = 0;
    let u = 0;
    let totalOt = 0;
    let totalFine = 0;
    const lines: string[] = [];

    activeCompany.staff.forEach((st) => {
      const rec = dayMap[st.id];
      const code = (rec?.status || '').toString().toUpperCase().trim();
      if (code === 'P') p++;
      else if (code === 'H') h++;
      else if (code === '1.5' || code === '1½') oneHalf++;
      else if (code === 'D') d++;
      else if (code === 'A') a++;
      else if (code === 'F') f++;
      else if (code === 'L') l++;
      else u++;
      if (rec) {
        totalOt += Number(rec.ot || 0);
        totalFine += Number(rec.fine || 0);
      }
      if (
        cfg.reportIncludeStaffList &&
        (!cfg.reportIncludeAbsentOnly || code === 'A' || !code)
      ) {
        const badge =
          code === 'P'
            ? '🟢 P'
            : code === 'H'
            ? '🟡 H'
            : code === '1.5' || code === '1½'
            ? '🔷 1½'
            : code === 'D'
            ? '🟣 D'
            : code === 'A'
            ? '🔴 A'
            : code === 'F'
            ? '🔵 F'
            : code === 'L'
            ? '🟠 L'
            : '⚪ —';
        const parts = [`${badge} **${st.name}**`];
        if (
          cfg.reportIncludeInOutTime &&
          rec &&
          (rec.entryTime || rec.exitTime)
        ) {
          parts.push(`\`${rec.entryTime || '—'}–${rec.exitTime || '—'}\``);
        }
        if (cfg.reportIncludeOtFine && rec) {
          if (Number(rec.ot) > 0) parts.push(`OT:${rec.ot}h`);
          if (Number(rec.fine) > 0) parts.push(`Fine:₹${Math.round(rec.fine)}`);
        }
        if (cfg.reportIncludeNotes && rec?.note) {
          parts.push(`_${rec.note.slice(0, 40)}_`);
        }
        lines.push(parts.join(' • '));
      }
    });

    const displayDate = formatDateDisplay(selectedDate);
    const title = `${cfg.reportTitle || 'Daily Attendance Report'} — ${displayDate}`;
    const summaryLine = `Total: ${activeCompany.staff.length} | 🟢 P: ${p} | 🟡 H: ${h}${
      oneHalf ? ` | 🔷 1½: ${oneHalf}` : ''
    } | 🟣 D: ${d} | 🔴 A: ${a}${
      f ? ` | 🔵 F: ${f}` : ''
    }${l ? ` | 🟠 L: ${l}` : ''}${u ? ` | ⚪ Unmarked: ${u}` : ''}`;
    const otFineLine = cfg.reportIncludeOtFine
      ? `OT Total: ${Math.round(totalOt * 10) / 10}h | Fine Total: ₹${Math.round(totalFine)}`
      : '';
    const colorInt = parseInt(cfg.reportEmbedColorHex.replace('#', ''), 16);
    const actor = profile.name || 'Admin';

    const payload: Record<string, unknown> = cfg.reportUseEmbed
      ? {
          ...(cfg.reportMentionEveryone ? { content: '@everyone' } : {}),
          embeds: [
            {
              title: title.slice(0, 250),
              color: Number.isFinite(colorInt) ? colorInt & 0xffffff : 0x2563eb,
              ...(lines.length
                ? { description: lines.join('\n').slice(0, 3800) }
                : cfg.reportIncludeStaffList && cfg.reportIncludeAbsentOnly
                ? { description: 'All staff accounted for — zero absentees!' }
                : {}),
              ...(cfg.reportIncludeSummary
                ? {
                    fields: [
                      {
                        name: `Plant: ${activeCompany.name}`,
                        value: summaryLine,
                        inline: false,
                      },
                      ...(otFineLine
                        ? [{ name: 'OT & Fines', value: otFineLine, inline: false }]
                        : []),
                    ],
                  }
                : {}),
              ...(cfg.reportIncludeFooter
                ? {
                    footer: {
                      text: `Factory Hazri Web • Sent by ${actor} • ${getNowTime()}`,
                    },
                  }
                : {}),
            },
          ],
        }
      : {
          content: [
            cfg.reportMentionEveryone ? '@everyone' : '',
            `**${title}**`,
            cfg.reportIncludeSummary ? `${activeCompany.name}\n${summaryLine}` : '',
            cfg.reportIncludeSummary && otFineLine ? otFineLine : '',
            lines.length ? `\n${lines.join('\n')}` : '',
            cfg.reportIncludeFooter ? `\n_Sent by ${actor} • ${getNowTime()}_` : '',
          ]
            .filter(Boolean)
            .join('\n')
            .slice(0, 1950),
        };

    setBusy(true);
    try {
      await sendDiscordWebhookPayload(targetUrl, payload);
      pushToast('Daily hazri report sent to Discord!', 'success');
    } catch (err) {
      pushToast(formatFirebaseError(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleAddAdmin = async (
    name: string,
    phone: string,
    role: string
  ): Promise<boolean> => {
    if (!activeCompany || !profile) return false;
    const actor = profile.name || 'Admin';
    const cleanPhone = normalizeMobileDigits(phone);
    const cleanRole = role.trim() || 'Moderator';
    return commitCompanyWrite(
      activeCompany.id,
      (srv) => {
        const isAdminLevel = roleBaseLevelFor(srv, cleanRole) === 'Admin';
        const entry = {
          id: makeId(isAdminLevel ? 'ad' : 'mod'),
          uid: '',
          name,
          phone: cleanPhone,
          role: cleanRole,
        };
        return {
          ...srv,
          admins: isAdminLevel ? [...srv.admins, entry] : srv.admins,
          moderators: isAdminLevel ? srv.moderators : [...srv.moderators, entry],
          logs: appendLog(
            srv.logs,
            'MEMBER_ADDED',
            name,
            actor,
            `Added as ${cleanRole}`,
            getTodayIso(),
            getNowTime()
          ),
        };
      },
      { requireAdmin: true, successMsg: `${name} added as ${cleanRole}.` }
    );
  };

  const handleUpdateAdmin = async (
    id: string,
    name: string,
    phone: string,
    role: string
  ): Promise<boolean> => {
    if (!activeCompany || !profile || !isAdmin) return false;
    const actor = profile.name || 'Admin';
    const cleanName = name.trim();
    const cleanRole = role.trim() || 'Moderator';
    return commitCompanyWrite(
      activeCompany.id,
      (srv) => {
        const existing =
          srv.admins.find((a) => a.id === id) ||
          srv.moderators.find((m) => m.id === id);
        if (!existing) return srv;
        const isCreator = Boolean(
          srv.creatorUid && existing.uid && existing.uid === srv.creatorUid
        );
        const isProtectedPhone =
          (existing.phone || '').toLowerCase() === 'protected';
        const nextPhone = isProtectedPhone
          ? 'Protected'
          : normalizeMobileDigits(phone) || existing.phone;
        const updated = {
          ...existing,
          name: cleanName,
          phone: nextPhone,
          role: cleanRole,
        };
        const keepInAdmins =
          isCreator || roleBaseLevelFor(srv, cleanRole) === 'Admin';
        const nextAdmins = [
          ...srv.admins.filter((a) => a.id !== id),
          ...(keepInAdmins ? [updated] : []),
        ];
        const nextMods = [
          ...srv.moderators.filter((m) => m.id !== id),
          ...(keepInAdmins ? [] : [updated]),
        ];
        const finalAdmins = nextAdmins.length === 0 ? [updated] : nextAdmins;
        const finalMods =
          nextAdmins.length === 0
            ? nextMods.filter((m) => m.id !== id)
            : nextMods;
        return {
          ...srv,
          admins: finalAdmins,
          moderators: finalMods,
          logs: appendLog(
            srv.logs,
            'MEMBER_UPDATED',
            cleanName,
            actor,
            `Role: ${existing.role} → ${cleanRole}`,
            getTodayIso(),
            getNowTime()
          ),
        };
      },
      { requireAdmin: true, successMsg: `${cleanName} updated (${cleanRole}).` }
    );
  };

  const handleSaveRoleConfig = async (
    editingId: string | null,
    config: RoleConfig
  ): Promise<boolean> => {
    if (!activeCompany || !profile || !isAdmin) {
      pushToast('Only admins can configure roles.', 'error');
      return false;
    }
    const cleanName = config.name.trim();
    if (!cleanName) {
      pushToast('Role name is required.', 'error');
      return false;
    }
    const actor = profile.name || 'Admin';
    return commitCompanyWrite(
      activeCompany.id,
      (srv) => {
        const baseList =
          srv.customRoles && srv.customRoles.length > 0
            ? srv.customRoles
            : DEFAULT_ROLE_CONFIGS;
        const existing = editingId
          ? baseList.find((r) => r.id === editingId)
          : undefined;
        const finalRole: RoleConfig = {
          id: editingId || makeId('role'),
          name: existing?.isSystem ? existing.name : cleanName,
          colorHex: config.colorHex || '#2563EB',
          baseLevel: existing?.isSystem ? existing.baseLevel : config.baseLevel,
          isSystem: Boolean(existing?.isSystem),
        };
        const nextRoles =
          editingId && existing
            ? baseList.map((r) => (r.id === editingId ? finalRole : r))
            : [...baseList, finalRole];
        const renamedFrom =
          existing &&
          !existing.isSystem &&
          existing.name.toLowerCase() !== finalRole.name.toLowerCase()
            ? existing.name.toLowerCase()
            : null;
        return {
          ...srv,
          customRoles: nextRoles,
          admins: renamedFrom
            ? srv.admins.map((a) =>
                a.role.toLowerCase() === renamedFrom
                  ? { ...a, role: finalRole.name }
                  : a
              )
            : srv.admins,
          moderators: renamedFrom
            ? srv.moderators.map((m) =>
                m.role.toLowerCase() === renamedFrom
                  ? { ...m, role: finalRole.name }
                  : m
              )
            : srv.moderators,
          staff: renamedFrom
            ? srv.staff.map((st) =>
                st.role.toLowerCase() === renamedFrom
                  ? { ...st, role: finalRole.name }
                  : st
              )
            : srv.staff,
          logs: appendLog(
            srv.logs,
            editingId ? 'ROLE_UPDATED' : 'ROLE_CREATED',
            finalRole.name,
            actor,
            `Base: ${finalRole.baseLevel} • Color: ${finalRole.colorHex}`,
            getTodayIso(),
            getNowTime()
          ),
        };
      },
      { requireAdmin: true, successMsg: `Role "${cleanName}" saved.` }
    );
  };

  const handleDeleteRoleConfig = async (roleId: string): Promise<boolean> => {
    if (!activeCompany || !profile || !isAdmin) return false;
    const actor = profile.name || 'Admin';
    return commitCompanyWrite(
      activeCompany.id,
      (srv) => {
        const list =
          srv.customRoles && srv.customRoles.length > 0
            ? srv.customRoles
            : DEFAULT_ROLE_CONFIGS;
        const target = list.find((r) => r.id === roleId);
        if (!target || target.isSystem) return srv;
        return {
          ...srv,
          customRoles: list.filter((r) => r.id !== roleId),
          logs: appendLog(
            srv.logs,
            'ROLE_DELETED',
            target.name,
            actor,
            `Base: ${target.baseLevel}`,
            getTodayIso(),
            getNowTime()
          ),
        };
      },
      { requireAdmin: true, successMsg: 'Role deleted.' }
    );
  };

  const handleRemoveAdmin = async (
    id: string,
    role: 'Admin' | 'Moderator'
  ): Promise<boolean> => {
    if (!activeCompany || !profile) return false;
    const actor = profile.name || 'Admin';
    return commitCompanyWrite(
      activeCompany.id,
      (srv) => {
        if (role === 'Admin') {
          const target = srv.admins.find((a) => a.id === id);
          if (
            !target ||
            srv.admins.length <= 1 ||
            (srv.creatorUid && target.uid === srv.creatorUid)
          ) {
            return srv;
          }
          return {
            ...srv,
            admins: srv.admins.filter((a) => a.id !== id),
            logs: appendLog(
              srv.logs,
              'ADMIN_REMOVED',
              target.name,
              actor,
              'Removed from admins',
              getTodayIso(),
              getNowTime()
            ),
          };
        }
        const target = srv.moderators.find((m) => m.id === id);
        return {
          ...srv,
          moderators: srv.moderators.filter((m) => m.id !== id),
          logs: appendLog(
            srv.logs,
            'MODERATOR_REMOVED',
            target?.name || id,
            actor,
            'Removed from moderators',
            getTodayIso(),
            getNowTime()
          ),
        };
      },
      { requireAdmin: true, successMsg: `${role} removed.` }
    );
  };

  const handleDecideApproval = async (
    approvalId: string,
    status: 'Approved' | 'Rejected'
  ) => {
    if (!activeCompany || !profile) return;
    await commitCompanyWrite(
      activeCompany.id,
      (srv) => ({
        ...srv,
        approvals: srv.approvals.map((a) =>
          a.id === approvalId ? { ...a, status } : a
        ),
        logs: appendLog(
          srv.logs,
          `REQUEST_${status.toUpperCase()}`,
          approvalId,
          profile.name || 'Admin',
          status,
          getTodayIso(),
          getNowTime()
        ),
      }),
      { successMsg: `Request ${status}.` }
    );
  };

  const handleUpdateCompany = async (
    companyId: string,
    name: string,
    location: string,
    shifts: string
  ): Promise<boolean> =>
    commitCompanyWrite(
      companyId,
      (srv) => ({
        ...srv,
        name,
        location,
        shifts,
        logs: appendLog(
          srv.logs,
          'COMPANY_UPDATED',
          name,
          profile?.name || 'Admin',
          `${location} • ${shifts}`,
          getTodayIso(),
          getNowTime()
        ),
      }),
      { requireAdmin: true, successMsg: 'Company details updated.' }
    );

  const handleDeleteCompany = async (companyId: string): Promise<boolean> => {
    if (!profile) return false;
    if (!navigator.onLine) {
      pushToast('No Internet connection. Delete blocked.', 'error');
      return false;
    }
    setBusy(true);
    try {
      const serverCompany = await fetchCompanyByIdFromServer(companyId);
      if (
        serverCompany &&
        !profile.isOwner &&
        serverCompany.creatorUid &&
        serverCompany.creatorUid !== profile.uid
      ) {
        pushToast('Only the company creator can delete this company.', 'error');
        return false;
      }
      await deleteCompanyFromServer(companyId);
      pushToast('Company permanently deleted from Firestore.', 'success');
      await loadCompaniesAndRoute(
        {
          ...profile,
          companyId: profile.companyId === companyId ? '' : profile.companyId,
        },
        profile.companyId === companyId ? '' : profile.companyId
      );
      return true;
    } catch (err) {
      pushToast(formatFirebaseError(err), 'error');
      return false;
    } finally {
      setBusy(false);
    }
  };

  // --- Gate Routing ---

  if (step === 'config_missing') return <ConfigMissingScreen />;

  if (step === 'loading') {
    return (
      <div className="min-h-screen flex flex-col items-center justify-center bg-slate-50 dark:bg-slate-950 gap-4 p-4">
        <BrandLogo size="lg" />
        <div className="flex items-center gap-2 text-sm font-semibold text-slate-600 dark:text-slate-300">
          <RefreshCw className="h-4 w-4 animate-spin text-brand-600" />
          Connecting to hazari-app-cd06a...
        </div>
      </div>
    );
  }

  if (step === 'offline') {
    return (
      <>
        <NoInternetScreen
          message={offlineMsg}
          busy={busy}
          onRetry={() => {
            if (fbUser) void hydrateSessionFromServer(fbUser);
            else if (navigator.onLine) setStep('auth');
          }}
          onSignOut={fbUser ? handleSignOut : undefined}
        />
        <ToastStack
          toasts={toasts}
          onDismiss={(id) => setToasts((p) => p.filter((t) => t.id !== id))}
        />
      </>
    );
  }

  if (step === 'auth') {
    return (
      <>
        <AuthScreen
          busy={busy}
          error={authError}
          onGoogleSignIn={handleGoogleSignIn}
          onEmailSignIn={handleEmailSignIn}
          onEmailSignUp={handleEmailSignUp}
          onPasswordReset={handlePasswordReset}
        />
        <ToastStack
          toasts={toasts}
          onDismiss={(id) => setToasts((p) => p.filter((t) => t.id !== id))}
        />
      </>
    );
  }

  if (step === 'verify_profile' && profile) {
    return (
      <>
        <VerifyProfileScreen
          profile={profile}
          authEmailVerified={Boolean(fbUser?.emailVerified)}
          busy={busy}
          error={authError}
          onSavePhoneAndContinue={handleSaveProfileAndEnterGate}
          onSendVerification={handleSendVerification}
          onRecheckVerification={handleRecheckVerification}
          onSignOut={handleSignOut}
        />
        <ToastStack
          toasts={toasts}
          onDismiss={(id) => setToasts((p) => p.filter((t) => t.id !== id))}
        />
      </>
    );
  }

  if (step === 'create_company' || creatingAdditional) {
    return (
      <>
        <CreateCompanyScreen
          busy={busy}
          error={authError}
          hasExistingMatched={companies.length > 0}
          onCreate={handleCreateCompany}
          onBack={
            companies.length > 0
              ? () => {
                  setCreatingAdditional(false);
                  if (activeCompany) setStep('app');
                  else setStep('select_company');
                }
              : undefined
          }
          onRefresh={() => {
            if (profile) void loadCompaniesAndRoute(profile);
          }}
          onSignOut={handleSignOut}
        />
        <ToastStack
          toasts={toasts}
          onDismiss={(id) => setToasts((p) => p.filter((t) => t.id !== id))}
        />
      </>
    );
  }

  if (step === 'select_company' && profile) {
    return (
      <>
        <SelectCompanyScreen
          companies={companies}
          userName={profile.name}
          busy={busy}
          onSelect={handleSelectCompany}
          onCreateNew={() => setCreatingAdditional(true)}
          onRefresh={() => void loadCompaniesAndRoute(profile)}
          onSignOut={handleSignOut}
        />
        <ToastStack
          toasts={toasts}
          onDismiss={(id) => setToasts((p) => p.filter((t) => t.id !== id))}
        />
      </>
    );
  }

  if (!activeCompany || !profile) {
    return (
      <NoInternetScreen
        message="Unable to load active company from Firestore."
        busy={busy}
        onRetry={() => {
          if (fbUser) void hydrateSessionFromServer(fbUser);
        }}
        onSignOut={handleSignOut}
      />
    );
  }

  const navItems: Array<{
    id: AppScreen;
    label: string;
    icon: React.ComponentType<{ className?: string }>;
    show: boolean;
  }> = [
    { id: 'home', label: 'Dashboard', icon: Home, show: canManage },
    { id: 'self', label: 'My Attendance', icon: CalendarDays, show: !canManage },
    { id: 'attendance', label: 'Attendance', icon: CalendarDays, show: canManage },
    { id: 'staff', label: 'Staff', icon: Users, show: canManage },
    { id: 'reports', label: 'Reports', icon: FileBarChart2, show: canManage },
    { id: 'locations', label: 'Geo-Fence', icon: MapPin, show: canManage },
    { id: 'approvals', label: 'Approvals', icon: ClipboardCheck, show: canManage },
    { id: 'admins', label: 'Admins', icon: ShieldCheck, show: isAdmin },
    { id: 'logs', label: 'Audit Logs', icon: ScrollText, show: canManage },
    { id: 'settings', label: 'Settings', icon: Settings, show: true },
  ];

  const selectedStaff =
    activeCompany.staff.find((s) => s.id === selectedStaffId) ||
    activeCompany.staff[0] ||
    null;

  const openStaffProfile = (staffId: string) => {
    setSelectedStaffId(staffId);
    setScreen('profile');
  };

  return (
    <div className="min-h-screen bg-slate-50 dark:bg-slate-950 text-slate-900 dark:text-slate-100 flex">
      {/* Desktop Sidebar */}
      <aside className="hidden lg:flex lg:w-64 lg:flex-col lg:fixed lg:inset-y-0 border-r border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900">
        <div className="p-4 border-b border-slate-100 dark:border-slate-800 flex items-center gap-3">
          <BrandLogo size="sm" />
          <div className="min-w-0">
            <div className="text-sm font-extrabold truncate">Factory Hazri</div>
            <div className="text-[11px] text-slate-500 truncate">
              {activeCompany.name}
            </div>
          </div>
        </div>

        <nav className="flex-1 overflow-y-auto p-3 space-y-1">
          {navItems
            .filter((n) => n.show)
            .map((item) => {
              const active = screen === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => setScreen(item.id)}
                  className={`w-full flex items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-semibold transition ${
                    active
                      ? 'bg-brand-600 text-white shadow-sm'
                      : 'text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800'
                  }`}
                >
                  <item.icon className="h-4 w-4 shrink-0" />
                  {item.label}
                </button>
              );
            })}
        </nav>

        <div className="p-3 border-t border-slate-100 dark:border-slate-800 space-y-2">
          <button
            type="button"
            onClick={() => setStep('select_company')}
            className="w-full flex items-center gap-2 rounded-xl border border-slate-200 dark:border-slate-700 px-3 py-2 text-xs font-bold hover:bg-slate-50 dark:hover:bg-slate-800"
          >
            <Building2 className="h-4 w-4 text-brand-600" /> Switch Company
          </button>
          {isAdmin && (
            <a
              href={DISCORD_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="w-full flex items-center justify-center gap-1.5 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white px-3 py-2 text-xs font-bold"
            >
              Support <ExternalLink className="h-3.5 w-3.5" />
            </a>
          )}
          <button
            type="button"
            onClick={handleSignOut}
            className="w-full flex items-center gap-2 rounded-xl text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/40 px-3 py-2 text-xs font-bold"
          >
            <LogOut className="h-4 w-4" /> Sign Out
          </button>
        </div>
      </aside>

      {/* Mobile Drawer */}
      {drawerOpen && (
        <div className="fixed inset-0 z-50 lg:hidden flex">
          <div
            className="fixed inset-0 bg-slate-950/60"
            onClick={() => setDrawerOpen(false)}
          />
          <div className="relative w-72 max-w-[82vw] bg-white dark:bg-slate-900 h-full flex flex-col shadow-2xl">
            <div className="p-4 border-b border-slate-100 dark:border-slate-800 flex items-center justify-between">
              <div className="flex items-center gap-2.5 min-w-0">
                <BrandLogo size="sm" />
                <div className="min-w-0">
                  <div className="text-sm font-extrabold truncate">
                    {activeCompany.name}
                  </div>
                  <div className="text-[11px] text-slate-500">
                    {roleDisplayLabel(effectiveRole)}
                  </div>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setDrawerOpen(false)}
                className="tap-target rounded-xl flex items-center justify-center"
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <nav className="flex-1 overflow-y-auto p-3 space-y-1">
              {navItems
                .filter((n) => n.show)
                .map((item) => (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => {
                      setScreen(item.id);
                      setDrawerOpen(false);
                    }}
                    className={`w-full flex items-center gap-3 rounded-xl px-3.5 py-3 text-sm font-semibold ${
                      screen === item.id
                        ? 'bg-brand-600 text-white'
                        : 'text-slate-700 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800'
                    }`}
                  >
                    <item.icon className="h-4 w-4" />
                    {item.label}
                  </button>
                ))}
            </nav>
            <div className="p-3 border-t border-slate-100 dark:border-slate-800 space-y-2">
              <button
                type="button"
                onClick={() => {
                  setDrawerOpen(false);
                  setStep('select_company');
                }}
                className="tap-target w-full flex items-center gap-2 rounded-xl border border-slate-200 dark:border-slate-700 px-3 text-xs font-bold"
              >
                <Building2 className="h-4 w-4 text-brand-600" /> Switch Company
              </button>
              {isAdmin && (
                <a
                  href={DISCORD_URL}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="tap-target w-full flex items-center justify-center gap-1.5 rounded-xl bg-indigo-600 text-white text-xs font-bold"
                >
                  Support <ExternalLink className="h-3.5 w-3.5" />
                </a>
              )}
              <button
                type="button"
                onClick={handleSignOut}
                className="tap-target w-full flex items-center gap-2 rounded-xl text-rose-600 px-3 text-xs font-bold"
              >
                <LogOut className="h-4 w-4" /> Sign Out
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Main Content */}
      <div className="flex-1 lg:pl-64 flex flex-col min-h-screen">
        {/* Top Header */}
        <header className="sticky top-0 z-30 bg-white/95 dark:bg-slate-900/95 backdrop-blur border-b border-slate-200 dark:border-slate-800 px-4 py-2.5">
          <div className="max-w-6xl mx-auto flex items-center justify-between gap-2">
            <div className="flex items-center gap-2 min-w-0">
              <button
                type="button"
                onClick={() => setDrawerOpen(true)}
                className="lg:hidden tap-target rounded-xl flex items-center justify-center hover:bg-slate-100 dark:hover:bg-slate-800"
                aria-label="Open menu"
              >
                <Menu className="h-5 w-5" />
              </button>
              <div className="min-w-0">
                <div className="text-sm sm:text-base font-extrabold truncate">
                  {activeCompany.name}
                </div>
                <div className="text-[11px] text-slate-500 flex items-center gap-1.5">
                  <span className="inline-block h-2 w-2 rounded-full bg-emerald-500" />
                  Live • {roleDisplayLabel(effectiveRole)}
                </div>
              </div>
            </div>

            <div className="flex items-center gap-1.5">
              <button
                type="button"
                disabled={busy}
                onClick={() => {
                  if (profile) void handleSelectCompany(activeCompany);
                }}
                title="Refresh live data from Firestore"
                className="tap-target rounded-xl flex items-center justify-center text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800"
              >
                <RefreshCw className={`h-4 w-4 ${busy ? 'animate-spin' : ''}`} />
              </button>
              <button
                type="button"
                onClick={() => setDarkMode((d) => !d)}
                title="Toggle theme"
                className="tap-target rounded-xl flex items-center justify-center text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800"
              >
                {darkMode ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
              </button>
            </div>
          </div>

          {/* Owner-ONLY Role Switcher Bar */}
          {profile.isOwner && (
            <div className="max-w-6xl mx-auto mt-2 flex items-center gap-1.5 overflow-x-auto pb-1">
              {(['developer', 'moderator', 'admin', 'staff'] as AccessRole[]).map(
                (r) => (
                  <button
                    key={r}
                    type="button"
                    onClick={() => {
                      setOwnerViewRole(r);
                      if (r === 'staff') setScreen('self');
                      else if (screen === 'self') setScreen('home');
                    }}
                    className={`rounded-full px-3 py-1 text-[11px] font-extrabold capitalize transition shrink-0 ${
                      ownerViewRole === r
                        ? 'bg-brand-600 text-white'
                        : 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300'
                    }`}
                  >
                    {r}
                  </button>
                )
              )}
            </div>
          )}
        </header>

        {/* Active Screen */}
        <main className="flex-1 w-full max-w-6xl mx-auto px-4 py-5 pb-24 lg:pb-8">
          {screen === 'home' && (
            <DashboardView
              company={activeCompany}
              selectedDate={selectedDate}
              canManage={canManage}
              isAdmin={isAdmin}
              onNavigate={setScreen}
            />
          )}

          {screen === 'attendance' && (
            <AttendanceView
              company={activeCompany}
              selectedDate={selectedDate}
              canManage={canManage}
              busy={busy}
              onShiftDate={(delta) => {
                const next = shiftDateIso(selectedDate, delta);
                if (next > getTodayIso()) {
                  pushToast('Future date attendance is not allowed.', 'error');
                  return;
                }
                setSelectedDate(next);
              }}
              onPickDate={(iso) => {
                if (iso <= getTodayIso()) setSelectedDate(iso);
              }}
              onMarkStatus={(sid, status) =>
                void handleMarkAttendance(selectedDate, sid, status)
              }
              onSaveDetail={handleSaveAttendanceDetail}
              onOpenStaff={openStaffProfile}
              onSendReportWebhook={handleSendDailyReportWebhook}
            />
          )}

          {screen === 'staff' && (
            <StaffListView
              company={activeCompany}
              canManage={canManage}
              busy={busy}
              onAddStaff={handleAddStaff}
              onUpdateStaff={handleUpdateStaff}
              onDeleteStaff={handleDeleteStaff}
              onOpenStaff={openStaffProfile}
            />
          )}

          {(screen === 'profile' || screen === 'self') &&
            (selectedStaff ? (
              <StaffProfileView
                company={activeCompany}
                staff={selectedStaff}
                canManage={canManage && screen !== 'self'}
                isSelfView={screen === 'self'}
                busy={busy}
                onBack={screen === 'profile' ? () => setScreen('reports') : undefined}
                onAddAdvance={handleAddAdvance}
                onMarkStatusForDate={(dt, sid, st) =>
                  void handleMarkAttendance(dt, sid, st)
                }
              />
            ) : (
              <div className="rounded-2xl border border-dashed border-slate-300 dark:border-slate-700 p-8 text-center text-sm text-slate-500">
                No staff record linked to your account in {activeCompany.name} yet.
              </div>
            ))}

          {screen === 'locations' && (
            <LocationsView
              company={activeCompany}
              canManage={canManage}
              isAdmin={isAdmin}
              selfStaffId={findMatchingStaffId(
                activeCompany,
                profile.uid,
                normalizeMobileDigits(profile.phone)
              )}
              busy={busy}
              onSaveGeoFence={handleSaveGeoFence}
              onReportSelfLocation={handleReportSelfLocation}
              onRequestStaffLocation={handleRequestStaffLocation}
            />
          )}

          {screen === 'reports' && (
            <ReportsView
              company={activeCompany}
              selectedDate={selectedDate}
              onOpenStaff={openStaffProfile}
            />
          )}

          {screen === 'approvals' && (
            <ApprovalsView
              company={activeCompany}
              canManage={canManage}
              busy={busy}
              onDecide={(id, st) => void handleDecideApproval(id, st)}
            />
          )}

          {screen === 'admins' && (
            <AdminsView
              company={activeCompany}
              canAdmin={isAdmin}
              busy={busy}
              onAddAdmin={handleAddAdmin}
              onUpdateAdmin={handleUpdateAdmin}
              onRemoveAdmin={handleRemoveAdmin}
            />
          )}

          {screen === 'logs' && <LogsView company={activeCompany} />}

          {screen === 'settings' && (
            <SettingsView
              profile={profile}
              canAdmin={isAdmin}
              companies={companies}
              activeCompany={activeCompany}
              darkMode={darkMode}
              lang={lang}
              busy={busy}
              onToggleDark={() => setDarkMode((d) => !d)}
              onChangeLang={setLang}
              onOpenCompany={(c) => void handleSelectCompany(c)}
              onCreateCompany={() => setCreatingAdditional(true)}
              onUpdateCompany={handleUpdateCompany}
              onDeleteCompany={handleDeleteCompany}
              onSaveRoleConfig={handleSaveRoleConfig}
              onDeleteRoleConfig={handleDeleteRoleConfig}
              onSaveWebhookConfig={handleSaveWebhookConfig}
              onSendWebhookTest={async (url, label, useEmbed, colorHex) => {
                if (!isAdmin) {
                  pushToast('Only admins can configure Discord webhooks.', 'error');
                  return;
                }
                try {
                  await sendDiscordWebhookTest(
                    url,
                    `Factory Hazri Web **${label}** Test • Company: ${activeCompany.name} • By: ${
                      profile.name || 'User'
                    }`,
                    useEmbed,
                    label,
                    colorHex
                  );
                  pushToast(`${label} webhook test delivered!`, 'success');
                } catch (err) {
                  pushToast(formatFirebaseError(err), 'error');
                }
              }}
              onSignOut={handleSignOut}
            />
          )}
        </main>

        {/* Mobile Bottom Navigation */}
        <nav className="lg:hidden fixed bottom-0 inset-x-0 z-30 bg-white/95 dark:bg-slate-900/95 backdrop-blur border-t border-slate-200 dark:border-slate-800 grid grid-cols-5 px-1 py-1">
          {(canManage
            ? [
                { id: 'home' as AppScreen, label: 'Home', icon: Home },
                { id: 'attendance' as AppScreen, label: 'Hazri', icon: CalendarDays },
                { id: 'staff' as AppScreen, label: 'Staff', icon: Users },
                { id: 'reports' as AppScreen, label: 'Reports', icon: FileBarChart2 },
                { id: 'settings' as AppScreen, label: 'Settings', icon: Settings },
              ]
            : [
                { id: 'self' as AppScreen, label: 'Hazri', icon: CalendarDays },
                { id: 'settings' as AppScreen, label: 'Settings', icon: Settings },
              ]
          ).map((item) => {
            const active = screen === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => setScreen(item.id)}
                className={`tap-target flex flex-col items-center justify-center gap-0.5 rounded-xl text-[10px] font-bold ${
                  active
                    ? 'text-brand-600 dark:text-blue-400'
                    : 'text-slate-500 dark:text-slate-400'
                }`}
              >
                <item.icon className="h-5 w-5" />
                {item.label}
              </button>
            );
          })}
        </nav>
      </div>

      <ToastStack
        toasts={toasts}
        onDismiss={(id) => setToasts((p) => p.filter((t) => t.id !== id))}
      />
    </div>
  );
}

export default App;
