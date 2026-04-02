import React, { useState, useEffect } from 'react';
import {
  getAllEmployees, addEmployee, deactivateEmp, activateEmp,
  getDashboardStats, getTodayAll, getReport,
  getAllIpConfigs, addIpConfig, deleteIpConfig, toggleIpConfig,
  getPendingResets, approveDeviceReset, adminForceReset, getDeviceInfoApi,
} from '../services/api';

const fmt = (t) => (t ? String(t).substring(11, 16) || String(t).substring(0, 5) : '—');

function AdminDashboard({ user }) {
  const [tab,   setTab]   = useState('overview');
  const [stats, setStats] = useState({});
  const [msg,   setMsg]   = useState({ text: '', type: '' });

  // employees
  const [employees,   setEmployees]   = useState([]);
  const [newEmp,      setNewEmp]      = useState({ empId: '', name: '', email: '', password: '', department: '' });

  // attendance
  const [todayAll,    setTodayAll]    = useState([]);
  const [repStart,    setRepStart]    = useState('');
  const [repEnd,      setRepEnd]      = useState('');
  const [reportRows,  setReportRows]  = useState([]);

  // IP config
  const [ipList,      setIpList]      = useState([]);
  const [newIp,       setNewIp]       = useState({ label: '', ipAddress: '' });

  // devices
  const [pendingResets, setPendingResets] = useState([]);
  const [deviceSearch,  setDeviceSearch]  = useState('');
  const [deviceResult,  setDeviceResult]  = useState(null);

  useEffect(() => {
    loadStats();
    if (tab === 'employees')  loadEmployees();
    if (tab === 'attendance') loadToday();
    if (tab === 'ipconfig')   loadIpList();
    if (tab === 'devices')    loadPendingResets();
  }, [tab]);

  const flash = (text, type) => {
    setMsg({ text, type });
    setTimeout(() => setMsg({ text: '', type: '' }), 5000);
  };

  const loadStats     = async () => { try { const r = await getDashboardStats(); setStats(r.data); } catch (e) {} };
  const loadEmployees = async () => { try { const r = await getAllEmployees();   setEmployees(r.data); } catch (e) {} };
  const loadToday     = async () => { try { const r = await getTodayAll();       setTodayAll(r.data); } catch (e) {} };
  const loadIpList    = async () => { try { const r = await getAllIpConfigs();   setIpList(r.data); } catch (e) {} };
  const loadPendingResets = async () => { try { const r = await getPendingResets(); setPendingResets(r.data); } catch (e) {} };

  // employees
  const handleAddEmp = async (e) => {
    e.preventDefault();
    try {
      const r = await addEmployee(newEmp);
      if (r.data.success) {
        flash('Employee added!', 'success');
        setNewEmp({ empId: '', name: '', email: '', password: '', department: '' });
        loadEmployees();
      } else flash(r.data.message, 'error');
    } catch (err) { flash(err.response?.data?.message || 'Error adding employee.', 'error'); }
  };

  const handleDeactivate = async (id, name) => {
    if (!window.confirm(`Deactivate ${name}?`)) return;
    try { await deactivateEmp(id); flash(`${name} deactivated.`, 'success'); loadEmployees(); }
    catch (e) { flash('Error.', 'error'); }
  };

  const handleActivate = async (id, name) => {
    try { await activateEmp(id); flash(`${name} activated.`, 'success'); loadEmployees(); }
    catch (e) { flash('Error.', 'error'); }
  };

  // report
  const handleReport = async () => {
    if (!repStart || !repEnd) { flash('Select start and end dates.', 'error'); return; }
    try { const r = await getReport(repStart, repEnd); setReportRows(r.data); }
    catch (e) { flash('Failed to load report.', 'error'); }
  };

  // IP
  const handleAddIp = async (e) => {
    e.preventDefault();
    try {
      const r = await addIpConfig(newIp);
      if (r.data.success) {
        flash('IP added!', 'success');
        setNewIp({ label: '', ipAddress: '' });
        loadIpList();
      } else flash(r.data.message, 'error');
    } catch (err) { flash(err.response?.data?.message || 'Error.', 'error'); }
  };

  const handleDeleteIp = async (id, ip) => {
    if (!window.confirm(`Remove IP: ${ip}?`)) return;
    try { await deleteIpConfig(id); flash('IP removed.', 'success'); loadIpList(); }
    catch (e) { flash('Error.', 'error'); }
  };

  const handleToggleIp = async (id) => {
    try { await toggleIpConfig(id); loadIpList(); }
    catch (e) { flash('Error.', 'error'); }
  };

  // devices
  const handleApproveReset = async (empId) => {
    if (!window.confirm(`Approve device reset for ${empId}?`)) return;
    try {
      const r = await approveDeviceReset(empId);
      flash(r.data.message, 'success');
      loadPendingResets();
    } catch (e) { flash('Error.', 'error'); }
  };

  const handleForceReset = async (empId) => {
    if (!window.confirm(`Force-reset device for ${empId}? They will re-register on next login.`)) return;
    try {
      const r = await adminForceReset(empId);
      flash(r.data.message, 'success');
      loadPendingResets();
    } catch (e) { flash('Error.', 'error'); }
  };

  const handleDeviceLookup = async () => {
    if (!deviceSearch.trim()) return;
    try {
      const r = await getDeviceInfoApi(deviceSearch.trim().toUpperCase());
      setDeviceResult(r.data);
    } catch (e) { setDeviceResult({ error: 'Not found.' }); }
  };

  return (
    <div className="page">
      <div className="page-header">
        <h1>Admin Dashboard</h1>
        <p>Manage employees, attendance, office IPs, and device bindings.</p>
      </div>

      {/* Stats */}
      <div className="stats-row">
        <div className="stat-card">
          <div className="stat-num">{stats.totalEmployees ?? '—'}</div>
          <div className="stat-label">Total employees</div>
        </div>
        <div className="stat-card green">
          <div className="stat-num">{stats.presentToday ?? '—'}</div>
          <div className="stat-label">Present today</div>
        </div>
        <div className="stat-card blue">
          <div className="stat-num">{stats.officeToday ?? '—'}</div>
          <div className="stat-label">Office today</div>
        </div>
        <div className="stat-card amber">
          <div className="stat-num">{stats.wfhToday ?? '—'}</div>
          <div className="stat-label">WFH today</div>
        </div>
        <div className="stat-card red">
          <div className="stat-num">{stats.absentToday ?? '—'}</div>
          <div className="stat-label">Absent today</div>
        </div>
        <div className="stat-card purple">
          <div className="stat-num">{pendingResets.length}</div>
          <div className="stat-label">Pending resets</div>
        </div>
      </div>

      {msg.text && <div className={`alert alert-${msg.type}`}>{msg.text}</div>}

      {/* Tabs */}
      <div className="tabs">
        <button className={`tab ${tab === 'overview'   ? 'active' : ''}`} onClick={() => setTab('overview')}>Today</button>
        <button className={`tab ${tab === 'employees'  ? 'active' : ''}`} onClick={() => setTab('employees')}>Employees</button>
        <button className={`tab ${tab === 'attendance' ? 'active' : ''}`} onClick={() => setTab('attendance')}>Attendance</button>
        <button className={`tab ${tab === 'ipconfig'   ? 'active' : ''}`} onClick={() => setTab('ipconfig')}>Office IPs</button>
        <button className={`tab ${tab === 'devices'    ? 'active' : ''}`} onClick={() => setTab('devices')}>
          Devices {pendingResets.length > 0 && <span style={{ background: 'var(--red)', color: '#fff', borderRadius: 10, padding: '1px 6px', fontSize: 10, marginLeft: 4 }}>{pendingResets.length}</span>}
        </button>
      </div>

      {/* ── TODAY TAB ── */}
      {tab === 'overview' && (
        <div className="card">
          <div className="card-header"><span>📅</span> Today's Attendance ({new Date().toISOString().split('T')[0]})</div>
          {todayAll.length === 0 ? (
            <div className="empty"><div className="empty-icon">📭</div>No attendance records for today yet.</div>
          ) : (
            <div className="table-wrap">
              <table>
                <thead><tr><th>Emp ID</th><th>Name</th><th>Dept</th><th>Type</th><th>Login</th><th>Logout</th><th>Hours</th><th>IP</th></tr></thead>
                <tbody>
                  {todayAll.map((r, i) => (
                    <tr key={i}>
                      <td style={{ fontFamily: 'var(--mono)', fontSize: 12 }}>{r.empId}</td>
                      <td style={{ fontWeight: 600 }}>{r.name || r.empId}</td>
                      <td style={{ color: 'var(--muted)', fontSize: 12 }}>{r.department || '—'}</td>
                      <td><span className={`badge badge-${r.loginType?.toLowerCase()}`}>{r.loginType === 'OFFICE' ? '🏢 Office' : '🏠 WFH'}</span></td>
                      <td style={{ fontFamily: 'var(--mono)' }}>{fmt(r.loginTime)}</td>
                      <td style={{ fontFamily: 'var(--mono)' }}>{fmt(r.logoutTime)}</td>
                      <td style={{ color: r.totalHours ? 'var(--green)' : 'var(--amber)', fontWeight: 600 }}>{r.totalHours || 'Active'}</td>
                      <td style={{ fontFamily: 'var(--mono)', fontSize: 11, color: 'var(--muted)' }}>{r.loginIp || '—'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {/* ── EMPLOYEES TAB ── */}
      {tab === 'employees' && (
        <>
          <div className="card">
            <div className="card-header"><span>➕</span> Add New Employee</div>
            <form onSubmit={handleAddEmp}>
              <div className="form-grid" style={{ marginBottom: 16 }}>
                <div className="form-group">
                  <label className="form-label">Employee ID</label>
                  <input className="form-input" placeholder="e.g. EMP010" value={newEmp.empId}
                    onChange={e => setNewEmp({ ...newEmp, empId: e.target.value })} required
                    style={{ textTransform: 'uppercase' }} />
                </div>
                <div className="form-group">
                  <label className="form-label">Full Name</label>
                  <input className="form-input" placeholder="e.g. Ravi Kumar" value={newEmp.name}
                    onChange={e => setNewEmp({ ...newEmp, name: e.target.value })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Email</label>
                  <input className="form-input" type="email" placeholder="ravi@company.com" value={newEmp.email}
                    onChange={e => setNewEmp({ ...newEmp, email: e.target.value })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Password</label>
                  <input className="form-input" type="password" placeholder="Set a password" value={newEmp.password}
                    onChange={e => setNewEmp({ ...newEmp, password: e.target.value })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Department</label>
                  <input className="form-input" placeholder="e.g. Engineering" value={newEmp.department}
                    onChange={e => setNewEmp({ ...newEmp, department: e.target.value })} />
                </div>
              </div>
              <button type="submit" className="btn btn-green">Add Employee</button>
            </form>
          </div>

          <div className="card">
            <div className="card-header"><span>👥</span> All Employees ({employees.length})</div>
            {employees.length === 0 ? (
              <div className="empty"><div className="empty-icon">👥</div>No employees.</div>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead><tr><th>Emp ID</th><th>Name</th><th>Email</th><th>Dept</th><th>Role</th><th>Status</th><th>Actions</th></tr></thead>
                  <tbody>
                    {employees.map((e, i) => (
                      <tr key={i}>
                        <td style={{ fontFamily: 'var(--mono)', fontSize: 12, color: 'var(--muted)' }}>{e.empId}</td>
                        <td style={{ fontWeight: 600 }}>{e.name}</td>
                        <td style={{ fontFamily: 'var(--mono)', fontSize: 12, color: 'var(--muted)' }}>{e.email}</td>
                        <td>{e.department || '—'}</td>
                        <td><span className={`badge badge-${e.role?.toLowerCase()}`}>{e.role}</span></td>
                        <td><span className={`badge badge-${e.isActive ? 'active' : 'inactive'}`}>{e.isActive ? 'Active' : 'Inactive'}</span></td>
                        <td style={{ display: 'flex', gap: 8 }}>
                          {e.isActive && e.role !== 'ADMIN' && (
                            <button className="btn btn-ghost btn-sm" style={{ color: 'var(--red)' }}
                              onClick={() => handleDeactivate(e.id, e.name)}>Deactivate</button>
                          )}
                          {!e.isActive && (
                            <button className="btn btn-ghost btn-sm" style={{ color: 'var(--green)' }}
                              onClick={() => handleActivate(e.id, e.name)}>Activate</button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      )}

      {/* ── ATTENDANCE TAB ── */}
      {tab === 'attendance' && (
        <>
          <div className="card">
            <div className="card-header"><span>📊</span> Date Range Report</div>
            <div style={{ display: 'flex', gap: 12, alignItems: 'flex-end', flexWrap: 'wrap', marginBottom: 16 }}>
              <div className="form-group" style={{ marginBottom: 0 }}>
                <label className="form-label">Start date</label>
                <input type="date" className="form-input" style={{ width: 'auto' }} value={repStart}
                  onChange={e => setRepStart(e.target.value)} />
              </div>
              <div className="form-group" style={{ marginBottom: 0 }}>
                <label className="form-label">End date</label>
                <input type="date" className="form-input" style={{ width: 'auto' }} value={repEnd}
                  onChange={e => setRepEnd(e.target.value)} />
              </div>
              <button className="btn btn-blue btn-sm" onClick={handleReport}>Load Report</button>
              <button className="btn btn-ghost btn-sm" onClick={() => { setReportRows([]); setRepStart(''); setRepEnd(''); }}>Clear</button>
            </div>
            {reportRows.length === 0 ? (
              <div className="empty"><div className="empty-icon">📊</div>Select a date range and click Load Report.</div>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead><tr><th>Date</th><th>Emp ID</th><th>Name</th><th>Dept</th><th>Type</th><th>Login</th><th>Logout</th><th>Hours</th><th>IP</th></tr></thead>
                  <tbody>
                    {reportRows.map((r, i) => (
                      <tr key={i}>
                        <td style={{ fontFamily: 'var(--mono)', fontSize: 12 }}>{r.date}</td>
                        <td style={{ fontFamily: 'var(--mono)', fontSize: 12, color: 'var(--muted)' }}>{r.empId}</td>
                        <td style={{ fontWeight: 600 }}>{r.name || r.empId}</td>
                        <td style={{ color: 'var(--muted)', fontSize: 12 }}>{r.department || '—'}</td>
                        <td><span className={`badge badge-${r.loginType?.toLowerCase()}`}>{r.loginType === 'OFFICE' ? '🏢 Office' : '🏠 WFH'}</span></td>
                        <td style={{ fontFamily: 'var(--mono)' }}>{fmt(r.loginTime)}</td>
                        <td style={{ fontFamily: 'var(--mono)' }}>{fmt(r.logoutTime)}</td>
                        <td style={{ color: r.totalHours ? 'var(--green)' : 'var(--amber)', fontWeight: 600 }}>{r.totalHours || '—'}</td>
                        <td style={{ fontFamily: 'var(--mono)', fontSize: 11, color: 'var(--muted)' }}>{r.loginIp || '—'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      )}

      {/* ── IP CONFIG TAB ── */}
      {tab === 'ipconfig' && (
        <>
          <div className="card">
            <div className="card-header"><span>🌐</span> Add Office IP</div>
            <div className="alert alert-info" style={{ fontSize: 13, marginBottom: 16 }}>
              Only employees connecting from these <strong>real public IPs</strong> can mark Office attendance.
              System/router IPs (192.168.x.x, 10.x.x.x etc.) are automatically rejected even if added here.
            </div>
            <form onSubmit={handleAddIp}>
              <div className="form-grid" style={{ marginBottom: 16 }}>
                <div className="form-group">
                  <label className="form-label">Label</label>
                  <input className="form-input" placeholder="e.g. Main Office WiFi" value={newIp.label}
                    onChange={e => setNewIp({ ...newIp, label: e.target.value })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Public IP Address</label>
                  <input className="form-input" placeholder="e.g. 183.82.108.74"
                    value={newIp.ipAddress} onChange={e => setNewIp({ ...newIp, ipAddress: e.target.value })}
                    required style={{ fontFamily: 'var(--mono)' }} />
                </div>
              </div>
              <button type="submit" className="btn btn-green">Add IP</button>
            </form>
          </div>

          <div className="card">
            <div className="card-header"><span>📡</span> Registered IPs ({ipList.length})</div>
            {ipList.length === 0 ? (
              <div className="empty"><div className="empty-icon">📡</div>No IPs configured.</div>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead><tr><th>#</th><th>Label</th><th>IP Address</th><th>Status</th><th>Actions</th></tr></thead>
                  <tbody>
                    {ipList.map((c, i) => (
                      <tr key={i}>
                        <td style={{ color: 'var(--muted)', fontSize: 12 }}>{i + 1}</td>
                        <td>{c.label}</td>
                        <td style={{ fontFamily: 'var(--mono)', fontWeight: 600, color: c.active ? 'var(--green)' : 'var(--muted)' }}>{c.ipAddress}</td>
                        <td><span className={`badge badge-${c.active ? 'active' : 'inactive'}`}>{c.active ? 'Active' : 'Disabled'}</span></td>
                        <td style={{ display: 'flex', gap: 8 }}>
                          <button className="btn btn-ghost btn-sm" onClick={() => handleToggleIp(c.id)}>
                            {c.active ? 'Disable' : 'Enable'}
                          </button>
                          <button className="btn btn-ghost btn-sm" style={{ color: 'var(--red)' }}
                            onClick={() => handleDeleteIp(c.id, c.ipAddress)}>Remove</button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      )}

      {/* ── DEVICES TAB ── */}
      {tab === 'devices' && (
        <>
          {/* Pending resets */}
          <div className="card">
            <div className="card-header">
              <span>⏳</span> Pending Device Resets
              {pendingResets.length > 0 && (
                <span style={{ background: 'var(--red)', color: '#fff', borderRadius: 10, padding: '1px 8px', fontSize: 11, marginLeft: 8 }}>
                  {pendingResets.length}
                </span>
              )}
            </div>
            {pendingResets.length === 0 ? (
              <div className="empty"><div className="empty-icon">✅</div>No pending device resets.</div>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead><tr><th>Emp ID</th><th>Device Info</th><th>Registered At</th><th>Reason</th><th>Actions</th></tr></thead>
                  <tbody>
                    {pendingResets.map((r, i) => (
                      <tr key={i}>
                        <td style={{ fontFamily: 'var(--mono)', fontWeight: 600 }}>{r.empId}</td>
                        <td style={{ fontFamily: 'var(--mono)', fontSize: 11, color: 'var(--muted)', maxWidth: 200, wordBreak: 'break-all' }}>{r.deviceInfo}</td>
                        <td style={{ fontSize: 12, color: 'var(--muted)' }}>{r.registeredAt?.substring(0, 16) || '—'}</td>
                        <td style={{ fontSize: 13, fontStyle: 'italic', color: 'var(--muted)' }}>{r.resetReason || '—'}</td>
                        <td style={{ display: 'flex', gap: 8 }}>
                          <button className="btn btn-green btn-sm" onClick={() => handleApproveReset(r.empId)}>Approve</button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {/* Device lookup */}
          <div className="card">
            <div className="card-header"><span>🔍</span> Device Lookup & Force Reset</div>
            <div style={{ display: 'flex', gap: 10, alignItems: 'flex-end', marginBottom: 16, flexWrap: 'wrap' }}>
              <div className="form-group" style={{ marginBottom: 0, flex: 1 }}>
                <label className="form-label">Employee ID</label>
                <input className="form-input" placeholder="e.g. EMP001" value={deviceSearch}
                  onChange={e => setDeviceSearch(e.target.value)}
                  style={{ textTransform: 'uppercase' }} />
              </div>
              <button className="btn btn-blue btn-sm" onClick={handleDeviceLookup}>Lookup</button>
            </div>

            {deviceResult && (
              deviceResult.error ? (
                <div className="alert alert-error">{deviceResult.error}</div>
              ) : deviceResult.registered ? (
                <div style={{ background: 'var(--card-bg2)', border: '1px solid var(--border)', borderRadius: 10, padding: 16 }}>
                  <div style={{ display: 'flex', gap: 24, flexWrap: 'wrap', marginBottom: 16 }}>
                    <div>
                      <div style={{ fontSize: 12, color: 'var(--muted)', marginBottom: 2 }}>Device info</div>
                      <div style={{ fontSize: 12, fontFamily: 'var(--mono)', wordBreak: 'break-all', maxWidth: 300 }}>{deviceResult.deviceInfo}</div>
                    </div>
                    <div>
                      <div style={{ fontSize: 12, color: 'var(--muted)', marginBottom: 2 }}>Registered</div>
                      <div style={{ fontSize: 13 }}>{deviceResult.registeredAt?.substring(0, 16)}</div>
                    </div>
                    <div>
                      <div style={{ fontSize: 12, color: 'var(--muted)', marginBottom: 2 }}>IP at registration</div>
                      <div style={{ fontSize: 13, fontFamily: 'var(--mono)' }}>{deviceResult.registeredIp}</div>
                    </div>
                    <div>
                      <div style={{ fontSize: 12, color: 'var(--muted)', marginBottom: 2 }}>Reset requested</div>
                      <div><span className={`badge badge-${deviceResult.resetRequested ? 'pending' : 'active'}`}>{deviceResult.resetRequested ? 'Yes' : 'No'}</span></div>
                    </div>
                  </div>
                  <button className="btn btn-red btn-sm"
                    onClick={() => handleForceReset(deviceSearch.trim().toUpperCase())}>
                    Force Reset Device
                  </button>
                </div>
              ) : (
                <div className="alert alert-info">No device registered for this employee.</div>
              )
            )}
          </div>
        </>
      )}
    </div>
  );
}

export default AdminDashboard;
