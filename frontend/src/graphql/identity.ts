import { graphql } from './__generated__';

export const IdentityStatusDocument = graphql(`
  query IdentityStatus($applicationId: ID!) {
    identityStatus(applicationId: $applicationId) {
      applicationId
      applicationState
      verification {
        id
        verificationResult
        verifiedAt
        method
        failureClassification
      }
      documents {
        id
        documentType
        expiryDate
        validationStatus
      }
      biometric {
        id
        enrolmentStatus
      }
    }
  }
`);

export const SetPasscodeDocument = graphql(`
  mutation SetPasscode($input: SetPasscodeInput!) {
    setPasscode(input: $input) {
      success
    }
  }
`);

export const VerifyPasscodeDocument = graphql(`
  mutation VerifyPasscode($input: VerifyPasscodeInput!) {
    verifyPasscode(input: $input) {
      success
    }
  }
`);

export const EnrolBiometricDocument = graphql(`
  mutation EnrolBiometric($input: EnrolBiometricInput!) {
    enrolBiometric(input: $input) {
      biometric {
        id
        enrolmentStatus
      }
    }
  }
`);

export const StartIdentityCheckDocument = graphql(`
  mutation StartIdentityCheck($input: StartIdentityCheckInput!) {
    startIdentityCheck(input: $input) {
      receipt {
        workItemId
        workStatus
        applicationState
      }
    }
  }
`);

export const SubmitFallbackDocumentDocument = graphql(`
  mutation SubmitFallbackDocument($input: SubmitFallbackDocumentInput!) {
    submitFallbackDocument(input: $input) {
      document {
        id
        documentType
        expiryDate
        validationStatus
      }
      receipt {
        workItemId
        workStatus
        applicationState
      }
    }
  }
`);
