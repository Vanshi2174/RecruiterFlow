import React, { useEffect, useState } from 'react';
import { CheckCircle2, Mail, ShieldCheck, Zap } from 'lucide-react';
import { api } from '../api/client';
import type { GmailStatus } from '../types';
import { PageHeader } from '../components/PageHeader';
import { StatusBadge } from '../components/StatusBadge';

export const GmailIntegrationPage: React.FC = () => {
  const [status, setStatus] = useState<GmailStatus | null>(null);
  const [email, setEmail] = useState('');
  const [appPassword, setAppPassword] = useState('');
  const [adminBcc, setAdminBcc] = useState('');
  const [defaultCc, setDefaultCc] = useState('');
  const [dailyLimit, setDailyLimit] = useState('30');
  const [delaySeconds, setDelaySeconds] = useState('3');
  const [defaultMode, setDefaultMode] = useState('TEST');
  const [feedback, setFeedback] = useState<{ ok: boolean; text: string } | null>(null);
  const [busy, setBusy] = useState(false);

  const load = async () => {
    const [g, s] = await Promise.all([api.getGmailStatus(), api.getSettings()]);
    setStatus(g);
    setEmail(g.email || '');
    setDailyLimit(String(g.dailyLimit));
    setDelaySeconds(String(g.delaySeconds));
    setDefaultMode(g.defaultMode || 'TEST');
    const bccSetting = s.settings.find((x) => x.key === 'outreach.admin_bcc');
    const ccSetting = s.settings.find((x) => x.key === 'outreach.default_cc');
    setAdminBcc(bccSetting?.value || '');
    setDefaultCc(ccSetting?.value || '');
  };

  useEffect(() => {
    load();
  }, []);

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setFeedback(null);
    try {
      const payload: Record<string, string> = {
        'gmail.email': email,
        'outreach.admin_bcc': adminBcc,
        'outreach.default_cc': defaultCc,
        'outreach.daily_limit': dailyLimit,
        'outreach.delay_seconds': delaySeconds,
        'outreach.default_mode': defaultMode,
      };
      if (appPassword.trim()) {
        payload['gmail.app_password'] = appPassword.trim();
      }
      const updated = await api.saveGmailConfig(payload);
      setStatus(updated);
      setAppPassword('');
      setFeedback({ ok: true, text: 'Gmail SMTP/IMAP settings saved cleanly.' });
    } catch (err: unknown) {
      setFeedback({ ok: false, text: err instanceof Error ? err.message : 'Save failed' });
    } finally {
      setBusy(false);
    }
  };

  const handleTest = async () => {
    setBusy(true);
    setFeedback(null);
    try {
      const res = await api.testGmail();
      setFeedback({
        ok: res.success,
        text: res.success
          ? `Authenticated successfully over ${res.transportUsed}!`
          : res.errorMessage || 'SMTP handshake failed.',
      });
    } catch (err: unknown) {
      setFeedback({ ok: false, text: err instanceof Error ? err.message : 'Test failed' });
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-8">
      <PageHeader
        eyebrow="Integrations · Gmail SMTP & IMAP"
        title="Gmail Account & Transport Setup"
        description="Configure your Google App Password for outbound SMTP outreach (port 587 STARTTLS with 465 SSL fallback) and read-only IMAP reply synchronization (port 993)."
        actions={
          <button onClick={handleTest} disabled={busy} className="rf-pill-secondary">
            <Zap className="h-4 w-4 text-accent" />
            Test SMTP connection
          </button>
        }
      />

      {feedback && (
        <div
          className={`rounded-2xl border px-5 py-3.5 text-sm ${
            feedback.ok
              ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
              : 'border-rose-200 bg-rose-50 text-rose-700'
          }`}
        >
          {feedback.text}
        </div>
      )}

      <div className="grid gap-6 lg:grid-cols-12">
        <form onSubmit={handleSave} className="rf-card p-7 lg:col-span-7 space-y-5">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-3">
              <span className="flex h-11 w-11 items-center justify-center rounded-2xl bg-[#EEF4FF] text-accent">
                <Mail className="h-5 w-5" />
              </span>
              <div>
                <h2 className="font-serif text-2xl font-medium text-navy">SMTP &amp; IMAP Credentials</h2>
                <p className="text-xs text-slate-500">Use a 16-character Google App Password (2-Step Verification required)</p>
              </div>
            </div>
            {status && <StatusBadge value={status.configured ? 'APPROVED' : 'TEST'} label={status.configured ? 'Configured' : 'Test Mode'} />}
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="mb-1.5 block text-xs font-medium text-slate-600">Gmail Address</label>
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="recruiter.desk@gmail.com"
                className="rf-input"
              />
            </div>
            <div>
              <label className="mb-1.5 block text-xs font-medium text-slate-600">Google App Password</label>
              <input
                type="password"
                value={appPassword}
                onChange={(e) => setAppPassword(e.target.value)}
                placeholder={status?.configured ? 'Leave blank to keep existing' : 'abcd efgh ijkl mnop'}
                className="rf-input"
              />
            </div>
            <div>
              <label className="mb-1.5 block text-xs font-medium text-slate-600">Default Team Lead CC</label>
              <input
                type="email"
                value={defaultCc}
                onChange={(e) => setDefaultCc(e.target.value)}
                placeholder="teamlead@company.com"
                className="rf-input"
              />
            </div>
            <div>
              <label className="mb-1.5 block text-xs font-medium text-slate-600">Authorized Admin BCC</label>
              <input
                type="email"
                value={adminBcc}
                onChange={(e) => setAdminBcc(e.target.value)}
                placeholder="admin@company.com"
                className="rf-input"
              />
            </div>
            <div>
              <label className="mb-1.5 block text-xs font-medium text-slate-600">Daily Email Limit (24h)</label>
              <input
                type="number"
                min={1}
                max={250}
                value={dailyLimit}
                onChange={(e) => setDailyLimit(e.target.value)}
                className="rf-input"
              />
            </div>
            <div>
              <label className="mb-1.5 block text-xs font-medium text-slate-600">Delay Between Sends (seconds)</label>
              <input
                type="number"
                min={0}
                max={30}
                value={delaySeconds}
                onChange={(e) => setDelaySeconds(e.target.value)}
                className="rf-input"
              />
            </div>
          </div>

          <div>
            <label className="mb-1.5 block text-xs font-medium text-slate-600">Default Dispatch Mode</label>
            <select value={defaultMode} onChange={(e) => setDefaultMode(e.target.value)} className="rf-input max-w-xs">
              <option value="TEST">TEST (Safe Simulation &amp; Audit Log)</option>
              <option value="LIVE">LIVE (Real Gmail SMTP Delivery)</option>
            </select>
          </div>

          <button type="submit" disabled={busy} className="rf-pill-primary">
            Save Gmail Configuration
          </button>
        </form>

        <div className="rf-card p-7 lg:col-span-5 space-y-4">
          <div className="flex items-center gap-2.5">
            <ShieldCheck className="h-5 w-5 text-accent" />
            <h3 className="font-serif text-xl font-medium text-navy">Transport Architecture</h3>
          </div>
          <div className="rounded-2xl bg-[#EEF4FF] p-4 text-xs leading-relaxed text-[#1E293B] space-y-2">
            <p><strong>Outbound SMTP:</strong> {status?.smtpHost}</p>
            <p><strong>Inbound IMAP:</strong> {status?.imapHost}</p>
            <p><strong>Attachment Sanitizer:</strong> Timestamped ASCII PDF filenames prevent Gmail preview caching and &ldquo;noname&rdquo; issues.</p>
          </div>
          <ul className="space-y-2.5 text-sm text-slateMuted">
            <li className="flex items-start gap-2">
              <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-accent" />
              <span>Automatic fallback from port 587 STARTTLS to port 465 SSL when networks block STARTTLS.</span>
            </li>
            <li className="flex items-start gap-2">
              <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-accent" />
              <span>Every sent email captures its SMTP `Message-ID` so follow-ups thread directly inside Gmail.</span>
            </li>
          </ul>
        </div>
      </div>
    </div>
  );
};
