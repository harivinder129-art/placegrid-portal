export type UserRole = 'CANDIDATE' | 'RECRUITER' | 'PLACEMENT_ADMIN';
export type PlacementStatus = 'AVAILABLE' | 'INTERVIEWING' | 'PLACED';
export type ParseStatus = 'PENDING' | 'PARSED' | 'FAILED';
export type JobType = 'FULL_TIME' | 'INTERNSHIP' | 'PPO';
export type WorkMode = 'ONSITE' | 'HYBRID' | 'REMOTE';
export type JobStatus = 'OPEN' | 'PAUSED' | 'CLOSED';
export type ApplicationStatus =
  | 'APPLIED'
  | 'SCREENING'
  | 'SHORTLISTED'
  | 'INTERVIEWING'
  | 'OFFERED'
  | 'HIRED'
  | 'REJECTED'
  | 'WITHDRAWN';
export type InterviewRoundType =
  | 'ONLINE_ASSESSMENT'
  | 'TECHNICAL'
  | 'SYSTEM_DESIGN'
  | 'MANAGERIAL'
  | 'HR';
export type InterviewMode = 'VIRTUAL' | 'ONSITE' | 'PHONE';
export type InterviewStatus =
  | 'SCHEDULED'
  | 'CONFIRMED'
  | 'RESCHEDULED'
  | 'COMPLETED'
  | 'CANCELLED'
  | 'NO_SHOW';
export type Recommendation = 'STRONG_HIRE' | 'HIRE' | 'HOLD' | 'NO_HIRE';
export type OfferStatus = 'EXTENDED' | 'ACCEPTED' | 'DECLINED' | 'REVOKED';

export interface UserInfo {
  id: number;
  email: string;
  fullName: string;
  role: UserRole;
  candidateProfileId: number | null;
  recruiterProfileId: number | null;
  companyName: string | null;
}

export interface AuthResponse {
  token: string;
  user: UserInfo;
}

export interface CandidateProfile {
  id: number;
  userId: number;
  fullName: string;
  email: string;
  phone: string | null;
  department: string | null;
  degree: string | null;
  graduationYear: number | null;
  cgpa: number | null;
  yearsOfExperience: number;
  skills: string[];
  headline: string | null;
  linkedinUrl: string | null;
  githubUrl: string | null;
  portfolioUrl: string | null;
  location: string | null;
  placementStatus: PlacementStatus;
  activeResumeId: number | null;
  updatedAt: string;
}

export interface EducationEntry {
  degree: string;
  institution: string;
  graduationYear: string | null;
  score: string | null;
}

export interface ExperienceEntry {
  role: string;
  company: string;
  period: string;
  durationMonths: number;
  highlights: string[];
}

export interface ProjectEntry {
  title: string;
  summary: string;
  technologies: string[];
}

export interface ParsedResumeDetails {
  extractedName: string | null;
  extractedEmail: string | null;
  extractedPhone: string | null;
  linkedinUrl: string | null;
  githubUrl: string | null;
  portfolioUrl: string | null;
  summaryText: string;
  rawTextPreview: string;
  skills: string[];
  education: EducationEntry[];
  experience: ExperienceEntry[];
  projects: ProjectEntry[];
  certifications: string[];
  warnings: string[];
  estimatedExperienceMonths: number;
  detectedCgpa: number | null;
  parsedAt: string;
}

export interface ResumeRecord {
  id: number;
  candidateId: number;
  originalFilename: string;
  contentType: string;
  fileSizeBytes: number;
  parseStatus: ParseStatus;
  parseConfidence: number;
  parseError: string | null;
  uploadedAt: string;
  isActive: boolean;
  parsedData: ParsedResumeDetails | null;
}

export interface JobPosting {
  id: number;
  recruiterId: number;
  recruiterName: string;
  title: string;
  companyName: string;
  jobType: JobType;
  workMode: WorkMode;
  location: string;
  ctcMinLpa: number | null;
  ctcMaxLpa: number | null;
  minCgpa: number;
  minExperienceYears: number;
  eligibleDepartments: string[];
  requiredSkills: string[];
  preferredSkills: string[];
  interviewRounds: string[];
  description: string;
  applicationDeadline: string | null;
  status: JobStatus;
  applicantCount: number;
  createdAt: string;
}

export interface MatchPreview {
  jobId: number;
  jobTitle: string;
  matchScore: number;
  eligible: boolean;
  eligibilityNotes: string;
  matchedSkills: string[];
  missingRequiredSkills: string[];
  matchedPreferredSkills: string[];
}

export interface JobApplication {
  id: number;
  jobId: number;
  jobTitle: string;
  companyName: string;
  candidateId: number;
  candidateName: string;
  candidateEmail: string;
  candidateDepartment: string | null;
  candidateCgpa: number | null;
  candidateExperienceYears: number;
  resumeId: number | null;
  resumeFilename: string | null;
  status: ApplicationStatus;
  matchScore: number;
  matchedSkills: string[];
  missingSkills: string[];
  eligibilityPassed: boolean;
  eligibilityNotes: string | null;
  recruiterNotes: string | null;
  appliedAt: string;
  updatedAt: string;
}

export interface InterviewFeedback {
  id: number;
  technicalRating: number;
  communicationRating: number;
  problemSolvingRating: number;
  overallRecommendation: Recommendation;
  comments: string;
  submittedBy: string;
  submittedAt: string;
}

export interface InterviewRecord {
  id: number;
  applicationId: number;
  jobId: number;
  jobTitle: string;
  companyName: string;
  candidateId: number;
  candidateName: string;
  candidateEmail: string;
  roundNumber: number;
  roundType: InterviewRoundType;
  interviewerName: string;
  interviewerEmail: string;
  scheduledStart: string;
  scheduledEnd: string;
  mode: InterviewMode;
  meetingLinkOrVenue: string;
  status: InterviewStatus;
  candidateResponseNote: string | null;
  rescheduleReason: string | null;
  notes: string | null;
  feedback: InterviewFeedback | null;
  createdAt: string;
  updatedAt: string;
}

export interface SlotWindow {
  start: string;
  end: string;
}

export interface ConflictSummary {
  interviewId: number;
  conflictWith: string;
  details: string;
  scheduledStart: string;
  scheduledEnd: string;
}

export interface AvailabilityResponse {
  available: boolean;
  conflicts: ConflictSummary[];
  suggestedSlots: SlotWindow[];
}

export interface PlacementOffer {
  id: number;
  applicationId: number;
  jobId: number;
  companyName: string;
  candidateId: number;
  candidateName: string;
  candidateEmail: string;
  offeredCtcLpa: number;
  roleTitle: string;
  joiningDate: string | null;
  offerExpiresAt: string | null;
  status: OfferStatus;
  notes: string | null;
  extendedAt: string;
  respondedAt: string | null;
}

export interface AnalyticsOverview {
  totalCandidates: number;
  placedCandidates: number;
  placementRatePercent: number;
  totalResumesParsed: number;
  averageParseConfidence: number;
  openJobs: number;
  totalApplications: number;
  activeInterviews: number;
  completedInterviews: number;
  offersExtended: number;
  offersAccepted: number;
  averageOfferedCtcLpa: number;
  highestOfferedCtcLpa: number;
  applicationsByStatus: Record<string, number>;
  departmentStats: Array<{
    department: string;
    totalCandidates: number;
    placedCandidates: number;
  }>;
  topSkills: Array<{
    skill: string;
    candidateCount: number;
    jobDemandCount: number;
  }>;
}

export interface AuditLogEntry {
  id: number;
  actorEmail: string;
  action: string;
  entityType: string;
  entityId: number | null;
  detailsJson: string | null;
  createdAt: string;
}
