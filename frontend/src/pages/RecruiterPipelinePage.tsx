import React, { useEffect, useState } from 'react';
import { Award, CalendarClock, Eye, Layers, Sparkles, Users, X } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { api, formatDateTime } from '../lib/api';
import type {
  ApplicationStatus,
  InterviewMode,
  InterviewRoundType,
  JobApplication,
  JobPosting,
  ResumeRecord,
} from '../types/api';
import { StatusBadge } from '../components/StatusBadge';
import { MatchScoreRing } from '../components/MatchScoreRing';
import { ResumeInspectorModal } from '../components/ResumeInspectorModal';
import { ScheduleInterviewModal } from '../components/ScheduleInterviewModal';
import { ExtendOfferModal } from '../components/ExtendOfferModal';

const STAGES: ApplicationStatus[] = [
  'APPLIED',
  'SCREENING',
  'SHORTLISTED',
  'INTERVIEWING',
  'OFFERED',
  'HIRED',
  'REJECTED',
];

export function RecruiterPipelinePage() {
  const { user } = useAuth();
  const [jobs, setJobs] = useState<JobPosting[]>([]);
  const [selectedJobId, setSelectedJobId] = useState<string>('ALL');
  const [stageFilter, setStageFilter] = useState<string>('ALL');
  const [applications, setApplications] = useState<JobApplication[]>([]);
  const [loading, setLoading] = useState(true);
  const [msg, setMsg] = useState<string | null>(null);

  const [inspectResume, setInspectResume] = useState<ResumeRecord | null>(null);
  const [scheduleApp, setScheduleApp] = useState<JobApplication | null>(null);
  const [offerApp, setOfferApp] = useState<JobApplication | null>(null);
  const [showBatchModal, setShowBatchModal] = useState(false);

  const loadData = async () => {
    setLoading(true);
    try {
      const [jobList, appList] = await Promise.all([
        api.jobs.list({ mine: user?.role === 'RECRUITER' }),
        api.applications.getRecruiterAll(),
      ]);
      setJobs(jobList);
      setApplications(appList);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [user?.role]);

  const filtered = applications
    .filter((a) => selectedJobId === 'ALL' || a.jobId === Number(selectedJobId))
    .filter((a) => stageFilter === 'ALL' || a.status === stageFilter)
    .sort((a, b) => b.matchScore - a.matchScore);

  const handleStageChange = async (appId: number, status: ApplicationStatus) => {
    await api.applications.updateStatus(appId, status);
    setMsg(`Application stage updated to ${status}.`);
    await loadData();
  };

  const handleInspectResume = async (resumeId: number | null) => {
    if (!resumeId) return;
    const record = await api.resumes.getById(resumeId);
    setInspectResume(record);
  };

  const shortlistedForSelectedJob =
    selectedJobId !== 'ALL'
      ? applications.filter((a) => a.jobId === Number(selectedJobId) && a.status === 'SHORTLISTED')
      : [];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="font-display text-2xl font-bold text-slate-900">Recruiter Talent Pipeline</h1>
          <p className="text-sm text-slate-500 mt-0.5">
            Inspect parsed resumes, rank candidates by skill match, and launch conflict-free interview rounds.
          </p>
        </div>

        {selectedJobId !== 'ALL' && shortlistedForSelectedJob.length > 0 && (
          <button
            type="button"
            onClick={() => setShowBatchModal(true)}
            className="inline-flex items-center gap-2 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 cursor-pointer"
          >
            <Layers className="h-4 w-4" />
            Batch Schedule ({shortlistedForSelectedJob.length} Shortlisted)
          </button>
        )}
      </div>

      {msg && (
        <div className="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm font-medium text-emerald-800 flex items-center justify-between">
          <span>{msg}</span>
          <button type="button" onClick={() => setMsg(null)} className="text-xs font-bold underline cursor-pointer">
            Dismiss
          </button>
        </div>
      )}

      <div className="bg-white rounded-2xl border border-slate-200 p-4 flex flex-wrap items-center justify-between gap-4">
        <div className="flex flex-wrap items-center gap-3">
          <select
            value={selectedJobId}
            onChange={(e) => setSelectedJobId(e.target.value)}
            className="rounded-lg border border-slate-300 px-3 py-2 text-sm font-medium"
          >
            <option value="ALL">All Job Drives ({applications.length})</option>
            {jobs.map((j) => (
              <option key={j.id} value={j.id}>
                {j.companyName} — {j.title}
              </option>
            ))}
          </select>

          <div className="flex flex-wrap gap-1.5">
            <button
              type="button"
              onClick={() => setStageFilter('ALL')}
              className={`rounded-lg px-2.5 py-1.5 text-xs font-semibold cursor-pointer ${
                stageFilter === 'ALL' ? 'bg-slate-900 text-white' : 'bg-slate-100 text-slate-700'
              }`}
            >
              All ({applications.filter((a) => selectedJobId === 'ALL' || a.jobId === Number(selectedJobId)).length})
            </button>
            {STAGES.map((st) => {
              const count = applications.filter(
                (a) =>
                  (selectedJobId === 'ALL' || a.jobId === Number(selectedJobId)) && a.status === st
              ).length;
              return (
                <button
                  key={st}
                  type="button"
                  onClick={() => setStageFilter(st)}
                  className={`rounded-lg px-2.5 py-1.5 text-xs font-semibold cursor-pointer ${
                    stageFilter === st ? 'bg-indigo-600 text-white' : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                  }`}
                >
                  {st} ({count})
                </button>
              );
            })}
          </div>
        </div>
      </div>

      {loading ? (
        <div className="text-sm text-slate-500">Loading candidate pipeline...</div>
      ) : filtered.length === 0 ? (
        <div className="bg-white rounded-2xl border border-slate-200 p-10 text-center text-slate-500">
          <Users className="h-8 w-8 mx-auto text-slate-300 mb-2" />
          No candidates match the selected drive and stage filters.
        </div>
      ) : (
        <div className="space-y-3">
          {filtered.map((app) => (
            <div
              key={app.id}
              className="bg-white rounded-2xl border border-slate-200 p-5 flex flex-wrap items-center justify-between gap-4 hover:border-slate-300 transition-colors"
            >
              <div className="flex items-start gap-4 min-w-[280px] flex-1">
                <MatchScoreRing score={app.matchScore} size={56} />
                <div className="space-y-1.5">
                  <div className="flex flex-wrap items-center gap-2.5">
                    <span className="font-display font-bold text-base text-slate-900">{app.candidateName}</span>
                    <StatusBadge value={app.status} />
                  </div>
                  <div className="text-xs text-slate-500">
                    {app.candidateEmail} · {app.candidateDepartment || 'Engineering'} · CGPA{' '}
                    <span className="font-mono font-semibold text-slate-800">{app.candidateCgpa ?? '—'}</span> ·{' '}
                    {app.candidateExperienceYears} yrs exp
                  </div>
                  <div className="text-xs font-medium text-indigo-700">
                    Drive: {app.jobTitle} ({app.companyName}) · Applied {formatDateTime(app.appliedAt)}
                  </div>
                  <div className="flex flex-wrap gap-1.5 pt-1">
                    {app.matchedSkills.map((s) => (
                      <span key={s} className="rounded bg-emerald-50 border border-emerald-200 px-2 py-0.5 text-[11px] font-semibold text-emerald-700">
                        ✓ {s}
                      </span>
                    ))}
                    {app.missingSkills.map((s) => (
                      <span key={s} className="rounded bg-rose-50 border border-rose-200 px-2 py-0.5 text-[11px] font-semibold text-rose-700">
                        Missing: {s}
                      </span>
                    ))}
                  </div>
                </div>
              </div>

              <div className="flex flex-wrap items-center gap-2">
                <select
                  value={app.status}
                  onChange={(e) => handleStageChange(app.id, e.target.value as ApplicationStatus)}
                  className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs font-semibold bg-white"
                >
                  {STAGES.map((st) => (
                    <option key={st} value={st}>
                      {st}
                    </option>
                  ))}
                </select>

                {app.resumeId && (
                  <button
                    type="button"
                    onClick={() => handleInspectResume(app.resumeId)}
                    className="inline-flex items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50 cursor-pointer"
                  >
                    <Eye className="h-3.5 w-3.5" />
                    Parsed Resume
                  </button>
                )}

                {app.status !== 'REJECTED' && app.status !== 'HIRED' && (
                  <button
                    type="button"
                    onClick={() => setScheduleApp(app)}
                    className="inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-indigo-700 cursor-pointer"
                  >
                    <CalendarClock className="h-3.5 w-3.5" />
                    Schedule
                  </button>
                )}

                {(app.status === 'INTERVIEWING' || app.status === 'SHORTLISTED' || app.status === 'OFFERED') && (
                  <button
                    type="button"
                    onClick={() => setOfferApp(app)}
                    className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700 cursor-pointer"
                  >
                    <Award className="h-3.5 w-3.5" />
                    Offer
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {inspectResume && <ResumeInspectorModal resume={inspectResume} onClose={() => setInspectResume(null)} />}

      {scheduleApp && (
        <ScheduleInterviewModal
          application={scheduleApp}
          onClose={() => setScheduleApp(null)}
          onSuccess={() => {
            setScheduleApp(null);
            setMsg('Interview round scheduled successfully.');
            loadData();
          }}
        />
      )}

      {offerApp && (
        <ExtendOfferModal
          application={offerApp}
          onClose={() => setOfferApp(null)}
          onSuccess={() => {
            setOfferApp(null);
            setMsg('Placement offer extended to candidate.');
            loadData();
          }}
        />
      )}

      {showBatchModal && selectedJobId !== 'ALL' && (
        <BatchScheduleModal
          jobId={Number(selectedJobId)}
          applications={shortlistedForSelectedJob}
          onClose={() => setShowBatchModal(false)}
          onSuccess={(count) => {
            setShowBatchModal(false);
            setMsg(`Scheduled ${count} sequential interviews cleanly with conflict detection.`);
            loadData();
          }}
        />
      )}
    </div>
  );
}

function BatchScheduleModal({
  jobId,
  applications,
  onClose,
  onSuccess,
}: {
  jobId: number;
  applications: JobApplication[];
  onClose: () => void;
  onSuccess: (count: number) => void;
}) {
  const tomorrow = new Date(Date.now() + 48 * 60 * 60 * 1000);
  tomorrow.setHours(9, 30, 0, 0);
  const pad = (n: number) => String(n).padStart(2, '0');
  const defaultLocal = `${tomorrow.getFullYear()}-${pad(tomorrow.getMonth() + 1)}-${pad(
    tomorrow.getDate()
  )}T${pad(tomorrow.getHours())}:${pad(tomorrow.getMinutes())}`;

  const [roundType, setRoundType] = useState<InterviewRoundType>('TECHNICAL');
  const [interviewerName, setInterviewerName] = useState('Tech Panel Lead');
  const [interviewerEmail, setInterviewerEmail] = useState('panel-lead@acmetech.io');
  const [windowStart, setWindowStart] = useState(defaultLocal);
  const [durationMinutes, setDurationMinutes] = useState(45);
  const [bufferMinutes, setBufferMinutes] = useState(15);
  const [mode, setMode] = useState<InterviewMode>('VIRTUAL');
  const [venue, setVenue] = useState('https://meet.placegrid.io/batch-drive');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      const res = await api.interviews.batchSchedule({
        jobId,
        applicationIds: applications.map((a) => a.id),
        roundType,
        interviewerName,
        interviewerEmail,
        windowStart: new Date(windowStart).toISOString(),
        durationMinutes,
        bufferMinutes,
        mode,
        meetingLinkOrVenue: venue,
      });
      onSuccess(res.length);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Batch scheduling encountered a conflict');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-xs flex items-center justify-center p-4">
      <div className="bg-white rounded-2xl shadow-2xl border border-slate-200 max-w-lg w-full overflow-hidden">
        <div className="px-6 py-4 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <div className="flex items-center gap-2">
            <Sparkles className="h-5 w-5 text-indigo-600" />
            <div>
              <h3 className="font-display font-bold text-slate-900 text-base">
                Batch Schedule Shortlisted Candidates ({applications.length})
              </h3>
              <p className="text-xs text-slate-500">Automatically generates sequential conflict-free slots</p>
            </div>
          </div>
          <button type="button" onClick={onClose} className="p-1.5 text-slate-400 hover:text-slate-600 cursor-pointer">
            <X className="h-5 w-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          <div className="rounded-xl bg-slate-50 p-3 text-xs text-slate-700">
            Candidates queued: {applications.map((a) => a.candidateName).join(', ')}
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Round Type</label>
              <select value={roundType} onChange={(e) => setRoundType(e.target.value as InterviewRoundType)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
                <option value="TECHNICAL">Technical</option>
                <option value="ONLINE_ASSESSMENT">Online Assessment</option>
                <option value="SYSTEM_DESIGN">System Design</option>
                <option value="HR">HR</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">First Slot Start</label>
              <input type="datetime-local" value={windowStart} onChange={(e) => setWindowStart(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Interviewer Name</label>
              <input required value={interviewerName} onChange={(e) => setInterviewerName(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Interviewer Email</label>
              <input required type="email" value={interviewerEmail} onChange={(e) => setInterviewerEmail(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
          </div>
          <div className="grid grid-cols-3 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Duration (m)</label>
              <input type="number" min={15} max={180} value={durationMinutes} onChange={(e) => setDurationMinutes(Number(e.target.value))} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-mono" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Buffer (m)</label>
              <input type="number" min={0} max={60} value={bufferMinutes} onChange={(e) => setBufferMinutes(Number(e.target.value))} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-mono" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Mode</label>
              <select value={mode} onChange={(e) => setMode(e.target.value as InterviewMode)} className="w-full rounded-lg border border-slate-300 px-2.5 py-2 text-sm">
                <option value="VIRTUAL">Virtual</option>
                <option value="ONSITE">Onsite</option>
              </select>
            </div>
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Meeting Link / Venue</label>
            <input required value={venue} onChange={(e) => setVenue(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          </div>

          {error && <div className="text-xs font-semibold text-rose-600">{error}</div>}

          <div className="flex justify-end gap-3 pt-2 border-t border-slate-200">
            <button type="button" onClick={onClose} className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 cursor-pointer">
              Cancel
            </button>
            <button type="submit" disabled={submitting} className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60 cursor-pointer">
              {submitting ? 'Scheduling Batch...' : 'Schedule All Sequentially'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
