export interface MarketBelief {
  id: number;
  bullishConfidence: number;
  bearishConfidence: number;
  volatilityConfidence: number;
  activeRegime: string;
  niftyTrend: string;
  indiaVixLevel: number | null;
  fiiSentiment: number;
  diiSentiment: number;
  lastMutationReason: string | null;
  updatedAt: string;
}

export interface SectorBelief {
  id: number;
  sectorName: string;
  momentumConfidence: number;
  sentimentConfidence: number;
  flowDirection: string;
  rotationScore: number;
  contradictionScore: number;
  lastMutationReason: string | null;
  updatedAt: string;
}

export interface TickerBelief {
  id: number;
  symbol: string;
  sectorName: string | null;
  bullishConfidence: number;
  bearishConfidence: number;
  volumeConfidence: number;
  newsSentiment: number;
  contradictionScore: number;
  lastMutationReason: string | null;
  updatedAt: string;
}

export interface BeliefMutationLog {
  id: string;
  createdAt: string;
  beliefType: string;
  beliefKey: string;
  fieldMutated: string;
  oldValue: number | null;
  newValue: number | null;
  mutationDelta: number | null;
  mutationSource: string;
  reasoning: string | null;
}
