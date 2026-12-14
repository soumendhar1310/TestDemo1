import { Outlet, useLocation } from 'react-router-dom';
import { ProgressSteps, stepForPath } from './ProgressSteps';
import { SiteFooter } from './SiteFooter';
import { SiteHeader } from './SiteHeader';
import { UtilityBar } from './UtilityBar';

export function Layout() {
  const { pathname } = useLocation();
  const step = stepForPath(pathname);
  return (
    <div className="min-h-screen bg-paper">
      <UtilityBar />
      <SiteHeader />
      {step !== null && <ProgressSteps current={step} />}
      <main id="main" className="w-full px-4 pb-14 pt-10 md:px-16">
        <Outlet />
      </main>
      <SiteFooter />
    </div>
  );
}
