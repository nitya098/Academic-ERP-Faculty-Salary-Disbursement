import React from 'react';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import App from '../App';

describe('Academic ERP Faculty Salary Frontend', () => {
  beforeEach(() => {
    sessionStorage.clear();
    vi.restoreAllMocks();
    window.history.pushState({}, '', '/');
  });

  it('redirects unauthenticated users to login page', async () => {
    global.fetch = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      headers: { get: () => 'application/json' },
      json: async () => ({ googleClientId: '', googleConfigured: false })
    });

    render(<App />);
    expect(await screen.findByRole('heading', { name: /Academic ERP/i })).toBeInTheDocument();
    expect(screen.getByText(/Faculty Salary Disbursement \(Module 6\.4\)/i)).toBeInTheDocument();
  });

  it('blocks Normal USER from Admin console with 403 view', async () => {
    sessionStorage.setItem(
      'academic_erp_salary_session',
      JSON.stringify({
        accessToken: 'jwt-user',
        user: {
          employeeId: 2,
          fullName: 'Asha Rao',
          email: 'asha@iiitb.ac.in',
          role: 'USER',
          departmentName: 'Computer Science',
          baseSalary: 135000
        }
      })
    );
    window.history.pushState({}, '', '/admin');

    render(<App />);
    expect(await screen.findByText(/403 — Access Restricted/i)).toBeInTheDocument();
  });

  it('allows Accounts ADMIN to view faculty and disburse selected salaries', async () => {
    sessionStorage.setItem(
      'academic_erp_salary_session',
      JSON.stringify({
        accessToken: 'jwt-admin',
        user: {
          employeeId: 1,
          fullName: 'Nitya Shree',
          email: 'admin@iiitb.ac.in',
          role: 'ADMIN',
          departmentName: 'Accounts',
          baseSalary: 95000
        }
      })
    );
    window.history.pushState({}, '', '/admin');

    const facultyPayload = [
      {
        employeeId: 2,
        firstName: 'Asha',
        lastName: 'Rao',
        fullName: 'Asha Rao',
        email: 'asha@iiitb.ac.in',
        title: 'Associate Professor',
        baseSalary: 135000,
        role: 'USER',
        active: true,
        departmentId: 2,
        departmentName: 'Computer Science',
        paidForSelectedMonth: false
      }
    ];

    global.fetch = vi.fn(async (url, opts) => {
      if (url.startsWith('/api/admin/departments')) {
        return {
          ok: true,
          status: 200,
          headers: { get: () => 'application/json' },
          json: async () => [{ departmentId: 2, name: 'Computer Science', capacity: 40 }]
        };
      }
      if (url.startsWith('/api/admin/faculty')) {
        return {
          ok: true,
          status: 200,
          headers: { get: () => 'application/json' },
          json: async () => facultyPayload
        };
      }
      if (url === '/api/admin/disbursements' && opts?.method === 'POST') {
        return {
          ok: true,
          status: 201,
          headers: { get: () => 'application/json' },
          json: async () => ({
            payMonth: '2026-12',
            disbursedCount: 1,
            totalDisbursedAmount: 135000,
            disbursements: []
          })
        };
      }
      if (url.startsWith('/api/admin/disbursements')) {
        return {
          ok: true,
          status: 200,
          headers: { get: () => 'application/json' },
          json: async () => []
        };
      }
      return { ok: false, status: 404, headers: { get: () => '' } };
    });

    render(<App />);

    expect(await screen.findByText('Asha Rao')).toBeInTheDocument();

    fireEvent.click(screen.getByLabelText('Select Asha Rao'));
    fireEvent.click(screen.getByRole('button', { name: /Disburse Selected \(1\)/i }));

    await waitFor(() => {
      expect(screen.getByText(/Successfully disbursed 1 salary record/i)).toBeInTheDocument();
    });
  });
});
