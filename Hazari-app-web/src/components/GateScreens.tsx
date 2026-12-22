import React, { useState } from 'react';
import {
  Building2,
  CheckCircle2,
  ChevronRight,
  ExternalLink,
  LogOut,
  Mail,
  MailCheck,
  MapPin,
  Plus,
  RefreshCw,
  ShieldCheck,
  Smartphone,
  Wifi,
} from 'lucide-react';
import { Company, UserProfile } from '../types';
import { DISCORD_URL, isValidMobile10, normalizeMobileDigits } from '../utils';
import { BrandLogo } from './ui';

const GoogleMark: React.FC = () => (
  <svg viewBox="0 0 24 24" className="h-5 w-5 shrink-0" aria-hidden="true">
    <path
      fill="#4285F4"
      d="M23.49 12.27c0-.79-.07-1.54-.2-2.27H12v4.51h6.47a5.54 5.54 0 0 1-2.4 3.63v3h3.88c2.27-2.09 3.54-5.17 3.54-8.87Z"
    />
    <path
      fill="#34A853"
      d="M12 24c3.24 0 5.95-1.07 7.94-2.91l-3.88-3c-1.07.72-2.44 1.15-4.06 1.15-3.12 0-5.76-2.11-6.7-4.94H1.29v3.09A12 12 0 0 0 12 24Z"
    />
    <path
      fill="#FBBC05"
      d="M5.3 14.3A7.2 7.2 0 0 1 4.92 12c0-.8.14-1.58.38-2.3V6.61H1.29A12 12 0 0 0 0 12c0 1.94.46 3.77 1.29 5.39l4.01-3.09Z"
    />
    <path
      fill="#EA4335"
      d="M12 4.76c1.76 0 3.34.61 4.58 1.8l3.44-3.44C17.95 1.19 15.24 0 12 0A12 12 0 0 0 1.29 6.61L5.3 9.7c.94-2.83 3.58-4.94 6.7-4.94Z"
    />
  </svg>
);

const AppleMark: React.FC = () => (
  <svg viewBox="0 0 24 24" className="h-5 w-5 shrink-0 fill-current" aria-hidden="true">
    <path d="M17.05 20.28c-.98.95-2.05.8-3.08.35-1.09-.46-2.09-.48-3.24 0-1.44.62-2.2.44-3.06-.35C2.79 15.25 3.51 7.59 9.05 7.31c1.35.07 2.29.74 3.08.8 1.18-.24 2.31-.93 3.57-.84 1.51.12 2.65.72 3.4 1.8-3.12 1.87-2.38 5.98.48 7.13-.57 1.5-1.31 2.99-2.54 4.09ZM12.03 7.25c-.15-2.23 1.66-4.07 3.74-4.25.29 2.58-2.34 4.5-3.74 4.25Z" />
  </svg>
);

export const AuthScreen: React.FC<{
  busy: boolean;
  error: string;
  onGoogleSignIn: () => void;
  onAppleSignIn: () => void;
  onEmailSignIn: (email: string, password: string) => void;
  onEmailSignUp: (name: string, email: string, password: string) => void;
  onPasswordReset: (email: string) => void;
}> = ({
  busy,
  error,
  onGoogleSignIn,
  onAppleSignIn,
  onEmailSignIn,
  onEmailSignUp,
  onPasswordReset,
}) => {
  const [showEmailForm, setShowEmailForm] = useState(false);
  const [emailMode, setEmailMode] = useState<'login' | 'signup'>('login');
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [localError, setLocalError] = useState('');

  const handleEmailSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setLocalError('');
    if (!email.trim() || !email.includes('@')) {
      setLocalError('Please enter a valid email address.');
      return;
    }
    if (password.length < 6) {
      setLocalError('Password must be at least 6 characters.');
      return;
    }
    if (emailMode === 'signup') {
      if (!name.trim()) {
        setLocalError('Please enter your full name.');
        return;
      }
      onEmailSignUp(name.trim(), email.trim(), password);
    } else {
      onEmailSignIn(email.trim(), password);
    }
  };

  return (
    <div className="min-h-screen bg-gradient-to-br from-slate-50 via-blue-50/50 to-indigo-50 dark:from-slate-950 dark:via-slate-900 dark:to-slate-950 flex flex-col items-center justify-center p-4">
      <div className="w-full max-w-md rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 shadow-2xl p-7 sm:p-8">
        <div className="flex items-center gap-3.5">
          <BrandLogo size="lg" />
          <div>
            <h1 className="text-2xl font-extrabold tracking-tight text-slate-900 dark:text-white">
              Factory Hazri
            </h1>
            <p className="text-xs font-medium text-slate-500 dark:text-slate-400">
              Staff Attendance &amp; Payroll Web Portal
            </p>
          </div>
        </div>

        <p className="mt-5 text-sm text-slate-600 dark:text-slate-300 leading-relaxed">
          Sign in with Google, Apple, or Email to access your factory attendance, shifts,
          advances, and payroll synced live with the Android app.
        </p>

        {(localError || error) && (
          <div className="mt-4 rounded-xl bg-rose-50 dark:bg-rose-950/50 border border-rose-200 dark:border-rose-900 px-3.5 py-2.5 text-xs font-medium text-rose-700 dark:text-rose-300">
            {localError || error}
          </div>
        )}

        <div className="mt-6 space-y-2.5">
          <button
            type="button"
            onClick={onGoogleSignIn}
            disabled={busy}
            className="tap-target w-full flex items-center justify-center gap-3 rounded-xl bg-white dark:bg-slate-800 border-2 border-slate-200 dark:border-slate-700 hover:border-brand-500 hover:bg-brand-50/30 dark:hover:bg-slate-800/80 px-4 py-3 text-sm font-bold text-slate-900 dark:text-white shadow-sm transition disabled:opacity-60"
          >
            {busy ? (
              <RefreshCw className="h-5 w-5 animate-spin text-brand-600" />
            ) : (
              <GoogleMark />
            )}
            {busy ? 'Please wait...' : 'Continue with Google'}
          </button>

          <button
            type="button"
            onClick={onAppleSignIn}
            disabled={busy}
            className="tap-target w-full flex items-center justify-center gap-3 rounded-xl bg-slate-950 dark:bg-white hover:bg-slate-800 dark:hover:bg-slate-100 px-4 py-3 text-sm font-bold text-white dark:text-slate-950 shadow-sm transition disabled:opacity-60"
          >
            <AppleMark />
            Continue with Apple
          </button>
        </div>

        <div className="my-4 flex items-center gap-3">
          <div className="h-px flex-1 bg-slate-200 dark:bg-slate-800" />
          <button
            type="button"
            onClick={() => {
              setShowEmailForm((v) => !v);
              setLocalError('');
            }}
            className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-600 dark:text-slate-300 hover:text-brand-600 dark:hover:text-blue-400"
          >
            <Mail className="h-3.5 w-3.5" />
            {showEmailForm ? 'Hide Email & Password' : 'Or use Email & Password'}
          </button>
          <div className="h-px flex-1 bg-slate-200 dark:bg-slate-800" />
        </div>

        {showEmailForm && (
          <form onSubmit={handleEmailSubmit} className="space-y-3 rounded-2xl bg-slate-50 dark:bg-slate-800/50 border border-slate-200 dark:border-slate-700 p-4">
            <div className="flex rounded-xl bg-slate-200/70 dark:bg-slate-900 p-1 text-xs font-bold">
              <button
                type="button"
                onClick={() => {
                  setEmailMode('login');
                  setLocalError('');
                }}
                className={`flex-1 rounded-lg py-1.5 transition ${
                  emailMode === 'login'
                    ? 'bg-white dark:bg-slate-800 text-slate-900 dark:text-white shadow-sm'
                    : 'text-slate-500 dark:text-slate-400'
                }`}
              >
                Sign In
              </button>
              <button
                type="button"
                onClick={() => {
                  setEmailMode('signup');
                  setLocalError('');
                }}
                className={`flex-1 rounded-lg py-1.5 transition ${
                  emailMode === 'signup'
                    ? 'bg-white dark:bg-slate-800 text-slate-900 dark:text-white shadow-sm'
                    : 'text-slate-500 dark:text-slate-400'
                }`}
              >
                Create Account
              </button>
            </div>

            {emailMode === 'signup' && (
              <input
                type="text"
                value={name}
                onChange={(e) => setName(e.target.value)}
                placeholder="Full Name"
                className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 px-3.5 py-2.5 text-sm text-slate-900 dark:text-white"
              />
            )}

            <input
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="Email address"
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 px-3.5 py-2.5 text-sm text-slate-900 dark:text-white"
            />

            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Password (min 6 chars)"
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 px-3.5 py-2.5 text-sm text-slate-900 dark:text-white"
            />

            <button
              type="submit"
              disabled={busy}
              className="tap-target w-full rounded-xl bg-brand-600 hover:bg-brand-700 disabled:opacity-60 text-white text-sm font-bold py-2.5 transition"
            >
              {busy
                ? 'Please wait...'
                : emailMode === 'signup'
                ? 'Create Account & Verify Email'
                : 'Sign In with Email'}
            </button>

            {emailMode === 'login' && (
              <button
                type="button"
                disabled={busy}
                onClick={() => {
                  if (!email.trim() || !email.includes('@')) {
                    setLocalError('Enter your email address first to reset password.');
                    return;
                  }
                  setLocalError('');
                  onPasswordReset(email.trim());
                }}
                className="w-full text-center text-xs font-semibold text-brand-600 dark:text-blue-400 hover:underline py-1"
              >
                Forgot password?
              </button>
            )}
          </form>
        )}

        <div className="mt-6 grid grid-cols-2 gap-2.5 text-[11px] font-medium text-slate-600 dark:text-slate-400">
          <div className="flex items-center gap-2 rounded-xl bg-slate-50 dark:bg-slate-800/60 px-3 py-2">
            <Wifi className="h-4 w-4 text-emerald-500 shrink-0" />
            Live Server Only
          </div>
          <div className="flex items-center gap-2 rounded-xl bg-slate-50 dark:bg-slate-800/60 px-3 py-2">
            <ShieldCheck className="h-4 w-4 text-brand-600 shrink-0" />
            Role Verified
          </div>
        </div>

        <div className="mt-6 pt-5 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between text-xs text-slate-500">
          <span>Project: hazari-app-cd06a</span>
          <a
            href={DISCORD_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex items-center gap-1 font-semibold text-indigo-600 dark:text-indigo-400 hover:underline"
          >
            Support <ExternalLink className="h-3.5 w-3.5" />
          </a>
        </div>
      </div>
    </div>
  );
};

export const VerifyProfileScreen: React.FC<{
  profile: UserProfile;
  authEmailVerified: boolean;
  busy: boolean;
  error: string;
  onSavePhoneAndContinue: (name: string, phone10: string) => void;
  onSendVerification: () => void;
  onRecheckVerification: () => void;
  onSignOut: () => void;
}> = ({
  profile,
  authEmailVerified,
  busy,
  error,
  onSavePhoneAndContinue,
  onSendVerification,
  onRecheckVerification,
  onSignOut,
}) => {
  const [name, setName] = useState(profile.name || '');
  const [phone, setPhone] = useState(
    profile.isOwner ? '' : normalizeMobileDigits(profile.phone || '')
  );
  const [localError, setLocalError] = useState('');

  const emailReady = authEmailVerified;
  const phoneReady = isValidMobile10(phone);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setLocalError('');
    if (!name.trim()) {
      setLocalError('Please enter your full name.');
      return;
    }
    if (!isValidMobile10(phone)) {
      setLocalError('Please enter a valid 10-digit mobile number.');
      return;
    }
    if (!emailReady) {
      setLocalError('Please verify your email address before continuing.');
      return;
    }
    onSavePhoneAndContinue(name.trim(), normalizeMobileDigits(phone));
  };

  return (
    <div className="min-h-screen bg-slate-50 dark:bg-slate-950 flex items-center justify-center p-4">
      <div className="w-full max-w-md rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 shadow-2xl p-6 sm:p-7">
        <div className="flex items-center justify-between gap-3">
          <div className="flex items-center gap-3">
            <BrandLogo size="sm" />
            <div>
              <h1 className="text-lg font-extrabold text-slate-900 dark:text-white">
                Complete Verification
              </h1>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Required before accessing any company
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onSignOut}
            className="tap-target px-2.5 rounded-xl text-xs font-semibold text-slate-500 hover:bg-slate-100 dark:hover:bg-slate-800 inline-flex items-center gap-1"
          >
            <LogOut className="h-4 w-4" />
          </button>
        </div>

        {/* Email verification status */}
        <div
          className={`mt-5 rounded-2xl border p-4 ${
            emailReady
              ? 'bg-emerald-50 border-emerald-200 dark:bg-emerald-950/40 dark:border-emerald-900'
              : 'bg-amber-50 border-amber-200 dark:bg-amber-950/40 dark:border-amber-900'
          }`}
        >
          <div className="flex items-start gap-3">
            {emailReady ? (
              <CheckCircle2 className="h-5 w-5 text-emerald-600 shrink-0 mt-0.5" />
            ) : (
              <MailCheck className="h-5 w-5 text-amber-600 shrink-0 mt-0.5" />
            )}
            <div className="flex-1 min-w-0">
              <div className="text-xs font-bold uppercase tracking-wide text-slate-800 dark:text-slate-100">
                Email {emailReady ? 'Verified' : 'Not Verified'}
              </div>
              <div className="text-xs text-slate-600 dark:text-slate-300 truncate mt-0.5">
                {profile.isOwner ? 'Owner account verified' : profile.email}
              </div>
              {!emailReady && (
                <div className="mt-3 flex flex-wrap gap-2">
                  <button
                    type="button"
                    disabled={busy}
                    onClick={onSendVerification}
                    className="rounded-lg bg-amber-600 hover:bg-amber-700 text-white text-xs font-semibold px-3 py-2 disabled:opacity-60"
                  >
                    Send Verification Email
                  </button>
                  <button
                    type="button"
                    disabled={busy}
                    onClick={onRecheckVerification}
                    className="rounded-lg border border-amber-400 text-amber-800 dark:text-amber-200 text-xs font-semibold px-3 py-2 hover:bg-amber-100/60 dark:hover:bg-amber-900/40 disabled:opacity-60"
                  >
                    I&apos;ve Verified
                  </button>
                </div>
              )}
            </div>
          </div>
        </div>

        <form onSubmit={handleSubmit} className="mt-5 space-y-4">
          <div>
            <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1.5">
              Full Name <span className="text-rose-500">*</span>
            </label>
            <input
              type="text"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="Enter your name"
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3.5 py-3 text-sm text-slate-900 dark:text-white"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1.5">
              10-Digit Mobile Number <span className="text-rose-500">*</span>
            </label>
            <div className="flex items-center gap-2">
              <span className="rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-100 dark:bg-slate-800 px-3 py-3 text-sm font-mono font-semibold text-slate-600 dark:text-slate-300">
                +91
              </span>
              <div className="relative flex-1">
                <Smartphone className="h-4 w-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  type="tel"
                  inputMode="numeric"
                  maxLength={12}
                  value={phone}
                  onChange={(e) => setPhone(e.target.value.replace(/\D/g, '').slice(0, 12))}
                  placeholder="10-digit number"
                  className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 pl-9 pr-3.5 py-3 text-sm font-mono text-slate-900 dark:text-white"
                />
              </div>
            </div>
            <p className="mt-1 text-[11px] text-slate-500">
              Used to match your assigned companies (`admins`, `moderators`, or `staff`).
            </p>
          </div>

          {(localError || error) && (
            <div className="rounded-xl bg-rose-50 dark:bg-rose-950/50 border border-rose-200 dark:border-rose-900 px-3.5 py-2.5 text-xs font-medium text-rose-700 dark:text-rose-300">
              {localError || error}
            </div>
          )}

          <button
            type="submit"
            disabled={busy || !emailReady || !phoneReady}
            className="tap-target w-full rounded-xl bg-brand-600 hover:bg-brand-700 disabled:opacity-50 text-white font-bold text-sm py-3.5 transition"
          >
            {busy ? 'Saving to Firestore...' : 'Save & Check My Companies'}
          </button>
        </form>
      </div>
    </div>
  );
};

export const CreateCompanyScreen: React.FC<{
  busy: boolean;
  error: string;
  hasExistingMatched?: boolean;
  onCreate: (name: string, location: string, shifts: string) => void;
  onBack?: () => void;
  onRefresh: () => void;
  onSignOut: () => void;
}> = ({
  busy,
  error,
  hasExistingMatched = false,
  onCreate,
  onBack,
  onRefresh,
  onSignOut,
}) => {
  const [name, setName] = useState('');
  const [location, setLocation] = useState('');
  const [shifts, setShifts] = useState('Day / Night');
  const [localError, setLocalError] = useState('');

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setLocalError('');
    if (!name.trim()) {
      setLocalError('Company name is required.');
      return;
    }
    onCreate(name.trim(), location.trim(), shifts.trim() || 'Day / Night');
  };

  return (
    <div className="min-h-screen bg-slate-50 dark:bg-slate-950 flex items-center justify-center p-4">
      <div className="w-full max-w-md rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 shadow-2xl p-6 sm:p-7">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-3">
            <div className="h-11 w-11 rounded-xl bg-brand-50 dark:bg-brand-950/50 text-brand-600 dark:text-blue-400 flex items-center justify-center">
              <Building2 className="h-6 w-6" />
            </div>
            <div>
              <h1 className="text-lg font-extrabold text-slate-900 dark:text-white">
                Create Company
              </h1>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                {hasExistingMatched
                  ? 'Add another factory workspace'
                  : 'No assigned company found for your number'}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onSignOut}
            title="Sign Out"
            className="tap-target rounded-xl text-slate-500 hover:bg-slate-100 dark:hover:bg-slate-800 flex items-center justify-center"
          >
            <LogOut className="h-5 w-5" />
          </button>
        </div>

        {!hasExistingMatched && (
          <div className="mt-4 rounded-xl bg-blue-50 dark:bg-blue-950/40 border border-blue-200 dark:border-blue-900 px-3.5 py-2.5 text-xs text-blue-800 dark:text-blue-200">
            For security, unassigned accounts cannot view any existing company.
            Create your own company below (you become the Admin), or ask your
            factory admin to add your mobile number.
          </div>
        )}

        <form onSubmit={handleSubmit} className="mt-5 space-y-4">
          <div>
            <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1.5">
              Company / Factory Name <span className="text-rose-500">*</span>
            </label>
            <input
              type="text"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="e.g. Sharma Industries"
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3.5 py-3 text-sm text-slate-900 dark:text-white"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1.5">
              Location / City
            </label>
            <div className="relative">
              <MapPin className="h-4 w-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={location}
                onChange={(e) => setLocation(e.target.value)}
                placeholder="e.g. Sonipat, Haryana"
                className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 pl-9 pr-3.5 py-3 text-sm text-slate-900 dark:text-white"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300 mb-1.5">
              Shifts
            </label>
            <input
              type="text"
              value={shifts}
              onChange={(e) => setShifts(e.target.value)}
              placeholder="Day / Night"
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 px-3.5 py-3 text-sm text-slate-900 dark:text-white"
            />
          </div>

          {(localError || error) && (
            <div className="rounded-xl bg-rose-50 dark:bg-rose-950/50 border border-rose-200 dark:border-rose-900 px-3.5 py-2.5 text-xs font-medium text-rose-700 dark:text-rose-300">
              {localError || error}
            </div>
          )}

          <button
            type="submit"
            disabled={busy}
            className="tap-target w-full rounded-xl bg-brand-600 hover:bg-brand-700 disabled:opacity-60 text-white font-bold text-sm py-3.5 transition"
          >
            {busy ? 'Creating Company...' : 'Create Company as Admin'}
          </button>
        </form>

        <div className="mt-4 flex items-center justify-between gap-2">
          {onBack ? (
            <button
              type="button"
              onClick={onBack}
              className="text-xs font-semibold text-slate-600 dark:text-slate-300 hover:underline py-2"
            >
              &larr; Back to Companies
            </button>
          ) : (
            <span />
          )}
          <button
            type="button"
            onClick={onRefresh}
            disabled={busy}
            className="inline-flex items-center gap-1.5 text-xs font-semibold text-brand-600 dark:text-blue-400 hover:underline py-2"
          >
            <RefreshCw className={`h-3.5 w-3.5 ${busy ? 'animate-spin' : ''}`} />
            Recheck Assigned Companies
          </button>
        </div>
      </div>
    </div>
  );
};

export const SelectCompanyScreen: React.FC<{
  companies: Company[];
  userName: string;
  busy: boolean;
  onSelect: (company: Company) => void;
  onCreateNew: () => void;
  onRefresh: () => void;
  onSignOut: () => void;
}> = ({
  companies,
  userName,
  busy,
  onSelect,
  onCreateNew,
  onRefresh,
  onSignOut,
}) => (
  <div className="min-h-screen bg-slate-50 dark:bg-slate-950 flex items-center justify-center p-4">
    <div className="w-full max-w-lg rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 shadow-2xl p-6 sm:p-7">
      <div className="flex items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <BrandLogo size="sm" />
          <div>
            <h1 className="text-lg font-extrabold text-slate-900 dark:text-white">
              Select Company
            </h1>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Signed in as {userName || 'User'}
            </p>
          </div>
        </div>
        <div className="flex items-center gap-1">
          <button
            type="button"
            onClick={onRefresh}
            disabled={busy}
            title="Refresh from Firestore"
            className="tap-target rounded-xl text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 flex items-center justify-center"
          >
            <RefreshCw className={`h-4 w-4 ${busy ? 'animate-spin' : ''}`} />
          </button>
          <button
            type="button"
            onClick={onSignOut}
            title="Sign Out"
            className="tap-target rounded-xl text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/40 flex items-center justify-center"
          >
            <LogOut className="h-4 w-4" />
          </button>
        </div>
      </div>

      <div className="mt-5 space-y-2.5 max-h-[55vh] overflow-y-auto scrollbar-thin pr-1">
        {companies.map((c) => {
          const badgeTone =
            c.roleForUser === 'Admin'
              ? 'bg-emerald-100 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-300'
              : c.roleForUser === 'Moderator'
              ? 'bg-indigo-100 text-indigo-700 dark:bg-indigo-950/60 dark:text-indigo-300'
              : 'bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-300';
          return (
            <button
              key={c.id}
              type="button"
              onClick={() => onSelect(c)}
              className="w-full text-left rounded-2xl border border-slate-200 dark:border-slate-800 hover:border-brand-500 hover:bg-brand-50/30 dark:hover:bg-slate-800/70 p-4 flex items-center justify-between gap-3 transition"
            >
              <div className="min-w-0">
                <div className="flex items-center gap-2 flex-wrap">
                  <span className="font-bold text-slate-900 dark:text-white truncate">
                    {c.name}
                  </span>
                  <span
                    className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${badgeTone}`}
                  >
                    {c.roleForUser}
                  </span>
                </div>
                <div className="mt-1 text-xs text-slate-500 dark:text-slate-400 flex items-center gap-2 flex-wrap">
                  <span>{c.location || 'No location set'}</span>
                  <span>•</span>
                  <span>{c.staff.length} Staff</span>
                  <span>•</span>
                  <span>{c.shifts}</span>
                </div>
              </div>
              <ChevronRight className="h-5 w-5 text-slate-400 shrink-0" />
            </button>
          );
        })}
      </div>

      <button
        type="button"
        onClick={onCreateNew}
        className="tap-target mt-5 w-full inline-flex items-center justify-center gap-2 rounded-xl border-2 border-dashed border-brand-300 dark:border-brand-700 text-brand-700 dark:text-blue-400 hover:bg-brand-50 dark:hover:bg-brand-950/30 font-bold text-sm py-3 transition"
      >
        <Plus className="h-4 w-4" /> Create New Company
      </button>
    </div>
  </div>
);
