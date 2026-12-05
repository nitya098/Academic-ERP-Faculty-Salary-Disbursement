import React, { useState } from 'react';
import ErrorBanner from './ErrorBanner';

export default function EditDisbursementModal({ record, onClose, onSave }) {
  const [amount, setAmount] = useState(String(record.amount ?? ''));
  const [paymentDate, setPaymentDate] = useState(record.paymentDate || '');
  const [description, setDescription] = useState(record.description || '');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(null);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError(null);

    const parsed = Number(amount);
    if (!Number.isFinite(parsed) || parsed <= 0) {
      setError('Disbursement amount must be greater than 0.');
      return;
    }

    setSaving(true);
    try {
      await onSave(record.id, {
        amount: parsed,
        paymentDate,
        description: description.trim()
      });
      onClose();
    } catch (err) {
      setError(err);
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true">
      <div className="modal-card">
        <h3 style={{ marginTop: 0, marginBottom: '0.25rem' }}>Modify Disbursement Record</h3>
        <p style={{ marginTop: 0, color: '#475569', fontSize: '0.88rem' }}>
          {record.employeeName} • Pay Month {record.payMonth}
        </p>

        <ErrorBanner error={error} onDismiss={() => setError(null)} />

        <form onSubmit={handleSubmit} style={{ display: 'grid', gap: '0.85rem' }}>
          <div className="field-group">
            <label htmlFor="disb-amount">Disbursed Amount (INR)</label>
            <input
              id="disb-amount"
              type="number"
              step="0.01"
              min="1"
              value={amount}
              onChange={(e) => setAmount(e.target.value)}
              required
            />
          </div>

          <div className="field-group">
            <label htmlFor="disb-date">Payment Date</label>
            <input
              id="disb-date"
              type="date"
              value={paymentDate}
              onChange={(e) => setPaymentDate(e.target.value)}
              required
            />
          </div>

          <div className="field-group">
            <label htmlFor="disb-desc">Description / Remarks</label>
            <input
              id="disb-desc"
              type="text"
              maxLength={255}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              required
            />
          </div>

          <div className="modal-actions">
            <button type="button" className="btn btn-secondary" onClick={onClose} disabled={saving}>
              Cancel
            </button>
            <button type="submit" className="btn btn-primary" disabled={saving}>
              {saving ? 'Updating...' : 'Update Record'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
