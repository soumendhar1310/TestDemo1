import { graphql } from './__generated__';

export const MyApplicationsDocument = graphql(`
  query MyApplications {
    myApplications(page: 0, size: 20) {
      items {
        id
        applicationReference
        productId
        lifecycleState
        startedAt
        version
        product {
          id
          displayName
        }
      }
    }
  }
`);

export const ApplicationDocument = graphql(`
  query Application($id: ID!) {
    application(id: $id) {
      id
      applicationReference
      productId
      lifecycleState
      version
      product {
        id
        displayName
      }
    }
  }
`);

export const StartApplicationDocument = graphql(`
  mutation StartApplication($input: StartApplicationInput!) {
    startApplication(input: $input) {
      restored
      resumptionToken
      application {
        id
        applicationReference
        productId
        lifecycleState
        version
      }
      session {
        token
        tokenType
        expiresAt
        principal {
          userId
          loginName
          displayName
          principalType
          roles
          applicantId
          analystId
        }
      }
    }
  }
`);

export const ResumeApplicationDocument = graphql(`
  mutation ResumeApplication($input: ResumeApplicationInput!) {
    resumeApplication(input: $input) {
      restored
      application {
        id
        applicationReference
        productId
        lifecycleState
        version
      }
      session {
        token
        tokenType
        expiresAt
        principal {
          userId
          loginName
          displayName
          principalType
          roles
          applicantId
          analystId
        }
      }
    }
  }
`);

export const ApplicationDetailsDocument = graphql(`
  query ApplicationDetails($applicationId: ID!) {
    applicationDetails(applicationId: $applicationId) {
      applicationId
      personalDetails {
        givenName
        familyName
        dateOfBirth
        phone
      }
      addresses {
        addressLine1
        townCity
        postcode
        countryCode
        residentFrom
        isCurrent
      }
      income {
        annualIncomeMinor
        currencyCode
        sourceOfFundsCategory
        sourceOfFundsText
      }
      declarations {
        declarationType
        declarationVersion
        isAffirmed
      }
      eligibility {
        isEligible
        outcomeReasonCode
      }
      supportNeeds {
        id
        supportNeedCategory
        consented
        revokedAt
      }
    }
  }
`);

export const SaveDetailsDocument = graphql(`
  mutation SaveDetails($input: SaveDetailsInput!) {
    saveDetails(input: $input) {
      application {
        id
        applicationReference
        lifecycleState
        version
      }
      eligibility {
        isEligible
        outcomeReasonCode
      }
    }
  }
`);

export const RecordSupportNeedDocument = graphql(`
  mutation RecordSupportNeed($input: RecordSupportNeedInput!) {
    recordSupportNeed(input: $input) {
      marker {
        id
        supportNeedCategory
        consented
      }
    }
  }
`);
