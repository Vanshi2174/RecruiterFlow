import React, { useEffect, useState } from 'react';
import { BarChart3, Download } from 'lucide-react';
import { api } from '../api/client';
import type { AnalyticsData, Candidate } from '../types';
import { PageHeader } from '../components/PageHeader';

export const AnalyticsReportsPage: React.FC = () => {
  const [analytics, setAnalytics] = useState<AnalyticsData | null>(null);
  const [candidates, setCandidates] = useState<Candidate[]>([]);
  const [candidateId, setCandidateId] = useState('');
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');

  const load = async () => {
    const [candList, data] = await Promise.all([
      api.listCandidates(),
      api.getAnalytics({
        candidateId: candidateId ? Number(candidateId) : undefined,
        fromDate: fromDate ? new Date(fromDate).toISOString() : undefined,
        toDate: toDate ? new Date(toDate + 'T23:59:59').toISOString() : undefined,
      }),
    ]);
    setCandidates(candList);
    setAnalytics(data);
  };

  useEffect(() => {
    load();
  }, [candidateId, fromDate, toDate]);

  const reportUrl = () => {
    const qs = new URLSearchParams();
    if (candidateId) qs.set('candidateId', candidateId);
    if (fromDate) qs.set('fromDate', new Date(fromDate).toISOString());
    if (toDate) qs.set('toDate', new Date(toDate + 'T23:59:59').toISOString());
    return `/api/v1/analytics/report.html?${qs.toString()}`;
  };

  return (
    <div className="space-y-8">
      <PageHeader
        eyebrow="Insights · Analytics & Reports"
        title="Pipeline Performance & HTML Export"
        description="Analyze discovery efficiency, recruiter email verification, outreach dispatch, follow-ups due, and reply conversions across candidates and date ranges."
        actions={
          <a href={reportUrl()} className="rf-pill-primary">
            <Download className="h-4 w-4" />
            Download HTML Report
          </a>
        }
      />

      {/* Filters */}
      <div className="rf-card grid gap-4 p-5 sm:grid-cols-3">
        <div>
          <label className="mb-1 block text-xs font-medium text-slate-600">Candidate Filter</label>
          <select value={candidateId} onChange={(e) => setCandidateId(e.target.value)} className="rf-input">
            <option value="">All Candidates</option>
            {candidates.map((c) => (
              <option key={c.id} value={c.id}>{c.name}</option>
            ))}
          </select>
        </div>
        <div>
          <label className="mb-1 block text-xs font-medium text-slate-600">From Date</label>
          <input type="date" value={fromDate} onChange={(e) => setFromDate(e.target.value)} className="rf-input" />
        </div>
        <div>
          <label className="mb-1 block text-xs font-medium text-slate-600">To Date</label>
          <input type="date" value={toDate} onChange={(e) => setToDate(e.target.value)} className="rf-input" />
        </div>
      </div>

      {analytics && (
        <>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            {[
              { label: 'Total Jobs Discovered', value: analytics.totalJobsDiscovered },
              { label: 'Relevant Jobs', value: analytics.relevantJobs + analytics.processedJobs },
              { label: 'Rejected Jobs', value: analytics.rejectedJobs },
              { label: 'Recruiters Collected', value: analytics.recruitersCollected },
              { label: 'Valid Email Addresses', value: analytics.validEmails },
              { label: 'Emails Sent', value: analytics.emailsSent },
              { label: 'Failed / Pending Outreach', value: `${analytics.failedEmails} / ${analytics.pendingOutreach}` },
              { label: 'Follow-ups Due / Sent', value: `${analytics.followUpsDue} / ${analytics.followUpsSent}` },
              { label: 'Replies Received', value: analytics.repliesReceived },
              { label: 'Outreach Reply Rate', value: `${analytics.replyRatePercent}%` },
              { label: 'Live Collected Jobs', value: analytics.liveJobsCount },
              { label: 'Demo Sample Jobs', value: analytics.demoJobsCount },
            ].map((stat) => (
              <div key={stat.label} className="rf-card p-5">
                <p className="text-xs font-medium text-slate-500">{stat.label}</p>
                <p className="mt-2 font-serif text-3xl font-medium text-navy">{stat.value}</p>
              </div>
            ))}
          </div>

          <div className="rf-card p-6">
            <div className="mb-4 flex items-center gap-2">
              <BarChart3 className="h-5 w-5 text-accent" />
              <h2 className="font-serif text-2xl font-medium text-navy">Candidate Outreach Breakdown</h2>
            </div>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-slate-200 text-xs uppercase text-slate-500">
                  <tr>
                    <th className="py-3 pr-4">Candidate</th>
                    <th className="py-3 pr-4">Primary Role</th>
                    <th className="py-3 pr-4">Emails Sent</th>
                    <th className="py-3 pr-4">Follow-Ups Sent</th>
                    <th className="py-3 pr-4">Replies Received</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {analytics.candidateBreakdown.map((cb) => (
                    <tr key={cb.candidateId}>
                      <td className="py-3 pr-4 font-medium text-navy">{cb.candidateName}</td>
                      <td className="py-3 pr-4 text-slate-600">{cb.primaryRole}</td>
                      <td className="py-3 pr-4">{cb.emailsSent}</td>
                      <td className="py-3 pr-4">{cb.followUpsSent}</td>
                      <td className="py-3 pr-4 font-medium text-emerald-700">{cb.repliesReceived}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}
    </div>
  );
};
