import React, { useState } from 'react';
import { AlertCircle, CalendarClock, CheckCircle2, Clock, Sparkles, X } from 'lucide-react';
import { ApiError, api, formatDateTime } from '../lib/api';
import type {
  AvailabilityResponse,
  InterviewMode,
  InterviewRecord,
  InterviewRoundType,
  JobApplication,
  SlotWindow,
} from '../types/api';

function toLocalInputValue(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

export function ScheduleInterviewModal({
  application,
  existingInterview,
  onClose,
  onSuccess,
}: {
  application: JobApplication;
  existingInterview?: InterviewRecord;
  onClose: () => void;
  onSuccess: () => void;
}) {
  const defaultStart = existingInterview
    ? new Date(existingInterview.scheduledStart)
    : new Date(Date.now() + 24 * 60 * 60 * 1000);
  if (!existingInterview) {
    defaultStart.setHours(10, 0, 0, 0);
  }

  const defaultDuration = existingInterview
    ? Math.max(
        15,
        Math.round(
          (new Date(existingInterview.scheduledEnd).getTime() -
            new Date(existingInterview.scheduledStart).getTime()) /
            60000
        )
      )
    : 45;

  const [roundType, setRoundType] = useState<InterviewRoundType>(
    existingInterview?.roundType ?? 'TECHNICAL'
  );
  const [roundNumber, setRoundNumber] = useState<number>(existingInterview?.roundNumber ?? 1);
  const [interviewerName, setInterviewerName] = useState(
    existingInterview?.interviewerName ?? 'Siddharth Rao'
  );
  const [interviewerEmail, setInterviewerEmail] = useState(
    existingInterview?.interviewerEmail ?? 'panel@acmetech.io'
  );
  const [startLocal, setStartLocal] = useState(toLocalInputValue(defaultStart));
  const [durationMinutes, setDurationMinutes] = useState(defaultDuration);
  const [mode, setMode] = useState<InterviewMode>(existingInterview?.mode ?? 'VIRTUAL');
  const [venue, setVenue] = useState(
    existingInterview?.meetingLinkOrVenue ?? 'https://meet.placegrid.io/interview-room'
  );
  const [reason, setReason] = useState('');
  const [notes, setNotes] = useState(existingInterview?.notes ?? '');

  const [submitting, setSubmitting] = useState(false);
  const [checking, setChecking] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [availability, setAvailability] = useState<AvailabilityResponse | null>(null);

  const computeStartEndIso = () => {
    const start = new Date(startLocal);
    const end = new Date(start.getTime() + durationMinutes * 60 * 1000);
    return { startIso: start.toISOString(), endIso: end.toISOString() };
  };

  const handleCheckAvailability = async () => {
    setErrorMsg(null);
    setChecking(true);
    try {
      const { startIso, endIso } = computeStartEndIso();
      const res = await api.interviews.checkAvailability({
        applicationId: application.id,
        interviewerEmail,
        mode,
        venue,
        start: startIso,
        end: endIso,
        excludeInterviewId: existingInterview?.id,
      });
      setAvailability(res);
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'Unable to check availability');
    } finally {
      setChecking(false);
    }
  };

  const applySuggestedSlot = (slot: SlotWindow) => {
    const s = new Date(slot.start);
    const e = new Date(slot.end);
    setStartLocal(toLocalInputValue(s));
    setDurationMinutes(Math.max(15, Math.round((e.getTime() - s.getTime()) / 60000)));
    setAvailability(null);
    setErrorMsg(null);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    setSubmitting(true);
    try {
      const { startIso, endIso } = computeStartEndIso();
      if (existingInterview) {
        await api.interviews.reschedule(existingInterview.id, {
          scheduledStart: startIso,
          scheduledEnd: endIso,
          interviewerName,
          interviewerEmail,
          mode,
          meetingLinkOrVenue: venue,
          reason: reason || 'Schedule adjustment requested by recruiter',
        });
      } else {
        await api.interviews.schedule({
          applicationId: application.id,
          roundNumber,
          roundType,
          interviewerName,
          interviewerEmail,
          scheduledStart: startIso,
          scheduledEnd: endIso,
          mode,
          meetingLinkOrVenue: venue,
          notes,
        });
      }
      onSuccess();
    } catch (err) {
      if (err instanceof ApiError && err.status === 409) {
        setErrorMsg(err.message);
        setAvailability({
          available: false,
          conflicts: err.conflicts,
          suggestedSlots: err.suggestedSlots,
        });
      } else {
        setErrorMsg(err instanceof Error ? err.message : 'Failed to schedule interview');
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-xs flex items-center justify-center p-4">
      <div className="bg-white rounded-2xl shadow-2xl border border-slate-200 max-w-xl w-full max-h-[90vh] overflow-y-auto">
        <div className="px-6 py-4 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <div className="flex items-center gap-2.5">
            <CalendarClock className="h-5 w-5 text-indigo-600" />
            <div>
              <h3 className="font-display font-bold text-slate-900 text-base">
                {existingInterview ? 'Reschedule Interview' : 'Schedule Candidate Interview'}
              </h3>
              <p className="text-xs text-slate-500">
                {application.candidateName} · {application.jobTitle} ({application.companyName})
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg p-1.5 text-slate-400 hover:text-slate-600 hover:bg-slate-100 cursor-pointer"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          {!existingInterview && (
            <div className="grid grid-cols-2 gap-4">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Round Type</label>
                <select
                  value={roundType}
                  onChange={(e) => setRoundType(e.target.value as InterviewRoundType)}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                >
                  <option value="ONLINE_ASSESSMENT">Online Assessment</option>
                  <option value="TECHNICAL">Technical</option>
                  <option value="SYSTEM_DESIGN">System Design</option>
                  <option value="MANAGERIAL">Managerial</option>
                  <option value="HR">HR</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Round #</label>
                <input
                  type="number"
                  min={1}
                  max={10}
                  value={roundNumber}
                  onChange={(e) => setRoundNumber(Number(e.target.value))}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            </div>
          )}

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Interviewer Name</label>
              <input
                required
                value={interviewerName}
                onChange={(e) => setInterviewerName(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Interviewer Email</label>
              <input
                required
                type="email"
                value={interviewerEmail}
                onChange={(e) => setInterviewerEmail(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Start Date &amp; Time</label>
              <input
                required
                type="datetime-local"
                value={startLocal}
                onChange={(e) => {
                  setStartLocal(e.target.value);
                  setAvailability(null);
                }}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Duration (minutes)</label>
              <select
                value={durationMinutes}
                onChange={(e) => {
                  setDurationMinutes(Number(e.target.value));
                  setAvailability(null);
                }}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                <option value={30}>30 minutes</option>
                <option value={45}>45 minutes</option>
                <option value={60}>60 minutes</option>
                <option value={90}>90 minutes</option>
              </select>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Mode</label>
              <select
                value={mode}
                onChange={(e) => setMode(e.target.value as InterviewMode)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                <option value="VIRTUAL">Virtual</option>
                <option value="ONSITE">Onsite</option>
                <option value="PHONE">Phone</option>
              </select>
            </div>
            <div className="sm:col-span-2">
              <label className="block text-xs font-semibold text-slate-700 mb-1">
                {mode === 'ONSITE' ? 'Room / Venue' : 'Meeting Link / Phone'}
              </label>
              <input
                required
                value={venue}
                onChange={(e) => setVenue(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>

          {existingInterview ? (
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Reschedule Reason</label>
              <input
                required
                placeholder="e.g., Panelist availability changed"
                value={reason}
                onChange={(e) => setReason(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          ) : (
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Focus Areas / Notes</label>
              <textarea
                rows={2}
                placeholder="Evaluation topics or prep instructions..."
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          )}

          <div className="flex items-center justify-between pt-1">
            <button
              type="button"
              disabled={checking}
              onClick={handleCheckAvailability}
              className="inline-flex items-center gap-1.5 rounded-lg border border-indigo-200 bg-indigo-50 px-3 py-1.5 text-xs font-semibold text-indigo-700 hover:bg-indigo-100 cursor-pointer"
            >
              <Clock className="h-3.5 w-3.5" />
              {checking ? 'Checking Conflicts...' : 'Check Slot Conflicts'}
            </button>
          </div>

          {availability && availability.available && (
            <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-3 flex items-center gap-2 text-xs font-semibold text-emerald-800">
              <CheckCircle2 className="h-4 w-4 text-emerald-600 shrink-0" />
              No conflicts detected for candidate, interviewer, or venue.
            </div>
          )}

          {(errorMsg || (availability && !availability.available)) && (
            <div className="rounded-xl border border-rose-200 bg-rose-50 p-4 space-y-3">
              <div className="flex items-start gap-2 text-xs font-semibold text-rose-800">
                <AlertCircle className="h-4 w-4 text-rose-600 shrink-0 mt-0.5" />
                <span>{errorMsg || 'Slot conflict detected!'}</span>
              </div>

              {availability && availability.conflicts.length > 0 && (
                <div className="space-y-1.5">
                  {availability.conflicts.map((c, idx) => (
                    <div key={idx} className="rounded-lg bg-white/90 border border-rose-200 px-3 py-2 text-xs text-rose-900">
                      <span className="font-bold">[{c.conflictWith}]</span> {c.details} (
                      {formatDateTime(c.scheduledStart)} – {formatDateTime(c.scheduledEnd)})
                    </div>
                  ))}
                </div>
              )}

              {availability && availability.suggestedSlots.length > 0 && (
                <div>
                  <div className="flex items-center gap-1.5 text-xs font-bold text-slate-800 mb-2">
                    <Sparkles className="h-3.5 w-3.5 text-indigo-600" />
                    Suggested Conflict-Free Slots (click to apply):
                  </div>
                  <div className="flex flex-wrap gap-2">
                    {availability.suggestedSlots.map((slot, i) => (
                      <button
                        key={i}
                        type="button"
                        onClick={() => applySuggestedSlot(slot)}
                        className="rounded-lg bg-white border border-indigo-300 px-2.5 py-1.5 text-xs font-semibold text-indigo-700 hover:bg-indigo-50 cursor-pointer"
                      >
                        {formatDateTime(slot.start)}
                      </button>
                    ))}
                  </div>
                </div>
              )}
            </div>
          )}

          <div className="flex items-center justify-end gap-3 pt-2 border-t border-slate-200">
            <button
              type="button"
              onClick={onClose}
              className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50 cursor-pointer"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60 cursor-pointer"
            >
              {submitting ? 'Saving...' : existingInterview ? 'Confirm Reschedule' : 'Schedule Interview'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
