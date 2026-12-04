import { useEffect, useState } from 'react';
import { Award, BarChart3, CalendarClock, FileCheck2, ShieldAlert, TrendingUp, Users } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { api, formatDateTime } from '../lib/api';
import type { AnalyticsOverview, AuditLogEntry } from '../types/api';

export function AnalyticsDashboard() {
  const { user } = useAuth();
  const [overview, setOverview] = useState<AnalyticsOverview | null>(null);
  const [auditLogs, setAuditLogs] = useState<AuditLogEntry[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const load = async () => {
      setLoading(true);
      try {
        const ov = await api.analytics.overview();
        setOverview(ov);
        if (user?.role === 'PLACEMENT_ADMIN') {
          const logs = await api.analytics.auditLogs();
          setAuditLogs(logs);
        }
      } finally {
        setLoading(false);
      }
    };
    load();
  }, [user?.role]);

  if (loading || !overview) {
    return <div className="p-8 text-sm text-slate-500">Computing placement analytics...</div>;
  }

  const maxStatusCount = Math.max(1, ...Object.values(overview.applicationsByStatus));

  return (
    <div className="space-y-6">
      <div>
        <h1 className="font-display text-2xl font-bold text-slate-900">Placement Analytics Command Center</h1>
        <p className="text-sm text-slate-500 mt-0.5">
          Real-time conversion funnel, automated resume parsing telemetry, department outcomes, and skill supply vs demand.
        </p>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-white rounded-xl border border-slate-200 p-4">
          <div className="flex items-center justify-between text-xs font-semibold text-slate-500">
            <span>PLACEMENT RATE</span>
            <TrendingUp className="h-4 w-4 text-emerald-500" />
          </div>
          <div className="mt-2 font-mono text-2xl font-bold text-slate-900">
            {overview.placementRatePercent}%
          </div>
          <div className="text-xs text-slate-500 mt-1">
            {overview.placedCandidates} of {overview.totalCandidates} candidates placed
          </div>
        </div>

        <div className="bg-white rounded-xl border border-slate-200 p-4">
          <div className="flex items-center justify-between text-xs font-semibold text-slate-500">
            <span>PARSED RESUMES</span>
            <FileCheck2 className="h-4 w-4 text-indigo-500" />
          </div>
          <div className="mt-2 font-mono text-2xl font-bold text-slate-900">{overview.totalResumesParsed}</div>
          <div className="text-xs text-slate-500 mt-1">
            Avg confidence: <span className="font-mono font-semibold">{overview.averageParseConfidence}%</span>
          </div>
        </div>

        <div className="bg-white rounded-xl border border-slate-200 p-4">
          <div className="flex items-center justify-between text-xs font-semibold text-slate-500">
            <span>INTERVIEW THROUGHPUT</span>
            <CalendarClock className="h-4 w-4 text-amber-500" />
          </div>
          <div className="mt-2 font-mono text-2xl font-bold text-slate-900">{overview.activeInterviews}</div>
          <div className="text-xs text-slate-500 mt-1">
            active · {overview.completedInterviews} completed
          </div>
        </div>

        <div className="bg-white rounded-xl border border-slate-200 p-4">
          <div className="flex items-center justify-between text-xs font-semibold text-slate-500">
            <span>COMPENSATION (CTC)</span>
            <Award className="h-4 w-4 text-emerald-600" />
          </div>
          <div className="mt-2 font-mono text-2xl font-bold text-slate-900">
            {overview.averageOfferedCtcLpa} <span className="text-sm font-normal">LPA avg</span>
          </div>
          <div className="text-xs text-slate-500 mt-1">
            Peak: {overview.highestOfferedCtcLpa} LPA · {overview.offersAccepted}/{overview.offersExtended} accepted
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <div className="lg:col-span-6 bg-white rounded-2xl border border-slate-200 p-5 space-y-4">
          <div className="flex items-center gap-2">
            <BarChart3 className="h-4 w-4 text-indigo-600" />
            <h2 className="font-display font-bold text-base text-slate-900">Application Funnel Breakdown</h2>
          </div>
          <div className="space-y-3">
            {Object.entries(overview.applicationsByStatus).map(([stage, count]) => (
              <div key={stage} className="space-y-1">
                <div className="flex justify-between text-xs font-semibold text-slate-700">
                  <span>{stage}</span>
                  <span className="font-mono">{count}</span>
                </div>
                <div className="h-2.5 rounded-full bg-slate-100 overflow-hidden">
                  <div
                    className="h-full rounded-full bg-indigo-600"
                    style={{ width: `${(count / maxStatusCount) * 100}%` }}
                  />
                </div>
              </div>
            ))}
          </div>
        </div>

        <div className="lg:col-span-6 bg-white rounded-2xl border border-slate-200 p-5 space-y-4">
          <div className="flex items-center gap-2">
            <Users className="h-4 w-4 text-emerald-600" />
            <h2 className="font-display font-bold text-base text-slate-900">
              Department Outcomes &amp; Top Skill Demand
            </h2>
          </div>

          <div className="space-y-2.5">
            {overview.departmentStats.map((d) => (
              <div key={d.department} className="rounded-xl border border-slate-200 px-3.5 py-2.5 flex items-center justify-between text-xs">
                <span className="font-semibold text-slate-800">{d.department}</span>
                <span className="font-mono text-slate-600">
                  {d.placedCandidates} placed / {d.totalCandidates} total
                </span>
              </div>
            ))}
          </div>

          <div className="pt-2">
            <div className="text-xs font-bold uppercase tracking-wider text-slate-400 mb-2">
              Skill Supply (Resumes) vs Demand (Open Drives)
            </div>
            <div className="flex flex-wrap gap-2">
              {overview.topSkills.map((sk) => (
                <div
                  key={sk.skill}
                  className="rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1.5 text-xs"
                >
                  <span className="font-semibold text-slate-800">{sk.skill}</span>
                  <span className="ml-1.5 font-mono text-[11px] text-indigo-600">
                    {sk.candidateCount}C / {sk.jobDemandCount}J
                  </span>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>

      {user?.role === 'PLACEMENT_ADMIN' && (
        <div className="bg-white rounded-2xl border border-slate-200 p-5 space-y-4">
          <div className="flex items-center gap-2">
            <ShieldAlert className="h-4 w-4 text-amber-600" />
            <h2 className="font-display font-bold text-base text-slate-900">Enterprise Audit Trail</h2>
          </div>
          {auditLogs.length === 0 ? (
            <p className="text-xs text-slate-500">No runtime audit events logged yet.</p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead>
                  <tr className="border-b border-slate-200 text-slate-500 uppercase">
                    <th className="py-2 pr-3">Time</th>
                    <th className="py-2 pr-3">Actor</th>
                    <th className="py-2 pr-3">Action</th>
                    <th className="py-2 pr-3">Entity</th>
                    <th className="py-2">Metadata</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {auditLogs.slice(0, 15).map((log) => (
                    <tr key={log.id}>
                      <td className="py-2 pr-3 font-mono text-slate-500 whitespace-nowrap">
                        {formatDateTime(log.createdAt)}
                      </td>
                      <td className="py-2 pr-3 font-medium text-slate-800">{log.actorEmail}</td>
                      <td className="py-2 pr-3 font-mono font-semibold text-indigo-700">{log.action}</td>
                      <td className="py-2 pr-3 text-slate-600">
                        {log.entityType} #{log.entityId ?? '—'}
                      </td>
                      <td className="py-2 font-mono text-[11px] text-slate-500 truncate max-w-xs">
                        {log.detailsJson || '—'}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
