import { BrowserRouter, Routes, Route, NavLink } from 'react-router-dom';
import { FileSearch } from 'lucide-react';
import HomePage from './pages/HomePage.jsx';
import AnalyzePage from './pages/AnalyzePage.jsx';
import ResultPage from './pages/ResultPage.jsx';
import ReportsPage from './pages/ReportsPage.jsx';

function NavBar() {
  const linkClass = ({ isActive }) =>
    `px-3 py-1.5 text-xs font-mono uppercase tracking-widest transition border-b-2 ${
      isActive
        ? 'border-gold text-parchment'
        : 'border-transparent text-parchment/50 hover:text-parchment/80'
    }`;

  return (
    <header className="sticky top-0 z-10 bg-navy-800/95 backdrop-blur border-b border-parchment/10">
      <div className="max-w-5xl mx-auto flex items-center justify-between px-6 py-4">
        <div className="flex items-center gap-3">
          <FileSearch className="w-5 h-5 text-gold" strokeWidth={2} />
          <div className="font-display font-semibold text-lg tracking-tight">Resume Maker</div>
        </div>
        <nav className="flex gap-1">
          <NavLink to="/" end className={linkClass}>Home</NavLink>
          <NavLink to="/analyze" className={linkClass}>Analyze</NavLink>
          <NavLink to="/reports" className={linkClass}>Reports</NavLink>
        </nav>
      </div>
    </header>
  );
}

export default function App() {
  return (
    <BrowserRouter>
      <div className="min-h-screen bg-navy bg-grain">
        <NavBar />
        <main className="max-w-5xl mx-auto px-6 py-10">
          <Routes>
            <Route path="/" element={<HomePage />} />
            <Route path="/analyze" element={<AnalyzePage />} />
            <Route path="/result/:id" element={<ResultPage />} />
            <Route path="/reports" element={<ReportsPage />} />
          </Routes>
        </main>
        <footer className="max-w-5xl mx-auto px-6 py-8 text-parchment/30 text-xs font-mono">
          RESUME MAKER &middot; AI-POWERED RESUME SCREENING
        </footer>
      </div>
    </BrowserRouter>
  );
}
