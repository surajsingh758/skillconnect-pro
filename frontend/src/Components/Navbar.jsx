import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

export default function Navbar() {
  const { user, isAdmin, logout } = useAuth();
  const navigate = useNavigate();

  async function handleLogout() {
    await logout();
    navigate('/login');
  }

  return (
    <header className="navbar">
      <Link to="/" className="brand">SkillConnect <span>Pro</span></Link>

      <nav>
        <NavLink to="/" end>Courses</NavLink>
        {user && !isAdmin && <NavLink to="/my-enrollments">My Enrollments</NavLink>}
        {isAdmin && <NavLink to="/admin">Admin</NavLink>}
      </nav>

      <div className="nav-right">
        {user ? (
          <>
            <span className="user-chip">{user.name} · {user.role}</span>
            <button className="btn btn-outline" onClick={handleLogout}>Logout</button>
          </>
        ) : (
          <>
            <Link className="btn btn-outline" to="/login">Login</Link>
            <Link className="btn" to="/register">Register</Link>
          </>
        )}
      </div>
    </header>
  );
}