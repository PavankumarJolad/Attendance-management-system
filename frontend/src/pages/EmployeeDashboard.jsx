import React, { useState, useEffect } from 'react';
import {
  markLogin, markLogout, getTodayStatus, getMyHistory,
  requestDeviceReset, getDeviceInfoApi,
} from '../services/api';

const fmt = (t) => (t ? String(t).substring(11, 16) || String(t).substring(0, 5) : '—');
const fmtDate = (d) => d || '—';

function EmployeeDashboard({ user }) {
  const [tab,         setTab]         = useState('mark');
  const [selType,     setSelType]     = useState('');
  const [todayRec,    setTodayRec]    = useState(null);
  const [history,     setHistory]     = useState([]);
  const [deviceInfo,  setDeviceInfo]  = useState(null);
  const [resetReason, setResetReason] = useState('');
  const [msg,         setMsg]         = useState({ text: '', type: '' });
  const [loading,     setLoading]     = useState(false);
  const [initLoad,    setInitLoad]    = useState(true);

  useEffect(() => { loadAll(); }, []);

  const loadAll = async () => {
    setInitLoad(true);
    await Promise.all([loadToday(), loadHistory(), loadDeviceInfo()]);
    setInitLoad(false);
  };

  const loadToday = async () => {
    try {
      const res = await getTodayStatus(user.empId);
      setTodayRec(res.data.hasRecord ? res.data.attendance : null);
    } catch (e) { console.error(e); }
  };

  const loadHistory = async () => {
    try {
      const res = await getMyHistory(user.empId);
      setHistory(Array.isArray(res.data) ? res.data : []);
    } catch (e) { console.error(e); }
  };

  const loadDeviceInfo = async () => {
    try {
      const res = await getDeviceInfoApi(user.empId);
      setDeviceInfo(res.data);
    } catch (e) { console.error(e); }
  };

  const flash = (text, type) => {
    setMsg({ text, type });
    setTimeout(() => setMsg({ text: '', type: '' }), 6000);
  };

  const handleLogin = async () => {
    if (!selType) { flash('Please select Office or WFH.', 'error'); return; }
    setLoading(true);
    try {
      const res = await markLogin(user.empId, selType);
      if (res.data.success) {
        flash(res.data.message, 'success');
        await loadAll();
      } else {
        flash(res.data.message, 'error');
      }
    } catch (e) {
      const msg = e.response?.data?.message || 'Something went wrong.';
      flash(msg, 'error');
    } finally {
      setLoading(false);
    }
  };

  const handleLogout = async () => {
    setLoading(true);
    try {
      const res = await markLogout(user.empId);
      if (res.data.success) {
        flash(res.data.message, 'success');
        await loadAll();
      } else {
        flash(res.data.message, 'error');
      }
    } catch (e) {
      flash(e.response?.data?.message || 'Logout failed.', 'error');
    } finally {
      setLoading(false);
    }
  };

  const handleResetRequest = async () => {
    if (!resetReason.trim()) { flash('Please provide a reason for the reset.', 'error'); return; }
    setLoading(true);
    try {
      const res = await requestDeviceReset(user.empId, resetReason);
      if (res.data.success) {
        flash(res.data.message, 'success');
        setResetReason('');
        await loadDeviceInfo();
      } else {
        flash(res.data.message, 'error');
      }
    } catch (e) {
      flash(e.response?.data?.message || 'Failed to send reset request.', 'error');
    } finally {
      setLoading(false);
    }
  };

  const loggedIn  = !!todayRec;
  const loggedOff = todayRec?.logoutTime != null;
  const today     = new Date().toLocaleDateString('en-GB', { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' });

  return (
    <div className="page">
      <div className="page-header">
        <h1>Hello, {user.name.split(' ')[0]} 👋</h1>
        <p>{today} &nbsp;·&nbsp; {user.department || 'Employee'} &nbsp;·&nbsp; <span style={{ fontFamily: 'var(--mono)', fontSize: 12 }}>{user.empId}</span></p>
      </div>

      <div className="tabs">
        <button className={`tab ${tab === 'mark'    ? 'active' : ''}`} onClick={() => setTab('mark')}>Mark Attendance</button>
        <button className={`tab ${tab === 'history' ? 'active' : ''}`} onClick={() => setTab('history')}>My History</button>
        <button className={`tab ${tab === 'device'  ? 'active' : ''}`} onClick={() => setTab('device')}>Device & Reset</button>
      </div>

      {/* ── MARK ATTENDANCE TAB ── */}
      {tab === 'mark' && (
        <>
          {/* Today's status */}
          <div className="card">
            <div className="card-header"><span>📊</span> Today's Status</div>
            {initLoad ? (
              <p style={{ color: 'var(--muted)', fontSize: 13 }}>Loading…</p>
            ) : loggedIn ? (
              <>
                <div className="today-grid">
                  <div className="today-cell">
                    <div className="tc-lbl">Type</div>
                    <div className="tc-val">
                      <span className={`badge badge-${todayRec.loginType?.toLowerCase()}`}>
                        {todayRec.loginType === 'OFFICE' ? '🏢 Office' : '🏠 WFH'}
                      </span>
                    </div>
                  </div>
                  <div className="today-cell">
                    <div className="tc-lbl">Login</div>
                    <div className="tc-val" style={{ color: 'var(--green)' }}>{fmt(todayRec.loginTime)}</div>
                  </div>
                  <div className="today-cell">
                    <div className="tc-lbl">Logout</div>
                    <div className="tc-val">{fmt(todayRec.logoutTime)}</div>
                  </div>
                  <div className="today-cell">
                    <div className="tc-lbl">Hours</div>
                    <div className="tc-val" style={{ color: loggedOff ? 'var(--green)' : 'var(--amber)' }}>
                      {todayRec.totalHours || 'In progress'}
                    </div>
                  </div>
                </div>
                {!loggedOff && (
                  <div className="alert alert-info" style={{ marginBottom: 0 }}>
                    ✅ Checked in. Remember to mark logout when done.
                  </div>
                )}
                {loggedOff && (
                  <div className="alert alert-success" style={{ marginBottom: 0 }}>
                    ✅ Attendance complete for today. See you tomorrow!
                  </div>
                )}
              </>
            ) : (
              <div className="alert alert-warning" style={{ marginBottom: 0 }}>
                ⚠ No attendance marked yet today.
              </div>
            )}
          </div>

          {/* Mark action */}
          <div className="card">
            <div className="card-header"><span>✅</span> Mark Attendance</div>

            {msg.text && <div className={`alert alert-${msg.type}`}>{msg.text}</div>}

            <div className="alert alert-info" style={{ fontSize: 12, marginBottom: 16 }}>
              <div>
                <strong>Office</strong>: requires office network IP + registered device.<br />
                <strong>WFH</strong>: requires registered device only (no IP check).
              </div>
            </div>

            {!loggedIn && (
              <>
                <div className="type-row">
                  <div className={`type-card ${selType === 'OFFICE' ? 'sel-office' : ''}`} onClick={() => setSelType('OFFICE')}>
                    <div className="tc-icon">🏢</div>
                    <div className="tc-label">Office</div>
                    <div className="tc-sub">Requires office WiFi</div>
                  </div>
                  <div className={`type-card ${selType === 'WFH' ? 'sel-wfh' : ''}`} onClick={() => setSelType('WFH')}>
                    <div className="tc-icon">🏠</div>
                    <div className="tc-label">Work From Home</div>
                    <div className="tc-sub">No WiFi restriction</div>
                  </div>
                </div>
                <button className="btn btn-green" onClick={handleLogin} disabled={loading || !selType}>
                  {loading ? 'Verifying…' : '✅ Mark Login'}
                </button>
              </>
            )}

            {loggedIn && !loggedOff && (
              <>
                <p style={{ fontSize: 13, color: 'var(--muted)', marginBottom: 16 }}>
                  Ready to wrap up for the day?
                </p>
                <button className="btn btn-red" onClick={handleLogout} disabled={loading}>
                  {loading ? 'Marking…' : '🔴 Mark Logout'}
                </button>
              </>
            )}

            {loggedIn && loggedOff && (
              <p style={{ fontSize: 14, color: 'var(--green)', fontWeight: 600 }}>
                ✅ All done for today!
              </p>
            )}
          </div>
        </>
      )}

      {/* ── HISTORY TAB ── */}
      {tab === 'history' && (
        <div className="card">
          <div className="card-header"><span>📋</span> Attendance History</div>
          {history.length === 0 ? (
            <div className="empty"><div className="empty-icon">📭</div>No records found.</div>
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr><th>Date</th><th>Type</th><th>Login</th><th>Logout</th><th>Hours</th><th>Status</th><th>IP</th></tr>
                </thead>
                <tbody>
                  {history.map((r, i) => (
                    <tr key={i}>
                      <td style={{ fontFamily: 'var(--mono)', fontSize: 12 }}>{fmtDate(r.date)}</td>
                      <td><span className={`badge badge-${r.loginType?.toLowerCase()}`}>{r.loginType === 'OFFICE' ? '🏢 Office' : '🏠 WFH'}</span></td>
                      <td style={{ fontFamily: 'var(--mono)' }}>{fmt(r.loginTime)}</td>
                      <td style={{ fontFamily: 'var(--mono)' }}>{fmt(r.logoutTime)}</td>
                      <td style={{ color: r.totalHours ? 'var(--green)' : 'var(--amber)', fontWeight: 600 }}>{r.totalHours || '—'}</td>
                      <td><span className="badge badge-present">{r.status}</span></td>
                      <td style={{ fontFamily: 'var(--mono)', fontSize: 11, color: 'var(--muted)' }}>{r.loginIp || '—'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {/* ── DEVICE & RESET TAB ── */}
      {tab === 'device' && (
        <>
          {/* Current device info */}
          <div className="card">
            <div className="card-header"><span>💻</span> Registered Device</div>
            {deviceInfo?.registered ? (
              <>
                <div style={{ marginBottom: 16 }}>
                  <div style={{ fontSize: 12, color: 'var(--muted)', marginBottom: 4 }}>Device info</div>
                  <div style={{ fontSize: 13, fontFamily: 'var(--mono)', color: 'var(--white)', wordBreak: 'break-all' }}>
                    {deviceInfo.deviceInfo}
                  </div>
                </div>
                <div style={{ display: 'flex', gap: 24, flexWrap: 'wrap' }}>
                  <div>
                    <div style={{ fontSize: 12, color: 'var(--muted)', marginBottom: 2 }}>Registered at</div>
                    <div style={{ fontSize: 13 }}>{deviceInfo.registeredAt?.substring(0, 16) || '—'}</div>
                  </div>
                  <div>
                    <div style={{ fontSize: 12, color: 'var(--muted)', marginBottom: 2 }}>Registered from IP</div>
                    <div style={{ fontSize: 13, fontFamily: 'var(--mono)' }}>{deviceInfo.registeredIp || '—'}</div>
                  </div>
                  <div>
                    <div style={{ fontSize: 12, color: 'var(--muted)', marginBottom: 2 }}>Reset status</div>
                    <div>
                      {deviceInfo.resetRequested
                        ? <span className="badge badge-pending">⏳ Reset pending admin approval</span>
                        : <span className="badge badge-active">✅ Active</span>
                      }
                    </div>
                  </div>
                </div>
              </>
            ) : (
              <div className="alert alert-info" style={{ marginBottom: 0 }}>
                No device registered yet. Your device will be registered automatically when you first mark attendance.
              </div>
            )}
          </div>

          {/* Request reset */}
          <div className="card">
            <div className="card-header"><span>🔄</span> Request Device Reset</div>
            <div className="alert alert-warning" style={{ marginBottom: 16, fontSize: 13 }}>
              Use this if you changed your laptop, reinstalled your browser, or your device is no longer recognized.
              An admin must approve before the old device is cleared.
            </div>

            {msg.text && tab === 'device' && <div className={`alert alert-${msg.type}`}>{msg.text}</div>}

            {deviceInfo?.resetRequested ? (
              <div className="alert alert-info" style={{ marginBottom: 0 }}>
                ⏳ Your reset request is pending admin approval. Please wait or contact your admin.
              </div>
            ) : deviceInfo?.registered ? (
              <>
                <div className="form-group" style={{ marginBottom: 16 }}>
                  <label className="form-label">Reason for reset</label>
                  <textarea
                    className="form-textarea"
                    placeholder="e.g. Got a new laptop, browser reinstalled, system formatted…"
                    value={resetReason}
                    onChange={e => setResetReason(e.target.value)}
                  />
                </div>
                <button className="btn btn-amber" onClick={handleResetRequest} disabled={loading || !resetReason.trim()}>
                  {loading ? 'Sending…' : '📤 Send Reset Request to Admin'}
                </button>
              </>
            ) : (
              <p style={{ fontSize: 13, color: 'var(--muted)' }}>
                No device registered yet. Mark attendance first to bind your device.
              </p>
            )}
          </div>
        </>
      )}
    </div>
  );
}

export default EmployeeDashboard;
