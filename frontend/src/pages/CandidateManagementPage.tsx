import React, { useEffect, useState } from 'react';
import { FileUp, Plus, Trash2, User } from 'lucide-react';
import { api } from '../api/client';
import type { Candidate } from '../types';
import { PageHeader } from '../components/PageHeader';
import { StatusBadge } from '../components/StatusBadge';

export const CandidateManagementPage: React.FC = () => {
  const [candidates, setCandidates] = useState<Candidate[]>([]);
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState({
    name: '',
    email: '',
    phone: '',
    linkedinUrl: '',
    location: 'Dallas, TX',
    relocation: 'Yes',
    workAuth: 'H1B',
    availability: 'Immediate',
    experience: '7+ Years',
    primaryRole: 'Java Developer',
    targetRoles: 'Java Developer, Spring Boot Engineer',
    exclusionKeywords: 'hotlist, fulltime, available consultants',
    technicalSkills: 'Java 17, Spring Boot, Microservices, MySQL, AWS, Docker',
    teamLeadEmail: '',
  });
  const [uploadTargetId, setUploadTargetId] = useState<number | null>(null);
  const [versionLabel, setVersionLabel] = useState('Base Template');
  const [file, setFile] = useState<File | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  const load = async () => {
    const list = await api.listCandidates();
    setCandidates(list);
  };

  useEffect(() => {
    load();
  }, []);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setMessage(null);
    await api.createCandidate({
      ...form,
      targetRoles: form.targetRoles.split(',').map((s) => s.trim()).filter(Boolean),
      exclusionKeywords: form.exclusionKeywords.split(',').map((s) => s.trim()).filter(Boolean),
      technicalSkills: form.technicalSkills.split(',').map((s) => s.trim()).filter(Boolean),
    });
    setShowForm(false);
    setMessage('Candidate profile created.');
    await load();
  };

  const handleUpload = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!uploadTargetId || !file) return;
    await api.uploadCandidateResume(uploadTargetId, file, versionLabel, true);
    setUploadTargetId(null);
    setFile(null);
    setMessage('Resume uploaded and parsed cleanly.');
    await load();
  };

  const handleDelete = async (id: number) => {
    await api.deleteCandidate(id);
    await load();
  };

  return (
    <div className="space-y-8">
      <PageHeader
        eyebrow="Discovery & Talent · Candidates"
        title="Multi-Candidate Profiles & Resumes"
        description="Manage registered client candidates, target roles, verified skills, exclusion keywords, and multiple DOCX/PDF resume templates."
        actions={
          <button onClick={() => setShowForm(!showForm)} className="rf-pill-primary">
            <Plus className="h-4 w-4" />
            Add Candidate
          </button>
        }
      />

      {message && (
        <div className="rounded-2xl border border-emerald-200 bg-emerald-50 px-5 py-3 text-sm text-emerald-800">
          {message}
        </div>
      )}

      {showForm && (
        <form onSubmit={handleCreate} className="rf-card p-6 space-y-4">
          <h2 className="font-serif text-2xl font-medium text-navy">New Client Candidate</h2>
          <div className="grid gap-4 sm:grid-cols-3">
            <input required placeholder="Full Name *" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} className="rf-input" />
            <input required type="email" placeholder="Email *" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} className="rf-input" />
            <input placeholder="Phone" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} className="rf-input" />
            <input placeholder="LinkedIn URL" value={form.linkedinUrl} onChange={(e) => setForm({ ...form, linkedinUrl: e.target.value })} className="rf-input" />
            <input placeholder="Location (e.g. Dallas, TX)" value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })} className="rf-input" />
            <input placeholder="Relocation Preference" value={form.relocation} onChange={(e) => setForm({ ...form, relocation: e.target.value })} className="rf-input" />
            <input placeholder="Work Auth (H1B / GC / USC)" value={form.workAuth} onChange={(e) => setForm({ ...form, workAuth: e.target.value })} className="rf-input" />
            <input placeholder="Availability" value={form.availability} onChange={(e) => setForm({ ...form, availability: e.target.value })} className="rf-input" />
            <input placeholder="Experience (e.g. 7+ Years)" value={form.experience} onChange={(e) => setForm({ ...form, experience: e.target.value })} className="rf-input" />
            <input required placeholder="Primary Role *" value={form.primaryRole} onChange={(e) => setForm({ ...form, primaryRole: e.target.value })} className="rf-input" />
            <input placeholder="Team Lead CC Email" value={form.teamLeadEmail} onChange={(e) => setForm({ ...form, teamLeadEmail: e.target.value })} className="rf-input" />
            <input placeholder="Target Roles (comma-separated)" value={form.targetRoles} onChange={(e) => setForm({ ...form, targetRoles: e.target.value })} className="rf-input" />
            <input placeholder="Technical Skills (comma-separated)" value={form.technicalSkills} onChange={(e) => setForm({ ...form, technicalSkills: e.target.value })} className="rf-input sm:col-span-2" />
            <input placeholder="Exclusion Keywords" value={form.exclusionKeywords} onChange={(e) => setForm({ ...form, exclusionKeywords: e.target.value })} className="rf-input" />
          </div>
          <div className="flex justify-end gap-3">
            <button type="button" onClick={() => setShowForm(false)} className="rf-pill-secondary">Cancel</button>
            <button type="submit" className="rf-pill-primary">Save Candidate</button>
          </div>
        </form>
      )}

      <div className="grid gap-6 lg:grid-cols-2">
        {candidates.map((c) => (
          <div key={c.id} className="rf-card p-6 space-y-4">
            <div className="flex items-start justify-between gap-3">
              <div className="flex items-center gap-3">
                <span className="flex h-11 w-11 items-center justify-center rounded-2xl bg-[#EEF4FF] text-accent">
                  <User className="h-5 w-5" />
                </span>
                <div>
                  <h3 className="font-serif text-2xl font-medium text-navy">{c.name}</h3>
                  <p className="text-xs text-slate-500">
                    {c.primaryRole} · {c.location} · {c.workAuth} · {c.experience}
                  </p>
                </div>
              </div>
              <button
                onClick={() => handleDelete(c.id)}
                className="rounded-lg border border-slate-200 p-1.5 text-rose-600 hover:bg-rose-50"
                title="Remove candidate"
              >
                <Trash2 className="h-4 w-4" />
              </button>
            </div>

            <div className="grid grid-cols-2 gap-2 rounded-2xl bg-[#F7F9FC] p-4 text-xs text-slate-600">
              <div><strong>Email:</strong> {c.email}</div>
              <div><strong>Phone:</strong> {c.phone || '—'}</div>
              <div><strong>Availability:</strong> {c.availability}</div>
              <div><strong>Relocation:</strong> {c.relocation}</div>
            </div>

            <div>
              <p className="mb-1.5 text-xs font-semibold text-slate-500">Verified Technical Skills</p>
              <div className="flex flex-wrap gap-1.5">
                {c.technicalSkills.map((sk) => (
                  <span key={sk} className="rounded-full border border-slate-200 bg-white px-2.5 py-0.5 text-xs text-navy">
                    {sk}
                  </span>
                ))}
              </div>
            </div>

            <div className="border-t border-slate-100 pt-4">
              <div className="mb-2 flex items-center justify-between">
                <p className="text-xs font-semibold text-slate-600">Resume Versions ({c.resumes.length})</p>
                <button
                  onClick={() => setUploadTargetId(c.id)}
                  className="inline-flex items-center gap-1.5 text-xs font-medium text-accent hover:underline"
                >
                  <FileUp className="h-3.5 w-3.5" /> Upload DOCX/PDF
                </button>
              </div>
              <div className="space-y-2">
                {c.resumes.map((r) => (
                  <div key={r.id} className="flex items-center justify-between rounded-xl border border-slate-100 bg-[#F9FBFE] px-3 py-2 text-xs">
                    <div>
                      <span className="font-medium text-navy">{r.versionLabel}</span>
                      <span className="ml-2 text-slate-400">({r.originalFilename})</span>
                    </div>
                    <div className="flex items-center gap-2">
                      <StatusBadge value={r.approvalStatus} />
                      {r.hasPdfOutput && (
                        <a
                          href={`/api/v1/resumes/${r.id}/download/pdf`}
                          className="font-medium text-accent hover:underline"
                        >
                          PDF
                        </a>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            </div>
          </div>
        ))}
      </div>

      {uploadTargetId && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/30 p-4 backdrop-blur-xs">
          <form onSubmit={handleUpload} className="rf-card w-full max-w-md p-6 space-y-4">
            <h3 className="font-serif text-xl font-medium text-navy">Upload Candidate Resume (DOCX / PDF)</h3>
            <input
              value={versionLabel}
              onChange={(e) => setVersionLabel(e.target.value)}
              placeholder="Version Label (e.g. Java Cloud v3)"
              className="rf-input"
            />
            <input
              type="file"
              accept=".docx,.pdf"
              required
              onChange={(e) => setFile(e.target.files?.[0] || null)}
              className="rf-input"
            />
            <div className="flex justify-end gap-3">
              <button type="button" onClick={() => setUploadTargetId(null)} className="rf-pill-secondary">Cancel</button>
              <button type="submit" className="rf-pill-primary">Upload &amp; Parse</button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
