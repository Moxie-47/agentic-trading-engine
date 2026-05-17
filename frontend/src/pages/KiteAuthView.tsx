import { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import {
  fetchKiteLoginUrl,
  fetchKiteStatus,
  exchangeRequestToken,
  type KiteAuthStatus,
} from '../api/kite';

type Stage = 'idle' | 'exchanging' | 'success' | 'error';

export default function KiteAuthView() {
  const [status, setStatus] = useState<KiteAuthStatus | null>(null);
  const [loginUrl, setLoginUrl] = useState<string | null>(null);
  const [loginUrlMessage, setLoginUrlMessage] = useState<string | null>(null);
  const [requestToken, setRequestToken] = useState('');
  const [stage, setStage] = useState<Stage>('idle');
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [params, setParams] = useSearchParams();
  const navigate = useNavigate();

  const refreshStatus = () =>
    fetchKiteStatus().then(setStatus).catch(() => setStatus(null));

  useEffect(() => {
    refreshStatus();
    fetchKiteLoginUrl()
      .then(r => {
        if (r.configured && r.loginUrl) setLoginUrl(r.loginUrl);
        else setLoginUrlMessage(r.message ?? 'Login URL unavailable');
      })
      .catch(() => setLoginUrlMessage('Failed to load login URL'));
  }, []);

  // Auto-exchange request_token from redirect.
  useEffect(() => {
    const fromUrl = params.get('request_token');
    if (!fromUrl || stage !== 'idle') return;
    setRequestToken(fromUrl);
    runExchange(fromUrl);
    params.delete('request_token');
    params.delete('action');
    params.delete('status');
    setParams(params, { replace: true });
  }, [params, stage, setParams]);

  const runExchange = async (tok: string) => {
    if (!tok || !tok.trim()) {
      setErrorMessage('Paste the request_token from the Kite redirect URL.');
      setStage('error');
      return;
    }
    setStage('exchanging');
    setErrorMessage(null);
    try {
      await exchangeRequestToken(tok.trim());
      setStage('success');
      setRequestToken('');
      await refreshStatus();
    } catch (e) {
      const msg = e instanceof Error ? e.message : 'Exchange failed';
      setErrorMessage(msg);
      setStage('error');
    }
  };

  return (
    <div className="p-6 max-w-3xl space-y-6">
      <header>
        <h2 className="text-xl font-bold">Kite Connect — Session</h2>
        <p className="text-xs text-slate-400 mt-1">
          Daily OAuth: log in to Kite, paste the request_token from the redirect URL,
          and the backend exchanges it for an access_token. Token never leaves the server.
        </p>
      </header>

      <section className="bg-card border border-border rounded p-4 space-y-2">
        <h3 className="text-sm font-semibold text-slate-200">Current state</h3>
        {status ? (
          <ul className="text-xs text-slate-300 space-y-1 font-mono">
            <li>api-key configured: <span className={status.apiKeyConfigured ? 'text-green-400' : 'text-red-400'}>{String(status.apiKeyConfigured)}</span></li>
            <li>api-secret configured: <span className={status.apiSecretConfigured ? 'text-green-400' : 'text-red-400'}>{String(status.apiSecretConfigured)}</span></li>
            <li>kite.enabled: <span className={status.kiteEnabled ? 'text-green-400' : 'text-yellow-400'}>{String(status.kiteEnabled)}</span></li>
            <li>active session: <span className={status.hasActiveSession ? 'text-green-400' : 'text-yellow-400'}>{String(status.hasActiveSession)}</span></li>
            {status.hasActiveSession && (
              <>
                <li>userId: <span className="text-slate-100">{status.userId ?? '—'}</span></li>
                <li>issuedAt: <span className="text-slate-100">{status.issuedAt ?? '—'}</span></li>
              </>
            )}
          </ul>
        ) : (
          <p className="text-xs text-slate-500">loading…</p>
        )}
      </section>

      <section className="bg-card border border-border rounded p-4 space-y-3">
        <h3 className="text-sm font-semibold text-slate-200">1. Open Kite login</h3>
        {loginUrl ? (
          <a
            href={loginUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-block bg-blue-600 hover:bg-blue-500 text-white text-sm px-4 py-2 rounded"
          >
            Open Kite Login
          </a>
        ) : (
          <p className="text-xs text-yellow-400">{loginUrlMessage ?? 'loading…'}</p>
        )}
        <p className="text-[11px] text-slate-500">
          After login, Kite redirects to your registered URL with
          <code className="text-slate-300"> ?request_token=…</code>. If the redirect
          URL is <code className="text-slate-300">{window.location.origin}/zerodha/login</code>,
          the token will be picked up automatically.
        </p>
      </section>

      <section className="bg-card border border-border rounded p-4 space-y-3">
        <h3 className="text-sm font-semibold text-slate-200">2. Exchange request_token</h3>
        <form
          onSubmit={(e) => { e.preventDefault(); runExchange(requestToken); }}
          className="flex gap-2"
        >
          <input
            value={requestToken}
            onChange={(e) => setRequestToken(e.target.value)}
            placeholder="paste request_token here"
            className="flex-1 bg-slate-900 border border-border rounded px-3 py-2 text-sm text-slate-100"
            autoComplete="off"
            spellCheck={false}
          />
          <button
            type="submit"
            disabled={stage === 'exchanging' || !requestToken.trim()}
            className="bg-green-600 hover:bg-green-500 disabled:bg-slate-700 disabled:cursor-not-allowed text-white text-sm px-4 py-2 rounded"
          >
            {stage === 'exchanging' ? 'Exchanging…' : 'Exchange'}
          </button>
        </form>
        {stage === 'success' && (
          <p className="text-xs text-green-400">Session issued. Restart ticker bean or wait for next reconnect to pick up the new token.</p>
        )}
        {stage === 'error' && errorMessage && (
          <p className="text-xs text-red-400">{errorMessage}</p>
        )}
      </section>

      <footer className="text-[11px] text-slate-500">
        Need to verify? <button className="underline" onClick={() => navigate(0)}>Reload page</button>
      </footer>
    </div>
  );
}
