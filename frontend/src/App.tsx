import { Navigate, Route, Routes } from 'react-router-dom';
import { RequireAuth } from './components/auth/RequireAuth';
import { useAuth } from './lib/auth-context';
import { Layout } from './components/layout/Layout';
import { DetailsPage } from './pages/DetailsPage';
import { IdentityPage } from './pages/IdentityPage';
import { LoginPage } from './pages/LoginPage';
import { ReferralCasePage } from './pages/ReferralCasePage';
import { ReferralQueuePage } from './pages/ReferralQueuePage';
import { TermsPage } from './pages/TermsPage';
import { ProductsPage } from './pages/ProductsPage';
import { RoutePendingPage } from './pages/RoutePendingPage';
import { StatusPage } from './pages/StatusPage';

/** The analyst nav entry: analysts go straight to the queue; anyone else sees the plain placeholder. */
function AnalystHome() {
  const { role } = useAuth();
  return role === 'ANALYST' ? <Navigate to="/analyst/queue" replace /> : <RoutePendingPage name="Referral queue" />;
}

export function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/" element={<ProductsPage />} />
        <Route path="/apply" element={<ProductsPage />} />
        <Route path="/analyst" element={<RequireAuth><AnalystHome /></RequireAuth>} />
        <Route path="/apply/:id/details" element={<RequireAuth><DetailsPage /></RequireAuth>} />
        <Route path="/apply/:id/identity" element={<RequireAuth><IdentityPage /></RequireAuth>} />
        <Route path="/apply/:id/status" element={<RequireAuth><StatusPage /></RequireAuth>} />
        <Route path="/apply/:id/terms" element={<RequireAuth><TermsPage /></RequireAuth>} />
        <Route path="/analyst/queue" element={<RequireAuth role="ANALYST"><ReferralQueuePage /></RequireAuth>} />
        <Route path="/analyst/cases/:id" element={<RequireAuth role="ANALYST"><ReferralCasePage /></RequireAuth>} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  );
}
