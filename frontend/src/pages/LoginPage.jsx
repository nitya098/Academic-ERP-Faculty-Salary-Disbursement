import React, { useCallback, useEffect, useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { ShieldCheck, Wallet } from 'lucide-react';
import { useAuth } from '../auth/AuthContext';
import GoogleSignInButton from '../auth/GoogleSignInButton';
import ErrorBanner from '../components/ErrorBanner';
import { apiRequest } from '../api/client';

export default function LoginPage() {
  const { isAuthenticated, user, loginWithGoogle } = useAuth();
  const navigate = useNavigate();

  const [clientId, setClientId] = useState(import.meta.env.VITE_GOOGLE_CLIENT_ID || '');
  const [configLoaded, setConfigLoaded] = useState(Boolean(import.meta.env.VITE_GOOGLE_CLIENT_ID));
  const [error, setError] = useState(null);
  const [signingIn, setSigningIn] = useState(false);

  useEffect(() => {
    if (clientId) return;
    apiRequest('/api/auth/config')
      .then((cfg) => {
        if (cfg?.googleClientId) {
          setClientId(cfg.googleClientId);
        }
      })
      .catch(() => {
        // Backend may be offline during isolated preview
      })
      .finally(() => setConfigLoaded(true));
  }, [clientId]);

  const handleCredential = useCallback(
    async (idToken) => {
      setError(null);
      setSigningIn(true);
      try {
        const session = await loginWithGoogle(idToken);
        const dest = session.user.role === 'ADMIN' ? '/admin' : '/my-salary';
        navigate(dest, { replace: true });
      } catch (err) {
        setError(err);
      } finally {
        setSigningIn(false);
      }
    },
    [loginWithGoogle, navigate]
  );

  if (isAuthenticated) {
    return <Navigate to={user.role === 'ADMIN' ? '/admin' : '/my-salary'} replace />;
  }

  return (
    <div className="login-shell">
      <div className="login-card">
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', marginBottom: '1rem' }}>
          <div className="brand-badge" style={{ width: 44, height: 44, color: '#fff' }}>
            <Wallet size={22} />
          </div>
          <div>
            <h1 style={{ margin: 0, fontSize: '1.35rem' }}>Academic ERP</h1>
            <p style={{ margin: 0, fontSize: '0.85rem', color: '#475569' }}>
              Faculty Salary Disbursement (Module 6.4)
            </p>
          </div>
        </div>

        <p style={{ color: '#334155', fontSize: '0.92rem', marginBottom: '1.25rem' }}>
          Sign in with your authorized Google account. Role-Based Access Control (RBAC) routes{' '}
          <strong>Accounts Department Admins</strong> to salary management &amp; disbursement and{' '}
          <strong>Faculty Users</strong> to their personal salary dashboard.
        </p>

        <ErrorBanner error={error} onDismiss={() => setError(null)} />

        {signingIn && (
          <div className="alert alert-info">Verifying Google ID token with backend...</div>
        )}

        <div
          style={{
            padding: '1.25rem',
            background: '#f8fafc',
            border: '1px solid #e2e8f0',
            borderRadius: 10,
            textAlign: 'center'
          }}
        >
          {clientId ? (
            <GoogleSignInButton
              clientId={clientId}
              onCredential={handleCredential}
              onError={(msg) => setError(msg)}
            />
          ) : configLoaded ? (
            <div style={{ fontSize: '0.86rem', color: '#475569', textAlign: 'left' }}>
              <strong>Google OAuth Client ID not configured yet.</strong>
              <p style={{ margin: '0.4rem 0 0' }}>
                Set <code>GOOGLE_CLIENT_ID</code> on the backend and{' '}
                <code>VITE_GOOGLE_CLIENT_ID</code> in <code>frontend/.env</code>, then restart.
              </p>
            </div>
          ) : (
            <p style={{ margin: 0, fontSize: '0.86rem', color: '#64748b' }}>
              Checking OAuth configuration...
            </p>
          )}
        </div>

        <div
          style={{
            marginTop: '1.25rem',
            paddingTop: '1rem',
            borderTop: '1px solid #e2e8f0',
            display: 'flex',
            gap: '0.5rem',
            alignItems: 'flex-start',
            fontSize: '0.8rem',
            color: '#64748b'
          }}
        >
          <ShieldCheck size={18} style={{ flexShrink: 0, color: '#1d4ed8' }} />
          <span>
            Google ID tokens are verified server-side against Google JWKS (RS256, issuer, audience,
            expiry) before issuing an Academic ERP session token.
          </span>
        </div>
      </div>
    </div>
  );
}
