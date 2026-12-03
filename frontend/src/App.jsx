import { Link, Route, Routes, useLocation } from 'react-router-dom';
import AdminLayout from './components/AdminLayout';
import ErrorBoundary from './Components/ErrorBoundary';
import Navbar from './Components/Navbar';
import ProtectedRoute from './auth/ProtectedRoute';
import AdminCourses from './pages/admin/AdminCourses';
import AdminDashboard from './pages/admin/AdminDashboard';
import AdminEnrollments from './pages/admin/AdminEnrollments';
import AdminUsers from './pages/admin/AdminUsers';
import CourseForm from './pages/admin/CourseForm';
import Catalog from './pages/Catalog';
import CourseDetails from './pages/CourseDetails';
import Login from './pages/Login';
import MyEnrollments from './pages/MyEnrollments';
import Payment from './pages/Payment';
import Profile from './pages/Profile';
import Register from './pages/Register';

function NotFound() {
  return (
    <div className="card center">
      <h2>Page not found</h2>
      <p className="muted">The page you are looking for does not exist.</p>
      <Link className="btn" to="/">Back to courses</Link>
    </div>
  );
}

export default function App() {
  const location = useLocation();

  return (
    <>
      <Navbar />
      <main className="container">
        {/* key = path: the error screen clears itself when you navigate somewhere else */}
        <ErrorBoundary key={location.pathname}>
          <Routes>
            <Route path="/" element={<Catalog />} />
            <Route path="/courses/:id" element={<CourseDetails />} />
            <Route path="/login" element={<Login />} />
            <Route path="/register" element={<Register />} />
            <Route path="/profile" element={<ProtectedRoute><Profile /></ProtectedRoute>} />
            <Route
              path="/my-enrollments"
              element={<ProtectedRoute role="STUDENT"><MyEnrollments /></ProtectedRoute>}
            />
            <Route
              path="/pay/:enrollmentId"
              element={<ProtectedRoute role="STUDENT"><Payment /></ProtectedRoute>}
            />

            <Route
              path="/admin"
              element={<ProtectedRoute role="ADMIN"><AdminLayout /></ProtectedRoute>}
            >
              <Route index element={<AdminDashboard />} />
              <Route path="courses" element={<AdminCourses />} />
              <Route path="courses/new" element={<CourseForm />} />
              <Route path="courses/:id/edit" element={<CourseForm />} />
              <Route path="users" element={<AdminUsers />} />
              <Route path="enrollments" element={<AdminEnrollments />} />
            </Route>

            <Route path="*" element={<NotFound />} />
          </Routes>
        </ErrorBoundary>
      </main>
    </>
  );
}
