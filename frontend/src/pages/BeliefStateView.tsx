import { useEffect } from 'react';
import { useBeliefStore } from '../stores/beliefStore';
import { fetchTickers } from '../api/beliefs';
import TickerBeliefCard from '../components/beliefs/TickerBeliefCard';

export default function BeliefStateView() {
  const { tickers, setTickers } = useBeliefStore();

  useEffect(() => {
    fetchTickers().then(setTickers).catch(() => {});
  }, [setTickers]);

  const items = Object.values(tickers);

  return (
    <div className="p-6">
      <h2 className="text-xl font-bold mb-4">Ticker Beliefs ({items.length})</h2>
      {items.length === 0 ? (
        <p className="text-slate-400 text-sm">no ticker beliefs yet — they're created as news mentions tickers or agents evaluate symbols.</p>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-3">
          {items.map(t => <TickerBeliefCard key={t.symbol} ticker={t} />)}
        </div>
      )}
    </div>
  );
}
