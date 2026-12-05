import React, { useEffect, useState } from 'react';
import { FileText, Shield } from 'lucide-react';
import { useAuth } from '../auth/AuthContext';
import ErrorBanner from '../components/ErrorBanner';

const formatINR = (val) =>
  new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 2
  }).format(Number(val || 0));

export default function MySalaryPage() {
  const { authFetch, user } = useAuth();
  const [records, setRecords] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    setLoading(true);
    authFetch('/api/my-salary/disbursements')
      .then((data) => setRecords(data || []))
      .catch((err) => setError(err))
      .finally(() => setLoading(false));
  }, [authFetch]);

  const totalReceived = records.reduce((sum, r) => sum + Number(r.amount || 0), 0);

  return (
    <div>
      <div style={{ marginBottom: '1.1rem' }}>
        <h1 style={{ margin: 0, fontSize: '1.45rem' }}>My Salary &amp; Disbursements</h1>
        <p style={{ margin: '0.25rem 0 0', color: '#475569', fontSize: '0.9rem' }}>
          Personal salary profile and disbursement history for {user?.fullName}.
        </p>
      </div>

      <div className="kpi-grid">
        <div className="kpi-card">
          <div className="kpi-label">Configured Monthly Base Salary</div>
          <div className="kpi-value mono">{formatINR(user?.baseSalary)}</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Total Received</div>
          <div className="kpi-value mono">{formatINR(totalReceived)}</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Disbursement Count</div>
          <div className="kpi-value mono">{records.length}</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Department &amp; Role</div>
          <div className="kpi-value" style={{ fontSize: '1.05rem', marginTop: '0.5rem' }}>
            {user?.departmentName} • {user?.role}
          </div>
        </div>
      </div>

      <ErrorBanner error={error} onDismiss={() => setError(null)} />

      {user?.role === 'USER' && (
        <div className="alert alert-info">
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
            <Shield size={18} />
            <span>
              Signed in as a <strong>Normal User</strong> ({user.email}). You can view your own
              salary disbursements. Modifying salaries and disbursing payroll is restricted to{' '}
              <strong>Accounts Department Admins</strong>.
            </span>
          </div>
        </div>
      )}

      <div className="card">
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', marginBottom: '0.9rem' }}>
          <FileText size={18} color="#1d4ed8" />
          <h2 style={{ margin: 0, fontSize: '1.1rem' }}>Disbursement History</h2>
        </div>

        {loading ? (
          <p style={{ color: '#64748b' }}>Loading your salary disbursements...</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Pay Month</th>
                  <th>Payment Date</th>
                  <th>Amount</th>
                  <th>Description</th>
                  <th>Processed By</th>
                </tr>
              </thead>
              <tbody>
                {records.length === 0 ? (
                  <tr>
                    <td colSpan={5} style={{ textAlign: 'center', color: '#64748b' }}>
                      No salary disbursements have been recorded for your account yet.
                    </td>
                  </tr>
                ) : (
                  records.map((r) => (
                    <tr key={r.id}>
                      <td className="mono" style={{ fontWeight: 600 }}>
                        {r.payMonth}
                      </td>
                      <td className="mono">{r.paymentDate}</td>
                      <td className="mono" style={{ fontWeight: 600 }}>
                        {formatINR(r.amount)}
                      </td>
                      <td>{r.description}</td>
                      <td>{r.disbursedByName}</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
