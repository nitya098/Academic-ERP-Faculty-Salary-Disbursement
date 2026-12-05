import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { CheckCircle2, Edit3, History, Send, Trash2, Users } from 'lucide-react';
import { useAuth } from '../auth/AuthContext';
import ErrorBanner from '../components/ErrorBanner';
import EditSalaryModal from '../components/EditSalaryModal';
import EditDisbursementModal from '../components/EditDisbursementModal';

const formatINR = (val) =>
  new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 2
  }).format(Number(val || 0));

function currentYearMonth() {
  const d = new Date();
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  return `${y}-${m}`;
}

function todayIso() {
  return new Date().toISOString().slice(0, 10);
}

export default function AdminDashboardPage() {
  const { authFetch, user } = useAuth();

  const [activeTab, setActiveTab] = useState('faculty');
  const [departments, setDepartments] = useState([]);
  const [facultyList, setFacultyList] = useState([]);
  const [disbursements, setDisbursements] = useState([]);

  const [selectedDept, setSelectedDept] = useState('');
  const [search, setSearch] = useState('');
  const [payMonth, setPayMonth] = useState(currentYearMonth);
  const [paymentDate, setPaymentDate] = useState(todayIso);
  const [description, setDescription] = useState(() => `Monthly Salary - ${currentYearMonth()}`);

  const [selectedIds, setSelectedIds] = useState([]);
  const [customAmounts, setCustomAmounts] = useState({});

  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(null);
  const [successMsg, setSuccessMsg] = useState('');

  const [editingFaculty, setEditingFaculty] = useState(null);
  const [editingDisbursement, setEditingDisbursement] = useState(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const params = new URLSearchParams();
      if (selectedDept) params.set('departmentId', selectedDept);
      if (search.trim()) params.set('search', search.trim());
      if (payMonth) params.set('payMonth', payMonth);

      const disbParams = new URLSearchParams();
      if (selectedDept) disbParams.set('departmentId', selectedDept);

      const [depts, fac, disb] = await Promise.all([
        authFetch('/api/admin/departments'),
        authFetch(`/api/admin/faculty?${params.toString()}`),
        authFetch(`/api/admin/disbursements?${disbParams.toString()}`)
      ]);

      setDepartments(depts || []);
      setFacultyList(fac || []);
      setDisbursements(disb || []);
    } catch (err) {
      setError(err);
    } finally {
      setLoading(false);
    }
  }, [authFetch, selectedDept, search, payMonth]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  // Keep description synced if user hasn't customized away from default pattern
  const handlePayMonthChange = (val) => {
    setPayMonth(val);
    setDescription(`Monthly Salary - ${val}`);
    setSelectedIds([]);
  };

  const toggleSelect = (employeeId) => {
    setSelectedIds((prev) =>
      prev.includes(employeeId) ? prev.filter((id) => id !== employeeId) : [...prev, employeeId]
    );
  };

  const selectableFaculty = useMemo(
    () =>
      facultyList.filter(
        (f) => f.active && !f.paidForSelectedMonth && f.employeeId !== user?.employeeId
      ),
    [facultyList, user]
  );

  const selectAllUnpaid = () => {
    const unpaidIds = selectableFaculty.map((f) => f.employeeId);
    const allSelected =
      unpaidIds.length > 0 && unpaidIds.every((id) => selectedIds.includes(id));
    setSelectedIds(allSelected ? [] : unpaidIds);
  };

  const selectedTotal = useMemo(() => {
    return selectedIds.reduce((sum, id) => {
      const f = facultyList.find((item) => item.employeeId === id);
      if (!f) return sum;
      const override = customAmounts[id];
      const amt = override !== undefined && override !== '' ? Number(override) : Number(f.baseSalary);
      return sum + (Number.isFinite(amt) ? amt : 0);
    }, 0);
  }, [selectedIds, facultyList, customAmounts]);

  const handleDisburse = async (targetIds) => {
    setError(null);
    setSuccessMsg('');

    if (!targetIds || targetIds.length === 0) {
      setError('Select at least one faculty member to disburse salary.');
      return;
    }

    const customPayload = {};
    for (const id of targetIds) {
      const val = customAmounts[id];
      if (val !== undefined && val !== '') {
        customPayload[id] = Number(val);
      }
    }

    setSubmitting(true);
    try {
      const result = await authFetch('/api/admin/disbursements', {
        method: 'POST',
        body: JSON.stringify({
          employeeIds: targetIds,
          payMonth,
          paymentDate,
          description: description.trim(),
          customAmounts: customPayload
        })
      });

      setSuccessMsg(
        `Successfully disbursed ${result.disbursedCount} salary record(s) for ${result.payMonth} totaling ${formatINR(result.totalDisbursedAmount)}.`
      );
      setSelectedIds([]);
      setCustomAmounts({});
      await loadData();
    } catch (err) {
      setError(err);
    } finally {
      setSubmitting(false);
    }
  };

  const handleSaveSalaryDetails = async (employeeId, payload) => {
    await authFetch(`/api/admin/faculty/${employeeId}/salary`, {
      method: 'PUT',
      body: JSON.stringify(payload)
    });
    setSuccessMsg('Faculty salary details updated successfully.');
    await loadData();
  };

  const handleSaveDisbursement = async (id, payload) => {
    await authFetch(`/api/admin/disbursements/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload)
    });
    setSuccessMsg('Salary disbursement record updated successfully.');
    await loadData();
  };

  const handleDeleteDisbursement = async (id) => {
    if (!window.confirm('Void/delete this disbursement record?')) return;
    setError(null);
    setSuccessMsg('');
    try {
      await authFetch(`/api/admin/disbursements/${id}`, { method: 'DELETE' });
      setSuccessMsg('Disbursement record removed.');
      await loadData();
    } catch (err) {
      setError(err);
    }
  };

  const totalFacultyCount = facultyList.length;
  const paidForMonthCount = facultyList.filter((f) => f.paidForSelectedMonth).length;
  const monthDisbursedSum = disbursements
    .filter((d) => d.payMonth === payMonth)
    .reduce((sum, d) => sum + Number(d.amount || 0), 0);

  return (
    <div>
      <div style={{ marginBottom: '1.1rem' }}>
        <h1 style={{ margin: 0, fontSize: '1.45rem' }}>Accounts Department — Salary Disbursement</h1>
        <p style={{ margin: '0.25rem 0 0', color: '#475569', fontSize: '0.9rem' }}>
          Modify faculty salary details and disburse salaries for a single faculty or a selected batch.
        </p>
      </div>

      <div className="kpi-grid">
        <div className="kpi-card">
          <div className="kpi-label">Employees Shown</div>
          <div className="kpi-value mono">{totalFacultyCount}</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Paid for {payMonth}</div>
          <div className="kpi-value mono">{paidForMonthCount}</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Disbursed ({payMonth})</div>
          <div className="kpi-value mono">{formatINR(monthDisbursedSum)}</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Selected Batch Total</div>
          <div className="kpi-value mono">{formatINR(selectedTotal)}</div>
        </div>
      </div>

      <ErrorBanner error={error} onDismiss={() => setError(null)} />

      {successMsg && (
        <div className="alert alert-success" role="status">
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
            <CheckCircle2 size={18} />
            <span>{successMsg}</span>
          </div>
          <button
            type="button"
            className="btn btn-sm btn-secondary"
            onClick={() => setSuccessMsg('')}
          >
            Dismiss
          </button>
        </div>
      )}

      <div className="card">
        <div className="tabs">
          <button
            type="button"
            className={`tab-btn ${activeTab === 'faculty' ? 'active' : ''}`}
            onClick={() => setActiveTab('faculty')}
          >
            <Users size={16} /> Faculty &amp; Disbursement
          </button>
          <button
            type="button"
            className={`tab-btn ${activeTab === 'ledger' ? 'active' : ''}`}
            onClick={() => setActiveTab('ledger')}
          >
            <History size={16} /> Disbursement Ledger ({disbursements.length})
          </button>
        </div>

        <div className="toolbar">
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.75rem' }}>
            <div className="field-group">
              <label htmlFor="filter-month">Target Pay Month</label>
              <input
                id="filter-month"
                type="month"
                value={payMonth}
                onChange={(e) => handlePayMonthChange(e.target.value)}
              />
            </div>

            <div className="field-group">
              <label htmlFor="filter-dept">Department</label>
              <select
                id="filter-dept"
                value={selectedDept}
                onChange={(e) => setSelectedDept(e.target.value)}
              >
                <option value="">All Departments</option>
                {departments.map((d) => (
                  <option key={d.departmentId} value={d.departmentId}>
                    {d.name}
                  </option>
                ))}
              </select>
            </div>

            {activeTab === 'faculty' && (
              <div className="field-group">
                <label htmlFor="filter-search">Search Faculty</label>
                <input
                  id="filter-search"
                  type="text"
                  placeholder="Name, email, or title..."
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                />
              </div>
            )}
          </div>

          {activeTab === 'faculty' && (
            <button
              type="button"
              className="btn btn-secondary"
              onClick={selectAllUnpaid}
              disabled={selectableFaculty.length === 0}
            >
              {selectableFaculty.length > 0 &&
              selectableFaculty.every((f) => selectedIds.includes(f.employeeId))
                ? 'Clear Selection'
                : `Select All Unpaid (${selectableFaculty.length})`}
            </button>
          )}
        </div>

        {loading ? (
          <p style={{ color: '#64748b' }}>Loading records...</p>
        ) : activeTab === 'faculty' ? (
          <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th style={{ width: 42 }}>Pick</th>
                    <th>Faculty / Employee</th>
                    <th>Department</th>
                    <th>Base Salary</th>
                    <th>Disbursement Override</th>
                    <th>Status ({payMonth})</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {facultyList.length === 0 ? (
                    <tr>
                      <td colSpan={7} style={{ textAlign: 'center', color: '#64748b' }}>
                        No employees matched your filter.
                      </td>
                    </tr>
                  ) : (
                    facultyList.map((f) => {
                      const isSelf = f.employeeId === user?.employeeId;
                      const checked = selectedIds.includes(f.employeeId);
                      return (
                        <tr key={f.employeeId}>
                          <td>
                            <input
                              type="checkbox"
                              aria-label={`Select ${f.fullName}`}
                              checked={checked}
                              onChange={() => toggleSelect(f.employeeId)}
                              disabled={isSelf}
                            />
                          </td>
                          <td>
                            <div style={{ fontWeight: 600 }}>{f.fullName}</div>
                            <div style={{ fontSize: '0.8rem', color: '#64748b' }}>
                              {f.title} • {f.email}
                            </div>
                          </td>
                          <td>{f.departmentName}</td>
                          <td className="mono" style={{ fontWeight: 600 }}>
                            {formatINR(f.baseSalary)}
                          </td>
                          <td>
                            <input
                              type="number"
                              step="0.01"
                              min="1"
                              placeholder={String(f.baseSalary)}
                              aria-label={`Custom amount for ${f.fullName}`}
                              value={customAmounts[f.employeeId] ?? ''}
                              onChange={(e) =>
                                setCustomAmounts((prev) => ({
                                  ...prev,
                                  [f.employeeId]: e.target.value
                                }))
                              }
                              style={{ width: 135 }}
                              disabled={isSelf}
                            />
                          </td>
                          <td>
                            {!f.active ? (
                              <span className="badge badge-inactive">Inactive</span>
                            ) : f.paidForSelectedMonth ? (
                              <span className="badge badge-paid">Paid</span>
                            ) : (
                              <span className="badge badge-pending">Pending</span>
                            )}
                          </td>
                          <td>
                            <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap' }}>
                              <button
                                type="button"
                                className="btn btn-secondary btn-sm"
                                onClick={() => setEditingFaculty(f)}
                              >
                                <Edit3 size={14} /> Modify Salary
                              </button>
                              <button
                                type="button"
                                className="btn btn-primary btn-sm"
                                disabled={submitting || isSelf}
                                onClick={() => handleDisburse([f.employeeId])}
                                title={
                                  isSelf
                                    ? 'Accounts officer cannot self-disburse'
                                    : `Disburse salary for ${f.fullName}`
                                }
                              >
                                <Send size={14} /> Disburse
                              </button>
                            </div>
                          </td>
                        </tr>
                      );
                    })
                  )}
                </tbody>
              </table>
            </div>

            <div className="disburse-bar">
              <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.85rem', flex: 1 }}>
                <div className="field-group">
                  <label htmlFor="disb-pay-date">Payment Date</label>
                  <input
                    id="disb-pay-date"
                    type="date"
                    value={paymentDate}
                    onChange={(e) => setPaymentDate(e.target.value)}
                  />
                </div>

                <div className="field-group" style={{ flex: 1, minWidth: 240 }}>
                  <label htmlFor="disb-desc">Disbursement Description</label>
                  <input
                    id="disb-desc"
                    type="text"
                    maxLength={255}
                    value={description}
                    onChange={(e) => setDescription(e.target.value)}
                  />
                </div>
              </div>

              <button
                type="button"
                className="btn btn-primary"
                disabled={submitting || selectedIds.length === 0}
                onClick={() => handleDisburse(selectedIds)}
              >
                <Send size={16} />
                {submitting
                  ? 'Disbursing...'
                  : `Disburse Selected (${selectedIds.length}) — ${formatINR(selectedTotal)}`}
              </button>
            </div>
          </>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Pay Month</th>
                  <th>Payment Date</th>
                  <th>Faculty</th>
                  <th>Department</th>
                  <th>Amount</th>
                  <th>Description</th>
                  <th>Disbursed By</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {disbursements.length === 0 ? (
                  <tr>
                    <td colSpan={8} style={{ textAlign: 'center', color: '#64748b' }}>
                      No salary disbursements found.
                    </td>
                  </tr>
                ) : (
                  disbursements.map((d) => (
                    <tr key={d.id}>
                      <td className="mono" style={{ fontWeight: 600 }}>
                        {d.payMonth}
                      </td>
                      <td className="mono">{d.paymentDate}</td>
                      <td>
                        <div style={{ fontWeight: 600 }}>{d.employeeName}</div>
                        <div style={{ fontSize: '0.78rem', color: '#64748b' }}>{d.employeeTitle}</div>
                      </td>
                      <td>{d.departmentName}</td>
                      <td className="mono" style={{ fontWeight: 600 }}>
                        {formatINR(d.amount)}
                      </td>
                      <td>{d.description}</td>
                      <td style={{ fontSize: '0.82rem', color: '#475569' }}>
                        {d.disbursedByName}
                      </td>
                      <td>
                        <div style={{ display: 'flex', gap: '0.4rem' }}>
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            onClick={() => setEditingDisbursement(d)}
                          >
                            <Edit3 size={14} /> Edit
                          </button>
                          <button
                            type="button"
                            className="btn btn-danger btn-sm"
                            onClick={() => handleDeleteDisbursement(d.id)}
                          >
                            <Trash2 size={14} /> Void
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {editingFaculty && (
        <EditSalaryModal
          faculty={editingFaculty}
          onClose={() => setEditingFaculty(null)}
          onSave={handleSaveSalaryDetails}
        />
      )}

      {editingDisbursement && (
        <EditDisbursementModal
          record={editingDisbursement}
          onClose={() => setEditingDisbursement(null)}
          onSave={handleSaveDisbursement}
        />
      )}
    </div>
  );
}
