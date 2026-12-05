import React, { useState } from 'react';
import ErrorBanner from './ErrorBanner';

export default function EditSalaryModal({ faculty, onClose, onSave }) {
  const [baseSalary, setBaseSalary] = useState(String(faculty.baseSalary ?? ''));
  const [title, setTitle] = useState(faculty.title || '');
  const [active, setActive] = useState(Boolean(faculty.active));
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(null);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError(null);

    const parsed = Number(baseSalary);
    if (!Number.isFinite(parsed) || parsed <= 0) {
      setError('Base salary must be a positive number.');
      return;
    }
    if (!title.trim()) {
      setError('Title / designation is required.');
      return;
    }

    setSaving(true);
    try {
      await onSave(faculty.employeeId, {
        baseSalary: parsed,
        title: title.trim(),
        active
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
        <h3 style={{ marginTop: 0, marginBottom: '0.25rem' }}>Modify Salary Details</h3>
        <p style={{ marginTop: 0, color: '#475569', fontSize: '0.88rem' }}>
          {faculty.fullName} ({faculty.departmentName})
        </p>

        <ErrorBanner error={error} onDismiss={() => setError(null)} />

        <form onSubmit={handleSubmit} style={{ display: 'grid', gap: '0.85rem' }}>
          <div className="field-group">
            <label htmlFor="edit-base-salary">Monthly Base Salary (INR)</label>
            <input
              id="edit-base-salary"
              type="number"
              step="0.01"
              min="1"
              value={baseSalary}
              onChange={(e) => setBaseSalary(e.target.value)}
              required
            />
          </div>

          <div className="field-group">
            <label htmlFor="edit-title">Designation / Title</label>
            <input
              id="edit-title"
              type="text"
              maxLength={100}
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              required
            />
          </div>

          <label style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', fontSize: '0.9rem' }}>
            <input
              type="checkbox"
              checked={active}
              onChange={(e) => setActive(e.target.checked)}
            />
            Active on payroll
          </label>

          <div className="modal-actions">
            <button type="button" className="btn btn-secondary" onClick={onClose} disabled={saving}>
              Cancel
            </button>
            <button type="submit" className="btn btn-primary" disabled={saving}>
              {saving ? 'Saving...' : 'Save Changes'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
