import type {
  ApplicationDetailsResponse,
  ApplicationResponse,
  StartApplicationResponse,
  VulnerabilityMarkerResponse,
} from '../datasources/applications-api.js';
import type {
  Application,
  ApplicationDetails,
  EligibilityOutcome,
  Resolvers,
  StartApplicationPayload,
  VulnerabilityMarker,
} from '../__generated__/resolvers.js';
import { required, toPrincipal } from './auth.resolvers.js';
import { isNotFound, toProduct } from './products.resolvers.js';

/** The product is resolved by the `Application.product` field resolver through the loader, not here. */
export function toApplication(a: ApplicationResponse): Omit<Application, 'product'> {
  return {
    id: required(a.id, 'id'),
    applicationReference: required(a.applicationReference, 'applicationReference'),
    applicantId: required(a.applicantId, 'applicantId'),
    productId: required(a.productId, 'productId'),
    lifecycleState: required(a.lifecycleState, 'lifecycleState'),
    startedAt: required(a.startedAt, 'startedAt'),
    submittedAt: a.submittedAt ?? null,
    lastResumedAt: a.lastResumedAt ?? null,
    terminalAt: a.terminalAt ?? null,
    lastMeaningfulStage: a.lastMeaningfulStage ?? null,
    version: required(a.version, 'version'),
  };
}

export function toDetailsEligibility(e: NonNullable<ApplicationDetailsResponse['eligibility']>): EligibilityOutcome {
  return {
    isEligible: required(e.isEligible, 'isEligible'),
    basicAccountEligible: required(e.basicAccountEligible, 'basicAccountEligible'),
    outcomeReasonCode: e.outcomeReasonCode ?? null,
    rulesetVersionLabel: required(e.rulesetVersionLabel, 'rulesetVersionLabel'),
    assessedAt: required(e.assessedAt, 'assessedAt'),
  };
}

export function toMarkerOut(m: VulnerabilityMarkerResponse): VulnerabilityMarker {
  return {
    id: required(m.id, 'id'),
    applicantId: required(m.applicantId, 'applicantId'),
    applicationId: required(m.applicationId, 'applicationId'),
    supportNeedCategory: required(m.supportNeedCategory, 'supportNeedCategory'),
    supportNeedNote: m.supportNeedNote ?? null,
    consented: required(m.consented, 'consented'),
    consentedAt: required(m.consentedAt, 'consentedAt'),
    revokedAt: m.revokedAt ?? null,
  };
}

function toDetails(d: ApplicationDetailsResponse): ApplicationDetails {
  const p = d.personalDetails;
  const i = d.income;
  return {
    applicationId: required(d.applicationId, 'applicationId'),
    personalDetails: p
      ? {
          givenName: p.givenName,
          familyName: p.familyName,
          preferredName: p.preferredName ?? null,
          dateOfBirth: p.dateOfBirth,
          phone: p.phone,
        }
      : null,
    addresses: (d.addresses ?? []).map((a) => ({
      addressLine1: a.addressLine1,
      addressLine2: a.addressLine2 ?? null,
      townCity: a.townCity,
      region: a.region ?? null,
      postcode: a.postcode,
      countryCode: a.countryCode,
      residentFrom: a.residentFrom,
      residentTo: a.residentTo ?? null,
      isCurrent: a.isCurrent,
    })),
    income: i
      ? {
          annualIncomeMinor: i.annualIncomeMinor,
          currencyCode: i.currencyCode,
          sourceOfFundsCategory: i.sourceOfFundsCategory,
          sourceOfFundsText: i.sourceOfFundsText ?? null,
          openBankingConsentReference: i.openBankingConsentReference ?? null,
        }
      : null,
    declarations: (d.declarations ?? []).map((x) => ({
      declarationType: x.declarationType,
      declarationVersion: x.declarationVersion,
      isAffirmed: x.isAffirmed,
    })),
    eligibility: d.eligibility ? toDetailsEligibility(d.eligibility) : null,
    supportNeeds: (d.supportNeeds ?? []).map(toMarkerOut),
  };
}

function toStartPayload(r: StartApplicationResponse): Omit<StartApplicationPayload, 'application'> & {
  application: Omit<Application, 'product'>;
} {
  const s = r.session;
  return {
    application: toApplication(required(r.application, 'application')),
    restored: required(r.restored, 'restored'),
    resumptionToken: required(r.resumptionToken, 'resumptionToken'),
    resumptionTokenExpiresAt: r.resumptionTokenExpiresAt ?? null,
    session: s
      ? {
          token: required(s.token, 'token'),
          tokenType: required(s.tokenType, 'tokenType'),
          expiresAt: required(s.expiresAt, 'expiresAt'),
          principal: toPrincipal(required(s.principal, 'principal')),
        }
      : null,
  };
}

export const applicationsResolvers: Resolvers = {
  Application: {
    product: async (application, _args, { loaders }) => {
      const found = await loaders.productsById.load(application.productId);
      return found ? toProduct(found) : null;
    },
  },
  Query: {
    application: async (_root, { id }, { loaders }) => {
      try {
        const found = await loaders.applicationsById.load(id);
        return found ? toApplication(found) : null;
      } catch (err) {
        if (isNotFound(err)) return null;
        throw err;
      }
    },
    myApplications: async (_root, { lifecycleState, page, size }, { dataSources, loaders }) => {
      const res = await dataSources.applications.list({ lifecycleState, page, size });
      const items = res.items ?? [];
      for (const item of items) if (item.id) loaders.applicationsById.prime(item.id, item);
      return {
        items: items.map(toApplication),
        page: required(res.page, 'page'),
        pageSize: required(res.pageSize, 'pageSize'),
        totalCount: required(res.totalCount, 'totalCount'),
      };
    },
    applicationDetails: async (_root, { applicationId }, { dataSources }) =>
      toDetails(await dataSources.applications.details(applicationId)),
  },
  Mutation: {
    startApplication: async (_root, { input }, { dataSources }) => {
      const reg = input.registration;
      const res = await dataSources.applications.start(
        {
          productId: input.productId,
          ...(reg
            ? { registration: { givenName: reg.givenName, familyName: reg.familyName, email: reg.email, password: reg.password } }
            : {}),
        },
        input.idempotencyKey,
      );
      return toStartPayload(res);
    },
    resumeApplication: async (_root, { input }, { dataSources }) =>
      toStartPayload(await dataSources.applications.resume({ resumptionToken: input.resumptionToken })),
    saveDetails: async (_root, { input }, { dataSources }) => {
      const res = await dataSources.applications.saveDetails(
        input.applicationId,
        {
          ...(input.applicationVersion !== null && input.applicationVersion !== undefined
            ? { applicationVersion: input.applicationVersion }
            : {}),
          eligibilityAnswers: input.eligibilityAnswers.map((a) => ({ questionCode: a.questionCode, answer: a.answer })),
          personalDetails: {
            givenName: input.personalDetails.givenName,
            familyName: input.personalDetails.familyName,
            ...(input.personalDetails.preferredName ? { preferredName: input.personalDetails.preferredName } : {}),
            dateOfBirth: input.personalDetails.dateOfBirth,
            phone: input.personalDetails.phone,
          },
          addresses: input.addresses.map((a) => ({
            addressLine1: a.addressLine1,
            ...(a.addressLine2 ? { addressLine2: a.addressLine2 } : {}),
            townCity: a.townCity,
            ...(a.region ? { region: a.region } : {}),
            postcode: a.postcode,
            countryCode: a.countryCode,
            residentFrom: a.residentFrom,
            ...(a.residentTo ? { residentTo: a.residentTo } : {}),
            isCurrent: a.isCurrent,
          })),
          income: {
            annualIncomeMinor: input.income.annualIncomeMinor,
            currencyCode: input.income.currencyCode,
            sourceOfFundsCategory: input.income.sourceOfFundsCategory,
            ...(input.income.sourceOfFundsText ? { sourceOfFundsText: input.income.sourceOfFundsText } : {}),
            ...(input.income.openBankingConsentReference
              ? { openBankingConsentReference: input.income.openBankingConsentReference }
              : {}),
          },
          declarations: input.declarations.map((d) => ({
            declarationType: d.declarationType,
            declarationVersion: d.declarationVersion,
            isAffirmed: d.isAffirmed,
          })),
        },
        input.idempotencyKey,
      );
      return {
        application: toApplication(required(res.application, 'application')),
        eligibility: toDetailsEligibility(required(res.eligibility, 'eligibility')),
      };
    },
    recordSupportNeed: async (_root, { input }, { dataSources }) => {
      const res = await dataSources.applications.recordSupportNeed(input.applicationId, {
        supportNeedCategory: input.supportNeedCategory,
        ...(input.supportNeedNote ? { supportNeedNote: input.supportNeedNote } : {}),
        consented: input.consented,
      });
      return { marker: toMarkerOut(res) };
    },
  },
};
