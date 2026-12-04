import type {
  AnalyticsOverview,
  AuditLogEntry,
  AuthResponse,
  AvailabilityResponse,
  CandidateProfile,
  ConflictSummary,
  InterviewMode,
  InterviewRecord,
  InterviewRoundType,
  JobApplication,
  JobPosting,
  JobStatus,
  JobType,
  MatchPreview,
  OfferStatus,
  PlacementOffer,
  Recommendation,
  ResumeRecord,
  SlotWindow,
  UserInfo,
  UserRole,
  WorkMode,
} from '../types/api';

const TOKEN_KEY = 'placegrid_token';

export class ApiError extends Error {
  status: number;
  details: Record<string, unknown>;

  constructor(status: number, message: string, details: Record<string, unknown> = {}) {
    super(message);
    this.status = status;
    this.details = details;
  }

  get conflicts(): ConflictSummary[] {
    return Array.isArray(this.details.conflicts)
      ? (this.details.conflicts as ConflictSummary[])
      : [];
  }

  get suggestedSlots(): SlotWindow[] {
    return Array.isArray(this.details.suggestedSlots)
      ? (this.details.suggestedSlots as SlotWindow[])
      : [];
  }
}

export function getStoredToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function setStoredToken(token: string | null): void {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const headers = new Headers(options.headers || {});
  const token = getStoredToken();
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }
  if (!(options.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }

  const response = await fetch(path, { ...options, headers });
  const text = await response.text();
  let json: Record<string, unknown> | null = null;
  try {
    json = text ? (JSON.parse(text) as Record<string, unknown>) : null;
  } catch {
    json = null;
  }

  if (!response.ok) {
    const message =
      (json && typeof json.message === 'string' && json.message) ||
      `Request failed (${response.status})`;
    const details =
      json && typeof json.details === 'object' && json.details !== null
        ? (json.details as Record<string, unknown>)
        : {};
    throw new ApiError(response.status, message, details);
  }

  return json as T;
}

export const api = {
  auth: {
    login(email: string, password: string) {
      return request<AuthResponse>('/api/auth/login', {
        method: 'POST',
        body: JSON.stringify({ email, password }),
      });
    },
    register(payload: {
      fullName: string;
      email: string;
      password: string;
      role: UserRole;
      companyName?: string;
      industry?: string;
      designation?: string;
      department?: string;
      degree?: string;
      graduationYear?: number;
    }) {
      return request<AuthResponse>('/api/auth/register', {
        method: 'POST',
        body: JSON.stringify(payload),
      });
    },
    me() {
      return request<UserInfo>('/api/auth/me');
    },
  },

  candidates: {
    getMyProfile() {
      return request<CandidateProfile>('/api/candidates/me/profile');
    },
    updateMyProfile(payload: Partial<{
      fullName: string;
      phone: string;
      department: string;
      degree: string;
      graduationYear: number;
      cgpa: number;
      yearsOfExperience: number;
      skills: string[];
      headline: string;
      linkedinUrl: string;
      githubUrl: string;
      portfolioUrl: string;
      location: string;
    }>) {
      return request<CandidateProfile>('/api/candidates/me/profile', {
        method: 'PUT',
        body: JSON.stringify(payload),
      });
    },
    list(params?: { skill?: string; department?: string; search?: string }) {
      const sp = new URLSearchParams();
      if (params?.skill) sp.set('skill', params.skill);
      if (params?.department) sp.set('department', params.department);
      if (params?.search) sp.set('search', params.search);
      const q = sp.toString();
      return request<CandidateProfile[]>(`/api/candidates${q ? `?${q}` : ''}`);
    },
  },

  resumes: {
    upload(file: File) {
      const formData = new FormData();
      formData.append('file', file);
      return request<ResumeRecord>('/api/resumes/upload', {
        method: 'POST',
        body: formData,
      });
    },
    getMyResumes() {
      return request<ResumeRecord[]>('/api/resumes/me');
    },
    getById(resumeId: number) {
      return request<ResumeRecord>(`/api/resumes/${resumeId}`);
    },
    activate(resumeId: number) {
      return request<ResumeRecord>(`/api/resumes/${resumeId}/activate`, {
        method: 'PATCH',
      });
    },
    confirmProfile(
      resumeId: number,
      payload: {
        phone?: string;
        department?: string;
        degree?: string;
        graduationYear?: number;
        cgpa?: number;
        yearsOfExperience?: number;
        skills?: string[];
        linkedinUrl?: string;
        githubUrl?: string;
        portfolioUrl?: string;
        headline?: string;
      }
    ) {
      return request<ResumeRecord>(`/api/resumes/${resumeId}/confirm-profile`, {
        method: 'PUT',
        body: JSON.stringify(payload),
      });
    },
    async download(resumeId: number, filename: string) {
      const token = getStoredToken();
      const res = await fetch(`/api/resumes/${resumeId}/download`, {
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      });
      if (!res.ok) {
        throw new ApiError(res.status, 'Failed to download resume');
      }
      const blob = await res.blob();
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = filename;
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
    },
  },

  jobs: {
    list(params?: { status?: JobStatus; search?: string; jobType?: JobType; mine?: boolean }) {
      const sp = new URLSearchParams();
      if (params?.status) sp.set('status', params.status);
      if (params?.search) sp.set('search', params.search);
      if (params?.jobType) sp.set('jobType', params.jobType);
      if (params?.mine) sp.set('mine', 'true');
      const q = sp.toString();
      return request<JobPosting[]>(`/api/jobs${q ? `?${q}` : ''}`);
    },
    create(payload: {
      title: string;
      companyName?: string;
      jobType: JobType;
      workMode: WorkMode;
      location: string;
      ctcMinLpa?: number;
      ctcMaxLpa?: number;
      minCgpa?: number;
      minExperienceYears?: number;
      eligibleDepartments?: string[];
      requiredSkills?: string[];
      preferredSkills?: string[];
      interviewRounds?: string[];
      description: string;
      applicationDeadline?: string;
    }) {
      return request<JobPosting>('/api/jobs', {
        method: 'POST',
        body: JSON.stringify(payload),
      });
    },
    updateStatus(jobId: number, status: JobStatus) {
      return request<JobPosting>(`/api/jobs/${jobId}`, {
        method: 'PUT',
        body: JSON.stringify({ status }),
      });
    },
    previewMatch(jobId: number) {
      return request<MatchPreview>(`/api/jobs/${jobId}/match-preview`);
    },
  },

  applications: {
    apply(jobId: number, resumeId?: number) {
      return request<JobApplication>('/api/applications', {
        method: 'POST',
        body: JSON.stringify({ jobId, resumeId }),
      });
    },
    getMine() {
      return request<JobApplication[]>('/api/applications/me');
    },
    getRecruiterAll() {
      return request<JobApplication[]>('/api/applications/recruiter');
    },
    getByJob(jobId: number) {
      return request<JobApplication[]>(`/api/applications/job/${jobId}`);
    },
    updateStatus(applicationId: number, status: string, recruiterNotes?: string) {
      return request<JobApplication>(`/api/applications/${applicationId}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status, recruiterNotes }),
      });
    },
  },

  interviews: {
    schedule(payload: {
      applicationId: number;
      roundNumber?: number;
      roundType: InterviewRoundType;
      interviewerName: string;
      interviewerEmail: string;
      scheduledStart: string;
      scheduledEnd: string;
      mode: InterviewMode;
      meetingLinkOrVenue: string;
      notes?: string;
    }) {
      return request<InterviewRecord>('/api/interviews', {
        method: 'POST',
        body: JSON.stringify(payload),
      });
    },
    batchSchedule(payload: {
      jobId: number;
      applicationIds: number[];
      roundNumber?: number;
      roundType: InterviewRoundType;
      interviewerName: string;
      interviewerEmail: string;
      windowStart: string;
      durationMinutes: number;
      bufferMinutes: number;
      mode: InterviewMode;
      meetingLinkOrVenue: string;
      notes?: string;
    }) {
      return request<InterviewRecord[]>('/api/interviews/batch', {
        method: 'POST',
        body: JSON.stringify(payload),
      });
    },
    checkAvailability(params: {
      applicationId: number;
      interviewerEmail: string;
      mode: InterviewMode;
      venue?: string;
      start: string;
      end: string;
      excludeInterviewId?: number;
    }) {
      const sp = new URLSearchParams({
        applicationId: String(params.applicationId),
        interviewerEmail: params.interviewerEmail,
        mode: params.mode,
        start: params.start,
        end: params.end,
      });
      if (params.venue) sp.set('venue', params.venue);
      if (params.excludeInterviewId) sp.set('excludeInterviewId', String(params.excludeInterviewId));
      return request<AvailabilityResponse>(`/api/interviews/availability?${sp.toString()}`);
    },
    getMine() {
      return request<InterviewRecord[]>('/api/interviews/me');
    },
    getRecruiterAll() {
      return request<InterviewRecord[]>('/api/interviews/recruiter');
    },
    reschedule(
      interviewId: number,
      payload: {
        scheduledStart: string;
        scheduledEnd: string;
        interviewerName?: string;
        interviewerEmail?: string;
        mode?: InterviewMode;
        meetingLinkOrVenue?: string;
        reason: string;
      }
    ) {
      return request<InterviewRecord>(`/api/interviews/${interviewId}/reschedule`, {
        method: 'PATCH',
        body: JSON.stringify(payload),
      });
    },
    confirm(interviewId: number, note?: string) {
      return request<InterviewRecord>(`/api/interviews/${interviewId}/confirm`, {
        method: 'PATCH',
        body: JSON.stringify({ note }),
      });
    },
    cancel(interviewId: number, reason: string) {
      return request<InterviewRecord>(`/api/interviews/${interviewId}/cancel`, {
        method: 'PATCH',
        body: JSON.stringify({ reason }),
      });
    },
    submitFeedback(
      interviewId: number,
      payload: {
        technicalRating: number;
        communicationRating: number;
        problemSolvingRating: number;
        overallRecommendation: Recommendation;
        comments: string;
        advanceToOffer: boolean;
        rejectApplication: boolean;
      }
    ) {
      return request<InterviewRecord>(`/api/interviews/${interviewId}/feedback`, {
        method: 'POST',
        body: JSON.stringify(payload),
      });
    },
  },

  offers: {
    extend(payload: {
      applicationId: number;
      offeredCtcLpa: number;
      roleTitle: string;
      joiningDate?: string;
      offerExpiresAt?: string;
      notes?: string;
    }) {
      return request<PlacementOffer>('/api/offers', {
        method: 'POST',
        body: JSON.stringify(payload),
      });
    },
    respond(offerId: number, decision: 'ACCEPT' | 'DECLINE', notes?: string) {
      return request<PlacementOffer>(`/api/offers/${offerId}/respond`, {
        method: 'PATCH',
        body: JSON.stringify({ decision, notes }),
      });
    },
    getMine() {
      return request<PlacementOffer[]>('/api/offers/me');
    },
    getRecruiterAll() {
      return request<PlacementOffer[]>('/api/offers/recruiter');
    },
  },

  analytics: {
    overview() {
      return request<AnalyticsOverview>('/api/analytics/overview');
    },
    auditLogs() {
      return request<AuditLogEntry[]>('/api/audit-logs');
    },
  },
};

export function formatDateTime(iso: string | null | undefined): string {
  if (!iso) return '—';
  return new Date(iso).toLocaleString(undefined, {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

export function getOfferStatusLabel(status: OfferStatus): string {
  return status.charAt(0) + status.slice(1).toLowerCase();
}
