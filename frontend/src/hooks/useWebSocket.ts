import { useEffect, useRef } from 'react';
import { Client, IMessage } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { useBeliefStore } from '../stores/beliefStore';
import { useCognitiveEventStore } from '../stores/cognitiveEventStore';
import { useNewsStore } from '../stores/newsStore';
import { usePropagationStore } from '../stores/propagationStore';

export function useWebSocket() {
  const clientRef = useRef<Client | null>(null);
  const { applyMutation } = useBeliefStore();
  const { addEvent } = useCognitiveEventStore();
  const { pushArticle } = useNewsStore();
  const pushPropagation = usePropagationStore(s => s.push);

  useEffect(() => {
    const client = new Client({
      webSocketFactory: () => new SockJS('/ws/trading'),
      reconnectDelay: 5000,
      onConnect: () => {
        client.subscribe('/topic/beliefs',          (m: IMessage) => safeParse(m, applyMutation));
        client.subscribe('/topic/cognitive-events', (m: IMessage) => safeParse(m, addEvent));
        client.subscribe('/topic/news',             (m: IMessage) => safeParse(m, pushArticle));
        client.subscribe('/topic/propagation',      (m: IMessage) =>
          safeParse(m, (p: any) => pushPropagation({ ts: new Date().toISOString(), ...p })));
        client.subscribe('/topic/contradictions',   (m: IMessage) => safeParse(m, addEvent));
      },
    });
    client.activate();
    clientRef.current = client;
    return () => { client.deactivate(); };
  }, [applyMutation, addEvent, pushArticle, pushPropagation]);
}

function safeParse<T>(msg: IMessage, fn: (v: T) => void) {
  try { fn(JSON.parse(msg.body) as T); } catch { /* ignore malformed */ }
}
