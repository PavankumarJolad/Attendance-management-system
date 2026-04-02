import React from 'react';

function Navbar({ user, onSignout }) {
  return (
    <nav className="navbar">
      <div className="navbar-brand">
        <span className="dot"></span>
        Attendance System
      </div>
      <div className="navbar-right">
        <div className="navbar-user">
          <div className="name">{user.name}</div>
          <div className="role">
            {user.role === 'ADMIN' ? '🛡 Administrator' : `👤 ${user.empId}`}
          </div>
        </div>
        <button className="btn-signout" onClick={onSignout}>Sign out</button>
      </div>
    </nav>
  );
}

export default Navbar;
