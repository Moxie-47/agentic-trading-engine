import { Route, Routes } from 'react-router-dom';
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

export default function App() {
  useWebSocket();
  return (
    <div className="flex h-full">
      <Sidebar />
      <div className="flex flex-col flex-1 min-w-0">
        <div className="flex-1 overflow-auto">
          <Routes>
            <Route path="/" element={<Dashboard />} />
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
            <Route path="/trading" element={<TradingAnalysisView />} />
            <Route path="/zerodha/login" element={<KiteAuthView />} />
          </Routes>
        </div>
        <StatusBar />
      </div>
    </div>
  );
}
