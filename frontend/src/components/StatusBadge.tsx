const STYLE_MAP: Record<string, string> = {
  OPEN: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  PAUSED: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  CLOSED: 'bg-slate-100 text-slate-600 ring-slate-500/20',

  PARSED: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  PENDING: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  FAILED: 'bg-rose-50 text-rose-700 ring-rose-600/20',

  AVAILABLE: 'bg-sky-50 text-sky-700 ring-sky-600/20',
  PLACED: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',

  APPLIED: 'bg-slate-100 text-slate-700 ring-slate-500/20',
  SCREENING: 'bg-indigo-50 text-indigo-700 ring-indigo-600/20',
  SHORTLISTED: 'bg-violet-50 text-violet-700 ring-violet-600/20',
  INTERVIEWING: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  OFFERED: 'bg-teal-50 text-teal-700 ring-teal-600/20',
  HIRED: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  REJECTED: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  WITHDRAWN: 'bg-slate-100 text-slate-500 ring-slate-400/20',

  SCHEDULED: 'bg-indigo-50 text-indigo-700 ring-indigo-600/20',
  CONFIRMED: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  RESCHEDULED: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  COMPLETED: 'bg-slate-100 text-slate-700 ring-slate-500/20',
  CANCELLED: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  NO_SHOW: 'bg-rose-50 text-rose-700 ring-rose-600/20',

  EXTENDED: 'bg-indigo-50 text-indigo-700 ring-indigo-600/20',
  ACCEPTED: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  DECLINED: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  REVOKED: 'bg-slate-100 text-slate-600 ring-slate-500/20',

  STRONG_HIRE: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  HIRE: 'bg-teal-50 text-teal-700 ring-teal-600/20',
  HOLD: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  NO_HIRE: 'bg-rose-50 text-rose-700 ring-rose-600/20',
};

export function StatusBadge({ value }: { value: string }) {
  const cls = STYLE_MAP[value] ?? 'bg-slate-100 text-slate-700 ring-slate-500/20';
  return (
    <span
      className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1 ring-inset ${cls}`}
    >
      {value.replace(/_/g, ' ')}
    </span>
  );
}
