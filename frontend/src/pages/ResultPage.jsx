import { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { CheckCircle2, XCircle, AlertCircle, ArrowLeft, ArrowRight } from 'lucide-react';
import { fetchReportById } from '../api/api.js';
import Barcode from '../components/Barcode.jsx';

function ratingForScore(score) {
  if (score >= 85) return 'Excellent';
  if (score >= 70) return 'Strong';
  if (score >= 50) return 'Fair';
  return 'Needs Work';
}

function verdictForScore(score) {
  if (score >= 75) return { label: 'Strong match', color: 'text-cleared', Icon: CheckCircle2 };
  if (score >= 50) return { label: 'Partial match', color: 'text-gold', Icon: AlertCircle };
  return { label: 'Weak match', color: 'text-hold', Icon: XCircle };
}

function ManifestRow({ label, value, max }) {
  const pct = Math.round((value / max) * 100);
  return (
    <div className="flex items-center gap-3 text-sm">
      <span className="w-40 shrink-0 text-navy-800/60 font-mono text-xs uppercase tracking-wide">{label}</span>
      <span className="flex-1 border-b border-dotted border-navy-800/25 translate-y-[-4px]" />
      <span className="w-28 shrink-0">
        <span className="block h-1.5 rounded-full bg-navy-800/10 overflow-hidden">
          <span className="block h-full bg-navy-800/70 rounded-full" style={{ width: `${pct}%` }} />
        </span>
      </span>
      <span className="w-14 text-right font-mono text-xs text-navy-800/70">{value}/{max}</span>
    </div>
  );
}

export default function ResultPage() {
  const { id } = useParams();
  const [report, setReport] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    const cached = sessionStorage.getItem(`report-${id}`);
    if (cached) {
      setReport(JSON.parse(cached));
      return;
    }
    fetchReportById(id)
      .then(setReport)
      .catch(() => setError('Could not load this report.'));
  }, [id]);

  if (error) return <p className="text-hold">{error}</p>;
  if (!report) return <p className="text-parchment/40 font-mono text-sm">Loading report…</p>;

  const { reportId, atsScore, scoreBreakdown, matchingSkills, missingSkills, experienceSummary, improvedBullets } = report;
  const reportCode = `RPT-${String(reportId).padStart(6, '0')}`;
  const rating = ratingForScore(atsScore);
  const verdict = verdictForScore(atsScore);

  return (
    <div className="space-y-8">
      {/* ---- Score card ---- */}
      <div className="rounded-2xl overflow-hidden shadow-2xl shadow-black/30">
        <div className="bg-parchment text-navy-800">
          <div className="p-6 sm:p-8 flex flex-col sm:flex-row gap-6 sm:gap-10">
            <div className="flex-1">
              <div className="flex items-center justify-between mb-6">
                <div>
                  <p className="font-mono text-[10px] uppercase tracking-[0.25em] text-navy-800/50">Score report</p>
                  <p className="font-display font-semibold text-lg">ATS Match Analysis</p>
                </div>
                <p className="font-mono text-xs text-navy-800/50">{reportCode}</p>
              </div>

              <div className="grid grid-cols-2 sm:grid-cols-4 gap-4 mb-7">
                <div>
                  <p className="font-mono text-[10px] uppercase tracking-widest text-navy-800/45 mb-1">Rating</p>
                  <p className="font-display font-semibold text-sm">{rating}</p>
                </div>
                <div>
                  <p className="font-mono text-[10px] uppercase tracking-widest text-navy-800/45 mb-1">Report</p>
                  <p className="font-display font-semibold text-sm">{reportCode}</p>
                </div>
                <div className="col-span-2 sm:col-span-1">
                  <p className="font-mono text-[10px] uppercase tracking-widest text-navy-800/45 mb-1">Result</p>
                  <p className={`flex items-center gap-1.5 font-display font-semibold text-sm ${verdict.color}`}>
                    <verdict.Icon className="w-4 h-4" /> {verdict.label}
                  </p>
                </div>
                <div>
                  <p className="font-mono text-[10px] uppercase tracking-widest text-navy-800/45 mb-1">ATS Score</p>
                  <p className="font-display font-bold text-2xl leading-none">{atsScore}<span className="text-sm">%</span></p>
                </div>
              </div>

              <div className="space-y-2.5">
                <ManifestRow label="Skills Match" value={scoreBreakdown.skillsMatch} max={40} />
                <ManifestRow label="Experience Match" value={scoreBreakdown.experienceMatch} max={25} />
                <ManifestRow label="Keyword Match" value={scoreBreakdown.keywordMatch} max={20} />
                <ManifestRow label="Formatting/Clarity" value={scoreBreakdown.formattingClarity} max={15} />
              </div>
            </div>
          </div>

          {/* Perforated tear line */}
          <div className="perforation mx-6 sm:mx-8" />

          {/* Stub */}
          <div className="p-6 sm:p-8 pt-5 flex items-center justify-between gap-6">
            <div className="text-navy-800/70">
              <Barcode seed={reportCode + atsScore} height={36} className="text-navy-800 w-40 sm:w-56" />
              <p className="font-mono text-[10px] tracking-widest text-navy-800/40 mt-1">{reportCode}</p>
            </div>
            <div className={`stamp ${verdict.color}`}>
              <verdict.Icon className="w-4 h-4" />
              {rating}
            </div>
          </div>
        </div>
      </div>

      {/* ---- Skills ---- */}
      <div className="grid sm:grid-cols-2 gap-4">
        <div className="bg-navy-700 border border-parchment/10 rounded-xl p-5">
          <h3 className="flex items-center gap-2 font-display font-semibold text-cleared mb-3">
            <CheckCircle2 className="w-4 h-4" /> Matching Skills
          </h3>
          <div className="flex flex-wrap gap-2">
            {matchingSkills.length ? matchingSkills.map((s) => (
              <span key={s} className="bg-cleared/15 text-cleared text-xs font-mono px-3 py-1 rounded-full border border-cleared/30">
                {s}
              </span>
            )) : <p className="text-sm text-parchment/40">None detected.</p>}
          </div>
        </div>

        <div className="bg-navy-700 border border-parchment/10 rounded-xl p-5">
          <h3 className="flex items-center gap-2 font-display font-semibold text-hold mb-3">
            <XCircle className="w-4 h-4" /> Missing Skills
          </h3>
          <div className="flex flex-wrap gap-2">
            {missingSkills.length ? missingSkills.map((s) => (
              <span key={s} className="bg-hold/15 text-hold text-xs font-mono px-3 py-1 rounded-full border border-hold/30">
                {s}
              </span>
            )) : <p className="text-sm text-parchment/40">None — great coverage!</p>}
          </div>
        </div>
      </div>

      {/* ---- Experience summary ---- */}
      <div className="bg-navy-700 border border-parchment/10 rounded-xl p-5">
        <p className="font-mono text-[10px] uppercase tracking-widest text-gold mb-2">Experience Summary</p>
        <p className="text-sm text-parchment/70 leading-relaxed">{experienceSummary}</p>
      </div>

      {/* ---- Keyword-optimized bullets ---- */}
      <div className="bg-navy-700 border border-parchment/10 rounded-xl p-5">
        <p className="font-mono text-[10px] uppercase tracking-widest text-gold mb-1">Keyword-Optimized Bullets</p>
        <p className="text-xs text-parchment/50 mb-4">
          Your existing bullets rewritten to include the missing keywords. Swap these into
          your resume so it covers the terms the job description is looking for.
        </p>
        <div className="space-y-4">
          {improvedBullets.map((b, i) => (
            <div key={i} className="grid sm:grid-cols-2 gap-3">
              <div className="bg-hold/10 border border-hold/20 rounded-lg p-3.5 text-sm text-parchment/70">
                <p className="text-[10px] font-mono font-semibold text-hold mb-1.5 tracking-widest">YOUR BULLET</p>
                {b.original}
              </div>
              <div className="bg-cleared/10 border border-cleared/20 rounded-lg p-3.5 text-sm text-parchment/70">
                <p className="text-[10px] font-mono font-semibold text-cleared mb-1.5 tracking-widest">WITH KEYWORDS ADDED</p>
                {b.improved}
              </div>
            </div>
          ))}
        </div>
      </div>

      <div className="flex justify-between text-sm font-mono">
        <Link to="/analyze" className="flex items-center gap-1.5 text-gold hover:text-gold-300 transition">
          <ArrowLeft className="w-4 h-4" /> Analyze another
        </Link>
        <Link to="/reports" className="flex items-center gap-1.5 text-gold hover:text-gold-300 transition">
          View saved reports <ArrowRight className="w-4 h-4" />
        </Link>
      </div>
    </div>
  );
}
