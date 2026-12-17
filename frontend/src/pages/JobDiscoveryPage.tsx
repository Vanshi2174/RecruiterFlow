import React, { useEffect, useState } from 'react';
import { Briefcase, Check, ExternalLink, Filter, Play, Search, X } from 'lucide-react';
import { api } from '../api/client';
import type { Candidate, JobPost, JobStatus, SearchHistoryItem } from '../types';
import { PageHeader } from '../components/PageHeader';
import { StatusBadge } from '../components/StatusBadge';

const DEFAULT_KEYWORDS = ['Java Developer', 'C2C', 'Bench', 'Sales', 'W2', 'Full-Time', 'Hotlist'];

export const JobDiscoveryPage: React.FC = () => {
  const [candidates, setCandidates] = useState<Candidate[]>([]);
  const [jobs, setJobs] = useState<JobPost[]>([]);
  const [searches, setSearches] = useState<SearchHistoryItem[]>([]);
  const [selectedCandidateId, setSelectedCandidateId] = useState<string>('');
  const [keywordsText, setKeywordsText] = useState(DEFAULT_KEYWORDS.join(', '));
  const [statusFilter, setStatusFilter] = useState<string>('ALL');
  const [query, setQuery] = useState('');
  const [running, setRunning] = useState(false);
  const [banner, setBanner] = useState<string | null>(null);

  const loadAll = async () => {
    const [candList, jobList, searchList] = await Promise.all([
      api.listCandidates(),
      api.listJobs({
        status: statusFilter === 'ALL' ? undefined : statusFilter,
        candidateId: selectedCandidateId ? Number(selectedCandidateId) : undefined,
        query: query || undefined,
      }),
      api.getSearchHistory(),
    ]);
    setCandidates(candList);
    setJobs(jobList);
    setSearches(searchList);
  };

  useEffect(() => {
    loadAll();
  }, [statusFilter, selectedCandidateId]);

  const handleDiscover = async () => {
    setRunning(true);
    setBanner(null);
    try {
      const kws = keywordsText
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean);
      const result = await api.discoverJobs({
        candidateId: selectedCandidateId ? Number(selectedCandidateId) : null,
        keywords: kws.length > 0 ? kws : DEFAULT_KEYWORDS,
        preferDemoFallback: true,
      });
      setBanner(
        `Discovery run completed (${result.sourceMode}): found ${result.totalFound} posts — ${result.relevantCount} relevant, ${result.rejectedCount} rejected by strict filter.`
      );
      await loadAll();
    } catch (e: unknown) {
      setBanner(e instanceof Error ? e.message : 'Discovery failed');
    } finally {
      setRunning(false);
    }
  };

  const handleStatusChange = async (jobId: number, status: JobStatus) => {
    await api.updateJobStatus(jobId, status, status === 'REJECTED' ? 'Manually rejected during review' : undefined);
    await loadAll();
  };

  return (
    <div className="space-y-8">
      <PageHeader
        eyebrow="Discovery & Strict Filtering"
        title="Job Discovery & LinkedIn Collection"
        description="Search US-based LinkedIn posts from the last 24 hours sorted by date, apply strict C2C & non-US spam filters, and extract verified recruiter contacts."
      />

      {/* Discovery Runner Card */}
      <div className="rf-card p-6 space-y-4">
        <div className="grid gap-4 md:grid-cols-12">
          <div className="md:col-span-4">
            <label className="mb-1.5 block text-xs font-medium text-slate-600">Target Candidate (Optional)</label>
            <select
              value={selectedCandidateId}
              onChange={(e) => setSelectedCandidateId(e.target.value)}
              className="rf-input"
            >
              <option value="">All / General C2C Search</option>
              {candidates.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name} — {c.primaryRole}
                </option>
              ))}
            </select>
          </div>
          <div className="md:col-span-5">
            <label className="mb-1.5 block text-xs font-medium text-slate-600">Search Keywords (Comma-separated)</label>
            <input
              value={keywordsText}
              onChange={(e) => setKeywordsText(e.target.value)}
              className="rf-input"
            />
          </div>
          <div className="flex items-end md:col-span-3">
            <button onClick={handleDiscover} disabled={running} className="rf-pill-primary w-full">
              <Play className="h-4 w-4" />
              {running ? 'Running Discovery...' : 'Run 24h US Discovery'}
            </button>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2 text-xs text-slate-500">
          <span className="rounded-full bg-[#EEF4FF] px-3 py-1 font-medium text-accent">
            geoUrn=103644278 (United States)
          </span>
          <span className="rounded-full bg-slate-100 px-3 py-1">Last 24 hours · Sorted by Date</span>
          <span className="rounded-full bg-slate-100 px-3 py-1">
            Excludes: India, Canada, Bench Hotlists, Mismatched Domains
          </span>
        </div>

        {banner && (
          <div className="rounded-xl border border-blue-200 bg-[#EEF4FF] px-4 py-3 text-xs font-medium text-navy">
            {banner}
          </div>
        )}
      </div>

      {/* Filter Tabs + Search */}
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex flex-wrap gap-2">
          {['ALL', 'RELEVANT', 'PENDING_REVIEW', 'PROCESSED', 'REJECTED'].map((st) => (
            <button
              key={st}
              onClick={() => setStatusFilter(st)}
              className={`rounded-full px-4 py-1.5 text-xs font-medium transition ${
                statusFilter === st
                  ? 'bg-accent text-white shadow-soft'
                  : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
              }`}
            >
              {st.replace(/_/g, ' ')}
            </button>
          ))}
        </div>

        <div className="flex items-center gap-2">
          <div className="relative">
            <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
            <input
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              onKeyDown={(e) => e.key === 'Enter' && loadAll()}
              placeholder="Search role, email, company..."
              className="rf-input pl-9 w-64"
            />
          </div>
          <button onClick={loadAll} className="rf-pill-secondary px-4 py-2 text-xs">
            <Filter className="h-3.5 w-3.5" /> Filter
          </button>
        </div>
      </div>

      {/* Jobs List */}
      <div className="space-y-4">
        {jobs.length === 0 ? (
          <div className="rf-card p-10 text-center text-sm text-slateMuted">
            No job posts match the current filters. Run discovery above to collect US C2C posts.
          </div>
        ) : (
          jobs.map((job) => (
            <div key={job.id} className="rf-card p-6">
              <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                <div>
                  <div className="flex flex-wrap items-center gap-2">
                    <Briefcase className="h-4 w-4 text-accent" />
                    <h3 className="font-serif text-xl font-medium text-navy">{job.jobRole}</h3>
                    {job.demoData && <StatusBadge value="DEMO" label="Demo Sample" />}
                    <StatusBadge value={job.status} />
                  </div>
                  <p className="mt-1 text-xs text-slate-500">
                    Recruiter: <strong className="text-navy">{job.recruiterName || 'Unknown'}</strong>
                    {job.recruiterEmail && <> · {job.recruiterEmail}</>}
                    {job.companyName && <> · {job.companyName}</>}
                    {job.locationDetected && <> · Location: {job.locationDetected}</>}
                  </p>
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  {job.postUrl && (
                    <a
                      href={job.postUrl}
                      target="_blank"
                      rel="noreferrer"
                      className="rf-pill-secondary px-3 py-1.5 text-xs"
                    >
                      Post URL <ExternalLink className="h-3 w-3" />
                    </a>
                  )}
                  {job.status !== 'RELEVANT' && (
                    <button
                      onClick={() => handleStatusChange(job.id, 'RELEVANT')}
                      className="rounded-full border border-emerald-200 bg-emerald-50 px-3 py-1.5 text-xs font-medium text-emerald-700 hover:bg-emerald-100"
                    >
                      <Check className="mr-1 inline h-3 w-3" /> Mark Relevant
                    </button>
                  )}
                  {job.status !== 'REJECTED' && (
                    <button
                      onClick={() => handleStatusChange(job.id, 'REJECTED')}
                      className="rounded-full border border-rose-200 bg-rose-50 px-3 py-1.5 text-xs font-medium text-rose-700 hover:bg-rose-100"
                    >
                      <X className="mr-1 inline h-3 w-3" /> Reject
                    </button>
                  )}
                </div>
              </div>

              <p className="mt-3 rounded-xl bg-[#F8FAFC] p-4 text-sm leading-relaxed text-slate-700">
                {job.jobDescription}
              </p>

              {job.rejectionReason && (
                <p className="mt-2.5 text-xs font-medium text-rose-600">
                  Strict Filter Reason: {job.rejectionReason}
                </p>
              )}
            </div>
          ))
        )}
      </div>

      {/* Recent Search Runs */}
      {searches.length > 0 && (
        <div className="rf-card p-6">
          <h2 className="mb-4 font-serif text-xl font-medium text-navy">Recent Discovery Runs</h2>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-slate-200 text-slate-500">
                  <th className="py-2 pr-4">Started</th>
                  <th className="py-2 pr-4">Keywords</th>
                  <th className="py-2 pr-4">Source Mode</th>
                  <th className="py-2 pr-4">Found</th>
                  <th className="py-2 pr-4">Relevant</th>
                  <th className="py-2 pr-4">Rejected</th>
                </tr>
              </thead>
              <tbody>
                {searches.slice(0, 6).map((s) => (
                  <tr key={s.id} className="border-b border-slate-100">
                    <td className="py-2.5 pr-4 text-slate-600">{new Date(s.startedAt).toLocaleString()}</td>
                    <td className="py-2.5 pr-4 font-medium text-navy">{s.keywords.join(', ')}</td>
                    <td className="py-2.5 pr-4"><StatusBadge value={s.sourceMode.includes('DEMO') ? 'DEMO' : 'LIVE'} label={s.sourceMode} /></td>
                    <td className="py-2.5 pr-4">{s.totalFound}</td>
                    <td className="py-2.5 pr-4 text-emerald-700 font-medium">{s.relevantCount}</td>
                    <td className="py-2.5 pr-4 text-rose-600">{s.rejectedCount}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
};
