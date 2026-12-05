import React from 'react';
import { Navigate } from 'react-router-dom';
import { ShieldAlert } from 'lucide-react';
import { useAuth } from './AuthContext';

export default function ProtectedRoute({ requiredRole, children }) {
  const { isAuthenticated, user } = useAuth();

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  if (requiredRole && user.role !== requiredRole) {
    return (
      <div className="container">
        <div className="card" style={{ maxWidth: 560, margin: '2rem auto', textAlign: 'center' }}>
          <ShieldAlert size={40} color="#b91c1c" style={{ marginBottom: '0.5rem' }} />
          <h2 style={{ margin: '0 0 0.5rem' }}>403 — Access Restricted</h2>
          <p style={{ color: '#475569', marginBottom: '1rem' }}>
            Signed in as <strong>{user.email}</strong> ({user.role}, {user.departmentName}). Only{' '}
            <strong>Accounts Department Admin</strong> users can modify salaries or disburse payroll.
          </p>
          <a href="/my-salary" className="btn btn-primary" style={{ textDecoration: 'none' }}>
            Go to My Salary Dashboard
          </a>
        </div>
      </div>
    );
  }

  return children;
}
