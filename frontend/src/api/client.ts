import type {
  AnalyticsData,
  Candidate,
  DashboardData,
  EmailHistory,
  FollowUp,
  GmailStatus,
  IntegrationSetting,
  JobPost,
  JobStatus,
  LinkedInStatus,
  Recruiter,
  ReplyItem,
  Resume,
  SearchHistoryItem,
} from '../types';

const BASE = '/api/v1';

async function request<T>(path: string, options?: RequestInit): Promise<T> {
  const res = await fetch(`${BASE}${path}`, {
    headers: { 'Content-Type': 'application/json', ...(options?.headers || {}) },
    ...options,
  });
  if (!res.ok) {
    let msg = `Request failed (${res.status})`;
    try {
      const errBody = await res.json();
      if (errBody?.message) msg = errBody.message;
    } catch {
      // ignore parse failure
    }
    throw new Error(msg);
  }
  if (res.status === 204) {
    return undefined as T;
  }
  return res.json();
}

export const api = {
  getDashboard: () => request<DashboardData>('/dashboard'),

  // LinkedIn
  getLinkedInStatus: () => request<LinkedInStatus>('/linkedin/status'),
  connectLinkedIn: () => request<LinkedInStatus>('/linkedin/connect', { method: 'POST' }),
  disconnectLinkedIn: () => request<LinkedInStatus>('/linkedin/disconnect', { method: 'POST' }),

  // Gmail
  getGmailStatus: () => request<GmailStatus>('/gmail/status'),
  saveGmailConfig: (settings: Record<string, string>) =>
    request<GmailStatus>('/gmail/config', { method: 'POST', body: JSON.stringify(settings) }),
  testGmail: () =>
    request<{ success: boolean; transportUsed: string; errorMessage: string | null }>('/gmail/test', {
      method: 'POST',
    }),

  // Candidates & Resumes
  listCandidates: () => request<Candidate[]>('/candidates'),
  createCandidate: (data: Partial<Candidate>) =>
    request<Candidate>('/candidates', { method: 'POST', body: JSON.stringify(data) }),
  updateCandidate: (id: number, data: Partial<Candidate>) =>
    request<Candidate>(`/candidates/${id}`, { method: 'PUT', body: JSON.stringify(data) }),
  deleteCandidate: (id: number) => request<void>(`/candidates/${id}`, { method: 'DELETE' }),
  uploadCandidateResume: async (candidateId: number, file: File, versionLabel: string, setDefault: boolean) => {
    const fd = new FormData();
    fd.append('file', file);
    if (versionLabel) fd.append('versionLabel', versionLabel);
    fd.append('setDefault', String(setDefault));
    const res = await fetch(`${BASE}/candidates/${candidateId}/resumes`, { method: 'POST', body: fd });
    if (!res.ok) {
      const err = await res.json().catch(() => ({}));
      throw new Error(err.message || 'Upload failed');
    }
    return res.json() as Promise<Resume>;
  },

  // Jobs
  listJobs: (params?: { status?: string; candidateId?: number; query?: string }) => {
    const qs = new URLSearchParams();
    if (params?.status) qs.set('status', params.status);
    if (params?.candidateId) qs.set('candidateId', String(params.candidateId));
    if (params?.query) qs.set('query', params.query);
    return request<JobPost[]>(`/jobs?${qs.toString()}`);
  },
  discoverJobs: (payload: { candidateId?: number | null; keywords?: string[]; preferDemoFallback?: boolean }) =>
    request<SearchHistoryItem>('/jobs/discover', { method: 'POST', body: JSON.stringify(payload) }),
  getSearchHistory: () => request<SearchHistoryItem[]>('/jobs/searches'),
  updateJobStatus: (id: number, status: JobStatus, rejectionReason?: string) =>
    request<JobPost>(`/jobs/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status, rejectionReason }),
    }),

  // Recruiters
  listRecruiters: (params?: { outreachStatus?: string; verifiedStatus?: string; query?: string; sortBy?: string }) => {
    const qs = new URLSearchParams();
    if (params?.outreachStatus) qs.set('outreachStatus', params.outreachStatus);
    if (params?.verifiedStatus) qs.set('verifiedStatus', params.verifiedStatus);
    if (params?.query) qs.set('query', params.query);
    if (params?.sortBy) qs.set('sortBy', params.sortBy);
    return request<Recruiter[]>(`/recruiters?${qs.toString()}`);
  },
  createRecruiter: (data: Partial<Recruiter>) =>
    request<Recruiter>('/recruiters', { method: 'POST', body: JSON.stringify(data) }),
  updateRecruiter: (id: number, data: Partial<Recruiter>) =>
    request<Recruiter>(`/recruiters/${id}`, { method: 'PUT', body: JSON.stringify(data) }),
  verifyRecruiterEmail: (id: number) => request<Recruiter>(`/recruiters/${id}/verify`, { method: 'POST' }),
  deleteRecruiter: (id: number) => request<void>(`/recruiters/${id}`, { method: 'DELETE' }),

  // Resume Customization
  listResumes: (candidateId?: number) =>
    request<Resume[]>(candidateId ? `/resumes?candidateId=${candidateId}` : '/resumes'),
  customizeResume: (payload: {
    candidateId: number;
    baseResumeId?: number | null;
    jobPostId?: number | null;
    customJobRole?: string;
    customJobDescription?: string;
  }) => request<Resume>('/resumes/customize', { method: 'POST', body: JSON.stringify(payload) }),
  approveResume: (id: number) => request<Resume>(`/resumes/${id}/approve`, { method: 'POST' }),
  rejectResume: (id: number) => request<Resume>(`/resumes/${id}/reject`, { method: 'POST' }),

  // Outreach
  listOutreachHistory: (params?: { candidateId?: number; status?: string }) => {
    const qs = new URLSearchParams();
    if (params?.candidateId) qs.set('candidateId', String(params.candidateId));
    if (params?.status) qs.set('status', params.status);
    return request<EmailHistory[]>(`/outreach/history?${qs.toString()}`);
  },
  prepareOutreach: (payload: {
    candidateId: number;
    jobPostId: number;
    resumeId?: number | null;
    mode?: string;
    ccEmails?: string;
    bccEmails?: string;
  }) => request<EmailHistory>('/outreach/prepare', { method: 'POST', body: JSON.stringify(payload) }),
  sendOutreach: (payload: { emailHistoryIds: number[]; mode: string; approved: boolean }) =>
    request<EmailHistory[]>('/outreach/send', { method: 'POST', body: JSON.stringify(payload) }),

  // Follow-ups
  listFollowUps: () => request<FollowUp[]>('/followups'),
  getDueFollowUps: (intervalDays?: number) =>
    request<EmailHistory[]>(intervalDays ? `/followups/due?intervalDays=${intervalDays}` : '/followups/due'),
  prepareFollowUp: (emailHistoryId: number, intervalDays?: number) =>
    request<FollowUp>('/followups/prepare', {
      method: 'POST',
      body: JSON.stringify({ emailHistoryId, intervalDays }),
    }),
  sendFollowUps: (payload: { followUpIds: number[]; mode: string; approved: boolean }) =>
    request<FollowUp[]>('/followups/send', { method: 'POST', body: JSON.stringify(payload) }),

  // Replies
  listReplies: () => request<ReplyItem[]>('/replies'),
  syncReplies: () =>
    request<{ imapConnected: boolean; scannedMessages: number; newRepliesMatched: number; message: string; replies: ReplyItem[] }>(
      '/replies/sync',
      { method: 'POST' },
    ),
  simulateReply: (emailHistoryId: number, subject: string, bodyPreview: string) =>
    request<ReplyItem>('/replies/simulate', {
      method: 'POST',
      body: JSON.stringify({ emailHistoryId, subject, bodyPreview }),
    }),

  // Analytics & Settings
  getAnalytics: (params?: { candidateId?: number; fromDate?: string; toDate?: string }) => {
    const qs = new URLSearchParams();
    if (params?.candidateId) qs.set('candidateId', String(params.candidateId));
    if (params?.fromDate) qs.set('fromDate', params.fromDate);
    if (params?.toDate) qs.set('toDate', params.toDate);
    return request<AnalyticsData>(`/analytics?${qs.toString()}`);
  },
  getSettings: () => request<{ settings: IntegrationSetting[]; geminiConfigured: boolean }>('/settings'),
  updateSettings: (settings: Record<string, string>) =>
    request<{ settings: IntegrationSetting[]; geminiConfigured: boolean }>('/settings', {
      method: 'PUT',
      body: JSON.stringify({ settings }),
    }),
};
