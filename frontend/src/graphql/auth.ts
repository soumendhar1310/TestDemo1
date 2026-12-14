import { graphql } from './__generated__';

export const LoginDocument = graphql(`
  mutation Login($input: LoginInput!) {
    login(input: $input) {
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
`);

export const LogoutDocument = graphql(`
  mutation Logout {
    logout {
      success
    }
  }
`);

export const MeDocument = graphql(`
  query Me {
    me {
      userId
      loginName
      displayName
      principalType
      roles
      applicantId
      analystId
    }
  }
`);
