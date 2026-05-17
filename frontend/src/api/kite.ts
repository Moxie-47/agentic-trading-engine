import { get, post } from './http';

export interface KiteAuthStatus {
  apiKeyConfigured: boolean;
  apiSecretConfigured: boolean;
  kiteEnabled: boolean;
  hasActiveSession: boolean;
  sessionId?: number;
  userId?: string;
  issuedAt?: string;
}

export interface KiteLoginUrl {
  configured: boolean;
  loginUrl?: string;
  message?: string;
}

export interface KiteExchangeResult {
  sessionId: number;
  userId: string;
  issuedAt: string;
  active: boolean;
}

export const fetchKiteLoginUrl = () => get<KiteLoginUrl>('/kite/auth/login-url');
export const fetchKiteStatus   = () => get<KiteAuthStatus>('/kite/auth/status');
export const exchangeRequestToken = (requestToken: string) =>
  post<KiteExchangeResult>('/kite/auth/exchange', { requestToken });
