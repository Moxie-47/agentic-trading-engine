export interface CognitiveEvent {
  id: string;
  createdAt: string;
  eventType: string;
  aggregateId: string;
  aggregateType: string;
  payload: string;
  sourceAgent: string | null;
  causationId: string | null;
  correlationId: string | null;
  version: number;
}
