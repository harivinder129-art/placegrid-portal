import React, { useEffect, useState } from 'react';
import { Briefcase, Building2, CheckCircle2, MapPin, Plus, Search, Sparkles, X, XCircle } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { api } from '../lib/api';
import type { JobPosting, JobStatus, JobType, MatchPreview, WorkMode } from '../types/api';
import { StatusBadge } from '../components/StatusBadge';
import { MatchScoreRing } from '../components/MatchScoreRing';

export function JobDrivesPage() {
  const { user } = useAuth();
  const [jobs, setJobs] = useState<JobPosting[]>([]);
  const [search, setSearch] = useState('');
  const [jobTypeFilter, setJobTypeFilter] = useState('');
  const [matchMap, setMatchMap] = useState<Record<number, MatchPreview>>({});
  const [appliedJobIds, setAppliedJobIds] = useState<Set<number>>(new Set());
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);
  const [showCreateModal, setShowCreateModal] = useState(false);

  const loadJobs = async () => {
    setLoading(true);
    try {
      const list = await api.jobs.list({
        search: search || undefined,
        jobType: (jobTypeFilter as JobType) || undefined,
        mine: user?.role === 'RECRUITER',
      });
      setJobs(list);

      if (user?.role === 'CANDIDATE') {
        const myApps = await api.applications.getMine();
        setAppliedJobIds(new Set(myApps.map((a) => a.jobId)));
        const previews = await Promise.all(
          list.map((j) =>
            api.jobs
              .previewMatch(j.id)
              .then((m) => [j.id, m] as const)
              .catch(() => null)
          )
        );
        const nextMap: Record<number, MatchPreview> = {};
        for (const entry of previews) {
          if (entry) nextMap[entry[0]] = entry[1];
        }
        setMatchMap(nextMap);
      }
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadJobs();
  }, [user?.role]);

  const handleApply = async (jobId: number) => {
    setMessage(null);
    try {
      const app = await api.applications.apply(jobId);
      setMessage({
        type: 'ok',
        text: `Application submitted to ${app.companyName} (${app.matchScore}% resume match)!`,
      });
      await loadJobs();
    } catch (err) {
      setMessage({
        type: 'err',
        text: err instanceof Error ? err.message : 'Unable to submit application',
      });
    }
  };

  const handleStatusToggle = async (job: JobPosting, next: JobStatus) => {
    await api.jobs.updateStatus(job.id, next);
    await loadJobs();
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="font-display text-2xl font-bold text-slate-900">
            {user?.role === 'CANDIDATE' ? 'Campus & Enterprise Job Drives' : 'Placement Drives & Requisitions'}
          </h1>
          <p className="text-sm text-slate-500 mt-0.5">
            {user?.role === 'CANDIDATE'
              ? 'Live automated match scores compare your parsed resume against each role.'
              : 'Create, configure eligibility criteria, and manage hiring drives.'}
          </p>
        </div>
        {(user?.role === 'RECRUITER' || user?.role === 'PLACEMENT_ADMIN') && (
          <button
            type="button"
            onClick={() => setShowCreateModal(true)}
            className="inline-flex items-center gap-2 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 cursor-pointer"
          >
            <Plus className="h-4 w-4" />
            Post New Job Drive
          </button>
        )}
      </div>

      {message && (
        <div
          className={`rounded-xl border px-4 py-3 text-sm font-medium ${
            message.type === 'ok'
              ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
              : 'border-rose-200 bg-rose-50 text-rose-800'
          }`}
        >
          {message.text}
        </div>
      )}

      <div className="bg-white rounded-2xl border border-slate-200 p-4 flex flex-wrap items-center gap-3">
        <div className="flex-1 min-w-[220px] relative">
          <Search className="h-4 w-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search by title, company, location, or skill..."
            className="w-full rounded-lg border border-slate-300 pl-9 pr-3 py-2 text-sm"
          />
        </div>
        <select
          value={jobTypeFilter}
          onChange={(e) => setJobTypeFilter(e.target.value)}
          className="rounded-lg border border-slate-300 px-3 py-2 text-sm"
        >
          <option value="">All Job Types</option>
          <option value="FULL_TIME">Full Time</option>
          <option value="INTERNSHIP">Internship</option>
          <option value="PPO">PPO</option>
        </select>
        <button
          type="button"
          onClick={loadJobs}
          className="rounded-lg bg-slate-900 px-4 py-2 text-sm font-semibold text-white hover:bg-slate-800 cursor-pointer"
        >
          Filter
        </button>
      </div>

      {loading ? (
        <div className="text-sm text-slate-500 py-8">Loading job drives...</div>
      ) : jobs.length === 0 ? (
        <div className="bg-white rounded-2xl border border-slate-200 p-10 text-center text-sm text-slate-500">
          No matching job drives found.
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
          {jobs.map((job) => {
            const match = matchMap[job.id];
            const alreadyApplied = appliedJobIds.has(job.id);
            return (
              <div
                key={job.id}
                className="bg-white rounded-2xl border border-slate-200 p-5 flex flex-col justify-between gap-4 hover:border-slate-300 transition-colors"
              >
                <div className="space-y-3">
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <div className="flex flex-wrap items-center gap-2">
                        <h3 className="font-display font-bold text-lg text-slate-900">{job.title}</h3>
                        <StatusBadge value={job.status} />
                      </div>
                      <div className="flex flex-wrap items-center gap-3 text-xs text-slate-500 mt-1">
                        <span className="inline-flex items-center gap-1 font-semibold text-slate-700">
                          <Building2 className="h-3.5 w-3.5" /> {job.companyName}
                        </span>
                        <span className="inline-flex items-center gap-1">
                          <MapPin className="h-3.5 w-3.5" /> {job.location} ({job.workMode})
                        </span>
                        <span className="inline-flex items-center gap-1">
                          <Briefcase className="h-3.5 w-3.5" /> {job.jobType.replace(/_/g, ' ')}
                        </span>
                      </div>
                    </div>
                    {match && <MatchScoreRing score={match.matchScore} size={52} />}
                  </div>

                  <p className="text-xs text-slate-600 leading-relaxed">{job.description}</p>

                  <div className="grid grid-cols-3 gap-2 rounded-xl bg-slate-50 p-3 text-xs">
                    <div>
                      <span className="text-slate-400 block">CTC Band</span>
                      <span className="font-mono font-bold text-slate-800">
                        {job.ctcMinLpa ?? '—'}–{job.ctcMaxLpa ?? '—'} LPA
                      </span>
                    </div>
                    <div>
                      <span className="text-slate-400 block">Min CGPA</span>
                      <span className="font-mono font-bold text-slate-800">{job.minCgpa}</span>
                    </div>
                    <div>
                      <span className="text-slate-400 block">Applicants</span>
                      <span className="font-mono font-bold text-slate-800">{job.applicantCount}</span>
                    </div>
                  </div>

                  <div>
                    <div className="text-[11px] font-bold uppercase tracking-wider text-slate-400 mb-1.5">
                      Required Skills
                    </div>
                    <div className="flex flex-wrap gap-1.5">
                      {job.requiredSkills.map((skill) => {
                        const matched = match?.matchedSkills.includes(skill);
                        return (
                          <span
                            key={skill}
                            className={`rounded-md px-2 py-0.5 text-xs font-semibold ${
                              matched
                                ? 'bg-emerald-50 text-emerald-700 border border-emerald-200'
                                : 'bg-slate-100 text-slate-700'
                            }`}
                          >
                            {matched ? '✓ ' : ''}
                            {skill}
                          </span>
                        );
                      })}
                    </div>
                  </div>

                  {match && (
                    <div
                      className={`rounded-xl px-3 py-2 text-xs flex items-start gap-2 ${
                        match.eligible
                          ? 'bg-emerald-50 text-emerald-800 border border-emerald-200'
                          : 'bg-amber-50 text-amber-800 border border-amber-200'
                      }`}
                    >
                      {match.eligible ? (
                        <CheckCircle2 className="h-4 w-4 text-emerald-600 shrink-0 mt-0.5" />
                      ) : (
                        <XCircle className="h-4 w-4 text-amber-600 shrink-0 mt-0.5" />
                      )}
                      <div>
                        <span className="font-semibold">{match.eligibilityNotes}</span>
                        {match.missingRequiredSkills.length > 0 && (
                          <div className="text-[11px] mt-0.5">
                            Skill gaps: {match.missingRequiredSkills.join(', ')}
                          </div>
                        )}
                      </div>
                    </div>
                  )}
                </div>

                <div className="flex items-center justify-between pt-3 border-t border-slate-100">
                  <div className="text-[11px] text-slate-500">
                    Depts: {job.eligibleDepartments.length ? job.eligibleDepartments.join(', ') : 'All'}
                  </div>

                  {user?.role === 'CANDIDATE' ? (
                    alreadyApplied ? (
                      <span className="inline-flex items-center gap-1 rounded-lg bg-slate-100 px-3 py-1.5 text-xs font-bold text-slate-600">
                        <CheckCircle2 className="h-3.5 w-3.5 text-emerald-600" /> Applied
                      </span>
                    ) : (
                      <button
                        type="button"
                        disabled={job.status !== 'OPEN' || (match ? !match.eligible : false)}
                        onClick={() => handleApply(job.id)}
                        className="inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 px-4 py-1.5 text-xs font-semibold text-white hover:bg-indigo-700 disabled:opacity-50 cursor-pointer"
                      >
                        <Sparkles className="h-3.5 w-3.5" />
                        Apply with Active Resume
                      </button>
                    )
                  ) : (
                    <div className="flex items-center gap-2">
                      {job.status === 'OPEN' ? (
                        <button
                          type="button"
                          onClick={() => handleStatusToggle(job, 'PAUSED')}
                          className="rounded-lg border border-amber-300 px-3 py-1 text-xs font-semibold text-amber-700 hover:bg-amber-50 cursor-pointer"
                        >
                          Pause
                        </button>
                      ) : (
                        <button
                          type="button"
                          onClick={() => handleStatusToggle(job, 'OPEN')}
                          className="rounded-lg border border-emerald-300 px-3 py-1 text-xs font-semibold text-emerald-700 hover:bg-emerald-50 cursor-pointer"
                        >
                          Reopen
                        </button>
                      )}
                    </div>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {showCreateModal && (
        <CreateJobModal
          onClose={() => setShowCreateModal(false)}
          onCreated={() => {
            setShowCreateModal(false);
            loadJobs();
          }}
        />
      )}
    </div>
  );
}

function CreateJobModal({ onClose, onCreated }: { onClose: () => void; onCreated: () => void }) {
  const [title, setTitle] = useState('');
  const [jobType, setJobType] = useState<JobType>('FULL_TIME');
  const [workMode, setWorkMode] = useState<WorkMode>('HYBRID');
  const [location, setLocation] = useState('Bengaluru');
  const [ctcMin, setCtcMin] = useState('14');
  const [ctcMax, setCtcMax] = useState('20');
  const [minCgpa, setMinCgpa] = useState('7.0');
  const [minExp, setMinExp] = useState('0');
  const [depts, setDepts] = useState('Computer Science, Information Technology');
  const [reqSkills, setReqSkills] = useState('Java, Spring Boot, React, MySQL');
  const [prefSkills, setPrefSkills] = useState('Docker, TypeScript');
  const [description, setDescription] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      await api.jobs.create({
        title,
        jobType,
        workMode,
        location,
        ctcMinLpa: Number(ctcMin),
        ctcMaxLpa: Number(ctcMax),
        minCgpa: Number(minCgpa),
        minExperienceYears: Number(minExp),
        eligibleDepartments: depts.split(',').map((s) => s.trim()).filter(Boolean),
        requiredSkills: reqSkills.split(',').map((s) => s.trim()).filter(Boolean),
        preferredSkills: prefSkills.split(',').map((s) => s.trim()).filter(Boolean),
        description,
      });
      onCreated();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to create job drive');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-xs flex items-center justify-center p-4">
      <div className="bg-white rounded-2xl shadow-2xl border border-slate-200 max-w-xl w-full max-h-[90vh] overflow-y-auto">
        <div className="px-6 py-4 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 className="font-display font-bold text-slate-900 text-base">Create New Placement Drive</h3>
          <button type="button" onClick={onClose} className="p-1.5 text-slate-400 hover:text-slate-600 cursor-pointer">
            <X className="h-5 w-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Role Title</label>
            <input
              required
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="e.g., Full-Stack Java Engineer"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="grid grid-cols-3 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Type</label>
              <select value={jobType} onChange={(e) => setJobType(e.target.value as JobType)} className="w-full rounded-lg border border-slate-300 px-2.5 py-2 text-sm">
                <option value="FULL_TIME">Full Time</option>
                <option value="INTERNSHIP">Internship</option>
                <option value="PPO">PPO</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Work Mode</label>
              <select value={workMode} onChange={(e) => setWorkMode(e.target.value as WorkMode)} className="w-full rounded-lg border border-slate-300 px-2.5 py-2 text-sm">
                <option value="HYBRID">Hybrid</option>
                <option value="ONSITE">Onsite</option>
                <option value="REMOTE">Remote</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Location</label>
              <input required value={location} onChange={(e) => setLocation(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
          </div>

          <div className="grid grid-cols-4 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Min CTC (LPA)</label>
              <input type="number" step="0.5" value={ctcMin} onChange={(e) => setCtcMin(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-mono" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Max CTC (LPA)</label>
              <input type="number" step="0.5" value={ctcMax} onChange={(e) => setCtcMax(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-mono" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Min CGPA</label>
              <input type="number" step="0.1" value={minCgpa} onChange={(e) => setMinCgpa(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-mono" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Min Exp (Yrs)</label>
              <input type="number" step="0.5" value={minExp} onChange={(e) => setMinExp(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-mono" />
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Eligible Departments</label>
            <input value={depts} onChange={(e) => setDepts(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Required Skills</label>
              <input value={reqSkills} onChange={(e) => setReqSkills(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Preferred Skills</label>
              <input value={prefSkills} onChange={(e) => setPrefSkills(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Role Description</label>
            <textarea required rows={3} value={description} onChange={(e) => setDescription(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          </div>

          {error && <div className="text-xs font-semibold text-rose-600">{error}</div>}

          <div className="flex justify-end gap-3 pt-2 border-t border-slate-200">
            <button type="button" onClick={onClose} className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 cursor-pointer">
              Cancel
            </button>
            <button type="submit" disabled={submitting} className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60 cursor-pointer">
              {submitting ? 'Publishing...' : 'Publish Job Drive'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
