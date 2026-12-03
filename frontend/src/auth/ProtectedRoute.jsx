import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from './AuthContext';

// <ProtectedRoute>              -> any logged-in user
// <ProtectedRoute role="ADMIN"> -> admins only
export default function ProtectedRoute({ children, role }) {
  const { user } = useAuth();
  const location = useLocation();

  if (!user) {
    return <Navigate to="/login" replace state={{ from: location }} />;
  }
  if (role && user.role !== role) {
    return <Navigate to="/" replace />;
  }
  return children;
}