import { graphql } from './__generated__';

export const ReferralQueueDocument = graphql(`
  query ReferralQueue {
    referralQueue(page: 0, size: 50) {
      totalCount
      items {
        id
        caseReference
        trigger
        caseStatus
        decisionTargetAt
        currentAnalystId
        application {
          id
          applicationReference
        }
      }
    }
  }
`);

export const ReferralCaseDocument = graphql(`
  query ReferralCase($id: ID!) {
    referralCase(id: $id) {
      case {
        id
        caseReference
        applicationId
        trigger
        caseStatus
        decisionTargetAt
        currentAnalystId
        consentedVulnerabilityMarker
        version
      }
      application {
        id
        applicationReference
        product {
          id
          displayName
        }
      }
      identity {
        verificationResult
      }
      eligibility {
        isEligible
        basicAccountEligible
      }
      supportNeeds {
        id
        supportNeedCategory
        consented
        revokedAt
      }
      vulnerabilityReviews {
        id
        vulnerabilityMarkerId
        reviewOutcome
      }
      decisions {
        id
        outcome
      }
      screening {
        results {
          id
          screeningType
          matchOutcome
        }
        risk {
          riskRating
        }
      }
    }
  }
`);

export const AssignReferralCaseDocument = graphql(`
  mutation AssignReferralCase($input: AssignReferralCaseInput!) {
    assignReferralCase(input: $input) {
      detail {
        case {
          id
          caseStatus
          currentAnalystId
          version
        }
      }
    }
  }
`);

export const RecordVulnerabilityReviewDocument = graphql(`
  mutation RecordVulnerabilityReview($input: RecordVulnerabilityReviewInput!) {
    recordVulnerabilityReview(input: $input) {
      review {
        id
        vulnerabilityMarkerId
        reviewOutcome
      }
    }
  }
`);

export const DecideReferralDocument = graphql(`
  mutation DecideReferral($input: DecideReferralInput!) {
    decideReferral(input: $input) {
      decision {
        id
        outcome
      }
      case {
        id
        caseStatus
        version
      }
      application {
        id
        lifecycleState
      }
    }
  }
`);

export const RunReferralSummaryDocument = graphql(`
  mutation RunReferralSummary($input: RunAdvisoryAgentInput!) {
    runAdvisoryAgent(input: $input) {
      run {
        id
        outputText
        citedSource
        startedAt
        advisoryOnly
      }
    }
  }
`);
