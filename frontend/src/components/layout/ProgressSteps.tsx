import { cn } from '../ui';

export const STEPS = [
  { title: 'Choose account', heading: 'Choose your account' },
  { title: 'Your details', heading: 'Your details' },
  { title: 'Confirm identity', heading: 'Confirm your identity' },
  { title: 'Application checks', heading: 'Application checks' },
  { title: 'Decision', heading: 'Decision' },
  { title: 'Terms and opening', heading: 'Terms and opening' },
] as const;

/** Step number (1..6) for a route, or null when the route is not part of the applicant journey. */
export function stepForPath(pathname: string): number | null {
  if (pathname === '/') return 1;
  const m = /^\/apply\/[^/]+\/(details|identity|status|terms)\/?$/.exec(pathname);
  if (!m) return null;
  return { details: 2, identity: 3, status: 4, terms: 6 }[m[1] as 'details' | 'identity' | 'status' | 'terms'];
}

function stateLabel(index: number, current: number): string {
  if (index + 1 < current) return 'Done';
  if (index + 1 === current) return current === 4 ? 'In progress' : 'Current step';
  return 'Not started';
}

export function ProgressSteps({ current }: { current: number }) {
  return (
    <div className="border-b border-line bg-surface px-4 pb-3 pt-[22px] md:px-16">
      <nav aria-label="Application progress">
        <p className="mb-2.5 text-[15px] font-bold text-muted">
          Step {current} of 6: {STEPS[current - 1].heading}
        </p>
        <ol className="m-0 grid list-none grid-cols-2 gap-4 p-0 md:grid-cols-6">
          {STEPS.map((s, i) => {
            const done = i + 1 < current;
            const isCurrent = i + 1 === current;
            return (
              <li key={s.title} aria-current={isCurrent ? 'step' : undefined} className={cn('border-t-8 pt-2.5 text-base', done ? 'border-primary' : isCurrent ? 'border-accent' : 'border-line')}>
                <strong className="block">
                  {i + 1}. {s.title}
                </strong>
                <span className={cn('text-sm', isCurrent ? 'font-bold text-accent' : 'text-muted')}>{stateLabel(i, current)}</span>
              </li>
            );
          })}
        </ol>
      </nav>
    </div>
  );
}
