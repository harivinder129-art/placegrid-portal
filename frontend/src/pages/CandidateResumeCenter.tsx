import React, { useEffect, useState } from 'react';
import { CheckCircle2, Download, Eye, FileUp, Loader2, Save, Sparkles, UploadCloud } from 'lucide-react';
import { api, formatBytes, formatDateTime } from '../lib/api';
import type { CandidateProfile, ResumeRecord } from '../types/api';
import { StatusBadge } from '../components/StatusBadge';
import { ResumeInspectorModal } from '../components/ResumeInspectorModal';

export function CandidateResumeCenter() {
  const [resumes, setResumes] = useState<ResumeRecord[]>([]);
  const [profile, setProfile] = useState<CandidateProfile | null>(null);
  const [selected, setSelected] = useState<ResumeRecord | null>(null);
  const [inspectModal, setInspectModal] = useState<ResumeRecord | null>(null);
  const [uploading, setUploading] = useState(false);
  const [savingSync, setSavingSync] = useState(false);
  const [banner, setBanner] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  // Editable sync form state
  const [phone, setPhone] = useState('');
  const [department, setDepartment] = useState('');
  const [degree, setDegree] = useState('');
  const [graduationYear, setGraduationYear] = useState('2026');
  const [cgpa, setCgpa] = useState('');
  const [yearsExp, setYearsExp] = useState('0');
  const [skillsText, setSkillsText] = useState('');
  const [linkedinUrl, setLinkedinUrl] = useState('');
  const [githubUrl, setGithubUrl] = useState('');
  const [headline, setHeadline] = useState('');

  const hydrateSyncForm = (r: ResumeRecord | null, p: CandidateProfile | null) => {
    const parsed = r?.parsedData;
    setPhone(parsed?.extractedPhone || p?.phone || '');
    setDepartment(p?.department || '');
    setDegree(parsed?.education?.[0]?.degree || p?.degree || '');
    setGraduationYear(String(p?.graduationYear || 2026));
    setCgpa(String(parsed?.detectedCgpa ?? p?.cgpa ?? ''));
    const expFromParsed =
      parsed && parsed.estimatedExperienceMonths > 0
        ? (parsed.estimatedExperienceMonths / 12).toFixed(1)
        : String(p?.yearsOfExperience ?? 0);
    setYearsExp(expFromParsed);
    setSkillsText((parsed?.skills?.length ? parsed.skills : p?.skills || []).join(', '));
    setLinkedinUrl(parsed?.linkedinUrl || p?.linkedinUrl || '');
    setGithubUrl(parsed?.githubUrl || p?.githubUrl || '');
    setHeadline(p?.headline || '');
  };

  const loadData = async (preferResumeId?: number) => {
    const [rList, prof] = await Promise.all([api.resumes.getMyResumes(), api.candidates.getMyProfile()]);
    setResumes(rList);
    setProfile(prof);
    const chosen =
      (preferResumeId ? rList.find((x) => x.id === preferResumeId) : undefined) ||
      rList.find((x) => x.isActive) ||
      rList[0] ||
      null;
    setSelected(chosen);
    hydrateSyncForm(chosen, prof);
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleFileUpload = async (file: File | undefined) => {
    if (!file) return;
    setUploading(true);
    setBanner(null);
    try {
      const uploaded = await api.resumes.upload(file);
      setBanner({
        type: 'ok',
        text: `Parsed "${uploaded.originalFilename}" with ${uploaded.parseConfidence}% confidence (${
          uploaded.parsedData?.skills.length ?? 0
        } skills extracted).`,
      });
      await loadData(uploaded.id);
    } catch (err) {
      setBanner({
        type: 'err',
        text: err instanceof Error ? err.message : 'Resume upload/parsing failed',
      });
    } finally {
      setUploading(false);
    }
  };

  const handleConfirmSync = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selected) return;
    setSavingSync(true);
    setBanner(null);
    try {
      const parsedSkills = skillsText
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean);
      await api.resumes.confirmProfile(selected.id, {
        phone: phone || undefined,
        department: department || undefined,
        degree: degree || undefined,
        graduationYear: graduationYear ? Number(graduationYear) : undefined,
        cgpa: cgpa ? Number(cgpa) : undefined,
        yearsOfExperience: yearsExp ? Number(yearsExp) : undefined,
        skills: parsedSkills,
        linkedinUrl: linkedinUrl || undefined,
        githubUrl: githubUrl || undefined,
        headline: headline || undefined,
      });
      setBanner({ type: 'ok', text: 'Verified resume fields synced to your active candidate profile.' });
      await loadData(selected.id);
    } catch (err) {
      setBanner({
        type: 'err',
        text: err instanceof Error ? err.message : 'Failed to sync profile',
      });
    } finally {
      setSavingSync(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="font-display text-2xl font-bold text-slate-900">Automated Resume Parser Lab</h1>
        <p className="text-sm text-slate-500 mt-0.5">
          Upload PDF, DOCX, or TXT resumes to extract structured skills, CGPA, education, and experience automatically.
        </p>
      </div>

      {banner && (
        <div
          className={`rounded-xl border px-4 py-3 text-sm font-medium ${
            banner.type === 'ok'
              ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
              : 'border-rose-200 bg-rose-50 text-rose-800'
          }`}
        >
          {banner.text}
        </div>
      )}

      <label className="block rounded-2xl border-2 border-dashed border-indigo-300 bg-white p-8 text-center hover:border-indigo-500 hover:bg-indigo-50/20 transition-colors cursor-pointer">
        <input
          type="file"
          accept=".pdf,.docx,.txt"
          className="hidden"
          disabled={uploading}
          onChange={(e) => {
            const f = e.target.files?.[0];
            handleFileUpload(f);
            e.target.value = '';
          }}
        />
        <div className="mx-auto h-12 w-12 rounded-2xl bg-indigo-100 text-indigo-600 flex items-center justify-center">
          {uploading ? <Loader2 className="h-6 w-6 animate-spin" /> : <UploadCloud className="h-6 w-6" />}
        </div>
        <div className="mt-3 font-display font-bold text-slate-900">
          {uploading ? 'Extracting text & running canonical NLP parser...' : 'Click to upload Resume (PDF, DOCX, TXT)'}
        </div>
        <p className="text-xs text-slate-500 mt-1">
          Powered by Apache PDFBox &amp; Apache POI · Max 10 MB · Instant skill taxonomy normalization
        </p>
      </label>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <div className="lg:col-span-5 bg-white rounded-2xl border border-slate-200 p-5 space-y-4">
          <h2 className="font-display font-bold text-base text-slate-900">
            Uploaded Resume Versions ({resumes.length})
          </h2>
          {resumes.length === 0 ? (
            <p className="text-sm text-slate-500">No resumes uploaded yet.</p>
          ) : (
            <div className="space-y-3">
              {resumes.map((r) => (
                <div
                  key={r.id}
                  onClick={() => {
                    setSelected(r);
                    hydrateSyncForm(r, profile);
                  }}
                  className={`rounded-xl border p-4 cursor-pointer transition-all ${
                    selected?.id === r.id
                      ? 'border-indigo-500 bg-indigo-50/40 ring-1 ring-indigo-500'
                      : 'border-slate-200 hover:border-slate-300'
                  }`}
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0">
                      <div className="flex items-center gap-2">
                        <span className="font-semibold text-sm text-slate-900 truncate">{r.originalFilename}</span>
                        {r.isActive && (
                          <span className="rounded-full bg-indigo-600 px-2 py-0.5 text-[10px] font-bold text-white">
                            ACTIVE
                          </span>
                        )}
                      </div>
                      <div className="text-xs text-slate-500 mt-1">
                        {formatBytes(r.fileSizeBytes)} · {formatDateTime(r.uploadedAt)}
                      </div>
                    </div>
                    <StatusBadge value={r.parseStatus} />
                  </div>

                  <div className="mt-3 flex items-center justify-between">
                    <span className="font-mono text-xs font-semibold text-slate-700">
                      Confidence: {r.parseConfidence}% · {r.parsedData?.skills.length ?? 0} skills
                    </span>
                    <div className="flex items-center gap-2" onClick={(e) => e.stopPropagation()}>
                      <button
                        type="button"
                        onClick={() => setInspectModal(r)}
                        className="inline-flex items-center gap-1 rounded-md border border-slate-300 bg-white px-2 py-1 text-xs font-semibold text-slate-700 hover:bg-slate-50 cursor-pointer"
                      >
                        <Eye className="h-3 w-3" /> Inspect
                      </button>
                      <button
                        type="button"
                        onClick={() => api.resumes.download(r.id, r.originalFilename)}
                        className="inline-flex items-center gap-1 rounded-md border border-slate-300 bg-white px-2 py-1 text-xs font-semibold text-slate-700 hover:bg-slate-50 cursor-pointer"
                      >
                        <Download className="h-3 w-3" />
                      </button>
                      {!r.isActive && (
                        <button
                          type="button"
                          onClick={async () => {
                            await api.resumes.activate(r.id);
                            await loadData(r.id);
                          }}
                          className="inline-flex items-center gap-1 rounded-md bg-slate-900 px-2 py-1 text-xs font-semibold text-white cursor-pointer"
                        >
                          <CheckCircle2 className="h-3 w-3" /> Set Active
                        </button>
                      )}
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="lg:col-span-7 bg-white rounded-2xl border border-slate-200 p-6">
          {!selected ? (
            <div className="h-full flex flex-col items-center justify-center text-center py-12 text-slate-500">
              <FileUp className="h-10 w-10 text-slate-300 mb-3" />
              <div className="font-semibold text-slate-700">Select or upload a resume to review extracted metadata</div>
            </div>
          ) : (
            <form onSubmit={handleConfirmSync} className="space-y-4">
              <div className="flex items-center justify-between border-b border-slate-200 pb-3">
                <div className="flex items-center gap-2">
                  <Sparkles className="h-5 w-5 text-indigo-600" />
                  <div>
                    <h2 className="font-display font-bold text-base text-slate-900">
                      Review Parsed Fields &amp; Sync Profile
                    </h2>
                    <p className="text-xs text-slate-500">
                      Edit any auto-extracted values below before confirming them to your placement profile.
                    </p>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => setInspectModal(selected)}
                  className="rounded-lg border border-indigo-200 bg-indigo-50 px-3 py-1.5 text-xs font-semibold text-indigo-700 cursor-pointer"
                >
                  Full Extraction Report
                </button>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Profile Headline</label>
                <input
                  value={headline}
                  onChange={(e) => setHeadline(e.target.value)}
                  placeholder="e.g., Full-Stack Java & React Engineer"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Phone</label>
                  <input
                    value={phone}
                    onChange={(e) => setPhone(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Department</label>
                  <input
                    value={department}
                    onChange={(e) => setDepartment(e.target.value)}
                    placeholder="Computer Science"
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-4 gap-3">
                <div className="sm:col-span-2">
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Degree</label>
                  <input
                    value={degree}
                    onChange={(e) => setDegree(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">CGPA (0–10)</label>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    max="10"
                    value={cgpa}
                    onChange={(e) => setCgpa(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-mono"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Exp (Years)</label>
                  <input
                    type="number"
                    step="0.1"
                    min="0"
                    max="40"
                    value={yearsExp}
                    onChange={(e) => setYearsExp(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-mono"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">
                  Extracted &amp; Normalized Skills (comma-separated)
                </label>
                <textarea
                  rows={3}
                  value={skillsText}
                  onChange={(e) => setSkillsText(e.target.value)}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-mono"
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">LinkedIn URL</label>
                  <input
                    value={linkedinUrl}
                    onChange={(e) => setLinkedinUrl(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">GitHub URL</label>
                  <input
                    value={githubUrl}
                    onChange={(e) => setGithubUrl(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
              </div>

              <div className="flex justify-end pt-2 border-t border-slate-200">
                <button
                  type="submit"
                  disabled={savingSync}
                  className="inline-flex items-center gap-2 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60 cursor-pointer"
                >
                  <Save className="h-4 w-4" />
                  {savingSync ? 'Syncing...' : 'Confirm & Sync to Profile'}
                </button>
              </div>
            </form>
          )}
        </div>
      </div>

      {inspectModal && <ResumeInspectorModal resume={inspectModal} onClose={() => setInspectModal(null)} />}
    </div>
  );
}
