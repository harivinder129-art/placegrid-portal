import React, { useState } from 'react';
import { ClipboardCheck, X } from 'lucide-react';
import { api } from '../lib/api';
import type { InterviewRecord, Recommendation } from '../types/api';

export function FeedbackModal({
  interview,
  onClose,
  onSuccess,
}: {
  interview: InterviewRecord;
  onClose: () => void;
  onSuccess: () => void;
}) {
  const [technicalRating, setTechnicalRating] = useState(4);
  const [communicationRating, setCommunicationRating] = useState(4);
  const [problemSolvingRating, setProblemSolvingRating] = useState(4);
  const [overallRecommendation, setOverallRecommendation] = useState<Recommendation>('HIRE');
  const [comments, setComments] = useState('');
  const [outcome, setOutcome] = useState<'CONTINUE' | 'ADVANCE_TO_OFFER' | 'REJECT'>('CONTINUE');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      await api.interviews.submitFeedback(interview.id, {
        technicalRating,
        communicationRating,
        problemSolvingRating,
        overallRecommendation,
        comments,
        advanceToOffer: outcome === 'ADVANCE_TO_OFFER',
        rejectApplication: outcome === 'REJECT',
      });
      onSuccess();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to submit scorecard');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-xs flex items-center justify-center p-4">
      <div className="bg-white rounded-2xl shadow-2xl border border-slate-200 max-w-lg w-full overflow-hidden">
        <div className="px-6 py-4 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <div className="flex items-center gap-2">
            <ClipboardCheck className="h-5 w-5 text-indigo-600" />
            <div>
              <h3 className="font-display font-bold text-slate-900 text-base">Interview Scorecard</h3>
              <p className="text-xs text-slate-500">
                {interview.candidateName} · Round {interview.roundNumber} ({interview.roundType.replace(/_/g, ' ')})
              </p>
            </div>
          </div>
          <button type="button" onClick={onClose} className="p-1.5 text-slate-400 hover:text-slate-600 cursor-pointer">
            <X className="h-5 w-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          <div className="grid grid-cols-3 gap-3">
            {[
              { label: 'Technical', val: technicalRating, set: setTechnicalRating },
              { label: 'Communication', val: communicationRating, set: setCommunicationRating },
              { label: 'Problem Solving', val: problemSolvingRating, set: setProblemSolvingRating },
            ].map((item) => (
              <div key={item.label} className="rounded-xl border border-slate-200 p-3">
                <label className="block text-xs font-semibold text-slate-600 mb-1.5">{item.label}</label>
                <select
                  value={item.val}
                  onChange={(e) => item.set(Number(e.target.value))}
                  className="w-full rounded-lg border border-slate-300 px-2 py-1.5 text-sm font-mono font-bold"
                >
                  {[5, 4, 3, 2, 1].map((n) => (
                    <option key={n} value={n}>
                      {n} / 5
                    </option>
                  ))}
                </select>
              </div>
            ))}
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Recommendation</label>
              <select
                value={overallRecommendation}
                onChange={(e) => setOverallRecommendation(e.target.value as Recommendation)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                <option value="STRONG_HIRE">Strong Hire</option>
                <option value="HIRE">Hire</option>
                <option value="HOLD">Hold</option>
                <option value="NO_HIRE">No Hire</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Pipeline Decision</label>
              <select
                value={outcome}
                onChange={(e) => setOutcome(e.target.value as 'CONTINUE' | 'ADVANCE_TO_OFFER' | 'REJECT')}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                <option value="CONTINUE">Keep in Interviewing</option>
                <option value="ADVANCE_TO_OFFER">Advance to Offer Stage</option>
                <option value="REJECT">Reject Application</option>
              </select>
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Structured Evaluation Notes</label>
            <textarea
              required
              rows={3}
              placeholder="Summarize coding, architecture, and behavioral feedback..."
              value={comments}
              onChange={(e) => setComments(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>

          {error && <div className="text-xs font-semibold text-rose-600">{error}</div>}

          <div className="flex justify-end gap-3 pt-2 border-t border-slate-200">
            <button
              type="button"
              onClick={onClose}
              className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700 cursor-pointer"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60 cursor-pointer"
            >
              {submitting ? 'Submitting...' : 'Submit Scorecard'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
