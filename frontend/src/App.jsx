import React, { useState } from 'react';
import LoginPage         from './pages/LoginPage';
import EmployeeDashboard from './pages/EmployeeDashboard';
import AdminDashboard    from './pages/AdminDashboard';
import Navbar            from './components/Navbar';
import './styles/global.css';

function App() {
  const [user, setUser] = useState(() => {
    try {
      const saved = localStorage.getItem('user');
      return saved ? JSON.parse(saved) : null;
    } catch { return null; }
  });

  const handleLogin = (u) => setUser(u);

  const handleSignout = () => {
    localStorage.removeItem('user');
    setUser(null);
  };

  if (!user) return <LoginPage onLogin={handleLogin} />;

  return (
    <>
      <Navbar user={user} onSignout={handleSignout} />
      {user.role === 'ADMIN'
        ? <AdminDashboard    user={user} />
        : <EmployeeDashboard user={user} />
      }
    </>
  );
}

export default App;
