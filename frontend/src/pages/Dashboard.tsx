import { useEffect } from 'react';
import { useBeliefStore } from '../stores/beliefStore';
import { useCognitiveEventStore } from '../stores/cognitiveEventStore';
import { useNewsStore } from '../stores/newsStore';
import { fetchMarket, fetchSectors } from '../api/beliefs';
import { fetchRecentEvents } from '../api/cognition';
import { fetchRecentNews } from '../api/news';
import MarketBeliefCard from '../components/beliefs/MarketBeliefCard';
import SectorBeliefGrid from '../components/beliefs/SectorBeliefGrid';
import CognitiveEventFeed from '../components/events/CognitiveEventFeed';
import NewsFeed from '../components/news/NewsFeed';

export default function Dashboard() {
  const { market, sectors, setMarket, setSectors } = useBeliefStore();
  const { events, setEvents } = useCognitiveEventStore();
  const { articles, setArticles } = useNewsStore();

  useEffect(() => {
    fetchMarket().then(setMarket).catch(() => {});
    fetchSectors().then(setSectors).catch(() => {});
    fetchRecentEvents(50).then(setEvents).catch(() => {});
    fetchRecentNews(20).then(setArticles).catch(() => {});
  }, [setMarket, setSectors, setEvents, setArticles]);

  return (
    <div className="p-6 space-y-6">
      <h2 className="text-xl font-bold">Dashboard</h2>
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
        <div className="lg:col-span-1">
          <MarketBeliefCard market={market} />
        </div>
        <div className="lg:col-span-2">
          <SectorBeliefGrid sectors={sectors} />
        </div>
      </div>
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <section>
          <h3 className="text-sm font-semibold mb-2 text-slate-300">Cognitive Events</h3>
          <CognitiveEventFeed events={events} />
        </section>
        <section>
          <h3 className="text-sm font-semibold mb-2 text-slate-300">News</h3>
          <NewsFeed articles={articles} />
        </section>
      </div>
    </div>
  );
}
