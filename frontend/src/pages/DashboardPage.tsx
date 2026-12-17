import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight,
  Briefcase,
  CheckCircle2,
  Inbox,
  Linkedin,
  Mail,
  Repeat,
  Send,
  Sparkles,
  UserCheck,
} from 'lucide-react';
import { api } from '../api/client';
import type { DashboardData } from '../types';
import { PageHeader } from '../components/PageHeader';
import { StatusBadge } from '../components/StatusBadge';

export const DashboardPage: React.FC = () => {
  const [data, setData] = useState<DashboardData | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    try {
      const res = await api.getDashboard();
      setData(res);
      setError(null);
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : 'Failed to load dashboard');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  if (loading && !data) {
    return <div className="py-16 text-center text-sm text-slateMuted">Loading workspace metrics...</div>;
  }

  if (error && !data) {
    return (
      <div className="rf-card p-8 text-center">
        <p className="text-sm text-rose-600">{error}</p>
        <button onClick={load} className="rf-pill-primary mt-4">
          Retry
        </button>
      </div>
    );
  }

  const a = data!.analytics;

  return (
    <div className="space-y-8">
      <PageHeader
        eyebrow="Workspace · Main Dashboard"
        title="Recruitment & Outreach Command"
        description="Monitor US 24-hour C2C job discovery, strict spam filtering, AI resume customization, and Gmail outreach pipelines in one quiet workspace."
        actions={
          <>
            <Link to="/jobs" className="rf-pill-secondary">
              Run job discovery
            </Link>
            <Link to="/outreach" className="rf-pill-primary">
              Review outreach queue
              <ArrowRight className="h-4 w-4" />
            </Link>
          </>
        }
      />

      {/* Integration Status Strip */}
      <div className="grid gap-4 sm:grid-cols-3">
        <Link to="/linkedin" className="rf-card flex items-center justify-between p-4 transition hover:border-blue-200">
          <div className="flex items-center gap-3">
            <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#EEF4FF] text-accent">
              <Linkedin className="h-5 w-5" />
            </span>
            <div>
              <p className="text-sm font-semibold text-navy">LinkedIn Session</p>
              <p className="text-xs text-slate-500">
                {data!.linkedinConnected ? 'Authorized Playwright cookies active' : 'Demo mode until connected'}
              </p>
            </div>
          </div>
          <StatusBadge value={data!.linkedinConnected ? 'APPROVED' : 'DRAFT'} label={data!.linkedinConnected ? 'Connected' : 'Setup Needed'} />
        </Link>

        <Link to="/gmail" className="rf-card flex items-center justify-between p-4 transition hover:border-blue-200">
          <div className="flex items-center gap-3">
            <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#EEF4FF] text-accent">
              <Mail className="h-5 w-5" />
            </span>
            <div>
              <p className="text-sm font-semibold text-navy">Gmail SMTP &amp; IMAP</p>
              <p className="text-xs text-slate-500">
                {data!.gmailConfigured ? 'App password configured' : 'Test mode active'}
              </p>
            </div>
          </div>
          <StatusBadge value={data!.gmailConfigured ? 'APPROVED' : 'TEST'} label={data!.gmailConfigured ? 'Configured' : 'Test Mode'} />
        </Link>

        <Link to="/settings" className="rf-card flex items-center justify-between p-4 transition hover:border-blue-200">
          <div className="flex items-center gap-3">
            <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#EEF4FF] text-accent">
              <Sparkles className="h-5 w-5" />
            </span>
            <div>
              <p className="text-sm font-semibold text-navy">Gemini AI Engine</p>
              <p className="text-xs text-slate-500">
                {data!.geminiConfigured ? 'Live Gemini API active' : 'Local factual fallback active'}
              </p>
            </div>
          </div>
          <StatusBadge value={data!.geminiConfigured ? 'APPROVED' : 'DRAFT'} label={data!.geminiConfigured ? 'Live API' : 'Fallback'} />
        </Link>
      </div>

      {/* KPI Cards */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {[
          { label: 'Jobs Discovered', value: a.totalJobsDiscovered, sub: `${a.relevantJobs + a.processedJobs} relevant · ${a.rejectedJobs} filtered`, icon: Briefcase },
          { label: 'Recruiters Collected', value: a.recruitersCollected, sub: `${a.validEmails} validated emails`, icon: UserCheck },
          { label: 'Emails Sent', value: a.emailsSent, sub: `${a.pendingOutreach} awaiting approval · ${a.failedEmails} failed`, icon: Send },
          { label: 'Replies & Follow-Ups', value: `${a.repliesReceived} (${a.replyRatePercent}%)`, sub: `${a.followUpsDue} follow-ups due now`, icon: Inbox },
        ].map((kpi) => {
          const Icon = kpi.icon;
          return (
            <div key={kpi.label} className="rf-card p-5">
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium text-slate-500">{kpi.label}</span>
                <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-[#EEF4FF] text-accent">
                  <Icon className="h-4 w-4" />
                </span>
              </div>
              <p className="mt-3 font-serif text-3xl font-medium text-navy">{kpi.value}</p>
              <p className="mt-1.5 text-xs text-slate-500">{kpi.sub}</p>
            </div>
          );
        })}
      </div>

      {/* Data Provenance Banner */}
      <div className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-blue-200/70 bg-[#EEF4FF]/70 px-5 py-3.5 text-xs text-slate-700">
        <div className="flex items-center gap-2.5">
          <CheckCircle2 className="h-4 w-4 text-accent" />
          <span>
            Data transparency: <strong>{a.liveJobsCount} live collected</strong> job posts and{' '}
            <strong>{a.demoJobsCount} demo sample</strong> posts currently in database.
          </span>
        </div>
        <Link to="/analytics" className="font-semibold text-accent hover:underline">
          View full analytics &amp; export HTML report &rarr;
        </Link>
      </div>

      {/* Two Column Recent Activity */}
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="rf-card p-6">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="font-serif text-xl font-medium text-navy">Recent Job Discoveries</h2>
            <Link to="/jobs" className="text-xs font-medium text-accent hover:underline">
              View all
            </Link>
          </div>
          <div className="space-y-3">
            {data!.recentJobs.slice(0, 5).map((job) => (
              <div key={job.id} className="rounded-xl border border-slate-100 bg-[#F9FBFE] p-3.5">
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <p className="text-sm font-semibold text-navy">{job.jobRole}</p>
                    <p className="mt-0.5 text-xs text-slate-500">
                      {job.recruiterName || 'Unknown'} · {job.companyName || 'US Staffing'} · {job.locationDetected || 'US'}
                    </p>
                  </div>
                  <div className="flex items-center gap-1.5">
                    {job.demoData && <StatusBadge value="DEMO" label="Demo" />}
                    <StatusBadge value={job.status} />
                  </div>
                </div>
                {job.rejectionReason && (
                  <p className="mt-2 text-xs text-rose-600">{job.rejectionReason}</p>
                )}
              </div>
            ))}
          </div>
        </div>

        <div className="rf-card p-6">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="font-serif text-xl font-medium text-navy">Outreach &amp; Follow-Up Activity</h2>
            <Link to="/outreach" className="text-xs font-medium text-accent hover:underline">
              Manage outreach
            </Link>
          </div>
          <div className="space-y-3">
            {data!.recentOutreach.slice(0, 5).map((item) => (
              <div key={item.id} className="rounded-xl border border-slate-100 bg-[#F9FBFE] p-3.5">
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <p className="text-sm font-semibold text-navy">{item.recruiterName} ({item.recruiterEmail})</p>
                    <p className="mt-0.5 text-xs text-slate-500">
                      Candidate: {item.candidateName} · {item.roleApplied}
                    </p>
                  </div>
                  <div className="flex items-center gap-1.5">
                    <StatusBadge value={item.sendMode} />
                    <StatusBadge value={item.replied ? 'REPLIED' : item.status} />
                  </div>
                </div>
                <div className="mt-2 flex items-center gap-3 text-[11px] text-slate-500">
                  <span className="inline-flex items-center gap-1">
                    <Repeat className="h-3 w-3" /> Follow-ups: {item.followupCount}
                  </span>
                  {item.matchedKeywords.length > 0 && (
                    <span>Skills: {item.matchedKeywords.join(', ')}</span>
                  )}
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};
