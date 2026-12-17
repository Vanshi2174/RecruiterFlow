import React, { useEffect, useState } from 'react';
import { CheckCircle2, Linkedin, RefreshCw, ShieldAlert, Unplug } from 'lucide-react';
import { api } from '../api/client';
import type { LinkedInStatus } from '../types';
import { PageHeader } from '../components/PageHeader';
import { StatusBadge } from '../components/StatusBadge';

export const LinkedInIntegrationPage: React.FC = () => {
  const [status, setStatus] = useState<LinkedInStatus | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadStatus = async () => {
    try {
      const res = await api.getLinkedInStatus();
      setStatus(res);
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : 'Unable to fetch LinkedIn status');
    }
  };

  useEffect(() => {
    loadStatus();
  }, []);

  const handleConnect = async () => {
    setBusy(true);
    setError(null);
    try {
      const res = await api.connectLinkedIn();
      setStatus(res);
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : 'Failed to start interactive setup');
    } finally {
      setBusy(false);
    }
  };

  const handleDisconnect = async () => {
    setBusy(true);
    setError(null);
    try {
      const res = await api.disconnectLinkedIn();
      setStatus(res);
    } catch (e: unknown) {
      setError(e instanceof Error ? e.message : 'Failed to disconnect');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-8">
      <PageHeader
        eyebrow="Integrations · LinkedIn"
        title="LinkedIn Session Management"
        description="Establish and reuse an authorized Playwright browser session for 24-hour US C2C post discovery—without storing LinkedIn passwords or bypassing platform security."
        actions={
          <button onClick={loadStatus} className="rf-pill-secondary">
            <RefreshCw className="h-4 w-4" />
            Refresh status
          </button>
        }
      />

      {error && (
        <div className="rounded-2xl border border-rose-200 bg-rose-50 px-5 py-3.5 text-sm text-rose-700">{error}</div>
      )}

      <div className="grid gap-6 lg:grid-cols-12">
        <div className="rf-card p-7 lg:col-span-7">
          <div className="flex items-start justify-between gap-4">
            <div className="flex items-center gap-3.5">
              <span className="flex h-12 w-12 items-center justify-center rounded-2xl bg-[#EEF4FF] text-accent">
                <Linkedin className="h-6 w-6" />
              </span>
              <div>
                <h2 className="font-serif text-2xl font-medium text-navy">Authorized Browser Session</h2>
                <p className="text-xs text-slate-500">Playwright Chromium storageState (`session.json`)</p>
              </div>
            </div>
            {status && (
              <StatusBadge
                value={status.connected ? 'APPROVED' : status.loginInProgress ? 'PENDING' : 'DRAFT'}
                label={status.connected ? 'Connected' : status.loginInProgress ? 'Login Window Open' : 'Disconnected'}
              />
            )}
          </div>

          <div className="mt-6 rounded-2xl bg-[#F7F9FC] p-5 text-sm space-y-2.5 border border-slate-100">
            <div className="flex justify-between gap-4">
              <span className="text-slate-500">Status message</span>
              <span className="font-medium text-navy text-right">{status?.message || 'Loading...'}</span>
            </div>
            <div className="flex justify-between gap-4">
              <span className="text-slate-500">Session storage file</span>
              <span className="font-mono text-xs text-slate-700 break-all text-right">{status?.sessionPath}</span>
            </div>
            <div className="flex justify-between gap-4">
              <span className="text-slate-500">Last connected</span>
              <span className="text-navy">
                {status?.lastConnectedAt ? new Date(status.lastConnectedAt).toLocaleString() : 'Never'}
              </span>
            </div>
            <div className="flex justify-between gap-4">
              <span className="text-slate-500">Last discovery sync</span>
              <span className="text-navy">
                {status?.lastSyncAt ? new Date(status.lastSyncAt).toLocaleString() : 'No live sync yet'}
              </span>
            </div>
          </div>

          <div className="mt-6 flex flex-wrap gap-3">
            <button onClick={handleConnect} disabled={busy} className="rf-pill-primary">
              <Linkedin className="h-4 w-4" />
              {status?.connected ? 'Re-authenticate Interactive Session' : 'Launch Interactive LinkedIn Login'}
            </button>
            {status?.connected && (
              <button onClick={handleDisconnect} disabled={busy} className="rf-pill-secondary text-rose-600">
                <Unplug className="h-4 w-4" />
                Disconnect Account
              </button>
            )}
          </div>
        </div>

        <div className="rf-card p-7 lg:col-span-5">
          <div className="flex items-center gap-2.5 text-navy">
            <ShieldAlert className="h-5 w-5 text-accent" />
            <h3 className="font-serif text-xl font-medium">Permitted Access &amp; Guardrails</h3>
          </div>
          <ul className="mt-4 space-y-3 text-sm text-slateMuted">
            <li className="flex items-start gap-2.5">
              <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-accent" />
              <span>
                <strong>Interactive Setup:</strong> Clicking launch opens a visible Chromium window where you enter your
                own credentials and complete any 2FA or verification prompts directly.
              </span>
            </li>
            <li className="flex items-start gap-2.5">
              <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-accent" />
              <span>
                <strong>Zero Password Storage:</strong> LinkedIn passwords are never stored in MySQL, `.env`, or logs.
                Only authenticated browser cookies are persisted locally.
              </span>
            </li>
            <li className="flex items-start gap-2.5">
              <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-accent" />
              <span>
                <strong>Demo Continuity:</strong> While disconnected, Job Discovery clearly labels sample posts as{' '}
                <em>Demo Data</em> so you can test filtering and AI resume tailoring safely.
              </span>
            </li>
          </ul>
        </div>
      </div>
    </div>
  );
};
