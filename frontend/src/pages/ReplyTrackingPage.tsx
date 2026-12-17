import React, { useEffect, useState } from 'react';
import { Inbox, RefreshCw, Sparkles } from 'lucide-react';
import { api } from '../api/client';
import type { EmailHistory, ReplyItem } from '../types';
import { PageHeader } from '../components/PageHeader';
import { StatusBadge } from '../components/StatusBadge';

export const ReplyTrackingPage: React.FC = () => {
  const [replies, setReplies] = useState<ReplyItem[]>([]);
  const [sentEmails, setSentEmails] = useState<EmailHistory[]>([]);
  const [syncMessage, setSyncMessage] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = async () => {
    const [rList, eList] = await Promise.all([
      api.listReplies(),
      api.listOutreachHistory({ status: 'SENT' }),
    ]);
    setReplies(rList);
    setSentEmails(eList.filter((e) => !e.replied));
  };

  useEffect(() => {
    load();
  }, []);

  const handleSync = async () => {
    setBusy(true);
    setSyncMessage(null);
    try {
      const res = await api.syncReplies();
      setSyncMessage(res.message);
      setReplies(res.replies);
      await load();
    } finally {
      setBusy(false);
    }
  };

  const handleSimulateReply = async (emailHistoryId: number) => {
    setBusy(true);
    try {
      await api.simulateReply(
        emailHistoryId,
        '',
        'Thanks for sending over the profile! We would like to schedule a technical screening call this week.'
      );
      setSyncMessage('Simulated recruiter reply recorded and outreach marked as replied.');
      await load();
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-8">
      <PageHeader
        eyebrow="AI & Outreach · Gmail IMAP"
        title="Reply Detection & Conversations"
        description="Synchronize incoming recruiter responses via Gmail IMAPS (read-only) starting from your oldest unreplied outreach date, and track conversation threads."
        actions={
          <button onClick={handleSync} disabled={busy} className="rf-pill-primary">
            <RefreshCw className={`h-4 w-4 ${busy ? 'animate-spin' : ''}`} />
            Sync Gmail IMAP Inbox
          </button>
        }
      />

      {syncMessage && (
        <div className="rounded-2xl border border-blue-200 bg-[#EEF4FF] px-5 py-3.5 text-sm text-navy">
          {syncMessage}
        </div>
      )}

      {/* Replies Thread List */}
      <div className="space-y-4">
        {replies.length === 0 ? (
          <div className="rf-card p-10 text-center space-y-3">
            <Inbox className="mx-auto h-8 w-8 text-accent" />
            <p className="text-sm text-slateMuted">
              No recruiter replies synced yet. Run <strong>Sync Gmail IMAP Inbox</strong> or test reply tracking with a
              sent email below.
            </p>
          </div>
        ) : (
          replies.map((r) => (
            <div key={r.id} className="rf-card p-6 space-y-3">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <div className="flex items-center gap-2">
                    <h3 className="font-serif text-xl font-medium text-navy">{r.replySubject}</h3>
                    <StatusBadge value="REPLIED" label="Replied" />
                  </div>
                  <p className="mt-1 text-xs text-slate-500">
                    From: <strong>{r.senderName}</strong> &lt;{r.senderEmail}&gt; · Candidate:{' '}
                    <strong>{r.candidateName}</strong>
                  </p>
                </div>
                <span className="text-xs text-slate-400">
                  Received {new Date(r.receivedAt).toLocaleString()}
                </span>
              </div>
              <div className="rounded-xl bg-[#EEF4FF] p-4 text-sm text-[#1E293B]">{r.bodyPreview || r.snippet}</div>
              <p className="text-[11px] text-slate-400">
                Original Thread: {r.originalSubject} · IMAP Message-ID: {r.imapMessageId}
              </p>
            </div>
          ))
        )}
      </div>

      {/* Awaiting Reply (with safe test simulation) */}
      {sentEmails.length > 0 && (
        <div className="rf-card p-6 space-y-3">
          <h2 className="font-serif text-xl font-medium text-navy">Sent Outreach Awaiting Reply ({sentEmails.length})</h2>
          <div className="space-y-2.5">
            {sentEmails.map((eh) => (
              <div key={eh.id} className="flex flex-col gap-2 rounded-xl border border-slate-100 bg-[#F9FBFE] p-3.5 sm:flex-row sm:items-center sm:justify-between">
                <div>
                  <p className="text-sm font-medium text-navy">{eh.recruiterName} ({eh.recruiterEmail})</p>
                  <p className="text-xs text-slate-500">{eh.subject}</p>
                </div>
                <button
                  onClick={() => handleSimulateReply(eh.id)}
                  disabled={busy}
                  className="rf-pill-secondary px-3.5 py-1.5 text-xs shrink-0"
                >
                  <Sparkles className="h-3.5 w-3.5 text-accent" /> Simulate Reply (Test)
                </button>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};
