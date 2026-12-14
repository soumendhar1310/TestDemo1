import { ApolloError } from '@apollo/client';
import { GraphQLError } from 'graphql';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { DocumentFallbackSection } from '../components/identity/DocumentFallbackSection';
import { parseExpiry } from '../components/identity/helpers';

function expired() {
  return new ApolloError({ graphQLErrors: [new GraphQLError('expired', { extensions: { code: 'BAD_USER_INPUT', backendCode: 'DOCUMENT_EXPIRED' } })] });
}

describe('DocumentFallbackSection', () => {
  it('renders both document choices, the expiry field and a read-only photo reference', () => {
    render(<DocumentFallbackSection onSubmit={vi.fn()} />);
    expect(screen.getByLabelText('UK or foreign passport')).toBeChecked();
    expect(screen.getByLabelText('UK photocard driving licence')).not.toBeChecked();
    expect(screen.getByLabelText('Expiry date')).toBeInTheDocument();
    expect(screen.getByLabelText('Photo of the document')).toHaveAttribute('readonly');
    expect(screen.getByRole('button', { name: 'Submit document' })).toBeInTheDocument();
  });

  it('shows the DOCUMENT_EXPIRED message on the expiry field', async () => {
    const onSubmit = vi.fn().mockRejectedValue(expired());
    render(<DocumentFallbackSection onSubmit={onSubmit} />);
    fireEvent.change(screen.getByLabelText('Expiry date'), { target: { value: '12 2023' } });
    fireEvent.click(screen.getByRole('button', { name: 'Submit document' }));
    expect(await screen.findByText('Error: this document has expired. Enter a valid date or choose another document.')).toBeInTheDocument();
    expect(screen.getByLabelText('Expiry date')).toHaveAttribute('aria-invalid', 'true');
    expect(onSubmit).toHaveBeenCalledWith({ documentType: 'PASSPORT', expiryDate: '2023-12-31', captureReference: 'passport-photo.jpg' });
  });

  it('sends the chosen type and blocks an unreadable date locally', async () => {
    const onSubmit = vi.fn().mockResolvedValue(undefined);
    render(<DocumentFallbackSection onSubmit={onSubmit} />);
    fireEvent.click(screen.getByLabelText('UK photocard driving licence'));
    fireEvent.change(screen.getByLabelText('Expiry date'), { target: { value: 'later' } });
    fireEvent.click(screen.getByRole('button', { name: 'Submit document' }));
    expect(await screen.findByText(/Error: enter the expiry date/)).toBeInTheDocument();
    expect(onSubmit).not.toHaveBeenCalled();
    fireEvent.change(screen.getByLabelText('Expiry date'), { target: { value: '31 07 2031' } });
    fireEvent.click(screen.getByRole('button', { name: 'Submit document' }));
    await waitFor(() => expect(onSubmit).toHaveBeenCalledWith({ documentType: 'DRIVING_LICENCE', expiryDate: '2031-07-31', captureReference: 'passport-photo.jpg' }));
    expect(await screen.findByText('Document received.')).toBeInTheDocument();
  });

  it('parses full and month-year expiry dates', () => {
    expect(parseExpiry('31 07 2031')).toBe('2031-07-31');
    expect(parseExpiry('02 2024')).toBe('2024-02-29');
    expect(parseExpiry('31 02 2031')).toBeNull();
    expect(parseExpiry('')).toBeNull();
  });
});
