import { Navigate, useLocation } from 'react-router-dom';
import type { ReactNode } from 'react';
import { useAuth } from '../../lib/auth-context';
import type { Role } from '../../lib/session';

export function RequireAuth({ role, children }: { role?: Role; children: ReactNode }) {
  const { isAuthenticated, role: actual } = useAuth();
  const location = useLocation();
  if (!isAuthenticated) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  if (role && actual !== role) return <Navigate to="/" replace />;
  return <>{children}</>;
}
