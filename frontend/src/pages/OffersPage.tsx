import { useEffect, useState } from 'react';
import { Award, CheckCircle2, XCircle } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { api, formatDateTime } from '../lib/api';
import type { PlacementOffer } from '../types/api';
import { StatusBadge } from '../components/StatusBadge';

export function OffersPage() {
  const { user } = useAuth();
  const [offers, setOffers] = useState<PlacementOffer[]>([]);
  const [loading, setLoading] = useState(true);

  const loadOffers = async () => {
    setLoading(true);
    try {
      const list =
        user?.role === 'CANDIDATE' ? await api.offers.getMine() : await api.offers.getRecruiterAll();
      setOffers(list);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadOffers();
  }, [user?.role]);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="font-display text-2xl font-bold text-slate-900">Placement Offers</h1>
        <p className="text-sm text-slate-500 mt-0.5">
          Manage official offer packages, joining timelines, and candidate acceptance decisions.
        </p>
      </div>

      {loading ? (
        <div className="text-sm text-slate-500">Loading offers...</div>
      ) : offers.length === 0 ? (
        <div className="bg-white rounded-2xl border border-slate-200 p-10 text-center text-slate-500">
          <Award className="h-8 w-8 mx-auto text-slate-300 mb-2" />
          No placement offers extended yet.
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {offers.map((offer) => (
            <div key={offer.id} className="bg-white rounded-2xl border border-slate-200 p-5 space-y-3">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <div className="font-display font-bold text-lg text-slate-900">{offer.roleTitle}</div>
                  <div className="text-xs font-semibold text-indigo-700">{offer.companyName}</div>
                </div>
                <StatusBadge value={offer.status} />
              </div>

              <div className="grid grid-cols-3 gap-2 rounded-xl bg-slate-50 p-3 text-xs">
                <div>
                  <span className="text-slate-400 block">Candidate</span>
                  <span className="font-semibold text-slate-800">{offer.candidateName}</span>
                </div>
                <div>
                  <span className="text-slate-400 block">Package CTC</span>
                  <span className="font-mono font-bold text-emerald-700">{offer.offeredCtcLpa} LPA</span>
                </div>
                <div>
                  <span className="text-slate-400 block">Joining Date</span>
                  <span className="font-mono text-slate-800">{offer.joiningDate || 'TBD'}</span>
                </div>
              </div>

              {offer.notes && <p className="text-xs text-slate-600">{offer.notes}</p>}

              <div className="flex items-center justify-between pt-2 border-t border-slate-100 text-xs text-slate-500">
                <span>Extended {formatDateTime(offer.extendedAt)}</span>
                {user?.role === 'CANDIDATE' && offer.status === 'EXTENDED' && (
                  <div className="flex gap-2">
                    <button
                      type="button"
                      onClick={async () => {
                        await api.offers.respond(offer.id, 'ACCEPT');
                        await loadOffers();
                      }}
                      className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700 cursor-pointer"
                    >
                      <CheckCircle2 className="h-3.5 w-3.5" /> Accept
                    </button>
                    <button
                      type="button"
                      onClick={async () => {
                        await api.offers.respond(offer.id, 'DECLINE');
                        await loadOffers();
                      }}
                      className="inline-flex items-center gap-1 rounded-lg border border-rose-200 px-3 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-50 cursor-pointer"
                    >
                      <XCircle className="h-3.5 w-3.5" /> Decline
                    </button>
                  </div>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
