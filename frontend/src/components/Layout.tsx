import React, { useState } from 'react';
import { NavLink, Outlet } from 'react-router-dom';
import {
  BarChart3,
  Briefcase,
  Compass,
  FileText,
  Inbox,
  LayoutDashboard,
  Linkedin,
  Mail,
  Menu,
  Repeat,
  Send,
  Settings,
  Users,
  UserCheck,
  X,
} from 'lucide-react';

const NAV_GROUPS = [
  {
    label: 'Workspace',
    items: [
      { to: '/', label: 'Main Dashboard', icon: LayoutDashboard },
      { to: '/overview', label: 'Landing & Overview', icon: Compass },
    ],
  },
  {
    label: 'Integrations',
    items: [
      { to: '/linkedin', label: 'LinkedIn Integration', icon: Linkedin },
      { to: '/gmail', label: 'Gmail Integration', icon: Mail },
    ],
  },
  {
    label: 'Discovery & Talent',
    items: [
      { to: '/jobs', label: 'Job Discovery', icon: Briefcase },
      { to: '/recruiters', label: 'Recruiter Management', icon: UserCheck },
      { to: '/candidates', label: 'Candidate Management', icon: Users },
    ],
  },
  {
    label: 'AI & Outreach',
    items: [
      { to: '/resumes', label: 'Resume Customization', icon: FileText },
      { to: '/outreach', label: 'Email Outreach', icon: Send },
      { to: '/followups', label: 'Follow-up Management', icon: Repeat },
      { to: '/replies', label: 'Reply Tracking', icon: Inbox },
    ],
  },
  {
    label: 'Insights & System',
    items: [
      { to: '/analytics', label: 'Analytics & Reports', icon: BarChart3 },
      { to: '/settings', label: 'Application Settings', icon: Settings },
    ],
  },
];

export const Layout: React.FC = () => {
  const [mobileOpen, setMobileOpen] = useState(false);

  const navContent = (
    <div className="flex h-full flex-col px-4 py-6">
      <div className="mb-7 flex items-center justify-between px-2">
        <NavLink to="/" className="flex items-center gap-2.5" onClick={() => setMobileOpen(false)}>
          <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-[#EEF4FF] text-accent">
            <Send className="h-4 w-4" />
          </span>
          <div>
            <span className="font-serif text-xl font-medium tracking-tight text-navy">RecruitFlow</span>
            <p className="text-[10px] font-medium uppercase tracking-widest text-slate-400">C2C Automation</p>
          </div>
        </NavLink>
        <button
          className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 lg:hidden"
          onClick={() => setMobileOpen(false)}
          aria-label="Close navigation"
        >
          <X className="h-5 w-5" />
        </button>
      </div>

      <nav className="flex-1 space-y-6 overflow-y-auto pr-1">
        {NAV_GROUPS.map((group) => (
          <div key={group.label}>
            <p className="mb-2 px-3 text-[10px] font-semibold uppercase tracking-[0.12em] text-slate-400">
              {group.label}
            </p>
            <div className="space-y-1">
              {group.items.map((item) => {
                const Icon = item.icon;
                return (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    end={item.to === '/'}
                    onClick={() => setMobileOpen(false)}
                    className={({ isActive }) =>
                      `flex items-center gap-3 rounded-xl px-3 py-2 text-[13.5px] font-medium transition-all ${
                        isActive
                          ? 'bg-[#EEF4FF] text-[#3563E9]'
                          : 'text-slate-600 hover:bg-slate-100/80 hover:text-navy'
                      }`
                    }
                  >
                    <Icon className="h-4 w-4 shrink-0" />
                    <span>{item.label}</span>
                  </NavLink>
                );
              })}
            </div>
          </div>
        ))}
      </nav>

      <div className="mt-6 rounded-2xl border border-slate-200/80 bg-[#F7F9FC] p-3.5 text-xs text-slateMuted">
        <p className="font-medium text-navy">Single-Operator Mode</p>
        <p className="mt-1 leading-relaxed text-slate-500">
          Direct workspace access enabled. External LinkedIn &amp; Gmail links are managed separately.
        </p>
      </div>
    </div>
  );

  return (
    <div className="min-h-screen bg-canvas text-navy">
      {/* Desktop sidebar */}
      <aside className="fixed inset-y-0 left-0 z-30 hidden w-64 border-r border-slate-200/80 bg-white lg:block">
        {navContent}
      </aside>

      {/* Mobile drawer */}
      {mobileOpen && (
        <div className="fixed inset-0 z-40 flex lg:hidden">
          <div className="fixed inset-0 bg-slate-900/20 backdrop-blur-xs" onClick={() => setMobileOpen(false)} />
          <aside className="relative z-50 w-72 bg-white shadow-xl">{navContent}</aside>
        </div>
      )}

      {/* Main Content */}
      <div className="lg:pl-64">
        <header className="sticky top-0 z-20 flex h-16 items-center justify-between border-b border-slate-200/70 bg-white/85 px-4 backdrop-blur-md sm:px-8">
          <div className="flex items-center gap-3">
            <button
              className="rounded-lg border border-slate-200 p-2 text-slate-600 hover:bg-slate-50 lg:hidden"
              onClick={() => setMobileOpen(true)}
              aria-label="Open navigation"
            >
              <Menu className="h-4 w-4" />
            </button>
            <span className="hidden text-xs font-medium text-slate-500 sm:inline">
              US C2C Recruitment &amp; Outreach Automation
            </span>
          </div>
          <div className="flex items-center gap-3">
            <NavLink to="/overview" className="text-xs font-medium text-slate-600 hover:text-navy">
              Overview
            </NavLink>
            <NavLink to="/jobs" className="rf-pill-primary py-1.5 px-4 text-xs">
              Discover Jobs
            </NavLink>
          </div>
        </header>

        <main className="mx-auto max-w-7xl px-4 py-8 sm:px-8">
          <Outlet />
        </main>
      </div>
    </div>
  );
};
