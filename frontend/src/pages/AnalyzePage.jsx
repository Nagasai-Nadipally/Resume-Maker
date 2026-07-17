import { useState, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { UploadCloud, FileCheck2, AlertTriangle, Loader2 } from 'lucide-react';
import { analyzeResume } from '../api/api.js';

export default function AnalyzePage() {
  const [resumeFile, setResumeFile] = useState(null);
  const [jobDescription, setJobDescription] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const fileInputRef = useRef(null);
  const navigate = useNavigate();

  const handleDrop = (e) => {
    e.preventDefault();
    const file = e.dataTransfer.files?.[0];
    if (file) setResumeFile(file);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (!resumeFile) {
      setError('Please upload a resume to continue.');
      return;
    }
    if (!jobDescription.trim()) {
      setError('Please paste the job description you want to compare against.');
      return;
    }

    setLoading(true);
    try {
      const result = await analyzeResume(resumeFile, jobDescription);
      sessionStorage.setItem(`report-${result.reportId}`, JSON.stringify(result));
      navigate(`/result/${result.reportId}`);
    } catch (err) {
      setError(
        err.response?.data?.error ||
          'Analysis failed. Please try again in a moment.'
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="max-w-2xl mx-auto">
      <p className="font-mono text-xs tracking-[0.3em] text-gold uppercase mb-2">Resume analysis</p>
      <h1 className="font-display text-3xl font-semibold mb-8">Analyze Your Resume</h1>

      <form onSubmit={handleSubmit} className="space-y-6">
        {/* Resume upload */}
        <div>
          <label className="flex items-center gap-2 font-mono text-xs uppercase tracking-widest text-parchment/50 mb-2">
            <span className="text-gold">01</span> Resume (PDF or DOCX)
          </label>
          <div
            onDragOver={(e) => e.preventDefault()}
            onDrop={handleDrop}
            onClick={() => fileInputRef.current?.click()}
            className="border-2 border-dashed border-parchment/20 rounded-xl p-10 text-center cursor-pointer hover:border-gold/50 transition bg-navy-700"
          >
            {resumeFile ? (
              <div className="flex items-center justify-center gap-2 text-parchment">
                <FileCheck2 className="w-5 h-5 text-cleared" />
                <span className="font-mono text-sm">{resumeFile.name}</span>
              </div>
            ) : (
              <div className="flex flex-col items-center gap-2 text-parchment/40">
                <UploadCloud className="w-7 h-7" />
                <p className="text-sm">Drag & drop your resume, or click to browse</p>
              </div>
            )}
            <input
              ref={fileInputRef}
              type="file"
              accept=".pdf,.docx"
              className="hidden"
              onChange={(e) => setResumeFile(e.target.files?.[0] || null)}
            />
          </div>
        </div>

        {/* Job description */}
        <div>
          <label className="flex items-center gap-2 font-mono text-xs uppercase tracking-widest text-parchment/50 mb-2">
            <span className="text-gold">02</span> Job Description
          </label>
          <textarea
            value={jobDescription}
            onChange={(e) => setJobDescription(e.target.value)}
            rows={10}
            placeholder="Paste the full job description here..."
            className="w-full bg-navy-700 border border-parchment/20 rounded-xl p-4 text-sm text-parchment placeholder:text-parchment/30 focus:outline-none focus:border-gold/60 font-sans"
          />
        </div>

        {error && (
          <p className="flex items-start gap-2 text-hold text-sm bg-hold/10 border border-hold/30 rounded-lg px-4 py-3">
            <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" />
            {error}
          </p>
        )}

        <button
          type="submit"
          disabled={loading}
          className="w-full flex items-center justify-center gap-2 bg-gold hover:bg-gold-600 disabled:opacity-50 text-navy-800 font-semibold py-3.5 rounded-lg transition"
        >
          {loading ? (
            <>
              <Loader2 className="w-4 h-4 animate-spin" /> Analyzing…
            </>
          ) : (
            'Get My ATS Score'
          )}
        </button>
      </form>
    </div>
  );
}
