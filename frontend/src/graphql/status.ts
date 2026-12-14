import { graphql } from './__generated__';

/** Applicant-safe progress only: no screening type, match outcome or rating exists in this shape. */
export const ApplicationStatusDocument = graphql(`
  query ApplicationStatus($applicationId: ID!) {
    applicationStatus(applicationId: $applicationId) {
      applicationId
      applicationReference
      lifecycleState
      statusLabel
      identityProgress
      checksProgress
      referralOpen
      replyBy
      checksDelayed
      lastUpdatedAt
    }
  }
`);

export const StatusOverviewDocument = graphql(`
  query StatusOverview($id: ID!, $applicationId: ID!) {
    application(id: $id) {
      id
      applicationReference
      startedAt
      lifecycleState
      product {
        id
        displayName
      }
    }
    applicationDetails(applicationId: $applicationId) {
      applicationId
      supportNeeds {
        id
        supportNeedCategory
        consented
        revokedAt
      }
    }
  }
`);
