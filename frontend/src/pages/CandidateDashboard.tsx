import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Award, Briefcase, CalendarClock, CheckCircle2, FileText, GraduationCap, Sparkles } from 'lucide-react';
import { api, formatDateTime } from '../lib/api';
import type {
  CandidateProfile,
  InterviewRecord,
  JobApplication,
  PlacementOffer,
  ResumeRecord,
} from '../types/api';
import { StatusBadge } from '../components/StatusBadge';
import { MatchScoreRing } from '../components/MatchScoreRing';

export function CandidateDashboard() {
  const [profile, setProfile] = useState<CandidateProfile | null>(null);
  const [resumes, setResumes] = useState<ResumeRecord[]>([]);
  const [applications, setApplications] = useState<JobApplication[]>([]);
  const [interviews, setInterviews] = useState<InterviewRecord[]>([]);
  const [offers, setOffers] = useState<PlacementOffer[]>([]);
  const [loading, setLoading] = useState(true);
  const [actionMsg, setActionMsg] = useState<string | null>(null);

  const loadAll = async () => {
    setLoading(true);
    try {
      const [p, r, a, i, o] = await Promise.all([
        api.candidates.getMyProfile(),
        api.resumes.getMyResumes(),
        api.applications.getMine(),
        api.interviews.getMine(),
        api.offers.getMine(),
      ]);
      setProfile(p);
      setResumes(r);
      setApplications(a);
      setInterviews(i);
      setOffers(o);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const handleConfirmInterview = async (interviewId: number) => {
    await api.interviews.confirm(interviewId, 'Attendance confirmed by candidate.');
    setActionMsg('Interview attendance confirmed.');
    await loadAll();
  };

  const handleRespondOffer = async (offerId: number, decision: 'ACCEPT' | 'DECLINE') => {
    await api.offers.respond(offerId, decision);
    setActionMsg(decision === 'ACCEPT' ? 'Offer accepted! Placement status updated.' : 'Offer declined.');
    await loadAll();
  };

  if (loading || !profile) {
    return <div className="p-8 text-sm text-slate-500">Loading candidate workspace...</div>;
  }

  const activeResume = resumes.find((r) => r.isActive) ?? resumes[0];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="font-display text-2xl font-bold text-slate-900">
            Welcome back, {profile.fullName}
          </h1>
          <p className="text-sm text-slate-500 mt-0.5">
            {profile.headline || `${profile.degree || 'Student'} · ${profile.department || 'Engineering'}`}
          </p>
        </div>
        <div className="flex items-center gap-3">
          <StatusBadge value={profile.placementStatus} />
          <Link
            to="/resumes"
            className="inline-flex items-center gap-2 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700"
          >
            <FileText className="h-4 w-4" />
            Upload &amp; Parse Resume
          </Link>
        </div>
      </div>

      {actionMsg && (
        <div className="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm font-medium text-emerald-800 flex items-center justify-between">
          <span>{actionMsg}</span>
          <button type="button" onClick={() => setActionMsg(null)} className="text-xs font-bold underline cursor-pointer">
            Dismiss
          </button>
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-4 gap-4">
        <div className="bg-white rounded-xl border border-slate-200 p-4">
          <div className="flex items-center justify-between text-xs font-semibold text-slate-500">
            <span>ACADEMIC CGPA</span>
            <GraduationCap className="h-4 w-4 text-indigo-500" />
          </div>
          <div className="mt-2 font-mono text-2xl font-bold text-slate-900">{profile.cgpa ?? '—'}</div>
          <div className="text-xs text-slate-500 mt-1">{profile.department || 'Set department'}</div>
        </div>

        <div className="bg-white rounded-xl border border-slate-200 p-4">
          <div className="flex items-center justify-between text-xs font-semibold text-slate-500">
            <span>RESUME PARSE CONFIDENCE</span>
            <Sparkles className="h-4 w-4 text-emerald-500" />
          </div>
          <div className="mt-2 font-mono text-2xl font-bold text-slate-900">
            {activeResume ? `${activeResume.parseConfidence}%` : '—'}
          </div>
          <div className="text-xs text-slate-500 mt-1 truncate">
            {activeResume ? activeResume.originalFilename : 'No resume uploaded'}
          </div>
        </div>

        <div className="bg-white rounded-xl border border-slate-200 p-4">
          <div className="flex items-center justify-between gap-2 text-xs font-semibold text-slate-500">
            <span>APPLICATIONS</span>
            <Briefcase className="h-4 w-4 text-sky-500" />
          </div>
          <div className="mt-2 font-mono text-2xl font-bold text-slate-900">{applications.length}</div>
          <div className="text-xs text-slate-500 mt-1">
            {applications.filter((a) => a.status === 'SHORTLISTED' || a.status === 'INTERVIEWING').length} active in rounds
          </div>
        </div>

        <div className="bg-white rounded-xl border border-slate-200 p-4">
          <div className="flex items-center justify-between text-xs font-semibold text-slate-500">
            <span>SCHEDULED INTERVIEWS</span>
            <CalendarClock className="h-4 w-4 text-amber-500" />
          </div>
          <div className="mt-2 font-mono text-2xl font-bold text-slate-900">
            {interviews.filter((i) => i.status !== 'CANCELLED' && i.status !== 'COMPLETED').length}
          </div>
          <div className="text-xs text-slate-500 mt-1">{offers.length} official offers</div>
        </div>
      </div>

      {offers.some((o) => o.status === 'EXTENDED') && (
        <div className="bg-gradient-to-r from-emerald-600 to-teal-600 rounded-2xl p-5 text-white shadow-sm">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div className="flex items-center gap-3">
              <Award className="h-8 w-8 text-emerald-100" />
              <div>
                <div className="text-xs font-bold uppercase tracking-wider text-emerald-100">
                  Official Placement Offer Received
                </div>
                {offers
                  .filter((o) => o.status === 'EXTENDED')
                  .map((offer) => (
                    <div key={offer.id} className="mt-1">
                      <span className="font-display font-bold text-lg">
                        {offer.companyName} — {offer.roleTitle} ({offer.offeredCtcLpa} LPA)
                      </span>
                      <div className="mt-2 flex gap-2">
                        <button
                          type="button"
                          onClick={() => handleRespondOffer(offer.id, 'ACCEPT')}
                          className="rounded-lg bg-white px-3.5 py-1.5 text-xs font-bold text-emerald-700 hover:bg-emerald-50 cursor-pointer"
                        >
                          Accept Offer
                        </button>
                        <button
                          type="button"
                          onClick={() => handleRespondOffer(offer.id, 'DECLINE')}
                          className="rounded-lg border border-emerald-200 px-3.5 py-1.5 text-xs font-bold text-white hover:bg-emerald-700 cursor-pointer"
                        >
                          Decline
                        </button>
                      </div>
                    </div>
                  ))}
              </div>
            </div>
          </div>
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <div className="lg:col-span-7 bg-white rounded-2xl border border-slate-200 p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="font-display font-bold text-base text-slate-900">Active Job Applications</h2>
            <Link to="/jobs" className="text-xs font-semibold text-indigo-600 hover:underline">
              Explore Job Drives →
            </Link>
          </div>
          {applications.length === 0 ? (
            <div className="rounded-xl bg-slate-50 border border-dashed border-slate-200 p-6 text-center text-sm text-slate-500">
              You have not applied to any drives yet. Browse open drives to view your resume match score!
            </div>
          ) : (
            <div className="space-y-3">
              {applications.map((app) => (
                <div
                  key={app.id}
                  className="rounded-xl border border-slate-200 p-4 flex items-center justify-between gap-4 hover:border-slate-300"
                >
                  <div>
                    <div className="flex items-center gap-2.5">
                      <span className="font-semibold text-sm text-slate-900">{app.jobTitle}</span>
                      <StatusBadge value={app.status} />
                    </div>
                    <div className="text-xs text-slate-500 mt-0.5">
                      {app.companyName} · Applied {formatDateTime(app.appliedAt)}
                    </div>
                    {app.matchedSkills.length > 0 && (
                      <div className="mt-2 flex flex-wrap gap-1.5">
                        {app.matchedSkills.slice(0, 5).map((s) => (
                          <span key={s} className="rounded bg-emerald-50 px-2 py-0.5 text-[11px] font-medium text-emerald-700">
                            ✓ {s}
                          </span>
                        ))}
                      </div>
                    )}
                  </div>
                  <MatchScoreRing score={app.matchScore} />
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="lg:col-span-5 space-y-6">
          <div className="bg-white rounded-2xl border border-slate-200 p-5 space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="font-display font-bold text-base text-slate-900">Upcoming Interviews</h2>
              <Link to="/interviews" className="text-xs font-semibold text-indigo-600 hover:underline">
                View All →
              </Link>
            </div>
            {interviews.length === 0 ? (
              <p className="text-sm text-slate-500">No interviews scheduled yet.</p>
            ) : (
              <div className="space-y-3">
                {interviews.slice(0, 4).map((iv) => (
                  <div key={iv.id} className="rounded-xl border border-slate-200 p-3.5 space-y-2">
                    <div className="flex items-center justify-between">
                      <span className="text-xs font-bold text-indigo-700">
                        Round {iv.roundNumber} · {iv.roundType.replace(/_/g, ' ')}
                      </span>
                      <StatusBadge value={iv.status} />
                    </div>
                    <div className="text-sm font-semibold text-slate-900">
                      {iv.companyName} — {iv.jobTitle}
                    </div>
                    <div className="text-xs text-slate-600">
                      {formatDateTime(iv.scheduledStart)} · {iv.mode}
                    </div>
                    <div className="text-xs text-slate-500 truncate">
                      Panelist: {iv.interviewerName} ({iv.meetingLinkOrVenue})
                    </div>
                    {(iv.status === 'SCHEDULED' || iv.status === 'RESCHEDULED') && (
                      <button
                        type="button"
                        onClick={() => handleConfirmInterview(iv.id)}
                        className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700 cursor-pointer"
                      >
                        <CheckCircle2 className="h-3.5 w-3.5" />
                        Confirm Attendance
                      </button>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="bg-white rounded-2xl border border-slate-200 p-5">
            <h2 className="font-display font-bold text-base text-slate-900 mb-3">
              Verified Profile Skills ({profile.skills.length})
            </h2>
            <div className="flex flex-wrap gap-1.5">
              {profile.skills.length === 0 ? (
                <span className="text-xs text-slate-500">Upload a resume to auto-extract canonical skills.</span>
              ) : (
                profile.skills.map((skill) => (
                  <span
                    key={skill}
                    className="rounded-lg bg-slate-100 px-2.5 py-1 text-xs font-semibold text-slate-700"
                  >
                    {skill}
                  </span>
                ))
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
