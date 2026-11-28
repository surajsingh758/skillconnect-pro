import { Route, Routes } from 'react-router-dom';
import Navbar from './components/Navbar';
import ProtectedRoute from './auth/ProtectedRoute';
import Home from './pages/Home';
import Login from './pages/Login';
import Register from './pages/Register';

function ComingSoon({ title }) {
  return (
    <div className="card">
      <h2>{title}</h2>
      <p className="muted">Coming in the next steps.</p>
    </div>
  );
}

export default function App() {
  return (
    <>
      <Navbar />
      <main className="container">
        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route
            path="/my-enrollments"
            element={<ProtectedRoute><ComingSoon title="My Enrollments" /></ProtectedRoute>}
          />
          <Route
            path="/admin"
            element={<ProtectedRoute role="ADMIN"><ComingSoon title="Admin" /></ProtectedRoute>}
          />
          <Route path="*" element={<ComingSoon title="Page not found" />} />
        </Routes>
      </main>
    </>
  );
}