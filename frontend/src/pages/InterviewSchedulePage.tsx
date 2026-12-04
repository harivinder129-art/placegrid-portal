import { useEffect, useState } from 'react';
import { CalendarClock, CheckCircle2, ClipboardCheck, RefreshCw, Video, XCircle } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { api, formatDateTime } from '../lib/api';
import type { InterviewRecord, JobApplication } from '../types/api';
import { StatusBadge } from '../components/StatusBadge';
import { ScheduleInterviewModal } from '../components/ScheduleInterviewModal';
import { FeedbackModal } from '../components/FeedbackModal';

export function InterviewSchedulePage() {
  const { user } = useAuth();
  const [interviews, setInterviews] = useState<InterviewRecord[]>([]);
  const [filter, setFilter] = useState<'UPCOMING' | 'COMPLETED' | 'ALL'>('ALL');
  const [loading, setLoading] = useState(true);
  const [rescheduleTarget, setRescheduleTarget] = useState<InterviewRecord | null>(null);
  const [feedbackTarget, setFeedbackTarget] = useState<InterviewRecord | null>(null);

  const loadInterviews = async () => {
    setLoading(true);
    try {
      const list =
        user?.role === 'CANDIDATE'
          ? await api.interviews.getMine()
          : await api.interviews.getRecruiterAll();
      setInterviews(list);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadInterviews();
  }, [user?.role]);

  const filtered = interviews.filter((i) => {
    if (filter === 'UPCOMING') {
      return i.status === 'SCHEDULED' || i.status === 'CONFIRMED' || i.status === 'RESCHEDULED';
    }
    if (filter === 'COMPLETED') {
      return i.status === 'COMPLETED' || i.status === 'CANCELLED';
    }
    return true;
  });

  const toStubApplication = (i: InterviewRecord): JobApplication => ({
    id: i.applicationId,
    jobId: i.jobId,
    jobTitle: i.jobTitle,
    companyName: i.companyName,
    candidateId: i.candidateId,
    candidateName: i.candidateName,
    candidateEmail: i.candidateEmail,
    candidateDepartment: null,
    candidateCgpa: null,
    candidateExperienceYears: 0,
    resumeId: null,
    resumeFilename: null,
    status: 'INTERVIEWING',
    matchScore: 0,
    matchedSkills: [],
    missingSkills: [],
    eligibilityPassed: true,
    eligibilityNotes: null,
    recruiterNotes: null,
    appliedAt: i.createdAt,
    updatedAt: i.updatedAt,
  });

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="font-display text-2xl font-bold text-slate-900">Interview Command Center</h1>
          <p className="text-sm text-slate-500 mt-0.5">
            Track rounds, confirm slots, resolve scheduling conflicts, and record evaluation scorecards.
          </p>
        </div>

        <div className="flex rounded-xl bg-white border border-slate-200 p-1">
          {(['ALL', 'UPCOMING', 'COMPLETED'] as const).map((tab) => (
            <button
              key={tab}
              type="button"
              onClick={() => setFilter(tab)}
              className={`rounded-lg px-3 py-1.5 text-xs font-semibold cursor-pointer ${
                filter === tab ? 'bg-indigo-600 text-white' : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              {tab}
            </button>
          ))}
        </div>
      </div>

      {loading ? (
        <div className="text-sm text-slate-500">Loading interview schedule...</div>
      ) : filtered.length === 0 ? (
        <div className="bg-white rounded-2xl border border-slate-200 p-10 text-center text-slate-500">
          <CalendarClock className="h-8 w-8 mx-auto text-slate-300 mb-2" />
          No interviews found in this view.
        </div>
      ) : (
        <div className="space-y-4">
          {filtered.map((iv) => (
            <div key={iv.id} className="bg-white rounded-2xl border border-slate-200 p-5 space-y-3">
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div className="space-y-1">
                  <div className="flex flex-wrap items-center gap-2.5">
                    <span className="rounded-md bg-indigo-50 px-2 py-0.5 text-xs font-bold text-indigo-700">
                      Round {iv.roundNumber} · {iv.roundType.replace(/_/g, ' ')}
                    </span>
                    <StatusBadge value={iv.status} />
                  </div>
                  <h3 className="font-display font-bold text-base text-slate-900">
                    {iv.candidateName} — {iv.jobTitle} ({iv.companyName})
                  </h3>
                  <div className="text-xs text-slate-600 flex flex-wrap items-center gap-3">
                    <span>
                      {formatDateTime(iv.scheduledStart)} → {formatDateTime(iv.scheduledEnd)}
                    </span>
                    <span className="inline-flex items-center gap-1">
                      <Video className="h-3.5 w-3.5 text-slate-400" />
                      {iv.mode}: {iv.meetingLinkOrVenue}
                    </span>
                    <span>
                      Interviewer: {iv.interviewerName} ({iv.interviewerEmail})
                    </span>
                  </div>
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  {user?.role === 'CANDIDATE' &&
                    (iv.status === 'SCHEDULED' || iv.status === 'RESCHEDULED') && (
                      <button
                        type="button"
                        onClick={async () => {
                          await api.interviews.confirm(iv.id, 'Confirmed by candidate');
                          await loadInterviews();
                        }}
                        className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700 cursor-pointer"
                      >
                        <CheckCircle2 className="h-3.5 w-3.5" />
                        Confirm Attendance
                      </button>
                    )}

                  {(user?.role === 'RECRUITER' || user?.role === 'PLACEMENT_ADMIN') &&
                    iv.status !== 'COMPLETED' &&
                    iv.status !== 'CANCELLED' && (
                      <>
                        <button
                          type="button"
                          onClick={() => setRescheduleTarget(iv)}
                          className="inline-flex items-center gap-1.5 rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50 cursor-pointer"
                        >
                          <RefreshCw className="h-3.5 w-3.5" />
                          Reschedule
                        </button>
                        <button
                          type="button"
                          onClick={() => setFeedbackTarget(iv)}
                          className="inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-indigo-700 cursor-pointer"
                        >
                          <ClipboardCheck className="h-3.5 w-3.5" />
                          Submit Scorecard
                        </button>
                        <button
                          type="button"
                          onClick={async () => {
                            await api.interviews.cancel(iv.id, 'Cancelled by recruiter');
                            await loadInterviews();
                          }}
                          className="inline-flex items-center gap-1.5 rounded-lg border border-rose-200 px-3 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-50 cursor-pointer"
                        >
                          <XCircle className="h-3.5 w-3.5" />
                          Cancel
                        </button>
                      </>
                    )}
                </div>
              </div>

              {iv.rescheduleReason && (
                <div className="rounded-lg bg-amber-50 border border-amber-200 px-3 py-2 text-xs text-amber-900">
                  <span className="font-bold">Schedule Note:</span> {iv.rescheduleReason}
                </div>
              )}

              {iv.feedback && (
                <div className="rounded-xl bg-slate-50 border border-slate-200 p-3.5 space-y-1.5">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div className="text-xs font-bold text-slate-800">
                      Evaluation Scorecard — Tech: {iv.feedback.technicalRating}/5 · Comm:{' '}
                      {iv.feedback.communicationRating}/5 · Problem Solving:{' '}
                      {iv.feedback.problemSolvingRating}/5
                    </div>
                    <StatusBadge value={iv.feedback.overallRecommendation} />
                  </div>
                  <p className="text-xs text-slate-600">{iv.feedback.comments}</p>
                </div>
              )}
            </div>
          ))}
        </div>
      )}

      {rescheduleTarget && (
        <ScheduleInterviewModal
          application={toStubApplication(rescheduleTarget)}
          existingInterview={rescheduleTarget}
          onClose={() => setRescheduleTarget(null)}
          onSuccess={() => {
            setRescheduleTarget(null);
            loadInterviews();
          }}
        />
      )}

      {feedbackTarget && (
        <FeedbackModal
          interview={feedbackTarget}
          onClose={() => setFeedbackTarget(null)}
          onSuccess={() => {
            setFeedbackTarget(null);
            loadInterviews();
          }}
        />
      )}
    </div>
  );
}
