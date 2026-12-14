import { fireEvent, screen, waitFor } from '@testing-library/react';
import { Route, Routes } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { DetailsPage } from '../pages/DetailsPage';
import { setSession } from '../lib/session';
import { PRINCIPAL, renderApp, type Responder } from '../test/render';

const APPLICATION = {
  __typename: 'Application',
  id: 'app-2',
  applicationReference: 'APP-48214',
  productId: 'p2',
  lifecycleState: 'STARTED',
  version: 1,
  product: { __typename: 'Product', id: 'p2', displayName: 'Easy Access Saver' },
};

const EMPTY_DETAILS = {
  __typename: 'ApplicationDetails',
  applicationId: 'app-2',
  personalDetails: null,
  addresses: [],
  income: null,
  declarations: [],
  eligibility: null,
  supportNeeds: [],
};

function validationFailure() {
  return {
    data: null,
    errors: [
      {
        message: 'Validation failed',
        extensions: {
          code: 'BAD_USER_INPUT',
          correlationId: 'corr-9',
          fieldErrors: [
            { field: 'addresses[0].postcode', code: 'INVALID', message: 'Enter a full UK postcode, for example LS1 4AP' },
            { field: 'declarations.UK_TAX_RESIDENT', code: 'REQUIRED', message: 'Confirm it' },
          ],
        },
      },
    ],
  } as never;
}

function responder(save: Responder): Responder {
  return (op) => {
    switch (op.operationName) {
      case 'Application':
        return { data: { application: APPLICATION } };
      case 'ApplicationDetails':
        return { data: { applicationDetails: EMPTY_DETAILS } };
      case 'EligibilityRequirements':
        return { data: { eligibilityRequirements: null } };
      case 'SaveDetails':
        return save(op);
      case 'Me':
        return { data: { me: PRINCIPAL } };
      default:
        return { data: {} };
    }
  };
}

function page(save: Responder) {
  setSession({ token: 't', expiresAt: new Date(Date.now() + 3_600_000).toISOString(), principal: PRINCIPAL });
  return renderApp(
    <Routes>
      <Route path="/apply/:id/details" element={<DetailsPage />} />
    </Routes>,
    { route: '/apply/app-2/details', responder: responder(save) },
  );
}

function fillValid() {
  fireEvent.change(screen.getByLabelText('First name'), { target: { value: 'Ben' } });
  fireEvent.change(screen.getByLabelText('Last name'), { target: { value: 'Carter' } });
  fireEvent.change(screen.getByLabelText('Date of birth'), { target: { value: '14 06 1994' } });
  fireEvent.change(screen.getByLabelText('Mobile number'), { target: { value: '07700 900123' } });
  fireEvent.change(screen.getByLabelText('Address line 1'), { target: { value: '14 Mill Lane' } });
  fireEvent.change(screen.getByLabelText('Town or city'), { target: { value: 'Leeds' } });
  fireEvent.change(screen.getByLabelText('Postcode'), { target: { value: 'LS1' } });
  fireEvent.change(screen.getByLabelText('Living here since'), { target: { value: '03 2021' } });
  fireEvent.change(screen.getByLabelText('Annual income before tax (GBP)'), { target: { value: '32,000' } });
}

describe('DetailsPage', () => {
  it('renders the six sections and the application summary with the Started badge', async () => {
    page(() => ({ data: {} }));
    expect(await screen.findByRole('heading', { name: 'Tell us about you' })).toBeInTheDocument();
    for (const name of [/1\. Eligibility/, /2\. Personal details/, /3\. Address/, /4\. Income/, /5\. Declarations/, /6\. Support you may need/]) {
      expect(screen.getByRole('heading', { name })).toBeInTheDocument();
    }
    expect(screen.getByText('APP-48214')).toBeInTheDocument();
    expect(screen.getByText('Started')).toBeInTheDocument();
    expect(screen.getByLabelText('Previous address')).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Save and continue' })).toBeInTheDocument();
  });

  it('maps backend field errors onto fields and the error summary', async () => {
    page(() => validationFailure());
    await screen.findByLabelText('First name');
    fillValid();
    fireEvent.click(screen.getByRole('button', { name: 'Save and continue' }));
    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('There are 2 things to fix before you can continue');
    const postcode = screen.getByLabelText('Postcode');
    expect(postcode).toHaveAttribute('aria-invalid', 'true');
    expect(postcode).toHaveAttribute('aria-describedby', expect.stringContaining('postcode-error'));
    expect(screen.getByText('Error: enter a full UK postcode, for example LS1 4AP')).toBeInTheDocument();
    const declaration = screen.getByLabelText('I am resident in the UK for tax purposes only.');
    expect(declaration).toHaveAttribute('aria-invalid', 'true');
    expect(screen.getByText('Error: tick this box to confirm, or tell us if it is not true')).toBeInTheDocument();
  });

  it('blocks a malformed date locally without calling the backend', async () => {
    const { calls } = page(() => ({ data: {} }));
    await screen.findByLabelText('First name');
    fillValid();
    fireEvent.change(screen.getByLabelText('Date of birth'), { target: { value: 'soon' } });
    fireEvent.click(screen.getByRole('button', { name: 'Save and continue' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('There is 1 thing to fix');
    expect(calls.some((c) => c.operationName === 'SaveDetails')).toBe(false);
  });

  it('saves with an idempotency key and moves the badge to Details captured', async () => {
    const { calls } = page(() => ({
      data: {
        saveDetails: {
          __typename: 'SaveDetailsPayload',
          application: { ...APPLICATION, lifecycleState: 'DETAILS_CAPTURED', version: 2 },
          eligibility: { __typename: 'EligibilityOutcome', isEligible: true, outcomeReasonCode: null },
        },
      },
    }));
    await screen.findByLabelText('First name');
    fillValid();
    fireEvent.change(screen.getByLabelText('Postcode'), { target: { value: 'LS1 4AP' } });
    fireEvent.click(screen.getByLabelText('The information I have given is accurate and complete.'));
    fireEvent.click(screen.getByRole('button', { name: 'Save and continue' }));
    await waitFor(() => expect(screen.getByText('Details captured')).toBeInTheDocument());
    const save = calls.find((c) => c.operationName === 'SaveDetails');
    const input = (save?.variables as { input: { idempotencyKey: string; applicationVersion: number } }).input;
    expect(input.idempotencyKey).toBeTruthy();
    expect(input.applicationVersion).toBe(1);
  });
});
