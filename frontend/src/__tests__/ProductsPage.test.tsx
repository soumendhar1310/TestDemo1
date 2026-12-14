import { fireEvent, screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { ProductsPage } from '../pages/ProductsPage';
import { setSession } from '../lib/session';
import { PRINCIPAL, renderApp, type Responder } from '../test/render';

const PRODUCTS = [
  { __typename: 'Product', id: 'p1', productCode: 'EVERYDAY_CURRENT', productType: 'CURRENT', displayName: 'Everyday Current Account', summaryText: 'For paying bills.', rateDescription: '0.50% AER (variable)', rateBasisPoints: 50, accessTermsText: 'Instantly, by debit card' },
  { __typename: 'Product', id: 'p2', productCode: 'EASY_ACCESS_SAVER', productType: 'SAVINGS', displayName: 'Easy Access Saver', summaryText: 'For saving.', rateDescription: '4.10% AER (variable)', rateBasisPoints: 410, accessTermsText: 'Withdraw online' },
];

function applications(items: unknown[]) {
  return { data: { myApplications: { __typename: 'ApplicationPage', items } } };
}

const APP = {
  __typename: 'Application',
  id: 'app-1',
  applicationReference: 'APP-48213',
  productId: 'p1',
  lifecycleState: 'STARTED',
  startedAt: '2025-12-09T10:00:00Z',
  version: 1,
  product: { __typename: 'Product', id: 'p1', displayName: 'Everyday Current Account' },
};

function responder(items: unknown[]): Responder {
  return (op) => {
    if (op.operationName === 'Products') return { data: { products: { __typename: 'ProductPage', items: PRODUCTS } } };
    if (op.operationName === 'MyApplications') return applications(items);
    if (op.operationName === 'Me') return { data: { me: PRINCIPAL } };
    return { data: {} };
  };
}

function signIn() {
  setSession({ token: 't', expiresAt: new Date(Date.now() + 3_600_000).toISOString(), principal: PRINCIPAL });
}

describe('ProductsPage', () => {
  it('shows a loading status, then the products and the comparison table', async () => {
    renderApp(<ProductsPage />, { responder: responder([]) });
    expect(screen.getByRole('status')).toHaveTextContent('Loading accounts');
    expect(await screen.findByRole('radio', { name: /Everyday Current Account/ })).toBeInTheDocument();
    const table = screen.getByRole('table');
    expect(within(table).getByRole('rowheader', { name: 'Interest rate' })).toBeInTheDocument();
    expect(within(table).getByText('4.10% AER (variable)')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Start my application' })).toBeInTheDocument();
  });

  it('asks an anonymous visitor to register and shows no resume card', async () => {
    renderApp(<ProductsPage />, { responder: responder([]) });
    expect(await screen.findByLabelText('Given name')).toBeInTheDocument();
    expect(screen.getByLabelText('Password')).toBeInTheDocument();
    expect(screen.queryByText('Welcome back', { selector: '#resume-h' })).not.toBeInTheDocument();
  });

  it('validates the registration before starting', async () => {
    const { calls } = renderApp(<ProductsPage />, { responder: responder([]) });
    await screen.findByLabelText('Given name');
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'short' } });
    fireEvent.click(screen.getByRole('button', { name: 'Start my application' }));
    expect(await screen.findByText('Error: use 12 to 128 characters')).toBeInTheDocument();
    expect(calls.some((c) => c.operationName === 'StartApplication')).toBe(false);
  });

  it('shows the resume card for a signed-in applicant with an open application', async () => {
    signIn();
    renderApp(<ProductsPage />, { responder: responder([APP]) });
    expect(await screen.findByRole('heading', { name: 'Welcome back' })).toBeInTheDocument();
    expect(screen.getByText('APP-48213')).toBeInTheDocument();
    expect(screen.queryByLabelText('Given name')).not.toBeInTheDocument();
    expect(screen.getByRole('radio', { name: /Everyday Current Account/ })).toBeChecked();
  });

  it('shows no resume card when every application is finished', async () => {
    signIn();
    renderApp(<ProductsPage />, { responder: responder([{ ...APP, lifecycleState: 'DECLINED' }]) });
    await screen.findByRole('radio', { name: /Easy Access Saver/ });
    expect(screen.queryByRole('heading', { name: 'Welcome back' })).not.toBeInTheDocument();
  });

  it('shows a generic error with the correlation id when products fail', async () => {
    renderApp(<ProductsPage />, {
      responder: () => ({ data: null, errors: [{ message: 'boom', extensions: { code: 'INTERNAL_SERVER_ERROR', correlationId: 'corr-123' } }] } as never),
    });
    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('Something went wrong');
    expect(alert).toHaveTextContent('corr-123');
  });
});
