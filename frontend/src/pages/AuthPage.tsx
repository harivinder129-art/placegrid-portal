import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ArrowRight, Briefcase, CheckCircle2, FileSearch, ShieldCheck, Sparkles } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import type { UserRole } from '../types/api';

const DEMO_ACCOUNTS = [
  {
    label: 'Candidate Demo',
    name: 'Ananya Sharma',
    email: 'ananya.sharma@campus.edu',
    pass: 'Candidate@123',
    hint: '9.12 CGPA · Parsed Resume & Applications',
  },
  {
    label: 'Recruiter Demo',
    name: 'Rohan Mehta (Acme Cloud)',
    email: 'recruiter@acmetech.io',
    pass: 'Recruiter@123',
    hint: 'Shortlist, Conflict-Free Scheduler & Offers',
  },
  {
    label: 'Placement Admin',
    name: 'Dr. Kavitha Nair',
    email: 'admin@placegrid.edu',
    pass: 'Admin@123',
    hint: 'Analytics Command Center & Audit Logs',
  },
];

export function AuthPage() {
  const { login, register } = useAuth();
  const navigate = useNavigate();

  const [mode, setMode] = useState<'login' | 'register'>('login');
  const [role, setRole] = useState<UserRole>('CANDIDATE');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [companyName, setCompanyName] = useState('');
  const [department, setDepartment] = useState('Computer Science');
  const [degree, setDegree] = useState('B.Tech');
  const [graduationYear, setGraduationYear] = useState('2026');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const redirectForRole = (r: UserRole) => {
    if (r === 'CANDIDATE') navigate('/dashboard');
    else if (r === 'RECRUITER') navigate('/pipeline');
    else navigate('/analytics');
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      const user =
        mode === 'login'
          ? await login(email, password)
          : await register({
              fullName,
              email,
              password,
              role,
              companyName: role === 'RECRUITER' ? companyName : undefined,
              department: role === 'CANDIDATE' ? department : undefined,
              degree: role === 'CANDIDATE' ? degree : undefined,
              graduationYear: role === 'CANDIDATE' ? Number(graduationYear) : undefined,
            });
      redirectForRole(user.role);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Authentication failed');
    } finally {
      setLoading(false);
    }
  };

  const handleDemoLogin = async (demoEmail: string, demoPass: string) => {
    setError(null);
    setLoading(true);
    try {
      const user = await login(demoEmail, demoPass);
      redirectForRole(user.role);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Demo login failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen grid lg:grid-cols-12 bg-slate-50">
      <div className="lg:col-span-5 bg-slate-900 text-white p-8 lg:p-12 flex flex-col justify-between">
        <div>
          <div className="flex items-center gap-3">
            <div className="h-10 w-10 rounded-xl bg-indigo-500 flex items-center justify-center font-display font-extrabold text-lg">
              PG
            </div>
            <div>
              <div className="font-display font-bold text-xl tracking-tight">PlaceGrid</div>
              <div className="text-xs text-slate-400">Enterprise Placement &amp; Resume OS</div>
            </div>
          </div>

          <h1 className="mt-10 font-display text-3xl font-extrabold leading-tight">
            Automated Resume Intelligence &amp; Conflict-Free Interview Orchestration.
          </h1>
          <p className="mt-4 text-sm text-slate-300 leading-relaxed">
            Built for university placement cells and enterprise talent teams. Parse PDF/DOCX resumes into
            structured skill graphs, score job eligibility automatically, and schedule multi-round panels
            without calendar collisions.
          </p>

          <div className="mt-8 space-y-4">
            {[
              {
                icon: <FileSearch className="h-5 w-5 text-indigo-400" />,
                title: 'PDF, DOCX & TXT Automated Parsing',
                desc: 'Canonical skill normalization, CGPA extraction, and overlap-merged experience computation.',
              },
              {
                icon: <Briefcase className="h-5 w-5 text-emerald-400" />,
                title: 'Explainable Candidate-Drive Match Scoring',
                desc: 'Weighted skill, academic, and tenure scoring with transparent eligibility guardrails.',
              },
              {
                icon: <CheckCircle2 className="h-5 w-5 text-amber-400" />,
                title: 'Recruiter Scheduling & Conflict Engine',
                desc: 'Detects candidate, interviewer, and room overlaps with smart alternative slot suggestions.',
              },
            ].map((feat) => (
              <div key={feat.title} className="flex items-start gap-3 rounded-xl bg-slate-800/70 p-3.5 border border-slate-700/60">
                <div className="mt-0.5 shrink-0">{feat.icon}</div>
                <div>
                  <div className="text-sm font-semibold text-white">{feat.title}</div>
                  <div className="text-xs text-slate-400 mt-0.5">{feat.desc}</div>
                </div>
              </div>
            ))}
          </div>
        </div>

        <div className="mt-8 pt-6 border-t border-slate-800 flex items-center gap-2 text-xs text-slate-400">
          <ShieldCheck className="h-4 w-4 text-emerald-400" />
          Enterprise Role-Based Access · Automated Resume Intelligence
        </div>
      </div>

      <div className="lg:col-span-7 flex items-center justify-center p-6 lg:p-12">
        <div className="max-w-md w-full space-y-6">
          <div className="bg-white rounded-2xl shadow-sm border border-slate-200 p-7">
            <div className="flex rounded-xl bg-slate-100 p-1 mb-6">
              <button
                type="button"
                onClick={() => {
                  setMode('login');
                  setError(null);
                }}
                className={`flex-1 rounded-lg py-2 text-sm font-semibold transition-all cursor-pointer ${
                  mode === 'login' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600'
                }`}
              >
                Sign In
              </button>
              <button
                type="button"
                onClick={() => {
                  setMode('register');
                  setError(null);
                }}
                className={`flex-1 rounded-lg py-2 text-sm font-semibold transition-all cursor-pointer ${
                  mode === 'register' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600'
                }`}
              >
                Create Account
              </button>
            </div>

            <form onSubmit={handleSubmit} className="space-y-4">
              {mode === 'register' && (
                <>
                  <div className="grid grid-cols-2 gap-2">
                    {(['CANDIDATE', 'RECRUITER'] as UserRole[]).map((r) => (
                      <button
                        key={r}
                        type="button"
                        onClick={() => setRole(r)}
                        className={`rounded-lg border px-3 py-2 text-xs font-bold cursor-pointer ${
                          role === r
                            ? 'border-indigo-600 bg-indigo-50 text-indigo-700'
                            : 'border-slate-200 text-slate-600 hover:bg-slate-50'
                        }`}
                      >
                        {r === 'CANDIDATE' ? 'Student / Candidate' : 'Enterprise Recruiter'}
                      </button>
                    ))}
                  </div>

                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Full Name</label>
                    <input
                      required
                      value={fullName}
                      onChange={(e) => setFullName(e.target.value)}
                      placeholder="e.g., Aarav Patel"
                      className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                    />
                  </div>

                  {role === 'RECRUITER' ? (
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">Company Name</label>
                      <input
                        required
                        value={companyName}
                        onChange={(e) => setCompanyName(e.target.value)}
                        placeholder="e.g., Acme Cloud Systems"
                        className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                      />
                    </div>
                  ) : (
                    <div className="grid grid-cols-3 gap-2">
                      <div className="col-span-2">
                        <label className="block text-xs font-semibold text-slate-700 mb-1">Department</label>
                        <input
                          value={department}
                          onChange={(e) => setDepartment(e.target.value)}
                          className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                        />
                      </div>
                      <div>
                        <label className="block text-xs font-semibold text-slate-700 mb-1">Batch</label>
                        <input
                          type="number"
                          value={graduationYear}
                          onChange={(e) => setGraduationYear(e.target.value)}
                          className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                        />
                      </div>
                      <input type="hidden" value={degree} onChange={(e) => setDegree(e.target.value)} />
                    </div>
                  )}
                </>
              )}

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Email Address</label>
                <input
                  required
                  type="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="you@domain.com"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Password</label>
                <input
                  required
                  type="password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>

              {error && (
                <div className="rounded-lg bg-rose-50 border border-rose-200 px-3 py-2 text-xs font-semibold text-rose-700">
                  {error}
                </div>
              )}

              <button
                type="submit"
                disabled={loading}
                className="w-full flex items-center justify-center gap-2 rounded-lg bg-indigo-600 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60 cursor-pointer"
              >
                {loading ? 'Please wait...' : mode === 'login' ? 'Sign In to Portal' : 'Create Account'}
                <ArrowRight className="h-4 w-4" />
              </button>
            </form>
          </div>

          <div className="bg-white rounded-2xl border border-slate-200 p-5">
            <div className="flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-slate-500 mb-3">
              <Sparkles className="h-3.5 w-3.5 text-indigo-600" />
              Quick Demo Access (Seeded Data)
            </div>
            <div className="grid gap-2">
              {DEMO_ACCOUNTS.map((acc) => (
                <button
                  key={acc.email}
                  type="button"
                  disabled={loading}
                  onClick={() => handleDemoLogin(acc.email, acc.pass)}
                  className="flex items-center justify-between rounded-xl border border-slate-200 px-3.5 py-2.5 text-left hover:border-indigo-300 hover:bg-indigo-50/40 transition-colors cursor-pointer"
                >
                  <div>
                    <div className="text-xs font-bold text-slate-900">
                      {acc.label} — <span className="font-medium text-slate-600">{acc.name}</span>
                    </div>
                    <div className="text-[11px] text-slate-500">{acc.hint}</div>
                  </div>
                  <span className="font-mono text-[11px] font-semibold text-indigo-600">Enter →</span>
                </button>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
