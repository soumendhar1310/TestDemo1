import type { CodegenConfig } from '@graphql-codegen/cli';

// Reads the BFF's SDL straight from its source (no running server) and the operations under src/graphql.
const config: CodegenConfig = {
  schema: '../bff/src/schema/**/*.graphql',
  documents: ['src/graphql/*.ts'],
  ignoreNoDocuments: true,
  generates: {
    'src/graphql/__generated__/': {
      preset: 'client',
      presetConfig: { fragmentMasking: false },
      config: {
        scalars: { DateTime: 'string' },
        enumsAsTypes: true,
        useTypeImports: true,
      },
    },
  },
};

export default config;
