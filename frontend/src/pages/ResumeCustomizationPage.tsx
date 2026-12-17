import React, { useEffect, useState } from 'react';
import { Check, Download, FileText, Sparkles, X } from 'lucide-react';
import { api } from '../api/client';
import type { Candidate, JobPost, Resume } from '../types';
import { PageHeader } from '../components/PageHeader';
import { StatusBadge } from '../components/StatusBadge';

export const ResumeCustomizationPage: React.FC = () => {
  const [candidates, setCandidates] = useState<Candidate[]>([]);
  const [jobs, setJobs] = useState<JobPost[]>([]);
  const [resumes, setResumes] = useState<Resume[]>([]);
  const [candidateId, setCandidateId] = useState<string>('');
  const [baseResumeId, setBaseResumeId] = useState<string>('');
  const [jobPostId, setJobPostId] = useState<string>('');
  const [customRole, setCustomRole] = useState('');
  const [customJd, setCustomJd] = useState('');
  const [selectedResume, setSelectedResume] = useState<Resume | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const load = async () => {
    const [cList, jList, rList] = await Promise.all([
      api.listCandidates(),
      api.listJobs({ status: 'RELEVANT' }),
      api.listResumes(),
    ]);
    setCandidates(cList);
    setJobs(jList);
    setResumes(rList);
    if (!candidateId && cList.length > 0) {
      setCandidateId(String(cList[0].id));
      if (cList[0].resumes.length > 0) {
        setBaseResumeId(String(cList[0].resumes[0].id));
      }
    }
    if (!jobPostId && jList.length > 0) {
      setJobPostId(String(jList[0].id));
    }
    if (!selectedResume && rList.length > 0) {
      setSelectedResume(rList[0]);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const currentCandidate = candidates.find((c) => String(c.id) === candidateId);
  const baseResume = resumes.find((r) => r.id === selectedResume?.customizedFromResumeId)
    || currentCandidate?.resumes.find((r) => r.approvalStatus === 'ORIGINAL');

  const handleCustomize = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!candidateId) return;
    setBusy(true);
    setError(null);
    try {
      const generated = await api.customizeResume({
        candidateId: Number(candidateId),
        baseResumeId: baseResumeId ? Number(baseResumeId) : null,
        jobPostId: jobPostId ? Number(jobPostId) : null,
        customJobRole: customRole || undefined,
        customJobDescription: customJd || undefined,
      });
      setSelectedResume(generated);
      await load();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Customization failed');
    } finally {
      setBusy(false);
    }
  };

  const handleApproval = async (id: number, approve: boolean) => {
    const updated = approve ? await api.approveResume(id) : await api.rejectResume(id);
    setSelectedResume(updated);
    await load();
  };

  return (
    <div className="space-y-8">
      <PageHeader
        eyebrow="AI & Outreach · Resume Studio"
        title="AI Resume Customization"
        description="Tailor DOCX and PDF resumes to a specific job description using Gemini AI, Apache POI style-preserving XML rewrites, and Apache PDFBox compilation—never inventing experience."
      />

      {error && (
        <div className="rounded-2xl border border-rose-200 bg-rose-50 px-5 py-3 text-sm text-rose-700">{error}</div>
      )}

      {/* Generator Form */}
      <form onSubmit={handleCustomize} className="rf-card p-6 space-y-4">
        <div className="grid gap-4 md:grid-cols-3">
          <div>
            <label className="mb-1.5 block text-xs font-medium text-slate-600">Candidate</label>
            <select
              value={candidateId}
              onChange={(e) => {
                setCandidateId(e.target.value);
                const c = candidates.find((x) => String(x.id) === e.target.value);
                if (c && c.resumes.length > 0) setBaseResumeId(String(c.resumes[0].id));
              }}
              className="rf-input"
            >
              {candidates.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name} ({c.primaryRole})
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="mb-1.5 block text-xs font-medium text-slate-600">Base Resume Template</label>
            <select value={baseResumeId} onChange={(e) => setBaseResumeId(e.target.value)} className="rf-input">
              {(currentCandidate?.resumes || []).map((r) => (
                <option key={r.id} value={r.id}>
                  {r.versionLabel} ({r.fileType})
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="mb-1.5 block text-xs font-medium text-slate-600">Target Discovered Job</label>
            <select value={jobPostId} onChange={(e) => setJobPostId(e.target.value)} className="rf-input">
              <option value="">Use Custom JD Below</option>
              {jobs.map((j) => (
                <option key={j.id} value={j.id}>
                  {j.jobRole} — {j.companyName}
                </option>
              ))}
            </select>
          </div>
        </div>

        <div className="grid gap-4 md:grid-cols-12">
          <div className="md:col-span-4">
            <input
              placeholder="Optional Custom Role Title"
              value={customRole}
              onChange={(e) => setCustomRole(e.target.value)}
              className="rf-input"
            />
          </div>
          <div className="md:col-span-5">
            <input
              placeholder="Optional Custom Job Description snippet..."
              value={customJd}
              onChange={(e) => setCustomJd(e.target.value)}
              className="rf-input"
            />
          </div>
          <div className="md:col-span-3">
            <button type="submit" disabled={busy} className="rf-pill-primary w-full">
              <Sparkles className="h-4 w-4" />
              {busy ? 'Generating DOCX & PDF...' : 'Customize Resume'}
            </button>
          </div>
        </div>
      </form>

      {/* Two-pane Version List & Comparison Preview */}
      <div className="grid gap-6 lg:grid-cols-12">
        <div className="rf-card p-5 lg:col-span-4 space-y-3">
          <h2 className="font-serif text-xl font-medium text-navy">Resume Versions</h2>
          <div className="space-y-2 max-h-[520px] overflow-y-auto pr-1">
            {resumes.map((r) => (
              <button
                key={r.id}
                onClick={() => setSelectedResume(r)}
                className={`w-full rounded-xl border p-3.5 text-left transition ${
                  selectedResume?.id === r.id
                    ? 'border-accent bg-[#EEF4FF]/70'
                    : 'border-slate-100 bg-[#F9FBFE] hover:border-slate-200'
                }`}
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-semibold text-navy">{r.versionLabel}</span>
                  <StatusBadge value={r.approvalStatus} />
                </div>
                <p className="mt-1 text-[11px] text-slate-500">
                  {r.candidateName} · {r.aiProviderUsed || r.fileType}
                </p>
              </button>
            ))}
          </div>
        </div>

        <div className="rf-card p-6 lg:col-span-8 space-y-5">
          {selectedResume ? (
            <>
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-4">
                <div>
                  <div className="flex items-center gap-2">
                    <FileText className="h-4 w-4 text-accent" />
                    <h2 className="font-serif text-2xl font-medium text-navy">{selectedResume.versionLabel}</h2>
                    <StatusBadge value={selectedResume.approvalStatus} />
                  </div>
                  <p className="mt-1 text-xs text-slate-500">
                    {selectedResume.customizationNotes || `Source file: ${selectedResume.originalFilename}`}
                  </p>
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  {selectedResume.hasDocxOutput && (
                    <a
                      href={`/api/v1/resumes/${selectedResume.id}/download/docx`}
                      className="rf-pill-secondary px-3.5 py-1.5 text-xs"
                    >
                      <Download className="h-3.5 w-3.5" /> DOCX
                    </a>
                  )}
                  {selectedResume.hasPdfOutput && (
                    <a
                      href={`/api/v1/resumes/${selectedResume.id}/download/pdf`}
                      className="rf-pill-secondary px-3.5 py-1.5 text-xs"
                    >
                      <Download className="h-3.5 w-3.5" /> PDF
                    </a>
                  )}
                  {selectedResume.approvalStatus !== 'ORIGINAL' && (
                    <>
                      <button
                        onClick={() => handleApproval(selectedResume.id, true)}
                        className="rounded-full bg-emerald-600 px-3.5 py-1.5 text-xs font-medium text-white hover:bg-emerald-700"
                      >
                        <Check className="mr-1 inline h-3.5 w-3.5" /> Approve
                      </button>
                      <button
                        onClick={() => handleApproval(selectedResume.id, false)}
                        className="rounded-full border border-rose-200 bg-rose-50 px-3.5 py-1.5 text-xs font-medium text-rose-700"
                      >
                        <X className="mr-1 inline h-3.5 w-3.5" /> Reject
                      </button>
                    </>
                  )}
                </div>
              </div>

              {/* Side-by-side comparison */}
              <div className="grid gap-4 md:grid-cols-2">
                <div className="rounded-2xl border border-slate-200/80 bg-[#F8FAFC] p-4 space-y-3">
                  <p className="text-[11px] font-semibold uppercase tracking-wider text-slate-400">
                    Original Baseline
                  </p>
                  <div>
                    <p className="text-xs font-semibold text-navy">Summary</p>
                    <p className="mt-1 text-xs leading-relaxed text-slate-600">
                      {baseResume?.extractedSummary || selectedResume.extractedSummary}
                    </p>
                  </div>
                  <div>
                    <p className="text-xs font-semibold text-navy">Experience</p>
                    <ul className="mt-1 space-y-1.5 text-xs text-slate-600">
                      {(baseResume?.extractedExperience || selectedResume.extractedExperience).map((line, i) => (
                        <li key={i}>• {line}</li>
                      ))}
                    </ul>
                  </div>
                </div>

                <div className="rounded-2xl border border-blue-200/80 bg-[#EEF4FF]/55 p-4 space-y-3">
                  <p className="text-[11px] font-semibold uppercase tracking-wider text-accent">
                    Customized Output ({selectedResume.aiModelUsed || selectedResume.fileType})
                  </p>
                  <div>
                    <p className="text-xs font-semibold text-navy">Tailored Summary</p>
                    <p className="mt-1 text-xs leading-relaxed text-[#1E293B]">{selectedResume.extractedSummary}</p>
                  </div>
                  <div>
                    <p className="text-xs font-semibold text-navy">Tailored Project Experience</p>
                    <ul className="mt-1 space-y-1.5 text-xs text-[#1E293B]">
                      {selectedResume.extractedExperience.map((line, i) => (
                        <li key={i}>• {line}</li>
                      ))}
                    </ul>
                  </div>
                  <div>
                    <p className="text-xs font-semibold text-navy">Skills Block</p>
                    <ul className="mt-1 space-y-1 text-xs text-[#1E293B]">
                      {selectedResume.extractedSkills.map((s, i) => (
                        <li key={i}>• {s}</li>
                      ))}
                    </ul>
                  </div>
                </div>
              </div>
            </>
          ) : (
            <p className="text-sm text-slateMuted">Select a resume version to preview and compare.</p>
          )}
        </div>
      </div>
    </div>
  );
};
