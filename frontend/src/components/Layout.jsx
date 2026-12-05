import React from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { LogOut, Wallet } from 'lucide-react';
import { useAuth } from '../auth/AuthContext';

export default function Layout({ children }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = async () => {
    await logout();
    navigate('/login', { replace: true });
  };

  return (
    <div>
      <header className="topbar">
        <div className="brand">
          <div className="brand-badge">
            <Wallet size={18} />
          </div>
          <div>
            <div className="brand-title">Academic ERP — Payroll &amp; Disbursement</div>
            <div className="brand-sub">Module 6.4 • Faculty Salary Management</div>
          </div>
        </div>

        <nav className="topbar-nav">
          {user?.role === 'ADMIN' && (
            <NavLink
              to="/admin"
              className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
            >
              Accounts Console
            </NavLink>
          )}
          <NavLink
            to="/my-salary"
            className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
          >
            My Salary
          </NavLink>

          {user && (
            <div className="user-chip">
              <span>{user.fullName}</span>
              <span style={{ color: '#94a3b8' }}>({user.departmentName})</span>
              <span className={`role-pill ${user.role === 'ADMIN' ? 'admin' : 'user'}`}>
                {user.role}
              </span>
            </div>
          )}

          <button type="button" className="btn btn-secondary btn-sm" onClick={handleLogout}>
            <LogOut size={14} /> Sign Out
          </button>
        </nav>
      </header>

      <main className="container">{children}</main>
    </div>
  );
}
