import React from 'react';
import { AlertCircle, X } from 'lucide-react';

export default function ErrorBanner({ error, onDismiss }) {
  if (!error) return null;

  const message = typeof error === 'string' ? error : error.message;
  const fieldErrors = typeof error === 'object' ? error.fieldErrors : null;
  const status = typeof error === 'object' ? error.status : null;
  const code = typeof error === 'object' ? error.code : null;

  return (
    <div className="alert alert-error" role="alert">
      <div style={{ display: 'flex', gap: '0.6rem', alignItems: 'flex-start' }}>
        <AlertCircle size={18} style={{ flexShrink: 0, marginTop: 2 }} />
        <div>
          <div style={{ fontWeight: 600 }}>
            {status ? `HTTP ${status}` : 'Error'}
            {code ? ` (${code})` : ''}: {message}
          </div>
          {fieldErrors && Object.keys(fieldErrors).length > 0 && (
            <ul style={{ margin: '0.4rem 0 0 1rem', padding: 0 }}>
              {Object.entries(fieldErrors).map(([field, msg]) => (
                <li key={field}>
                  <strong>{field}:</strong> {msg}
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>
      {onDismiss && (
        <button
          type="button"
          onClick={onDismiss}
          aria-label="Dismiss error"
          style={{
            background: 'transparent',
            border: 'none',
            color: 'inherit',
            cursor: 'pointer',
            padding: 2
          }}
        >
          <X size={16} />
        </button>
      )}
    </div>
  );
}
