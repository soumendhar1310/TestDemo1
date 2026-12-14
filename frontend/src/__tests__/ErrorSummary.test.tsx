import { screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { ErrorSummary } from '../components/applications/ErrorSummary';
import { renderApp } from '../test/render';

describe('ErrorSummary', () => {
  it('renders nothing without errors', () => {
    renderApp(<ErrorSummary items={[]} />);
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('is an alert that counts the problems and links to each field', () => {
    renderApp(
      <>
        <ErrorSummary
          items={[
            { id: 'postcode', text: 'Postcode: enter a full UK postcode, for example LS1 4AP' },
            { id: 'declare-1', text: 'Declarations: confirm the tax residency statement' },
          ]}
        />
        <input id="postcode" aria-label="Postcode" />
      </>,
    );
    const alert = screen.getByRole('alert');
    expect(within(alert).getByText('There are 2 things to fix before you can continue')).toBeInTheDocument();
    const link = within(alert).getByRole('link', { name: /Postcode: enter a full UK postcode/ });
    expect(link).toHaveAttribute('href', '#postcode');
  });

  it('uses the singular for one problem', () => {
    renderApp(<ErrorSummary items={[{ id: 'a', text: 'A' }]} />);
    expect(screen.getByText('There is 1 thing to fix before you can continue')).toBeInTheDocument();
  });

  it('shows markup as text, never as HTML', () => {
    renderApp(<ErrorSummary items={[{ id: 'a', text: '<img src=x onerror=alert(1)>' }]} />);
    expect(screen.getByRole('alert').querySelector('img')).toBeNull();
    expect(screen.getByText('<img src=x onerror=alert(1)>')).toBeInTheDocument();
  });
});
