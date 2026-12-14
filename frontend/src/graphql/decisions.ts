import { graphql } from './__generated__';

/** The applicant's outcome view: outcome, plain-text reasons and any Basic Bank Account offer. */
export const DecisionsDocument = graphql(`
  query Decisions($applicationId: ID!) {
    decisions(applicationId: $applicationId, page: 0, size: 10) {
      items {
        id
        outcome
        decidedAt
        basicAccountOffered
        declineReasons {
          id
          reasonText
          displayOrder
        }
        basicAccountOffer {
          id
          basicProductId
          offerStatus
        }
      }
    }
  }
`);

export const RunCustomerHelpDocument = graphql(`
  mutation RunCustomerHelp($input: RunAdvisoryAgentInput!) {
    runAdvisoryAgent(input: $input) {
      run {
        id
        outputText
        advisoryOnly
      }
    }
  }
`);
