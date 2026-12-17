import React, { useEffect, useState } from 'react';
import { CheckCircle2, Paperclip, Send, Sparkles } from 'lucide-react';
import { api } from '../api/client';
import type { Candidate, EmailHistory, JobPost } from '../types';
import { PageHeader } from '../components/PageHeader';
import { StatusBadge } from '../components/StatusBadge';

export const EmailOutreachPage: React.FC = () => {
  const [candidates, setCandidates] = useState<Candidate[]>([]);
  const [jobs, setJobs] = useState<JobPost[]>([]);
  const [history, setHistory] = useState<EmailHistory[]>([]);
  const [candidateId, setCandidateId] = useState('');
  const [jobPostId, setJobPostId] = useState('');
  const [mode, setMode] = useState<'TEST' | 'LIVE'>('TEST');
  const [approvedToSend, setApprovedToSend] = useState(false);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = async () => {
    const [cList, jList, hList] = await Promise.all([
      api.listCandidates(),
      api.listJobs({ status: 'RELEVANT' }),
      api.listOutreachHistory(),
    ]);
    setCandidates(cList);
    setJobs(jList);
    setHistory(hList);
    if (!candidateId && cList.length > 0) setCandidateId(String(cList[0].id));
    if (!jobPostId && jList.length > 0) setJobPostId(String(jList[0].id));
  };

  useEffect(() => {
    load();
  }, []);

  const handlePrepare = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!candidateId || !jobPostId) return;
    setBusy(true);
    setError(null);
    setFeedback(null);
    try {
      const draft = await api.prepareOutreach({
        candidateId: Number(candidateId),
        jobPostId: Number(jobPostId),
        mode,
      });
      setFeedback(`Prepared personalized draft for ${draft.recruiterEmail} with top skills: ${draft.matchedKeywords.join(', ')}.`);
      await load();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Unable to prepare outreach draft');
    } finally {
      setBusy(false);
    }
  };

  const handleApproveAndSend = async (ids: number[]) => {
    if (!approvedToSend) {
      setError('Please check the manual operator approval confirmation before sending.');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await api.sendOutreach({ emailHistoryIds: ids, mode, approved: true });
      setFeedback(`Dispatched ${ids.length} email(s) in ${mode} mode.`);
      setApprovedToSend(false);
      await load();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Send failed');
    } finally {
      setBusy(false);
    }
  };

  const pendingIds = history.filter((h) => h.status === 'PENDING_APPROVAL').map((h) => h.id);

  return (
    <div className="space-y-8">
      <PageHeader
        eyebrow="AI & Outreach · Gmail SMTP"
        title="Personalized Recruiter Outreach"
        description="Build dynamic outreach drafts using the top 3 matching candidate skills, attach customized PDFs, prevent candidate-level duplicates, and approve every send."
      />

      {feedback && (
        <div className="rounded-2xl border border-emerald-200 bg-emerald-50 px-5 py-3 text-sm text-emerald-800">{feedback}</div>
      )}
      {error && (
        <div className="rounded-2xl border border-rose-200 bg-rose-50 px-5 py-3 text-sm text-rose-700">{error}</div>
      )}

      {/* Draft Builder */}
      <form onSubmit={handlePrepare} className="rf-card p-6 space-y-4">
        <div className="grid gap-4 md:grid-cols-12">
          <div className="md:col-span-4">
            <label className="mb-1.5 block text-xs font-medium text-slate-600">Candidate</label>
            <select value={candidateId} onChange={(e) => setCandidateId(e.target.value)} className="rf-input">
              {candidates.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name} — {c.primaryRole}
                </option>
              ))}
            </select>
          </div>
          <div className="md:col-span-4">
            <label className="mb-1.5 block text-xs font-medium text-slate-600">Relevant US Job Post</label>
            <select value={jobPostId} onChange={(e) => setJobPostId(e.target.value)} className="rf-input">
              {jobs.map((j) => (
                <option key={j.id} value={j.id}>
                  {j.jobRole} ({j.recruiterEmail})
                </option>
              ))}
            </select>
          </div>
          <div className="md:col-span-2">
            <label className="mb-1.5 block text-xs font-medium text-slate-600">Mode</label>
            <select value={mode} onChange={(e) => setMode(e.target.value as 'TEST' | 'LIVE')} className="rf-input">
              <option value="TEST">TEST Mode</option>
              <option value="LIVE">LIVE SMTP</option>
            </select>
          </div>
          <div className="flex items-end md:col-span-2">
            <button type="submit" disabled={busy} className="rf-pill-primary w-full">
              <Sparkles className="h-4 w-4" /> Prepare Draft
            </button>
          </div>
        </div>
      </form>

      {/* Approval Bar */}
      {pendingIds.length > 0 && (
        <div className="rf-card flex flex-col gap-4 border-blue-200 bg-[#EEF4FF]/70 p-5 sm:flex-row sm:items-center sm:justify-between">
          <label className="flex items-center gap-2.5 text-sm font-medium text-navy cursor-pointer">
            <input
              type="checkbox"
              checked={approvedToSend}
              onChange={(e) => setApprovedToSend(e.target.checked)}
              className="h-4 w-4 rounded border-slate-300 text-accent"
            />
            I have reviewed the recipient, customized PDF attachment, CC/BCC, and approve dispatch ({mode} mode).
          </label>
          <button
            onClick={() => handleApproveAndSend(pendingIds)}
            disabled={busy}
            className="rf-pill-primary shrink-0"
          >
            <Send className="h-4 w-4" />
            Approve &amp; Send All Pending ({pendingIds.length})
          </button>
        </div>
      )}

      {/* History Cards */}
      <div className="space-y-4">
        {history.map((item) => (
          <div key={item.id} className="rf-card p-6 space-y-3">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <div className="flex flex-wrap items-center gap-2">
                  <h3 className="font-serif text-xl font-medium text-navy">{item.subject}</h3>
                  <StatusBadge value={item.sendMode} />
                  <StatusBadge value={item.replied ? 'REPLIED' : item.status} />
                </div>
                <p className="mt-1 text-xs text-slate-500">
                  To: <strong>{item.recruiterName}</strong> &lt;{item.recruiterEmail}&gt; · Candidate:{' '}
                  <strong>{item.candidateName}</strong>
                  {item.ccEmails && <> · CC: {item.ccEmails}</>}
                </p>
              </div>
              {item.status === 'PENDING_APPROVAL' && (
                <button
                  onClick={() => handleApproveAndSend([item.id])}
                  disabled={busy}
                  className="rf-pill-primary px-4 py-1.5 text-xs"
                >
                  <CheckCircle2 className="h-3.5 w-3.5" /> Send Now
                </button>
              )}
            </div>

            {item.aiHook && (
              <div className="rounded-xl bg-[#EEF4FF] p-3.5 text-xs text-[#1E293B]">
                <strong>AI Personalized Hook:</strong> {item.aiHook}
              </div>
            )}

            <pre className="whitespace-pre-wrap rounded-xl bg-[#F8FAFC] p-4 font-sans text-xs leading-relaxed text-slate-700">
              {item.bodyText}
            </pre>

            <div className="flex flex-wrap items-center justify-between gap-3 text-[11px] text-slate-500">
              <div className="flex flex-wrap items-center gap-3">
                {item.attachmentFilename && (
                  <span className="inline-flex items-center gap-1 rounded-full bg-slate-100 px-2.5 py-1">
                    <Paperclip className="h-3 w-3" /> {item.attachmentFilename}
                  </span>
                )}
                {item.matchedKeywords.map((kw) => (
                  <span key={kw} className="rounded-full border border-slate-200 px-2.5 py-0.5">
                    {kw}
                  </span>
                ))}
              </div>
              <div>
                {item.sentAt
                  ? `Sent ${new Date(item.sentAt).toLocaleString()} · Message-ID: ${item.smtpMessageId || 'N/A'}`
                  : item.errorMessage || 'Awaiting manual approval'}
              </div>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
};
