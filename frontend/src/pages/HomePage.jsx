import { useNavigate } from 'react-router-dom';
import { ArrowRight } from 'lucide-react';

export default function HomePage() {
  const navigate = useNavigate();

  return (
    <section className="relative overflow-hidden rounded-2xl border border-parchment/10 bg-navy-700 px-8 py-14 sm:px-14 sm:py-20">
      <div className="absolute inset-0 bg-gradient-to-br from-gold/10 via-transparent to-transparent pointer-events-none" />
      <p className="font-mono text-xs tracking-[0.3em] text-gold uppercase mb-4">
        Resume Maker
      </p>
      <h1 className="font-display text-4xl sm:text-5xl font-semibold tracking-tight max-w-2xl leading-[1.1]">
        See your resume the way an ATS sees it.
      </h1>
      <p className="text-parchment/60 max-w-lg mt-5 text-base sm:text-lg">
        Applicant Tracking Systems screen resumes before a human ever reads them.
        Upload your resume and a job description, we'll score the match and tell
        you exactly what to fix.
      </p>
      <button
        onClick={() => navigate('/analyze')}
        className="group mt-9 inline-flex items-center gap-2 bg-gold hover:bg-gold-600 text-navy-800 font-semibold px-6 py-3.5 rounded-lg transition"
      >
        Analyze My Resume
        <ArrowRight className="w-4 h-4 transition group-hover:translate-x-0.5" />
      </button>
    </section>
  );
}
