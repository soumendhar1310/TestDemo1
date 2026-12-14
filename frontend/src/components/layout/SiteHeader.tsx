import { Link } from 'react-router-dom';
import { useAuth } from '../../lib/auth-context';

export function SiteHeader() {
  const { isAuthenticated, user, logout } = useAuth();
  return (
    <>
    <header className="flex flex-wrap items-center justify-between gap-4 border-b border-line bg-surface px-4 py-5 md:px-16">
      <div className="flex items-center gap-3.5 font-heading text-2xl font-bold text-primary">
        <svg className="h-10 w-10" viewBox="0 0 40 40" aria-hidden="true">
          <circle cx="20" cy="20" r="18" fill="#12403C" />
          <path d="M11 25c4-11 14-11 18 0" stroke="#E7B84B" strokeWidth="3" fill="none" strokeLinecap="round" />
        </svg>
        <span>Digital Account Opening</span>
      </div>
      <nav aria-label="Help and support">
        <ul className="m-0 flex list-none flex-wrap items-center gap-7 p-0">
          <li>
            <a className="link" href="#support">
              Large print, extra time or a named contact
            </a>
          </li>
          <li>
            <a className="link" href="#help">
              Help
            </a>
          </li>
          <li>
            <a className="link" href="#save">
              Save and exit
            </a>
          </li>
          {isAuthenticated && user && (
            <>
              <li data-testid="signed-in-as">Signed in as {user.displayName}</li>
              <li>
                <button type="button" className="link cursor-pointer border-0 bg-transparent p-0" onClick={() => void logout()}>
                  Sign out
                </button>
              </li>
            </>
          )}
        </ul>
      </nav>
    </header>
    <nav aria-label="Main" className="border-b border-line bg-surface px-4 py-3 md:px-16">
      <ul className="m-0 flex list-none gap-7 p-0">
        <li>
          <Link className="link" to="/apply">
            Apply for an account
          </Link>
        </li>
        <li>
          <Link className="link" to="/analyst">
            Referral queue
          </Link>
        </li>
      </ul>
    </nav>
    </>
  );
}
