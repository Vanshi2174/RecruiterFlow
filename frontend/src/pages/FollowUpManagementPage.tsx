import React, { useEffect, useState } from 'react';
import { CheckCircle2, Repeat, Send, Sparkles } from 'lucide-react';
import { api } from '../api/client';
import type { EmailHistory, FollowUp } from '../types';
import { PageHeader } from '../components/PageHeader';
import { StatusBadge } from '../components/StatusBadge';

export const FollowUpManagementPage: React.FC = () => {
  const [intervalDays, setIntervalDays] = useState(7);
  const [dueEmails, setDueEmails] = useState<EmailHistory[]>([]);
  const [followUps, setFollowUps] = useState<FollowUp[]>([]);
  const [mode, setMode] = useState<'TEST' | 'LIVE'>('TEST');
  const [approved, setApproved] = useState(false);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = async (days = intervalDays) => {
    const [due, list] = await Promise.all([api.getDueFollowUps(days), api.listFollowUps()]);
    setDueEmails(due);
    setFollowUps(list);
  };

  useEffect(() => {
    load(intervalDays);
  }, [intervalDays]);

  const handlePrepare = async (emailHistoryId: number) => {
    setBusy(true);
    setError(null);
    try {
      const fu = await api.prepareFollowUp(emailHistoryId, intervalDays);
      setFeedback(`Prepared threaded follow-up "${fu.subject}" with In-Reply-To header.`);
      await load(intervalDays);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Unable to prepare follow-up');
    } finally {
      setBusy(false);
    }
  };

  const handleSend = async (ids: number[]) => {
    if (!approved) {
      setError('Please confirm manual approval before dispatching threaded follow-ups.');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await api.sendFollowUps({ followUpIds: ids, mode, approved: true });
      setFeedback(`Dispatched ${ids.length} threaded follow-up(s) in ${mode} mode.`);
      setApproved(false);
      await load(intervalDays);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to send follow-ups');
    } finally {
      setBusy(false);
    }
  };

  const pendingIds = followUps.filter((f) => f.status === 'PENDING_APPROVAL').map((f) => f.id);

  return (
    <div className="space-y-8">
      <PageHeader
        eyebrow="AI & Outreach · Threaded Follow-Ups"
        title="Follow-Up Automation"
        description="Identify unanswered outreach after a configurable interval (default 7 days), preserve Gmail conversation threads via In-Reply-To & References headers, and reattach resumes."
        actions={
          <div className="flex items-center gap-3">
            <label className="text-xs font-medium text-slate-600">Interval (Days):</label>
            <input
              type="number"
              min={1}
              max={60}
              value={intervalDays}
              onChange={(e) => setIntervalDays(Number(e.target.value) || 7)}
              className="rf-input w-20"
            />
          </div>
        }
      />

      {feedback && (
        <div className="rounded-2xl border border-emerald-200 bg-emerald-50 px-5 py-3 text-sm text-emerald-800">{feedback}</div>
      )}
      {error && (
        <div className="rounded-2xl border border-rose-200 bg-rose-50 px-5 py-3 text-sm text-rose-700">{error}</div>
      )}

      {/* Eligible Unreplied Outreach */}
      <div className="rf-card p-6 space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="font-serif text-xl font-medium text-navy">
            Eligible Unreplied Emails (&ge; {intervalDays} days old)
          </h2>
          <span className="rounded-full bg-[#EEF4FF] px-3 py-1 text-xs font-medium text-accent">
            {dueEmails.length} eligible
          </span>
        </div>

        {dueEmails.length === 0 ? (
          <p className="text-sm text-slateMuted">No sent emails are currently past the {intervalDays}-day follow-up threshold.</p>
        ) : (
          <div className="space-y-3">
            {dueEmails.map((eh) => (
              <div key={eh.id} className="flex flex-col gap-3 rounded-xl border border-slate-100 bg-[#F9FBFE] p-4 sm:flex-row sm:items-center sm:justify-between">
                <div>
                  <p className="text-sm font-semibold text-navy">{eh.subject}</p>
                  <p className="text-xs text-slate-500">
                    To: {eh.recruiterName} ({eh.recruiterEmail}) · Candidate: {eh.candidateName} · Sent{' '}
                    {eh.sentAt ? new Date(eh.sentAt).toLocaleDateString() : 'N/A'}
                  </p>
                </div>
                <button
                  onClick={() => handlePrepare(eh.id)}
                  disabled={busy}
                  className="rf-pill-primary px-4 py-1.5 text-xs shrink-0"
                >
                  <Sparkles className="h-3.5 w-3.5" /> Generate Threaded Follow-Up
                </button>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Approval Bar */}
      {pendingIds.length > 0 && (
        <div className="rf-card flex flex-col gap-4 border-blue-200 bg-[#EEF4FF]/70 p-5 sm:flex-row sm:items-center sm:justify-between">
          <label className="flex items-center gap-2.5 text-sm font-medium text-navy cursor-pointer">
            <input
              type="checkbox"
              checked={approved}
              onChange={(e) => setApproved(e.target.checked)}
              className="h-4 w-4 rounded border-slate-300 text-accent"
            />
            Approve threaded follow-up dispatch with resume reattached ({mode} mode).
          </label>
          <div className="flex items-center gap-3">
            <select value={mode} onChange={(e) => setMode(e.target.value as 'TEST' | 'LIVE')} className="rf-input w-32">
              <option value="TEST">TEST Mode</option>
              <option value="LIVE">LIVE SMTP</option>
            </select>
            <button onClick={() => handleSend(pendingIds)} disabled={busy} className="rf-pill-primary shrink-0">
              <Send className="h-4 w-4" /> Send Pending ({pendingIds.length})
            </button>
          </div>
        </div>
      )}

      {/* Prepared & Sent Follow-ups */}
      <div className="space-y-4">
        {followUps.map((f) => (
          <div key={f.id} className="rf-card p-6 space-y-3">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <div className="flex items-center gap-2">
                  <Repeat className="h-4 w-4 text-accent" />
                  <h3 className="font-serif text-xl font-medium text-navy">{f.subject}</h3>
                  <StatusBadge value={f.status} />
                </div>
                <p className="mt-1 text-xs text-slate-500">
                  To: {f.recruiterName} &lt;{f.recruiterEmail}&gt; · Candidate: {f.candidateName} · Follow-up #{f.sequenceNumber}
                </p>
              </div>
              {f.status === 'PENDING_APPROVAL' && (
                <button onClick={() => handleSend([f.id])} disabled={busy} className="rf-pill-primary px-4 py-1.5 text-xs">
                  <CheckCircle2 className="h-3.5 w-3.5" /> Approve &amp; Send
                </button>
              )}
            </div>

            <div className="rounded-xl bg-[#EEF4FF] p-3 text-xs text-[#1E293B] space-y-1">
              <p><strong>In-Reply-To:</strong> <code>{f.inReplyToHeader || '(none)'}</code></p>
              <p><strong>References:</strong> <code>{f.referencesHeader || '(none)'}</code></p>
            </div>

            <pre className="whitespace-pre-wrap rounded-xl bg-[#F8FAFC] p-4 font-sans text-xs leading-relaxed text-slate-700">
              {f.bodyText}
            </pre>
          </div>
        ))}
      </div>
    </div>
  );
};
