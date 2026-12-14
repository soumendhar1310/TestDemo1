import { cn } from '../ui';

export type StepState = 'done' | 'current' | 'next';
export interface TimelineStep {
  title: string;
  state: StepState;
  label: string;
}

/** Wireframe 04: the four-step progress of the application. */
export function ProgressTimeline({ steps }: { steps: TimelineStep[] }) {
  return (
    <ol className="m-0 grid list-none grid-cols-2 gap-4 p-0 md:grid-cols-4" aria-label="Progress of your application">
      {steps.map((s) => (
        <li key={s.title} aria-current={s.state === 'current' ? 'step' : undefined} className={cn('border-t-8 pt-2.5 text-base', s.state === 'done' ? 'border-primary' : s.state === 'current' ? 'border-accent' : 'border-line')}>
          <strong className="block">{s.title}</strong>
          <span className={cn('text-sm', s.state === 'current' ? 'font-bold text-accent' : 'text-muted')}>{s.label}</span>
        </li>
      ))}
    </ol>
  );
}

/** Maps the applicant-safe progress values to the timeline. No screening detail is available here. */
export function buildTimeline(identityProgress: string, checksProgress: string, lifecycleState: string): TimelineStep[] {
  const identityDone = identityProgress === 'COMPLETED';
  const checksDone = checksProgress === 'COMPLETED';
  const decided = ['APPROVED', 'DECLINED', 'ACCOUNT_OPENED'].includes(lifecycleState);
  const checks: TimelineStep = checksDone ? { title: 'Standard checks', state: 'done', label: 'Complete' } : identityDone ? { title: 'Standard checks', state: 'current', label: checksProgress === 'NEEDS_REVIEW' ? 'Being reviewed' : 'In progress' } : { title: 'Standard checks', state: 'next', label: 'Next' };
  return [
    { title: 'Details received', state: 'done', label: 'Complete' },
    identityDone ? { title: 'Identity confirmed', state: 'done', label: 'Complete' } : { title: 'Identity confirmed', state: 'current', label: 'In progress' },
    checks,
    decided ? { title: 'Decision', state: 'done', label: 'Complete' } : { title: 'Decision', state: checksDone ? 'current' : 'next', label: checksDone ? 'In progress' : 'Next' },
  ];
}
