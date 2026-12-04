import React, { useState } from 'react';
import { Award, X } from 'lucide-react';
import { api } from '../lib/api';
import type { JobApplication } from '../types/api';

export function ExtendOfferModal({
  application,
  onClose,
  onSuccess,
}: {
  application: JobApplication;
  onClose: () => void;
  onSuccess: () => void;
}) {
  const [roleTitle, setRoleTitle] = useState(application.jobTitle);
  const [offeredCtcLpa, setOfferedCtcLpa] = useState('18.50');
  const [joiningDate, setJoiningDate] = useState('2026-07-01');
  const [notes, setNotes] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      await api.offers.extend({
        applicationId: application.id,
        offeredCtcLpa: Number(offeredCtcLpa),
        roleTitle,
        joiningDate: joiningDate || undefined,
        notes: notes || undefined,
      });
      onSuccess();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to extend offer');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-xs flex items-center justify-center p-4">
      <div className="bg-white rounded-2xl shadow-2xl border border-slate-200 max-w-md w-full overflow-hidden">
        <div className="px-6 py-4 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <div className="flex items-center gap-2">
            <Award className="h-5 w-5 text-emerald-600" />
            <div>
              <h3 className="font-display font-bold text-slate-900 text-base">Extend Placement Offer</h3>
              <p className="text-xs text-slate-500">
                {application.candidateName} · {application.companyName}
              </p>
            </div>
          </div>
          <button type="button" onClick={onClose} className="p-1.5 text-slate-400 hover:text-slate-600 cursor-pointer">
            <X className="h-5 w-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Offer Role Title</label>
            <input
              required
              value={roleTitle}
              onChange={(e) => setRoleTitle(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">CTC Package (LPA)</label>
              <input
                required
                type="number"
                step="0.1"
                min="1"
                value={offeredCtcLpa}
                onChange={(e) => setOfferedCtcLpa(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-mono"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Target Joining Date</label>
              <input
                type="date"
                value={joiningDate}
                onChange={(e) => setJoiningDate(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Offer Notes / Perks</label>
            <textarea
              rows={2}
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="Signing bonus, relocation, probation details..."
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
              className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-60 cursor-pointer"
            >
              {submitting ? 'Sending...' : 'Extend Official Offer'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
