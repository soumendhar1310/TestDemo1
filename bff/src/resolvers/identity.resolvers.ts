import type {
  BiometricEnrolment,
  IdentityDocument,
  IdentityStatus,
  IdentityVerification,
  Resolvers,
  WorkItemReceipt,
} from '../__generated__/resolvers.js';
import type {
  BiometricResponse,
  IdentityDocumentResponse,
  IdentityStatusResponse,
  IdentityVerificationResponse,
  WorkItemReceiptResponse,
} from '../datasources/identity-api.js';
import { required } from './auth.resolvers.js';

export function toReceipt(r: WorkItemReceiptResponse): WorkItemReceipt {
  return {
    workItemId: required(r.workItemId, 'workItemId'),
    workType: required(r.workType, 'workType'),
    workStatus: required(r.workStatus, 'workStatus'),
    applicationId: required(r.applicationId, 'applicationId'),
    applicationState: required(r.applicationState, 'applicationState'),
    correlationId: required(r.correlationId, 'correlationId'),
    acceptedAt: required(r.acceptedAt, 'acceptedAt'),
  };
}

export function toVerification(v: IdentityVerificationResponse): IdentityVerification {
  return {
    id: required(v.id, 'id'),
    applicationId: required(v.applicationId, 'applicationId'),
    verificationResult: required(v.verificationResult, 'verificationResult'),
    verifiedAt: v.verifiedAt ?? null,
    method: required(v.method, 'method'),
    providerReference: v.providerReference ?? null,
    failureClassification: v.failureClassification ?? null,
  };
}

export function toDocument(d: IdentityDocumentResponse): IdentityDocument {
  return {
    id: required(d.id, 'id'),
    identityVerificationId: required(d.identityVerificationId, 'identityVerificationId'),
    documentType: required(d.documentType, 'documentType'),
    expiryDate: required(d.expiryDate, 'expiryDate'),
    captureReference: d.captureReference ?? null,
    validationStatus: required(d.validationStatus, 'validationStatus'),
    capturedAt: required(d.capturedAt, 'capturedAt'),
  };
}

function toBiometric(b: BiometricResponse): BiometricEnrolment {
  return {
    id: required(b.id, 'id'),
    applicantId: required(b.applicantId, 'applicantId'),
    enrolmentStatus: required(b.enrolmentStatus, 'enrolmentStatus'),
    secureStoreReference: b.secureStoreReference ?? null,
    recordedAt: required(b.recordedAt, 'recordedAt'),
  };
}

function toIdentityStatus(s: IdentityStatusResponse): IdentityStatus {
  return {
    applicationId: required(s.applicationId, 'applicationId'),
    applicationState: required(s.applicationState, 'applicationState'),
    verification: s.verification ? toVerification(s.verification) : null,
    documents: (s.documents ?? []).map(toDocument),
    biometric: s.biometric ? toBiometric(s.biometric) : null,
  };
}

export const identityResolvers: Resolvers = {
  Query: {
    identityStatus: async (_root, { applicationId }, { dataSources }) =>
      toIdentityStatus(await dataSources.identity.identity(applicationId)),
  },
  Mutation: {
    setPasscode: async (_root, { input }, { dataSources }) => {
      await dataSources.identity.setPasscode(input.passcode);
      return { success: true };
    },
    verifyPasscode: async (_root, { input }, { dataSources }) => {
      await dataSources.identity.verifyPasscode(input.passcode);
      return { success: true };
    },
    enrolBiometric: async (_root, { input }, { dataSources }) => ({
      biometric: toBiometric(
        await dataSources.identity.recordBiometricEnrolment(input.applicantId, {
          enrolmentStatus: input.enrolmentStatus,
          ...(input.secureStoreReference ? { secureStoreReference: input.secureStoreReference } : {}),
        }),
      ),
    }),
    startIdentityCheck: async (_root, { input }, { dataSources }) => ({
      receipt: toReceipt(await dataSources.identity.startIdentityCheck(input.applicationId, input.idempotencyKey)),
    }),
    submitFallbackDocument: async (_root, { input }, { dataSources }) => {
      const res = await dataSources.identity.submitFallbackDocument(
        input.applicationId,
        {
          documentType: input.documentType,
          expiryDate: input.expiryDate,
          ...(input.captureReference ? { captureReference: input.captureReference } : {}),
        },
        input.idempotencyKey,
      );
      return {
        document: toDocument(required(res.document, 'document')),
        receipt: toReceipt(required(res.workItem, 'workItem')),
      };
    },
  },
};
