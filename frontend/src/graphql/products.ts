import { graphql } from './__generated__';

export const ProductsDocument = graphql(`
  query Products {
    products(page: 0, size: 20) {
      items {
        id
        productCode
        productType
        displayName
        summaryText
        rateDescription
        rateBasisPoints
        accessTermsText
      }
    }
  }
`);

export const EligibilityRequirementsDocument = graphql(`
  query EligibilityRequirements($productId: ID!) {
    eligibilityRequirements(productId: $productId) {
      productId
      rulesetVersionLabel
      declarations {
        declarationType
        declarationVersion
        text
      }
      sourceOfFundsCategories
    }
  }
`);
