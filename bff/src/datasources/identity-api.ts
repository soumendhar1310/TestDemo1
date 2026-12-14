import type { components } from '../__generated__/backend.js';
import { BaseApi } from './base-api.js';

export type WorkItemReceiptResponse = components['schemas']['WorkItemReceipt'];
export type IdentityStatusResponse = components['schemas']['IdentityStatusResponse'];
export type IdentityVerificationResponse = components['schemas']['IdentityVerificationResponse'];
export type IdentityDocumentResponse = components['schemas']['IdentityDocumentResponse'];
export type BiometricResponse = components['schemas']['BiometricEnrollmentReferenceResponse'];
export type FallbackDocumentResponse = components['schemas']['FallbackDocumentResponse'];
export type SubmitFallbackDocumentRequest = components['schemas']['SubmitFallbackDocumentRequest'];
export type RecordBiometricEnrolmentRequest = components['schemas']['RecordBiometricEnrolmentRequest'];
export type ApplicationStatusResponse = components['schemas']['ApplicationStatusResponse'];

/** Backend identity, passcode and status calls. One method per endpoint; writes pass their own Idempotency-Key. */
export class IdentityApi extends BaseApi {
  setPasscode(passcode: string): Promise<unknown> {
    return this.put<unknown>('api/v1/auth/passcode', { body: { passcode } });
  }

  verifyPasscode(passcode: string): Promise<unknown> {
    return this.post<unknown>('api/v1/auth/passcode/verify', { body: { passcode } });
  }

  recordBiometricEnrolment(applicantId: string, body: RecordBiometricEnrolmentRequest): Promise<BiometricResponse> {
    return this.put<BiometricResponse>(`api/v1/applicants/${encodeURIComponent(applicantId)}/biometric-enrolment`, { body });
  }

  startIdentityCheck(applicationId: string, idempotencyKey: string): Promise<WorkItemReceiptResponse> {
    return this.post<WorkItemReceiptResponse>(`api/v1/applications/${encodeURIComponent(applicationId)}/identity-checks`, {
      headers: { 'idempotency-key': idempotencyKey },
    });
  }

  identity(applicationId: string): Promise<IdentityStatusResponse> {
    return this.get<IdentityStatusResponse>(`api/v1/applications/${encodeURIComponent(applicationId)}/identity`);
  }

  submitFallbackDocument(
    applicationId: string,
    body: SubmitFallbackDocumentRequest,
    idempotencyKey: string,
  ): Promise<FallbackDocumentResponse> {
    return this.post<FallbackDocumentResponse>(`api/v1/applications/${encodeURIComponent(applicationId)}/identity-documents`, {
      body,
      headers: { 'idempotency-key': idempotencyKey },
    });
  }

  status(applicationId: string): Promise<ApplicationStatusResponse> {
    return this.get<ApplicationStatusResponse>(`api/v1/applications/${encodeURIComponent(applicationId)}/status`);
  }
}
