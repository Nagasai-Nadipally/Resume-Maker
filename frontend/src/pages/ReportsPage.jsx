import { useEffect, useState, useMemo } from 'react';
import { Link } from 'react-router-dom';
import { Trash2, ArrowUpRight, Search } from 'lucide-react';
import { fetchReports, deleteReport } from '../api/api.js';

function statusFor(score) {
  if (score >= 75) return { label: 'STRONG', color: 'text-cleared' };
  if (score >= 50) return { label: 'PARTIAL', color: 'text-gold' };
  return { label: 'WEAK', color: 'text-hold' };
}

function snippet(text, n = 90) {
  if (!text) return '';
  const clean = text.replace(/\s+/g, ' ').trim();
  return clean.length > n ? clean.slice(0, n) + '…' : clean;
}

export default function ReportsPage() {
  const [reports, setReports] = useState([]);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [query, setQuery] = useState('');

  const load = () => {
    setLoading(true);
    fetchReports()
      .then((data) => {
        setReports(data);
        setError('');
      })
      .catch((err) => {
        setError(
          err.response?.data?.error ||
            `Could not load saved reports (${err.message}). Is the backend running?`
        );
      })
      .finally(() => setLoading(false));
  };

  useEffect(load, []);

  const handleDelete = async (id) => {
    if (!confirm('Delete this report?')) return;
    await deleteReport(id);
    setReports((prev) => prev.filter((r) => r.id !== id));
  };

  // Filter by job description (case-insensitive). Falls back to filename match too.
  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return reports;
    return reports.filter((r) => {
      const jd = (r.jobDescription || '').toLowerCase();
      const name = (r.fileName || '').toLowerCase();
      return jd.includes(q) || name.includes(q);
    });
  }, [reports, query]);

  return (
    <div>
      <p className="font-mono text-xs tracking-[0.3em] text-gold uppercase mb-2">History</p>
      <h1 className="font-display text-3xl font-semibold mb-6">Saved Reports</h1>

      {/* Search filter */}
      {reports.length > 0 && (
        <div className="relative mb-5">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-parchment/40" />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search reports by job description…"
            className="w-full bg-navy-700 border border-parchment/20 rounded-lg pl-10 pr-4 py-2.5 text-sm text-parchment placeholder:text-parchment/30 focus:outline-none focus:border-gold/60"
          />
        </div>
      )}

      {error && (
        <p className="text-hold mb-4 bg-hold/10 border border-hold/30 rounded-lg px-4 py-3 text-sm">
          {error}
        </p>
      )}

      {loading && !error && (
        <p className="text-parchment/40 font-mono text-sm">Loading…</p>
      )}

      {!loading && reports.length === 0 && !error && (
        <p className="text-parchment/40 font-mono text-sm">No reports yet. Analyze a resume to get started.</p>
      )}

      {reports.length > 0 && filtered.length === 0 && (
        <p className="text-parchment/40 font-mono text-sm">No reports match “{query}”.</p>
      )}

      {filtered.length > 0 && (
        <div className="bg-navy-700 border border-parchment/10 rounded-xl overflow-hidden">
          <div className="grid grid-cols-[1fr_auto_auto_auto] gap-4 px-5 py-3 border-b border-parchment/10 font-mono text-[10px] uppercase tracking-widest text-parchment/40">
            <span>Resume / Job Description</span>
            <span>Date</span>
            <span>Score</span>
            <span className="text-right">Match</span>
          </div>
          {filtered.map((r) => {
            const status = statusFor(r.atsScore);
            return (
              <div
                key={r.id}
                className="grid grid-cols-[1fr_auto_auto_auto] gap-4 items-center px-5 py-4 border-b border-parchment/5 last:border-0 hover:bg-navy-600/50 transition"
              >
                <div className="min-w-0">
                  <Link to={`/result/${r.id}`} className="flex items-center gap-1.5 text-parchment font-medium hover:text-gold transition truncate">
                    <span className="truncate">{r.fileName}</span>
                    <ArrowUpRight className="w-3.5 h-3.5 shrink-0" />
                  </Link>
                  {r.jobDescription && (
                    <p className="text-xs text-parchment/40 truncate mt-0.5">{snippet(r.jobDescription)}</p>
                  )}
                </div>
                <span className="font-mono text-xs text-parchment/40 whitespace-nowrap">
                  {new Date(r.createdAt).toLocaleDateString()}
                </span>
                <span className="font-mono text-sm text-parchment/80 tabular-nums">{r.atsScore}%</span>
                <div className="flex items-center gap-3 justify-end">
                  <span className={`font-mono text-[10px] tracking-widest ${status.color}`}>{status.label}</span>
                  <button
                    onClick={() => handleDelete(r.id)}
                    aria-label={`Delete report for ${r.fileName}`}
                    className="text-parchment/30 hover:text-hold transition"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
