import React, { useState } from 'react';
import { loginUser } from '../services/api';

function LoginPage({ onLogin }) {
  const [identifier, setIdentifier] = useState('');
  const [password,   setPassword]   = useState('');
  const [error,      setError]      = useState('');
  const [loading,    setLoading]    = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await loginUser(identifier.trim(), password);
      if (res.data.success) {
        localStorage.setItem('user', JSON.stringify(res.data.user));
        onLogin(res.data.user);
      } else {
        setError(res.data.message || 'Login failed.');
      }
    } catch (err) {
      setError(
        err.response?.data?.message ||
        'Cannot reach server. Make sure backend is running on port 8080.'
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="login-page">
      <div className="login-card">
        <div className="login-brand">
          <div className="logo-icon">🏢</div>
          <h1>Attendance System</h1>
          <p>Sign in to your account</p>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="form-group" style={{ marginBottom: 14 }}>
            <label className="form-label">Employee ID or Email</label>
            <input
              className="form-input"
              placeholder="EMP001 or emp@company.com"
              value={identifier}
              onChange={e => setIdentifier(e.target.value)}
              required
              autoFocus
            />
          </div>
          <div className="form-group" style={{ marginBottom: 20 }}>
            <label className="form-label">Password</label>
            <input
              type="password"
              className="form-input"
              placeholder="••••••••"
              value={password}
              onChange={e => setPassword(e.target.value)}
              required
            />
          </div>

          {error && <div className="alert alert-error">⚠ {error}</div>}

          <button
            type="submit"
            className="btn btn-green"
            style={{ width: '100%', justifyContent: 'center', padding: '12px' }}
            disabled={loading}
          >
            {loading ? 'Signing in…' : 'Sign in →'}
          </button>
        </form>

        <p style={{ textAlign: 'center', marginTop: 20, fontSize: 12, color: 'var(--muted)' }}>
          Admin: ADMIN001 / admin123 &nbsp;·&nbsp; Employee: EMP001 / pass123
        </p>
      </div>
    </div>
  );
}

export default LoginPage;
