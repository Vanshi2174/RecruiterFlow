export type JobStatus = 'RELEVANT' | 'REJECTED' | 'PENDING_REVIEW' | 'PROCESSED';
export type EmailVerifiedStatus = 'VALID' | 'UNVERIFIED' | 'INVALID';
export type RecruiterOutreachStatus = 'PENDING' | 'SENT' | 'FAILED' | 'MISMATCHED_ROLE' | 'REPLIED';
export type ResumeApprovalStatus = 'ORIGINAL' | 'DRAFT' | 'APPROVED' | 'REJECTED';
export type EmailStatus = 'PENDING_APPROVAL' | 'SENT' | 'FAILED';
export type SendMode = 'TEST' | 'LIVE';
export type FollowUpStatus = 'PENDING_APPROVAL' | 'APPROVED' | 'SENT' | 'FAILED' | 'SKIPPED';

export interface Resume {
  id: number;
  candidateId: number;
  candidateName: string;
  versionLabel: string;
  originalFilename: string;
  fileType: string;
  defaultResume: boolean;
  customizedFromResumeId: number | null;
  jobPostId: number | null;
  jobRole: string | null;
  approvalStatus: ResumeApprovalStatus;
  extractedSummary: string;
  extractedExperience: string[];
  extractedSkills: string[];
  hasDocxOutput: boolean;
  hasPdfOutput: boolean;
  aiProviderUsed: string | null;
  aiModelUsed: string | null;
  customizationNotes: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface Candidate {
  id: number;
  candidateKey: string;
  name: string;
  email: string;
  phone: string;
  linkedinUrl: string;
  location: string;
  relocation: string;
  workAuth: string;
  availability: string;
  experience: string;
  primaryRole: string;
  targetRoles: string[];
  exclusionKeywords: string[];
  technicalSkills: string[];
  customizerStrategy: string;
  teamLeadEmail: string;
  active: boolean;
  resumes: Resume[];
  createdAt: string;
  updatedAt: string;
}

export interface JobPost {
  id: number;
  candidateId: number | null;
  candidateName: string | null;
  postUrl: string;
  recruiterName: string;
  recruiterLinkedinUrl: string | null;
  recruiterEmail: string | null;
  companyName: string | null;
  jobRole: string;
  searchKeyword: string | null;
  jobDescription: string;
  locationDetected: string | null;
  status: JobStatus;
  rejectionReason: string | null;
  demoData: boolean;
  discoveredAt: string;
}

export interface Recruiter {
  id: number;
  name: string;
  email: string;
  companyName: string | null;
  jobRole: string | null;
  jobDescription: string | null;
  linkedinProfileUrl: string | null;
  lastPostUrl: string | null;
  emailVerifiedStatus: EmailVerifiedStatus;
  outreachStatus: RecruiterOutreachStatus;
  discoveredAt: string;
  notes: string | null;
  demoData: boolean;
}

export interface EmailHistory {
  id: number;
  candidateId: number;
  candidateName: string;
  recruiterId: number;
  recruiterName: string;
  recruiterEmail: string;
  jobPostId: number | null;
  resumeId: number | null;
  roleApplied: string;
  postUrl: string | null;
  subject: string;
  bodyText: string;
  matchedKeywords: string[];
  aiHook: string | null;
  ccEmails: string | null;
  bccEmails: string | null;
  attachmentFilename: string | null;
  sendMode: SendMode;
  status: EmailStatus;
  errorMessage: string | null;
  smtpMessageId: string | null;
  followupCount: number;
  lastFollowupAt: string | null;
  replied: boolean;
  repliedAt: string | null;
  sentAt: string | null;
  createdAt: string;
}

export interface FollowUp {
  id: number;
  emailHistoryId: number;
  candidateId: number;
  candidateName: string;
  recruiterId: number;
  recruiterName: string;
  recruiterEmail: string;
  sequenceNumber: number;
  subject: string;
  inReplyToHeader: string;
  referencesHeader: string;
  aiValueProposition: string;
  bodyText: string;
  status: FollowUpStatus;
  scheduledDueAt: string;
  sentAt: string | null;
  smtpMessageId: string | null;
  errorMessage: string | null;
  createdAt: string;
}

export interface ReplyItem {
  id: number;
  emailHistoryId: number;
  candidateId: number;
  candidateName: string;
  recruiterId: number;
  recruiterName: string;
  senderEmail: string;
  senderName: string;
  originalSubject: string;
  replySubject: string;
  snippet: string;
  bodyPreview: string;
  imapMessageId: string;
  inReplyTo: string | null;
  receivedAt: string;
  syncedAt: string;
}

export interface CandidateStats {
  candidateId: number;
  candidateName: string;
  primaryRole: string;
  emailsSent: number;
  repliesReceived: number;
  followUpsSent: number;
}

export interface AnalyticsData {
  totalJobsDiscovered: number;
  relevantJobs: number;
  rejectedJobs: number;
  pendingReviewJobs: number;
  processedJobs: number;
  recruitersCollected: number;
  validEmails: number;
  emailsSent: number;
  failedEmails: number;
  pendingOutreach: number;
  followUpsDue: number;
  followUpsSent: number;
  repliesReceived: number;
  replyRatePercent: number;
  demoJobsCount: number;
  liveJobsCount: number;
  jobsByStatus: Record<string, number>;
  outreachByStatus: Record<string, number>;
  candidateBreakdown: CandidateStats[];
}

export interface SearchHistoryItem {
  id: number;
  candidateId: number | null;
  candidateName: string | null;
  keywords: string[];
  locationFilter: string;
  timeWindow: string;
  totalFound: number;
  relevantCount: number;
  rejectedCount: number;
  recruitersExtracted: number;
  sourceMode: string;
  status: string;
  startedAt: string;
  completedAt: string | null;
}

export interface DashboardData {
  analytics: AnalyticsData;
  linkedinConnected: boolean;
  gmailConfigured: boolean;
  geminiConfigured: boolean;
  recentSearches: SearchHistoryItem[];
  recentJobs: JobPost[];
  recentOutreach: EmailHistory[];
}

export interface LinkedInStatus {
  connected: boolean;
  loginInProgress: boolean;
  sessionPath: string;
  lastConnectedAt: string | null;
  lastSyncAt: string | null;
  message: string;
}

export interface GmailStatus {
  configured: boolean;
  email: string;
  smtpHost: string;
  imapHost: string;
  defaultMode: string;
  dailyLimit: number;
  delaySeconds: number;
}

export interface IntegrationSetting {
  key: string;
  category: string;
  value: string;
  secret: boolean;
  status: string;
  lastVerifiedAt: string | null;
}
