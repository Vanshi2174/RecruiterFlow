import React, { useEffect, useState } from 'react';
import { CheckCircle2, Edit3, ExternalLink, Plus, Search, Trash2 } from 'lucide-react';
import { api } from '../api/client';
import type { Recruiter } from '../types';
import { PageHeader } from '../components/PageHeader';
import { StatusBadge } from '../components/StatusBadge';

export const RecruiterManagementPage: React.FC = () => {
  const [recruiters, setRecruiters] = useState<Recruiter[]>([]);
  const [query, setQuery] = useState('');
  const [outreachFilter, setOutreachFilter] = useState('');
  const [verifiedFilter, setVerifiedFilter] = useState('');
  const [sortBy, setSortBy] = useState('discovered_desc');
  const [editing, setEditing] = useState<Partial<Recruiter> | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = async () => {
    const list = await api.listRecruiters({
      query: query || undefined,
      outreachStatus: outreachFilter || undefined,
      verifiedStatus: verifiedFilter || undefined,
      sortBy,
    });
    setRecruiters(list);
  };

  useEffect(() => {
    load();
  }, [outreachFilter, verifiedFilter, sortBy]);

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editing) return;
    setError(null);
    try {
      if (editing.id) {
        await api.updateRecruiter(editing.id, editing);
      } else {
        await api.createRecruiter(editing);
      }
      setEditing(null);
      await load();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Save failed');
    }
  };

  const handleVerify = async (id: number) => {
    await api.verifyRecruiterEmail(id);
    await load();
  };

  const handleDelete = async (id: number) => {
    await api.deleteRecruiter(id);
    await load();
  };

  return (
    <div className="space-y-8">
      <PageHeader
        eyebrow="Discovery & Talent · Recruiters"
        title="Recruiter Directory & Verification"
        description="Search, filter, sort, verify email addresses, and manually curate recruiter contacts with automatic duplicate prevention."
        actions={
          <button
            onClick={() =>
              setEditing({
                name: '',
                email: '',
                companyName: '',
                jobRole: '',
                linkedinProfileUrl: '',
                emailVerifiedStatus: 'UNVERIFIED',
                outreachStatus: 'PENDING',
                notes: '',
              })
            }
            className="rf-pill-primary"
          >
            <Plus className="h-4 w-4" />
            Add Recruiter
          </button>
        }
      />

      {error && (
        <div className="rounded-2xl border border-rose-200 bg-rose-50 px-5 py-3 text-sm text-rose-700">{error}</div>
      )}

      {/* Search & Filters */}
      <div className="rf-card grid gap-3 p-4 sm:grid-cols-12">
        <div className="relative sm:col-span-5">
          <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
          <input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && load()}
            placeholder="Search name, email, company, role..."
            className="rf-input pl-9"
          />
        </div>
        <div className="sm:col-span-2">
          <select value={verifiedFilter} onChange={(e) => setVerifiedFilter(e.target.value)} className="rf-input">
            <option value="">All Emails</option>
            <option value="VALID">Valid</option>
            <option value="UNVERIFIED">Unverified</option>
            <option value="INVALID">Invalid</option>
          </select>
        </div>
        <div className="sm:col-span-2">
          <select value={outreachFilter} onChange={(e) => setOutreachFilter(e.target.value)} className="rf-input">
            <option value="">All Outreach</option>
            <option value="PENDING">Pending</option>
            <option value="SENT">Sent</option>
            <option value="REPLIED">Replied</option>
            <option value="FAILED">Failed</option>
          </select>
        </div>
        <div className="sm:col-span-2">
          <select value={sortBy} onChange={(e) => setSortBy(e.target.value)} className="rf-input">
            <option value="discovered_desc">Newest First</option>
            <option value="discovered_asc">Oldest First</option>
            <option value="name_asc">Name A–Z</option>
            <option value="company_asc">Company A–Z</option>
          </select>
        </div>
        <div className="sm:col-span-1">
          <button onClick={load} className="rf-pill-secondary w-full px-3">
            Go
          </button>
        </div>
      </div>

      {/* Table */}
      <div className="rf-card overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-[#F8FAFC] text-xs font-semibold uppercase tracking-wider text-slate-500">
              <tr>
                <th className="px-5 py-3.5">Recruiter</th>
                <th className="px-5 py-3.5">Company &amp; Role</th>
                <th className="px-5 py-3.5">Email Status</th>
                <th className="px-5 py-3.5">Outreach</th>
                <th className="px-5 py-3.5">Discovered</th>
                <th className="px-5 py-3.5 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {recruiters.map((r) => (
                <tr key={r.id} className="hover:bg-slate-50/70">
                  <td className="px-5 py-4">
                    <div className="flex items-center gap-2">
                      <span className="font-medium text-navy">{r.name}</span>
                      {r.demoData && <StatusBadge value="DEMO" label="Demo" />}
                    </div>
                    <p className="text-xs text-slate-500">{r.email}</p>
                    {r.linkedinProfileUrl && (
                      <a
                        href={r.linkedinProfileUrl}
                        target="_blank"
                        rel="noreferrer"
                        className="mt-0.5 inline-flex items-center gap-1 text-[11px] text-accent hover:underline"
                      >
                        LinkedIn <ExternalLink className="h-2.5 w-2.5" />
                      </a>
                    )}
                  </td>
                  <td className="px-5 py-4">
                    <p className="font-medium text-navy">{r.companyName || '—'}</p>
                    <p className="text-xs text-slate-500">{r.jobRole || '—'}</p>
                  </td>
                  <td className="px-5 py-4">
                    <StatusBadge value={r.emailVerifiedStatus} />
                  </td>
                  <td className="px-5 py-4">
                    <StatusBadge value={r.outreachStatus} />
                  </td>
                  <td className="px-5 py-4 text-xs text-slate-500">
                    {new Date(r.discoveredAt).toLocaleDateString()}
                  </td>
                  <td className="px-5 py-4 text-right">
                    <div className="inline-flex items-center gap-2">
                      <button
                        onClick={() => handleVerify(r.id)}
                        title="Re-verify email"
                        className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-100"
                      >
                        <CheckCircle2 className="h-4 w-4 text-emerald-600" />
                      </button>
                      <button
                        onClick={() => setEditing(r)}
                        title="Edit recruiter"
                        className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-100"
                      >
                        <Edit3 className="h-4 w-4" />
                      </button>
                      <button
                        onClick={() => handleDelete(r.id)}
                        title="Delete recruiter"
                        className="rounded-lg border border-slate-200 p-1.5 text-rose-600 hover:bg-rose-50"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Modal */}
      {editing && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/30 p-4 backdrop-blur-xs">
          <form onSubmit={handleSave} className="rf-card w-full max-w-xl p-6 space-y-4">
            <h2 className="font-serif text-2xl font-medium text-navy">
              {editing.id ? 'Edit Recruiter Record' : 'Add Recruiter Contact'}
            </h2>
            <div className="grid gap-3 sm:grid-cols-2">
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-600">Name *</label>
                <input
                  required
                  value={editing.name || ''}
                  onChange={(e) => setEditing({ ...editing, name: e.target.value })}
                  className="rf-input"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-600">Email *</label>
                <input
                  required
                  type="email"
                  value={editing.email || ''}
                  onChange={(e) => setEditing({ ...editing, email: e.target.value })}
                  className="rf-input"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-600">Company</label>
                <input
                  value={editing.companyName || ''}
                  onChange={(e) => setEditing({ ...editing, companyName: e.target.value })}
                  className="rf-input"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-600">Job Role</label>
                <input
                  value={editing.jobRole || ''}
                  onChange={(e) => setEditing({ ...editing, jobRole: e.target.value })}
                  className="rf-input"
                />
              </div>
              <div className="sm:col-span-2">
                <label className="mb-1 block text-xs font-medium text-slate-600">LinkedIn Profile URL</label>
                <input
                  value={editing.linkedinProfileUrl || ''}
                  onChange={(e) => setEditing({ ...editing, linkedinProfileUrl: e.target.value })}
                  className="rf-input"
                />
              </div>
              <div className="sm:col-span-2">
                <label className="mb-1 block text-xs font-medium text-slate-600">Notes</label>
                <textarea
                  rows={2}
                  value={editing.notes || ''}
                  onChange={(e) => setEditing({ ...editing, notes: e.target.value })}
                  className="rf-input"
                />
              </div>
            </div>
            <div className="flex justify-end gap-3 pt-2">
              <button type="button" onClick={() => setEditing(null)} className="rf-pill-secondary">
                Cancel
              </button>
              <button type="submit" className="rf-pill-primary">
                Save Recruiter
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
