import React from 'react';
import {
  AlertTriangle,
  CheckCircle2,
  Factory,
  Info,
  RefreshCw,
  WifiOff,
  X,
} from 'lucide-react';
import { ToastNotice } from '../types';

export const BrandLogo: React.FC<{ size?: 'sm' | 'md' | 'lg' }> = ({ size = 'md' }) => {
  const box =
    size === 'lg'
      ? 'h-14 w-14 rounded-2xl'
      : size === 'sm'
      ? 'h-9 w-9 rounded-xl'
      : 'h-11 w-11 rounded-xl';
  const icon = size === 'lg' ? 'h-7 w-7' : size === 'sm' ? 'h-5 w-5' : 'h-6 w-6';
  return (
    <div
      className={`${box} bg-gradient-to-br from-brand-600 to-indigo-600 text-white flex items-center justify-center shadow-lg shadow-brand-600/25 shrink-0`}
    >
      <Factory className={icon} />
    </div>
  );
};

export const StatChip: React.FC<{
  label: string;
  value: string | number;
  tone?: 'neutral' | 'emerald' | 'rose' | 'amber' | 'indigo' | 'teal' | 'brand';
  onClick?: () => void;
}> = ({ label, value, tone = 'neutral', onClick }) => {
  const styles: Record<string, string> = {
    neutral:
      'bg-slate-100 text-slate-900 border-slate-200 dark:bg-slate-800/80 dark:text-slate-100 dark:border-slate-700',
    emerald:
      'bg-emerald-50 text-emerald-700 border-emerald-200 dark:bg-emerald-950/50 dark:text-emerald-300 dark:border-emerald-900',
    rose: 'bg-rose-50 text-rose-700 border-rose-200 dark:bg-rose-950/50 dark:text-rose-300 dark:border-rose-900',
    amber:
      'bg-amber-50 text-amber-700 border-amber-200 dark:bg-amber-950/50 dark:text-amber-300 dark:border-amber-900',
    indigo:
      'bg-indigo-50 text-indigo-700 border-indigo-200 dark:bg-indigo-950/50 dark:text-indigo-300 dark:border-indigo-900',
    teal:
      'bg-teal-50 text-teal-700 border-teal-200 dark:bg-teal-950/50 dark:text-teal-300 dark:border-teal-900',
    brand:
      'bg-brand-50 text-brand-700 border-brand-200 dark:bg-brand-950/40 dark:text-blue-300 dark:border-blue-900',
  };

  const Comp = onClick ? 'button' : 'div';
  return (
    <Comp
      type={onClick ? 'button' : undefined}
      onClick={onClick}
      className={`rounded-xl border px-3 py-2.5 text-left transition ${styles[tone]} ${
        onClick ? 'hover:brightness-95 active:scale-[0.98] cursor-pointer' : ''
      }`}
    >
      <div className="text-[11px] font-medium uppercase tracking-wide opacity-75">
        {label}
      </div>
      <div className="mt-0.5 text-sm sm:text-base font-extrabold font-mono leading-tight">
        {value}
      </div>
    </Comp>
  );
};

export const Modal: React.FC<{
  title: string;
  subtitle?: string;
  onClose: () => void;
  children: React.ReactNode;
  maxWidthClass?: string;
}> = ({ title, subtitle, onClose, children, maxWidthClass = 'max-w-lg' }) => (
  <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-slate-950/60 backdrop-blur-sm p-0 sm:p-4">
    <div
      className={`w-full ${maxWidthClass} max-h-[92vh] overflow-y-auto rounded-t-3xl sm:rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 shadow-2xl`}
    >
      <div className="sticky top-0 z-10 flex items-start justify-between gap-3 px-5 py-4 bg-white/95 dark:bg-slate-900/95 backdrop-blur border-b border-slate-100 dark:border-slate-800">
        <div>
          <h3 className="text-base font-bold text-slate-900 dark:text-white">{title}</h3>
          {subtitle && (
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
              {subtitle}
            </p>
          )}
        </div>
        <button
          type="button"
          onClick={onClose}
          aria-label="Close modal"
          className="tap-target flex items-center justify-center rounded-xl text-slate-500 hover:bg-slate-100 dark:hover:bg-slate-800"
        >
          <X className="h-5 w-5" />
        </button>
      </div>
      <div className="p-5">{children}</div>
    </div>
  </div>
);

export const ToastStack: React.FC<{
  toasts: ToastNotice[];
  onDismiss: (id: number) => void;
}> = ({ toasts, onDismiss }) => {
  if (!toasts.length) return null;
  return (
    <div className="fixed bottom-4 right-4 left-4 sm:left-auto sm:w-96 z-[60] flex flex-col gap-2 pointer-events-none">
      {toasts.map((t) => {
        const toneCls =
          t.tone === 'error'
            ? 'bg-rose-600 text-white border-rose-500'
            : t.tone === 'success'
            ? 'bg-emerald-600 text-white border-emerald-500'
            : 'bg-slate-900 text-white border-slate-700 dark:bg-slate-800';
        const Icon =
          t.tone === 'error'
            ? AlertTriangle
            : t.tone === 'success'
            ? CheckCircle2
            : Info;
        return (
          <div
            key={t.id}
            className={`pointer-events-auto flex items-start gap-2.5 rounded-xl border px-4 py-3 text-sm font-medium shadow-xl ${toneCls}`}
          >
            <Icon className="h-4 w-4 mt-0.5 shrink-0" />
            <span className="flex-1 leading-snug break-words">{t.message}</span>
            <button
              type="button"
              onClick={() => onDismiss(t.id)}
              className="opacity-80 hover:opacity-100 p-0.5"
              aria-label="Dismiss notification"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        );
      })}
    </div>
  );
};

export const NoInternetScreen: React.FC<{
  message: string;
  busy?: boolean;
  onRetry: () => void;
  onSignOut?: () => void;
}> = ({ message, busy = false, onRetry, onSignOut }) => (
  <div className="min-h-screen flex items-center justify-center bg-slate-50 dark:bg-slate-950 p-4">
    <div className="w-full max-w-md rounded-3xl bg-white dark:bg-slate-900 border border-rose-200 dark:border-rose-900/60 p-7 text-center shadow-xl">
      <div className="mx-auto mb-4 h-16 w-16 rounded-2xl bg-rose-100 dark:bg-rose-950/60 text-rose-600 dark:text-rose-400 flex items-center justify-center">
        <WifiOff className="h-8 w-8" />
      </div>
      <h1 className="text-xl font-extrabold text-slate-900 dark:text-white">
        No Internet Connection
      </h1>
      <p className="mt-2 text-sm text-slate-600 dark:text-slate-300 leading-relaxed">
        {message ||
          'Live server connection is required. Local cached data is disabled to keep attendance and roles accurate.'}
      </p>
      <div className="mt-6 flex flex-col gap-2.5">
        <button
          type="button"
          onClick={onRetry}
          disabled={busy}
          className="tap-target w-full inline-flex items-center justify-center gap-2 rounded-xl bg-brand-600 hover:bg-brand-700 disabled:opacity-60 text-white font-semibold px-4 py-3 transition"
        >
          <RefreshCw className={`h-4 w-4 ${busy ? 'animate-spin' : ''}`} />
          {busy ? 'Checking Server...' : 'Retry Connection'}
        </button>
        {onSignOut && (
          <button
            type="button"
            onClick={onSignOut}
            className="tap-target w-full rounded-xl border border-slate-200 dark:border-slate-700 text-slate-700 dark:text-slate-200 font-semibold px-4 py-2.5 hover:bg-slate-50 dark:hover:bg-slate-800 transition"
          >
            Sign Out
          </button>
        )}
      </div>
      <p className="mt-4 text-[11px] text-slate-400">
        Project: hazari-app-cd06a • Server-Only Firestore Reads
      </p>
    </div>
  </div>
);

export const ConfigMissingScreen: React.FC = () => (
  <div className="min-h-screen flex items-center justify-center bg-slate-50 dark:bg-slate-950 p-4">
    <div className="w-full max-w-lg rounded-3xl bg-white dark:bg-slate-900 border border-amber-200 dark:border-amber-900/60 p-7 shadow-xl">
      <div className="flex items-center gap-3 mb-4">
        <BrandLogo size="md" />
        <div>
          <h1 className="text-lg font-extrabold text-slate-900 dark:text-white">
            Firebase Web Key Required
          </h1>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            hazari-app-cd06a • Hazari-app-web
          </p>
        </div>
      </div>
      <p className="text-sm text-slate-600 dark:text-slate-300 leading-relaxed">
        Add your Firebase Web API key to <code className="font-mono text-xs bg-slate-100 dark:bg-slate-800 px-1.5 py-0.5 rounded">Hazari-app-web/.env</code> before building and deploying:
      </p>
      <pre className="mt-3 rounded-xl bg-slate-950 text-emerald-300 text-xs p-4 overflow-x-auto font-mono">
{`VITE_FIREBASE_API_KEY=your_web_api_key_here
VITE_GOOGLE_WEB_CLIENT_ID=824496595711-h5kqvej70r8cvfem77bdpq7t6o1l7l47.apps.googleusercontent.com`}
      </pre>
      <p className="mt-4 text-xs text-slate-500 dark:text-slate-400">
        Find the Web API key in Firebase Console &rarr; Project Settings &rarr; General &rarr; Your apps.
        Then run <code className="font-mono">npm run build</code> and <code className="font-mono">firebase deploy --only hosting</code>.
      </p>
    </div>
  </div>
);
