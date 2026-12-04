import { useState } from 'react';
import { AlertTriangle, Award, BookOpen, Briefcase, Download, ExternalLink, FileText, FolderGit2, X } from 'lucide-react';
import { api, formatBytes, formatDateTime } from '../lib/api';
import type { ResumeRecord } from '../types/api';
import { StatusBadge } from './StatusBadge';

export function ResumeInspectorModal({
  resume,
  onClose,
}: {
  resume: ResumeRecord;
  onClose: () => void;
}) {
  const [showRawText, setShowRawText] = useState(false);
  const p = resume.parsedData;

  return (
    <div className="fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-xs flex items-center justify-center p-4">
      <div className="bg-white rounded-2xl shadow-2xl border border-slate-200 max-w-4xl w-full max-h-[90vh] flex flex-col overflow-hidden">
        <div className="px-6 py-4 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <div className="flex items-center gap-3">
            <div className="h-10 w-10 rounded-xl bg-indigo-100 text-indigo-700 flex items-center justify-center">
              <FileText className="h-5 w-5" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h3 className="font-display font-bold text-slate-900 text-base">{resume.originalFilename}</h3>
                <StatusBadge value={resume.parseStatus} />
              </div>
              <p className="text-xs text-slate-500">
                {formatBytes(resume.fileSizeBytes)} · Uploaded {formatDateTime(resume.uploadedAt)} · Confidence{' '}
                <span className="font-mono font-semibold text-slate-800">{resume.parseConfidence}%</span>
              </p>
            </div>
          </div>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => api.resumes.download(resume.id, resume.originalFilename)}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50 cursor-pointer"
            >
              <Download className="h-3.5 w-3.5" />
              Download File
            </button>
            <button
              type="button"
              onClick={onClose}
              className="rounded-lg p-1.5 text-slate-400 hover:text-slate-600 hover:bg-slate-100 cursor-pointer"
            >
              <X className="h-5 w-5" />
            </button>
          </div>
        </div>

        <div className="flex-1 overflow-y-auto p-6 space-y-6">
          {!p ? (
            <div className="rounded-xl border border-slate-200 bg-slate-50 p-6 text-center text-sm text-slate-600">
              No structured parse data available for this document.
            </div>
          ) : (
            <>
              <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
                <div className="rounded-xl border border-slate-200 p-4 bg-slate-50/50">
                  <div className="text-xs font-semibold uppercase tracking-wider text-slate-500">Detected Identity</div>
                  <div className="mt-2 font-semibold text-slate-900">{p.extractedName || 'Not detected'}</div>
                  <div className="text-xs text-slate-600 mt-1">{p.extractedEmail || 'No email'}</div>
                  <div className="text-xs text-slate-600">{p.extractedPhone || 'No phone'}</div>
                </div>

                <div className="rounded-xl border border-slate-200 p-4 bg-slate-50/50">
                  <div className="text-xs font-semibold uppercase tracking-wider text-slate-500">Academic &amp; Tenure</div>
                  <div className="mt-2 flex items-baseline gap-4">
                    <div>
                      <span className="text-lg font-mono font-bold text-slate-900">
                        {p.detectedCgpa ?? '—'}
                      </span>
                      <span className="text-xs text-slate-500 ml-1">CGPA</span>
                    </div>
                    <div>
                      <span className="text-lg font-mono font-bold text-slate-900">
                        {p.estimatedExperienceMonths}
                      </span>
                      <span className="text-xs text-slate-500 ml-1">exp mos</span>
                    </div>
                  </div>
                  <div className="mt-2 flex flex-wrap gap-2">
                    {p.linkedinUrl && (
                      <a
                        href={p.linkedinUrl}
                        target="_blank"
                        rel="noreferrer"
                        className="inline-flex items-center gap-1 text-xs font-medium text-indigo-600 hover:underline"
                      >
                        LinkedIn <ExternalLink className="h-3 w-3" />
                      </a>
                    )}
                    {p.githubUrl && (
                      <a
                        href={p.githubUrl}
                        target="_blank"
                        rel="noreferrer"
                        className="inline-flex items-center gap-1 text-xs font-medium text-indigo-600 hover:underline"
                      >
                        GitHub <ExternalLink className="h-3 w-3" />
                      </a>
                    )}
                  </div>
                </div>

                <div className="rounded-xl border border-slate-200 p-4 bg-slate-50/50">
                  <div className="text-xs font-semibold uppercase tracking-wider text-slate-500">Extraction Quality</div>
                  <div className="mt-2 flex items-center gap-3">
                    <div className="flex-1 h-2.5 rounded-full bg-slate-200 overflow-hidden">
                      <div
                        className={`h-full rounded-full ${
                          resume.parseConfidence >= 80
                            ? 'bg-emerald-500'
                            : resume.parseConfidence >= 55
                              ? 'bg-indigo-500'
                              : 'bg-amber-500'
                        }`}
                        style={{ width: `${resume.parseConfidence}%` }}
                      />
                    </div>
                    <span className="font-mono text-sm font-bold text-slate-800">{resume.parseConfidence}%</span>
                  </div>
                  <div className="text-xs text-slate-500 mt-2">
                    {p.skills.length} canonical skills · {p.experience.length} roles · {p.education.length} degrees
                  </div>
                </div>
              </div>

              {p.warnings.length > 0 && (
                <div className="rounded-xl border border-amber-200 bg-amber-50 p-4">
                  <div className="flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-amber-800">
                    <AlertTriangle className="h-4 w-4" />
                    Parser Diagnostics
                  </div>
                  <ul className="mt-2 list-disc list-inside text-xs text-amber-900 space-y-1">
                    {p.warnings.map((w, i) => (
                      <li key={i}>{w}</li>
                    ))}
                  </ul>
                </div>
              )}

              <div>
                <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500 mb-2.5">
                  Normalized Technical &amp; Domain Skills ({p.skills.length})
                </h4>
                <div className="flex flex-wrap gap-2">
                  {p.skills.length === 0 ? (
                    <span className="text-xs text-slate-500">No canonical skills matched.</span>
                  ) : (
                    p.skills.map((skill) => (
                      <span
                        key={skill}
                        className="rounded-lg bg-indigo-50 border border-indigo-200 px-2.5 py-1 text-xs font-semibold text-indigo-800"
                      >
                        {skill}
                      </span>
                    ))
                  )}
                </div>
              </div>

              <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                <div>
                  <h4 className="flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-slate-500 mb-3">
                    <Briefcase className="h-3.5 w-3.5" /> Experience Timeline
                  </h4>
                  <div className="space-y-3">
                    {p.experience.length === 0 ? (
                      <p className="text-xs text-slate-500">No structured work experience detected.</p>
                    ) : (
                      p.experience.map((exp, idx) => (
                        <div key={idx} className="rounded-xl border border-slate-200 p-3.5">
                          <div className="font-semibold text-sm text-slate-900">{exp.role}</div>
                          <div className="text-xs text-slate-500 mt-0.5">
                            {[exp.company, exp.period, exp.durationMonths > 0 ? `${exp.durationMonths} mos` : '']
                              .filter(Boolean)
                              .join(' · ')}
                          </div>
                          {exp.highlights.length > 0 && (
                            <ul className="mt-2 space-y-1 text-xs text-slate-600 list-disc list-inside">
                              {exp.highlights.map((h, hi) => (
                                <li key={hi}>{h}</li>
                              ))}
                            </ul>
                          )}
                        </div>
                      ))
                    )}
                  </div>
                </div>

                <div className="space-y-5">
                  <div>
                    <h4 className="flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-slate-500 mb-3">
                      <BookOpen className="h-3.5 w-3.5" /> Education
                    </h4>
                    <div className="space-y-2.5">
                      {p.education.length === 0 ? (
                        <p className="text-xs text-slate-500">No education entries extracted.</p>
                      ) : (
                        p.education.map((edu, idx) => (
                          <div key={idx} className="rounded-xl border border-slate-200 p-3">
                            <div className="font-semibold text-sm text-slate-900">{edu.degree}</div>
                            <div className="text-xs text-slate-600 mt-0.5">
                              {[edu.institution, edu.graduationYear, edu.score].filter(Boolean).join(' · ')}
                            </div>
                          </div>
                        ))
                      )}
                    </div>
                  </div>

                  {p.projects.length > 0 && (
                    <div>
                      <h4 className="flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-slate-500 mb-2.5">
                        <FolderGit2 className="h-3.5 w-3.5" /> Projects
                      </h4>
                      <div className="space-y-2.5">
                        {p.projects.map((proj, idx) => (
                          <div key={idx} className="rounded-xl border border-slate-200 p-3">
                            <div className="font-semibold text-sm text-slate-900">{proj.title}</div>
                            {proj.summary && <p className="text-xs text-slate-600 mt-1">{proj.summary}</p>}
                          </div>
                        ))}
                      </div>
                    </div>
                  )}

                  {p.certifications.length > 0 && (
                    <div>
                      <h4 className="flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-slate-500 mb-2">
                        <Award className="h-3.5 w-3.5" /> Certifications
                      </h4>
                      <ul className="space-y-1 text-xs text-slate-700 list-disc list-inside">
                        {p.certifications.map((c, idx) => (
                          <li key={idx}>{c}</li>
                        ))}
                      </ul>
                    </div>
                  )}
                </div>
              </div>

              <div>
                <button
                  type="button"
                  onClick={() => setShowRawText((s) => !s)}
                  className="text-xs font-semibold text-indigo-600 hover:underline cursor-pointer"
                >
                  {showRawText ? 'Hide Extracted Raw Text' : 'Inspect Extracted Raw Text'}
                </button>
                {showRawText && (
                  <pre className="mt-2 rounded-xl bg-slate-900 text-slate-100 p-4 text-xs overflow-x-auto max-h-60 whitespace-pre-wrap">
                    {p.rawTextPreview}
                  </pre>
                )}
              </div>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
