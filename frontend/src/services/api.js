// src/services/api.js
import axios from 'axios';

const BASE = 'http://192.168.0.74:8080/api';

const api = axios.create({
  baseURL: BASE,
  headers: { 'Content-Type': 'application/json' },
});

// ─────────────────────────────────────────────────────────────────
// REAL PUBLIC IP — fetched from ipify.org
// This is the actual public IP of the network the user is on.
// NOT the router/LAN IP (192.168.x.x etc.).
// ─────────────────────────────────────────────────────────────────
export const getRealPublicIp = async () => {
  try {
    const res = await fetch('https://api.ipify.org?format=json');
    const data = await res.json();
    return data.ip; // e.g. "183.82.108.74"
  } catch (err) {
    console.error('Could not fetch public IP:', err);
    return 'unknown';
  }
};

// // ─────────────────────────────────────────────────────────────────
// // DEVICE FINGERPRINT
// // Generates a stable hash from browser/OS/screen properties.
// // Same device + browser profile → same fingerprint each time.
// // Different browser profile or different device → different fingerprint.
// // ─────────────────────────────────────────────────────────────────
// export const getDeviceFingerprint = () => {
//   const nav = window.navigator;
//   const scr = window.screen;
//   const raw = [
//     nav.userAgent,
//     nav.language,
//     nav.hardwareConcurrency,
//     nav.platform,
//     scr.colorDepth,
//     scr.width + 'x' + scr.height,
//     new Date().getTimezoneOffset(),
//     !!nav.cookieEnabled,
//     !!window.sessionStorage,
//     !!window.localStorage,
//     !!window.indexedDB,
//   ].join('|');

//   // Simple but stable hash (djb2)
//   let hash = 5381;
//   for (let i = 0; i < raw.length; i++) {
//     hash = ((hash << 5) + hash) ^ raw.charCodeAt(i);
//     hash = hash & hash; // keep 32-bit
//   }
//   return Math.abs(hash).toString(16).padStart(8, '0');
// };

// export const getDeviceInfo = () => {
//   const nav = window.navigator;
//   const scr = window.screen;
//   return `${nav.userAgent.substring(0, 80)} | ${scr.width}x${scr.height}`;
// };



// ─────────────────────────────────────────────────────────────────
// DEVICE FINGERPRINT — 8 layers of entropy
// Canvas + audio + fonts make it unique even on identical hardware
// ─────────────────────────────────────────────────────────────────

const getCanvasFingerprint = () => {
  try {
    const canvas = document.createElement('canvas');
    canvas.width = 240; canvas.height = 60;
    const ctx = canvas.getContext('2d');
    ctx.textBaseline = 'alphabetic';
    ctx.fillStyle = '#f60';
    ctx.fillRect(125, 1, 62, 20);
    ctx.fillStyle = '#069';
    ctx.font = '14px Arial';
    ctx.fillText('AttendanceFP', 2, 15);
    ctx.fillStyle = 'rgba(102,204,0,0.9)';
    ctx.font = '12px Georgia';
    ctx.fillText('Device Bind', 4, 40);
    ctx.beginPath();
    ctx.arc(80, 40, 20, 0, Math.PI * 2);
    ctx.strokeStyle = '#9900ef';
    ctx.stroke();
    return canvas.toDataURL().slice(-80);
  } catch (e) { return 'canvas-unavailable'; }
};

const getAudioFingerprint = () => {
  try {
    const ctx = new (window.OfflineAudioContext || window.webkitOfflineAudioContext)(1, 44100, 44100);
    const oscillator = ctx.createOscillator();
    const analyser   = ctx.createAnalyser();
    const gain       = ctx.createGain();
    const processor  = ctx.createScriptProcessor(4096, 1, 1);
    gain.gain.value  = 0;
    oscillator.type  = 'triangle';
    oscillator.connect(analyser);
    analyser.connect(processor);
    processor.connect(gain);
    gain.connect(ctx.destination);
    oscillator.start(0);
    let result = 'audio-pending';
    processor.onaudioprocess = (e) => {
      const data = e.inputBuffer.getChannelData(0);
      let sum = 0;
      for (let i = 0; i < data.length; i++) sum += Math.abs(data[i]);
      result = sum.toString().slice(0, 12);
    };
    ctx.startRendering();
    return result;
  } catch (e) { return 'audio-unavailable'; }
};

const getPluginFingerprint = () => {
  try {
    const plugins = Array.from(navigator.plugins || []).map(p => p.name).sort().join(',');
    const mimes   = Array.from(navigator.mimeTypes || []).map(m => m.type).sort().join(',');
    return plugins + '|' + mimes;
  } catch (e) { return 'plugins-unavailable'; }
};

const getFontFingerprint = () => {
  const fonts = [
    'Arial','Calibri','Cambria','Comic Sans MS','Consolas','Courier New',
    'Georgia','Impact','Lucida Console','Segoe UI','Tahoma',
    'Times New Roman','Trebuchet MS','Verdana','Helvetica Neue','Palatino','Ubuntu','Roboto',
  ];
  try {
    const testEl = document.createElement('span');
    testEl.style.cssText = 'position:absolute;left:-9999px;font-size:72px';
    testEl.textContent = 'mmmmmmmmmmlli';
    document.body.appendChild(testEl);
    testEl.style.fontFamily = 'monospace';
    const baseW = testEl.offsetWidth;
    const available = fonts.filter(f => {
      testEl.style.fontFamily = `'${f}',monospace`;
      return testEl.offsetWidth !== baseW;
    });
    document.body.removeChild(testEl);
    return available.join(',');
  } catch (e) { return 'fonts-unavailable'; }
};

const djb2 = (str) => {
  let hash = 5381;
  for (let i = 0; i < str.length; i++) {
    hash = ((hash << 5) + hash) ^ str.charCodeAt(i);
    hash = hash & hash;
  }
  return Math.abs(hash).toString(16).padStart(8, '0');
};

export const getDeviceFingerprint = () => {
  const nav = window.navigator;
  const scr = window.screen;
  const components = [
    nav.userAgent,
    nav.language,
    (nav.languages || []).join(','),
    nav.hardwareConcurrency || 0,
    nav.platform,
    nav.maxTouchPoints || 0,
    scr.width + 'x' + scr.height,
    scr.availWidth + 'x' + scr.availHeight,
    scr.colorDepth,
    window.devicePixelRatio || 1,
    new Date().getTimezoneOffset(),
    Intl.DateTimeFormat().resolvedOptions().timeZone || '',
    getCanvasFingerprint(),
    getPluginFingerprint(),
    getFontFingerprint(),
    !!nav.cookieEnabled,
    typeof window.localStorage !== 'undefined',
    typeof window.sessionStorage !== 'undefined',
    typeof window.indexedDB !== 'undefined',
    getAudioFingerprint(),
  ];
  return djb2(components.join('|||'));
};

export const getDeviceInfo = () => {
  const nav = window.navigator;
  const scr = window.screen;
  const tz  = Intl.DateTimeFormat().resolvedOptions().timeZone || '';
  return `${nav.userAgent.substring(0, 100)} | ${scr.width}x${scr.height} | ${tz}`;
};



// ─────────────────────────────────────────────────────────────────
// AUTH
// ─────────────────────────────────────────────────────────────────
export const loginUser = (identifier, password) =>
  api.post('/auth/login', { identifier, password });

// ─────────────────────────────────────────────────────────────────
// ATTENDANCE
// ─────────────────────────────────────────────────────────────────

// Mark login: fetch real public IP, build fingerprint, send both to backend
export const markLogin = async (empId, loginType) => {
  const [publicIp, fingerprint] = await Promise.all([
    getRealPublicIp(),
    Promise.resolve(getDeviceFingerprint()),
  ]);
  const deviceInfo = getDeviceInfo();
  console.log('[Attendance] Public IP:', publicIp, '| Fingerprint:', fingerprint);
  return api.post(
    '/attendance/mark-login',
    { empId, loginType, fingerprint, deviceInfo },
    { headers: { 'X-Real-Public-IP': publicIp } }
  );
};

// export const markLogout = (empId) =>
//   api.post('/attendance/mark-logout', { empId });


export const markLogout = async (empId, loginType) => {
  const publicIp = await getRealPublicIp();
  const fingerprint = getDeviceFingerprint();
  const deviceInfo = getDeviceInfo();

  console.log('[Attendance] Public IP:', publicIp, '| Fingerprint:', fingerprint);
  console.log('fingerprint type:', typeof fingerprint);

  return api.post(
    '/attendance/mark-logout',
    { empId, loginType, fingerprint, deviceInfo },
    { headers: { 'X-Real-Public-IP': publicIp } }
  );
};

export const getTodayStatus = (empId) =>
  api.get(`/attendance/today-status?empId=${empId}`);

export const getMyHistory = (empId) =>
  api.get(`/attendance/my-history?empId=${empId}`);

// Admin
export const getDashboardStats = () => api.get('/attendance/dashboard-stats');
export const getTodayAll       = () => api.get('/attendance/today-all');
export const getReport = (start, end) =>
  api.get(`/attendance/report?start=${start}&end=${end}`);

// ─────────────────────────────────────────────────────────────────
// EMPLOYEES (admin)
// ─────────────────────────────────────────────────────────────────
export const getAllEmployees   = ()       => api.get('/employees');
export const addEmployee       = (data)   => api.post('/employees', data);
export const deactivateEmp     = (id)     => api.put(`/employees/${id}/deactivate`);
export const activateEmp       = (id)     => api.put(`/employees/${id}/activate`);

// ─────────────────────────────────────────────────────────────────
// IP CONFIG (admin)
// ─────────────────────────────────────────────────────────────────
export const getAllIpConfigs  = ()        => api.get('/ip-config');
export const addIpConfig      = (d)       => api.post('/ip-config', d);
export const deleteIpConfig   = (id)      => api.delete(`/ip-config/${id}`);
export const toggleIpConfig   = (id)      => api.patch(`/ip-config/${id}/toggle`);

// ─────────────────────────────────────────────────────────────────
// DEVICE (employee + admin)
// ─────────────────────────────────────────────────────────────────
export const requestDeviceReset  = (empId, reason) =>
  api.post('/device/request-reset', { empId, reason });

export const getDeviceInfoApi    = (empId) =>
  api.get(`/device/info?empId=${empId}`);

export const getPendingResets    = ()         => api.get('/device/pending-resets');
export const approveDeviceReset  = (empId)    => api.post('/device/approve-reset', { empId });
export const adminForceReset     = (empId)    => api.post('/device/admin-reset', { empId });
