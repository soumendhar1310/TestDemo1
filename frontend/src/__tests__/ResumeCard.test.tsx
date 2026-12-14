import { fireEvent, screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { ResumeCard, ResumeCodeCard } from '../components/applications/ResumeCard';
import { renderApp } from '../test/render';

const application = {
  id: 'app-1',
  applicationReference: 'APP-48213',
  startedAt: '2025-12-09T10:00:00Z',
  lifecycleState: 'STARTED',
  productName: 'Everyday Current Account',
};

describe('ResumeCard', () => {
  it('shows the application, its reference and the Started badge', () => {
    renderApp(<ResumeCard application={application} onResume={() => undefined} />);
    expect(screen.getByRole('heading', { name: 'Welcome back' })).toBeInTheDocument();
    expect(screen.getByRole('status')).toHaveTextContent('Everyday Current Account');
    expect(screen.getByText('APP-48213')).toBeInTheDocument();
    expect(screen.getByText('Started')).toBeInTheDocument();
    expect(screen.getByText(/does not create a second application/)).toBeInTheDocument();
  });

  it('calls onResume from the button', () => {
    const onResume = vi.fn();
    renderApp(<ResumeCard application={application} onResume={onResume} />);
    fireEvent.click(screen.getByRole('button', { name: 'Resume this application' }));
    expect(onResume).toHaveBeenCalledTimes(1);
  });

  it('renders product text as text, not HTML', () => {
    renderApp(<ResumeCard application={{ ...application, productName: '<b>bold</b>' }} onResume={() => undefined} />);
    expect(screen.getByRole('status').querySelector('b')).toBeNull();
  });
});

describe('ResumeCodeCard', () => {
  it('submits the trimmed code', () => {
    const onResume = vi.fn();
    renderApp(<ResumeCodeCard onResume={onResume} />);
    expect(screen.getByRole('button', { name: 'Resume this application' })).toBeDisabled();
    fireEvent.change(screen.getByLabelText('Resume code'), { target: { value: '  abc123  ' } });
    fireEvent.click(screen.getByRole('button', { name: 'Resume this application' }));
    expect(onResume).toHaveBeenCalledWith('abc123');
  });
});
