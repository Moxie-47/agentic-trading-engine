import { useEffect, useState } from 'react';
import { Route, Routes, Navigate, useLocation } from 'react-router-dom';
import Sidebar from './components/layout/Sidebar';
import StatusBar from './components/layout/StatusBar';
import Dashboard from './pages/Dashboard';
import BeliefStateView from './pages/BeliefStateView';
import PropagationGraphView from './pages/PropagationGraphView';
import NewsIntelligenceView from './pages/NewsIntelligenceView';
import CognitiveEventStream from './pages/CognitiveEventStream';
import ContradictionMonitor from './pages/ContradictionMonitor';
import CausalityGraphView from './pages/CausalityGraphView';
import AgentActivityMonitor from './pages/AgentActivityMonitor';
import ConfidenceHeatmap from './pages/ConfidenceHeatmap';
import ReplayTimelineView from './pages/ReplayTimelineView';
import SearchIntelligenceView from './pages/SearchIntelligenceView';
import BeliefMutationAudit from './pages/BeliefMutationAudit';
import KiteAuthView from './pages/KiteAuthView';
import TradingAnalysisView from './pages/TradingAnalysisView';
import { useWebSocket } from './hooks/useWebSocket';

function useKiteAuth() {
  const [ready, setReady] = useState<boolean | null>(null);
  useEffect(() => {
    const check = () =>
      fetch('/api/kite/auth/status').then(r => r.json())
        .then(s => setReady(!!s.hasActiveSession))
        .catch(() => setReady(false));
    check();
    const id = setInterval(check, 3000);
    return () => clearInterval(id);
  }, []);
  return ready;
}

function RequireKite({ children }: { children: React.ReactNode }) {
  const ready = useKiteAuth();
  const location = useLocation();
  if (ready === null) return <div className="flex items-center justify-center h-full text-slate-400">Checking Kite session...</div>;
  if (!ready) return <Navigate to="/zerodha/login" state={{ from: location }} replace />;
  return <>{children}</>;
}

export default function App() {
  useWebSocket();
  return (
    <div className="flex h-full">
      <Routes>
        <Route path="/zerodha/login" element={
          <div className="flex flex-col flex-1 min-w-0 h-full">
            <KiteAuthView />
          </div>
        } />
        <Route path="/*" element={
          <RequireKite>
            <Sidebar />
            <div className="flex flex-col flex-1 min-w-0">
              <div className="flex-1 overflow-auto">
                <Routes>
                  <Route path="/" element={<Dashboard />} />
                  <Route path="/trading" element={<TradingAnalysisView />} />
                  <Route path="/beliefs" element={<BeliefStateView />} />
                  <Route path="/propagation" element={<PropagationGraphView />} />
                  <Route path="/news" element={<NewsIntelligenceView />} />
                  <Route path="/events" element={<CognitiveEventStream />} />
                  <Route path="/contradictions" element={<ContradictionMonitor />} />
                  <Route path="/heatmap" element={<ConfidenceHeatmap />} />
                  <Route path="/causality" element={<CausalityGraphView />} />
                  <Route path="/agents" element={<AgentActivityMonitor />} />
                  <Route path="/replay" element={<ReplayTimelineView />} />
                  <Route path="/search" element={<SearchIntelligenceView />} />
                  <Route path="/audit" element={<BeliefMutationAudit />} />
                </Routes>
              </div>
              <StatusBar />
            </div>
          </RequireKite>
        } />
      </Routes>
    </div>
  );
}
