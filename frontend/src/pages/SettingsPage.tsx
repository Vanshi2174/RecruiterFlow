import React, { useEffect, useState } from 'react';
import { Save, Settings } from 'lucide-react';
import { api } from '../api/client';
import type { IntegrationSetting } from '../types';
import { PageHeader } from '../components/PageHeader';
import { StatusBadge } from '../components/StatusBadge';

export const SettingsPage: React.FC = () => {
  const [settings, setSettings] = useState<IntegrationSetting[]>([]);
  const [drafts, setDrafts] = useState<Record<string, string>>({});
  const [geminiReady, setGeminiReady] = useState(false);
  const [savedMsg, setSavedMsg] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const load = async () => {
    const res = await api.getSettings();
    setSettings(res.settings);
    setGeminiReady(res.geminiConfigured);
    const map: Record<string, string> = {};
    res.settings.forEach((s) => {
      map[s.key] = s.value || '';
    });
    setDrafts(map);
  };

  useEffect(() => {
    load();
  }, []);

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setSavedMsg(null);
    try {
      const res = await api.updateSettings(drafts);
      setSettings(res.settings);
      setGeminiReady(res.geminiConfigured);
      setSavedMsg('All application & integration settings saved to MySQL.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-8">
      <PageHeader
        eyebrow="System · Configuration"
        title="Application & Filter Settings"
        description="Manage Gemini AI API configuration, strict filtering exclusion lists, non-US indicators, JD technology keywords, and outreach guardrails."
        actions={
          <StatusBadge
            value={geminiReady ? 'APPROVED' : 'DRAFT'}
            label={geminiReady ? 'Gemini API Configured' : 'Gemini Fallback Active'}
          />
        }
      />

      {savedMsg && (
        <div className="rounded-2xl border border-emerald-200 bg-emerald-50 px-5 py-3 text-sm text-emerald-800">
          {savedMsg}
        </div>
      )}

      <form onSubmit={handleSave} className="rf-card p-6 space-y-5">
        <div className="flex items-center gap-2 border-b border-slate-100 pb-3">
          <Settings className="h-5 w-5 text-accent" />
          <h2 className="font-serif text-2xl font-medium text-navy">Configurable Rules &amp; Keys</h2>
        </div>

        <div className="space-y-4">
          {settings.map((s) => {
            const isLongList = (drafts[s.key] || '').length > 70;
            return (
              <div key={s.key} className="grid gap-2 rounded-xl border border-slate-100 bg-[#F9FBFE] p-4 sm:grid-cols-12 sm:items-start">
                <div className="sm:col-span-4">
                  <p className="font-mono text-xs font-semibold text-navy">{s.key}</p>
                  <div className="mt-1 flex items-center gap-2">
                    <span className="text-[11px] uppercase tracking-wider text-slate-400">{s.category}</span>
                    <StatusBadge value={s.status === 'VERIFIED' || s.status === 'CONFIGURED' ? 'APPROVED' : 'DRAFT'} label={s.status} />
                  </div>
                </div>
                <div className="sm:col-span-8">
                  {isLongList ? (
                    <textarea
                      rows={3}
                      value={drafts[s.key] ?? ''}
                      onChange={(e) => setDrafts({ ...drafts, [s.key]: e.target.value })}
                      className="rf-input font-mono text-xs"
                    />
                  ) : (
                    <input
                      type={s.secret ? 'password' : 'text'}
                      value={drafts[s.key] ?? ''}
                      onChange={(e) => setDrafts({ ...drafts, [s.key]: e.target.value })}
                      className="rf-input"
                    />
                  )}
                </div>
              </div>
            );
          })}
        </div>

        <button type="submit" disabled={busy} className="rf-pill-primary">
          <Save className="h-4 w-4" />
          {busy ? 'Saving...' : 'Save Settings'}
        </button>
      </form>
    </div>
  );
};
