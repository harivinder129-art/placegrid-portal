import React, { useEffect, useRef } from 'react';
import { NavLink, useLocation, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  Briefcase,
  CalendarClock,
  FileCheck2,
  FileText,
  GraduationCap,
  LayoutDashboard,
  LogOut,
  Award,
  ShieldCheck,
  Users,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

interface NavItem {
  to: string;
  label: string;
  icon: React.ReactNode;
}

export function AppShell({ children }: { children: React.ReactNode }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const mainRef = useRef<HTMLElement>(null);

  useEffect(() => {
    mainRef.current?.scrollTo({ top: 0 });
  }, [pathname]);

  if (!user) return null;

  const navItems: NavItem[] =
    user.role === 'CANDIDATE'
      ? [
          { to: '/dashboard', label: 'Overview', icon: <LayoutDashboard className="h-4 w-4" /> },
          { to: '/resumes', label: 'Resume Parser Lab', icon: <FileText className="h-4 w-4" /> },
          { to: '/jobs', label: 'Job Drives', icon: <Briefcase className="h-4 w-4" /> },
          { to: '/interviews', label: 'My Interviews', icon: <CalendarClock className="h-4 w-4" /> },
          { to: '/offers', label: 'Offers', icon: <Award className="h-4 w-4" /> },
        ]
      : user.role === 'RECRUITER'
        ? [
            { to: '/pipeline', label: 'Applicant Pipeline', icon: <Users className="h-4 w-4" /> },
            { to: '/jobs', label: 'Manage Drives', icon: <Briefcase className="h-4 w-4" /> },
            { to: '/interviews', label: 'Interview Scheduler', icon: <CalendarClock className="h-4 w-4" /> },
            { to: '/offers', label: 'Offers Extended', icon: <FileCheck2 className="h-4 w-4" /> },
            { to: '/analytics', label: 'Placement Insights', icon: <BarChart3 className="h-4 w-4" /> },
          ]
        : [
            { to: '/analytics', label: 'Command Center', icon: <BarChart3 className="h-4 w-4" /> },
            { to: '/pipeline', label: 'All Applications', icon: <Users className="h-4 w-4" /> },
            { to: '/jobs', label: 'Campus Drives', icon: <Briefcase className="h-4 w-4" /> },
            { to: '/interviews', label: 'Master Schedule', icon: <CalendarClock className="h-4 w-4" /> },
            { to: '/offers', label: 'Placement Offers', icon: <Award className="h-4 w-4" /> },
          ];

  const roleBadge =
    user.role === 'CANDIDATE'
      ? { label: 'Candidate Portal', cls: 'bg-indigo-50 text-indigo-700 border-indigo-200', icon: <GraduationCap className="h-3.5 w-3.5" /> }
      : user.role === 'RECRUITER'
        ? { label: user.companyName || 'Recruiter Suite', cls: 'bg-emerald-50 text-emerald-700 border-emerald-200', icon: <Briefcase className="h-3.5 w-3.5" /> }
        : { label: 'Placement Cell Admin', cls: 'bg-amber-50 text-amber-800 border-amber-200', icon: <ShieldCheck className="h-3.5 w-3.5" /> };

  return (
    <div className="h-screen overflow-hidden flex bg-slate-50">
      <aside className="w-64 h-full shrink-0 bg-slate-900 text-slate-100 flex flex-col border-r border-slate-800 overflow-y-auto">
        <div className="px-5 py-5 border-b border-slate-800">
          <div className="flex items-center gap-2.5">
            <div className="h-9 w-9 rounded-lg bg-indigo-500 flex items-center justify-center font-display font-extrabold text-white shadow-sm">
              PG
            </div>
            <div>
              <div className="font-display font-bold text-base tracking-tight text-white">PlaceGrid</div>
              <div className="text-[11px] text-slate-400">Enterprise Placement OS</div>
            </div>
          </div>
        </div>

        <nav className="flex-1 px-3 py-4 space-y-1">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium transition-colors ${
                  isActive
                    ? 'bg-indigo-600 text-white shadow-sm'
                    : 'text-slate-300 hover:bg-slate-800 hover:text-white'
                }`
              }
            >
              {item.icon}
              <span>{item.label}</span>
            </NavLink>
          ))}
        </nav>

        <div className="p-4 border-t border-slate-800 space-y-3">
          <div className="rounded-lg bg-slate-800/80 p-3">
            <div className="text-sm font-semibold text-white truncate">{user.fullName}</div>
            <div className="text-xs text-slate-400 truncate">{user.email}</div>
          </div>
          <button
            type="button"
            onClick={() => {
              logout();
              navigate('/login');
            }}
            className="w-full flex items-center justify-center gap-2 rounded-lg border border-slate-700 px-3 py-2 text-xs font-semibold text-slate-200 hover:bg-slate-800 transition-colors cursor-pointer"
          >
            <LogOut className="h-3.5 w-3.5" />
            Sign Out
          </button>
        </div>
      </aside>

      <div className="flex-1 flex flex-col min-w-0 h-full overflow-hidden">
        <header className="h-14 shrink-0 bg-white border-b border-slate-200 px-6 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <span className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs font-semibold ${roleBadge.cls}`}>
              {roleBadge.icon}
              {roleBadge.label}
            </span>
          </div>
          <div className="text-xs text-slate-500">
            {user.fullName} · <span className="font-medium text-slate-700">{user.email}</span>
          </div>
        </header>

        <main ref={mainRef} className="flex-1 overflow-y-auto p-6">
          <div className="max-w-7xl w-full mx-auto">{children}</div>
        </main>
      </div>
    </div>
  );
}
