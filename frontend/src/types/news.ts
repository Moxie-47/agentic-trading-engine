export interface NewsArticle {
  id: string;
  scrapedAt: string;
  sourceName: string;
  title: string;
  content: string;
  summary: string | null;
  url: string;
  publishedAt: string | null;
  tickersMentioned: string[] | null;
  sectorsMentioned: string[] | null;
  sentimentScore: number | null;
  relevanceScore: number | null;
  eventType: string | null;
}
