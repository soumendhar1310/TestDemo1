import { graphql } from './__generated__';

export const TermsOverviewDocument = graphql(`
  query TermsOverview($id: ID!) {
    application(id: $id) {
      id
      applicationReference
      lifecycleState
      version
      productId
      product {
        id
        displayName
        rateDescription
        accessTermsText
      }
    }
  }
`);

export const CurrentTermsDocument = graphql(`
  query CurrentTerms($productId: ID!) {
    currentTerms(productId: $productId) {
      termsVersionId
      productId
      versionNumber
      effectiveFrom
      termsArtifactReference
      disclosures {
        disclosureVersionId
        disclosureKind
        title
        versionLabel
        displayOrder
        isRequired
      }
    }
  }
`);

export const AcceptTermsDocument = graphql(`
  mutation AcceptTerms($input: AcceptTermsInput!) {
    acceptTerms(input: $input) {
      consent {
        id
        termsVersionId
        termsAccepted
        marketingOptIn
      }
    }
  }
`);

export const PayeesDocument = graphql(`
  query Payees($applicationId: ID!) {
    payees(applicationId: $applicationId) {
      id
      payeeName
      maskedAccountValue
      payeeStatus
      linked
      copResult {
        id
        resultStatus
        matchClassification
      }
    }
  }
`);

export const SubmitPayeeDocument = graphql(`
  mutation SubmitPayee($input: SubmitPayeeInput!) {
    submitPayee(input: $input) {
      linked
      payee {
        id
        payeeName
        maskedAccountValue
        payeeStatus
        linked
        copResult {
          id
          resultStatus
          matchClassification
        }
      }
    }
  }
`);

export const SubmitFundingDocument = graphql(`
  mutation SubmitFunding($input: SubmitFundingInput!) {
    submitFunding(input: $input) {
      funding {
        id
        amountMinor
        fundingStatus
      }
    }
  }
`);

export const OpeningReadinessDocument = graphql(`
  query OpeningReadiness($applicationId: ID!) {
    openingReadiness(applicationId: $applicationId) {
      applicationId
      lifecycleState
      openingAllowed
      gates {
        gate
        passed
        reason
      }
    }
  }
`);

export const RequestAccountOpeningDocument = graphql(`
  mutation RequestAccountOpening($input: RequestAccountOpeningInput!) {
    requestAccountOpening(input: $input) {
      failingGates
      receipt {
        workItemId
        workStatus
      }
    }
  }
`);

export const AccountDocument = graphql(`
  query Account($applicationId: ID!) {
    account(applicationId: $applicationId) {
      id
      accountStatus
      openedAt
      identifiers {
        id
        identifierType
        maskedValue
        identifierStatus
      }
    }
  }
`);
