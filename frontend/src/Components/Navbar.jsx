import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

function Logo() {
  return (
    <svg width="26" height="26" viewBox="0 0 26 26" aria-hidden="true">
      <rect x="1" y="1" width="16" height="16" rx="4" fill="#7ddf00" />
      <rect x="9" y="9" width="16" height="16" rx="4" fill="none" stroke="#eceef2" strokeWidth="1.6" />
    </svg>
  );
}

export default function Navbar() {
  const { user, isAdmin, logout } = useAuth();
  const navigate = useNavigate();

  async function handleLogout() {
    await logout();
    navigate('/login');
  }

  const initials = user
    ? user.name.split(' ').map((part) => part[0]).slice(0, 2).join('').toUpperCase()
    : '';

  return (
    <header className="navbar">
      <Link to="/" className="brand"><Logo />SkillConnect <span>Pro</span></Link>

      <nav>
        <NavLink to="/" end>Courses</NavLink>
        {user && !isAdmin && <NavLink to="/my-enrollments">My Enrollments</NavLink>}
        {isAdmin && <NavLink to="/admin">Admin</NavLink>}
      </nav>

      <div className="nav-right">
        {user ? (
          <>
            <Link to="/profile" className="user-chip" title="My profile">
              <span className="avatar">{initials}</span>
              <span>{user.name}</span>
              <span className={isAdmin ? 'role-tag admin' : 'role-tag'}>{user.role}</span>
            </Link>
            <button className="btn btn-outline btn-sm" onClick={handleLogout}>Logout</button>
          </>
        ) : (
          <>
            <Link className="btn btn-outline btn-sm" to="/login">Login</Link>
            <Link className="btn btn-sm" to="/register">Register</Link>
          </>
        )}
      </div>
    </header>
  );
}