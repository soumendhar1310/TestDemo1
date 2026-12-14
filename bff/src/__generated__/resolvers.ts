import { GraphQLResolveInfo, GraphQLScalarType, GraphQLScalarTypeConfig } from 'graphql';
import { GraphQLContext } from '../context.js';
export type Maybe<T> = T | null;
export type InputMaybe<T> = Maybe<T>;
export type Exact<T extends { [key: string]: unknown }> = { [K in keyof T]: T[K] };
export type MakeOptional<T, K extends keyof T> = Omit<T, K> & { [SubKey in K]?: Maybe<T[SubKey]> };
export type MakeMaybe<T, K extends keyof T> = Omit<T, K> & { [SubKey in K]: Maybe<T[SubKey]> };
export type MakeEmpty<T extends { [key: string]: unknown }, K extends keyof T> = { [_ in K]?: never };
export type Incremental<T> = T | { [P in keyof T]?: P extends ' $fragmentName' | '__typename' ? T[P] : never };
export type RequireFields<T, K extends keyof T> = Omit<T, K> & { [P in K]-?: NonNullable<T[P]> };
/** All built-in and custom scalars, mapped to their actual values */
export type Scalars = {
  ID: { input: string; output: string; }
  String: { input: string; output: string; }
  Boolean: { input: boolean; output: boolean; }
  Int: { input: number; output: number; }
  Float: { input: number; output: number; }
  /** ISO-8601 UTC timestamp. */
  DateTime: { input: string; output: string; }
};

export type AcceptTermsInput = {
  acceptedDisclosureVersionIds: Array<Scalars['ID']['input']>;
  applicationId: Scalars['ID']['input'];
  channel: ConsentChannel;
  idempotencyKey: Scalars['String']['input'];
  /** A separate preference. It never gates opening. */
  marketingOptIn: Scalars['Boolean']['input'];
  termsAccepted: Scalars['Boolean']['input'];
  termsVersionId: Scalars['ID']['input'];
};

export type AcceptTermsPayload = {
  consent: ConsentRecord;
};

export type AcceptanceOutcome =
  | 'ACCEPTED'
  | 'NOT_ACCEPTED';

export type Account = {
  accountStatus: Scalars['String']['output'];
  applicationId: Scalars['ID']['output'];
  id: Scalars['ID']['output'];
  identifiers: Array<AccountIdentifier>;
  openedAt: Scalars['DateTime']['output'];
  productId: Scalars['ID']['output'];
};

/** Only the masked form of an identifier is ever returned. */
export type AccountIdentifier = {
  id: Scalars['ID']['output'];
  identifierStatus: IdentifierStatus;
  identifierType: IdentifierType;
  issuedAt: Scalars['DateTime']['output'];
  maskedValue: Scalars['String']['output'];
};

export type Address = {
  addressLine1: Scalars['String']['output'];
  addressLine2?: Maybe<Scalars['String']['output']>;
  countryCode: Scalars['String']['output'];
  isCurrent: Scalars['Boolean']['output'];
  postcode: Scalars['String']['output'];
  region?: Maybe<Scalars['String']['output']>;
  /** YYYY-MM-DD. */
  residentFrom: Scalars['String']['output'];
  residentTo?: Maybe<Scalars['String']['output']>;
  townCity: Scalars['String']['output'];
};

export type AddressInput = {
  addressLine1: Scalars['String']['input'];
  addressLine2?: InputMaybe<Scalars['String']['input']>;
  countryCode: Scalars['String']['input'];
  isCurrent: Scalars['Boolean']['input'];
  postcode: Scalars['String']['input'];
  region?: InputMaybe<Scalars['String']['input']>;
  residentFrom: Scalars['String']['input'];
  residentTo?: InputMaybe<Scalars['String']['input']>;
  townCity: Scalars['String']['input'];
};

/** Advisory text only. Nothing here can change a decision, a risk rating, a state or an account. */
export type AgentRun = {
  advisoryOnly: Scalars['Boolean']['output'];
  agentType: AgentType;
  applicationId: Scalars['ID']['output'];
  citedSource?: Maybe<Scalars['String']['output']>;
  completedAt?: Maybe<Scalars['DateTime']['output']>;
  id: Scalars['ID']['output'];
  inputReference: Scalars['String']['output'];
  outputText: Scalars['String']['output'];
  runStatus: AgentRunStatus;
  startedAt: Scalars['DateTime']['output'];
};

export type AgentRunStatus =
  | 'COMPLETED'
  | 'FAILED'
  | 'RUNNING';

export type AgentType =
  | 'CUSTOMER_HELP'
  | 'REFERRAL_SUMMARY'
  | 'SCREENING_TRIAGE';

export type Application = {
  applicantId: Scalars['ID']['output'];
  applicationReference: Scalars['String']['output'];
  id: Scalars['ID']['output'];
  /** DISCOVER, ELIGIBILITY, IDENTITY, SCREENING, DECISION or TERMS_FUNDING_OPENING. */
  lastMeaningfulStage?: Maybe<Scalars['String']['output']>;
  lastResumedAt?: Maybe<Scalars['DateTime']['output']>;
  lifecycleState: LifecycleState;
  /** The product, batched through the per-request loader. */
  product?: Maybe<Product>;
  productId: Scalars['ID']['output'];
  startedAt: Scalars['DateTime']['output'];
  submittedAt?: Maybe<Scalars['DateTime']['output']>;
  terminalAt?: Maybe<Scalars['DateTime']['output']>;
  /** Optimistic-lock version. Send it back as `applicationVersion` when saving details. */
  version: Scalars['Int']['output'];
};

export type ApplicationDetails = {
  addresses: Array<Address>;
  applicationId: Scalars['ID']['output'];
  declarations: Array<Declaration>;
  eligibility?: Maybe<EligibilityOutcome>;
  income?: Maybe<Income>;
  personalDetails?: Maybe<PersonalDetails>;
  supportNeeds: Array<VulnerabilityMarker>;
};

export type ApplicationPage = {
  items: Array<Application>;
  page: Scalars['Int']['output'];
  pageSize: Scalars['Int']['output'];
  totalCount: Scalars['Int']['output'];
};

/** Progress only. There is no screening detail here and no screening page. */
export type ApplicationStatus = {
  applicationId: Scalars['ID']['output'];
  applicationReference: Scalars['String']['output'];
  /** True while an identity or screening work item is waiting to retry or has failed. */
  checksDelayed: Scalars['Boolean']['output'];
  checksProgress: ProgressState;
  identityProgress: ProgressState;
  lastUpdatedAt: Scalars['DateTime']['output'];
  lifecycleState: LifecycleState;
  referralOpen: Scalars['Boolean']['output'];
  /** Target date of the open case, when a review is open. */
  replyBy?: Maybe<Scalars['DateTime']['output']>;
  statusLabel: Scalars['String']['output'];
};

export type AssignReferralCaseInput = {
  analystId: Scalars['ID']['input'];
  assignmentReason?: InputMaybe<Scalars['String']['input']>;
  caseId: Scalars['ID']['input'];
  caseVersion: Scalars['Int']['input'];
};

export type AssignReferralCasePayload = {
  detail: ReferralCaseDetail;
};

export type BasicAccountOffer = {
  basicProductId: Scalars['ID']['output'];
  id: Scalars['ID']['output'];
  offerStatus: OfferStatus;
  offeredAt: Scalars['DateTime']['output'];
  respondedAt?: Maybe<Scalars['DateTime']['output']>;
};

export type BiometricEnrolment = {
  applicantId: Scalars['ID']['output'];
  enrolmentStatus: EnrolmentStatus;
  id: Scalars['ID']['output'];
  recordedAt: Scalars['DateTime']['output'];
  secureStoreReference?: Maybe<Scalars['String']['output']>;
};

export type CaseStatus =
  | 'ASSIGNED'
  | 'CLOSED'
  | 'DECIDED'
  | 'OPEN'
  | 'UNDER_REVIEW';

export type ConsentChannel =
  | 'MOBILE_WEB'
  | 'WEB';

export type ConsentEvidence = {
  acceptanceOutcome: AcceptanceOutcome;
  acceptedAt?: Maybe<Scalars['DateTime']['output']>;
  disclosureVersionId: Scalars['ID']['output'];
  id: Scalars['ID']['output'];
  presentedAt: Scalars['DateTime']['output'];
};

export type ConsentRecord = {
  applicationId: Scalars['ID']['output'];
  channel?: Maybe<ConsentChannel>;
  consentedAt: Scalars['DateTime']['output'];
  evidence: Array<ConsentEvidence>;
  id: Scalars['ID']['output'];
  marketingOptIn: Scalars['Boolean']['output'];
  termsAccepted: Scalars['Boolean']['output'];
  termsVersionId: Scalars['ID']['output'];
};

export type CopMatch =
  | 'CLOSE_MATCH'
  | 'MATCH'
  | 'NOT_CHECKED'
  | 'NO_MATCH';

export type CopResult = {
  id: Scalars['ID']['output'];
  matchClassification: CopMatch;
  payeeId: Scalars['ID']['output'];
  providerReference?: Maybe<Scalars['String']['output']>;
  resultStatus: CopResultStatus;
  returnedAt: Scalars['DateTime']['output'];
};

export type CopResultStatus =
  | 'PENDING'
  | 'RECORDED'
  | 'UNAVAILABLE';

export type CurrentTerms = {
  disclosures: Array<DisclosureRef>;
  effectiveFrom: Scalars['String']['output'];
  effectiveTo?: Maybe<Scalars['String']['output']>;
  productId: Scalars['ID']['output'];
  termsArtifactReference: Scalars['String']['output'];
  termsVersionId: Scalars['ID']['output'];
  versionNumber: Scalars['String']['output'];
};

export type DecideReferralInput = {
  caseId: Scalars['ID']['input'];
  caseVersion: Scalars['Int']['input'];
  decisionEvidence?: InputMaybe<Scalars['String']['input']>;
  declineReasons?: InputMaybe<Array<DeclineReasonInput>>;
  idempotencyKey: Scalars['String']['input'];
  outcome: DecisionOutcome;
  vulnerabilityReviewId?: InputMaybe<Scalars['ID']['input']>;
};

export type DecideReferralPayload = {
  application: Application;
  case: ReferralCase;
  decision: Decision;
};

/** An applicant sees outcome, reasons and any offer. The analyst and rule evidence are null for applicants. */
export type Decision = {
  analystId?: Maybe<Scalars['ID']['output']>;
  applicationId: Scalars['ID']['output'];
  basicAccountOffer?: Maybe<BasicAccountOffer>;
  basicAccountOffered: Scalars['Boolean']['output'];
  decidedAt: Scalars['DateTime']['output'];
  decisionSource?: Maybe<DecisionSource>;
  declineReasons: Array<DeclineReason>;
  id: Scalars['ID']['output'];
  outcome: DecisionOutcome;
  referralCaseId?: Maybe<Scalars['ID']['output']>;
  vulnerabilityReviewId?: Maybe<Scalars['ID']['output']>;
};

export type DecisionOutcome =
  | 'APPROVED'
  | 'DECLINED'
  | 'REFERRED';

export type DecisionPage = {
  items: Array<Decision>;
  page: Scalars['Int']['output'];
  pageSize: Scalars['Int']['output'];
  totalCount: Scalars['Int']['output'];
};

export type DecisionSource =
  | 'ANALYST'
  | 'STATE_MACHINE';

export type Declaration = {
  declarationType: Scalars['String']['output'];
  declarationVersion: Scalars['String']['output'];
  isAffirmed: Scalars['Boolean']['output'];
};

export type DeclarationInput = {
  declarationType: Scalars['String']['input'];
  declarationVersion: Scalars['String']['input'];
  isAffirmed: Scalars['Boolean']['input'];
};

export type DeclarationRequirement = {
  declarationType: Scalars['String']['output'];
  declarationVersion: Scalars['String']['output'];
  text: Scalars['String']['output'];
};

export type DeclineReason = {
  displayOrder: Scalars['Int']['output'];
  id: Scalars['ID']['output'];
  reasonCode?: Maybe<Scalars['String']['output']>;
  reasonText: Scalars['String']['output'];
};

export type DeclineReasonInput = {
  reasonCode?: InputMaybe<Scalars['String']['input']>;
  /** Plain language, 1 to 500 characters, no angle brackets. */
  reasonText: Scalars['String']['input'];
};

export type DisclosureKind =
  | 'CONSUMER_DUTY'
  | 'PRODUCT_INFORMATION';

export type DisclosureRef = {
  artifactReference: Scalars['String']['output'];
  disclosureKind: DisclosureKind;
  disclosureVersionId: Scalars['ID']['output'];
  displayOrder: Scalars['Int']['output'];
  isRequired: Scalars['Boolean']['output'];
  title: Scalars['String']['output'];
  versionLabel: Scalars['String']['output'];
};

export type DocumentValidationStatus =
  | 'ACCEPTED'
  | 'RECEIVED'
  | 'REJECTED';

export type EligibilityAnswerInput = {
  answer: Scalars['String']['input'];
  questionCode: Scalars['String']['input'];
};

export type EligibilityOutcome = {
  assessedAt: Scalars['DateTime']['output'];
  basicAccountEligible: Scalars['Boolean']['output'];
  isEligible: Scalars['Boolean']['output'];
  outcomeReasonCode?: Maybe<Scalars['String']['output']>;
  rulesetVersionLabel: Scalars['String']['output'];
};

export type EligibilityQuestion = {
  /** BOOLEAN, TEXT or CHOICE. */
  answerType: Scalars['String']['output'];
  choices: Array<Scalars['String']['output']>;
  prompt: Scalars['String']['output'];
  questionCode: Scalars['String']['output'];
  required: Scalars['Boolean']['output'];
};

export type EligibilityRequirements = {
  declarations: Array<DeclarationRequirement>;
  productId: Scalars['ID']['output'];
  questions: Array<EligibilityQuestion>;
  rulesetVersionLabel: Scalars['String']['output'];
  sourceOfFundsCategories: Array<Scalars['String']['output']>;
  supportNeedCategories: Array<SupportNeedCategory>;
};

export type EnrolBiometricInput = {
  applicantId: Scalars['ID']['input'];
  enrolmentStatus: EnrolmentStatus;
  /** Pointer to the external secure store. A biometric template is never accepted. */
  secureStoreReference?: InputMaybe<Scalars['String']['input']>;
};

export type EnrolBiometricPayload = {
  biometric: BiometricEnrolment;
};

export type EnrolmentStatus =
  | 'ENROLLED'
  | 'NOT_ENROLLED'
  | 'REVOKED';

export type FundingSource = {
  amountMinor: Scalars['Int']['output'];
  applicationId: Scalars['ID']['output'];
  confirmedAt?: Maybe<Scalars['DateTime']['output']>;
  currencyCode: Scalars['String']['output'];
  fundingStatus: FundingStatus;
  id: Scalars['ID']['output'];
  paymentReference?: Maybe<Scalars['String']['output']>;
  suppliedAt: Scalars['DateTime']['output'];
};

export type FundingStatus =
  | 'CONFIRMED'
  | 'FAILED'
  | 'SUPPLIED';

export type GateCode =
  | 'ALL_DISCLOSURES_EVIDENCED'
  | 'COP_RECORDED_WHERE_LINKED'
  | 'CURRENT_TERMS_ACCEPTED'
  | 'IDENTITY_PASSED'
  | 'REFERRAL_RESOLVED'
  | 'SANCTIONS_PASSED';

export type GateResult = {
  gate: GateCode;
  passed: Scalars['Boolean']['output'];
  reason?: Maybe<Scalars['String']['output']>;
};

export type IdentifierStatus =
  | 'ISSUED'
  | 'REVOKED';

export type IdentifierType =
  | 'ACCOUNT_NUMBER'
  | 'SORT_CODE';

/** A fallback document: type, expiry and a reference to the protected capture. Never the content. */
export type IdentityDocument = {
  captureReference?: Maybe<Scalars['String']['output']>;
  capturedAt: Scalars['DateTime']['output'];
  documentType: IdentityDocumentType;
  expiryDate: Scalars['String']['output'];
  id: Scalars['ID']['output'];
  identityVerificationId: Scalars['ID']['output'];
  validationStatus: DocumentValidationStatus;
};

export type IdentityDocumentType =
  | 'DRIVING_LICENCE'
  | 'PASSPORT';

export type IdentityMethod =
  | 'DIGITAL'
  | 'DOCUMENT';

export type IdentityResult =
  | 'FAILED'
  | 'PASSED'
  | 'PENDING'
  | 'UNAVAILABLE';

export type IdentityStatus = {
  applicationId: Scalars['ID']['output'];
  applicationState: LifecycleState;
  biometric?: Maybe<BiometricEnrolment>;
  documents: Array<IdentityDocument>;
  /** Null until a check has been started. A missing record is never a pass. */
  verification?: Maybe<IdentityVerification>;
};

export type IdentityVerification = {
  applicationId: Scalars['ID']['output'];
  failureClassification?: Maybe<Scalars['String']['output']>;
  id: Scalars['ID']['output'];
  method: IdentityMethod;
  providerReference?: Maybe<Scalars['String']['output']>;
  verificationResult: IdentityResult;
  /** Set only when PASSED. */
  verifiedAt?: Maybe<Scalars['DateTime']['output']>;
};

export type Income = {
  annualIncomeMinor: Scalars['Float']['output'];
  currencyCode: Scalars['String']['output'];
  openBankingConsentReference?: Maybe<Scalars['String']['output']>;
  sourceOfFundsCategory: Scalars['String']['output'];
  sourceOfFundsText?: Maybe<Scalars['String']['output']>;
};

export type IncomeInput = {
  annualIncomeMinor: Scalars['Float']['input'];
  currencyCode: Scalars['String']['input'];
  openBankingConsentReference?: InputMaybe<Scalars['String']['input']>;
  sourceOfFundsCategory: Scalars['String']['input'];
  sourceOfFundsText?: InputMaybe<Scalars['String']['input']>;
};

export type LifecycleState =
  | 'ABANDONED'
  | 'ACCOUNT_OPENED'
  | 'APPROVED'
  | 'DECLINED'
  | 'DETAILS_CAPTURED'
  | 'IDENTITY_PENDING'
  | 'MANUAL_REVIEW'
  | 'SCREENING'
  | 'STARTED';

export type LoginInput = {
  loginName: Scalars['String']['input'];
  password: Scalars['String']['input'];
};

export type LoginPayload = {
  expiresAt: Scalars['DateTime']['output'];
  principal: Principal;
  /** Session bearer token. The frontend sends it as `Authorization: Bearer <token>`. */
  token: Scalars['String']['output'];
  tokenType: Scalars['String']['output'];
};

export type LogoutPayload = {
  success: Scalars['Boolean']['output'];
};

export type MatchOutcome =
  | 'CLEAR'
  | 'MATCH'
  | 'POTENTIAL_MATCH'
  | 'UNAVAILABLE';

/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type Mutation = {
  acceptTerms: AcceptTermsPayload;
  assignReferralCase: AssignReferralCasePayload;
  /** Analyst only. Writes the decision, reasons, any basic account offer and the state change together. */
  decideReferral: DecideReferralPayload;
  /** Record biometric enrolment status and the secure-store reference. */
  enrolBiometric: EnrolBiometricPayload;
  /** Exchange credentials for a session token. Unauthenticated. */
  login: LoginPayload;
  /** Revoke the current session token. */
  logout: LogoutPayload;
  /** Record a consented support need. Never a decline reason. */
  recordSupportNeed: RecordSupportNeedPayload;
  recordVulnerabilityReview: RecordVulnerabilityReviewPayload;
  requestAccountOpening: RequestAccountOpeningPayload;
  /** Resume with the resumption token. Public; issues a session. */
  resumeApplication: StartApplicationPayload;
  runAdvisoryAgent: RunAdvisoryAgentPayload;
  /** Validate and save details; moves STARTED to DETAILS_CAPTURED when complete and valid. */
  saveDetails: SaveDetailsPayload;
  /** Set or replace the passcode (6 to 12 digits). */
  setPasscode: SetPasscodePayload;
  /** Start an application, or restore the existing one for the same applicant and product. */
  startApplication: StartApplicationPayload;
  /** Queue the digital identity check. Returns the work item receipt; the outcome is read through identityStatus. */
  startIdentityCheck: StartIdentityCheckPayload;
  /** Submit a passport or driving licence by reference. Returns the stored document and the receipt. */
  submitFallbackDocument: SubmitFallbackDocumentPayload;
  submitFunding: SubmitFundingPayload;
  submitPayee: SubmitPayeePayload;
  /** Step-up before the identity stage. A wrong passcode is UNAUTHENTICATED; attempts are rate limited. */
  verifyPasscode: VerifyPasscodePayload;
};


/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type MutationAcceptTermsArgs = {
  input: AcceptTermsInput;
};


/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type MutationAssignReferralCaseArgs = {
  input: AssignReferralCaseInput;
};


/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type MutationDecideReferralArgs = {
  input: DecideReferralInput;
};


/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type MutationEnrolBiometricArgs = {
  input: EnrolBiometricInput;
};


/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type MutationLoginArgs = {
  input: LoginInput;
};


/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type MutationRecordSupportNeedArgs = {
  input: RecordSupportNeedInput;
};


/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type MutationRecordVulnerabilityReviewArgs = {
  input: RecordVulnerabilityReviewInput;
};


/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type MutationRequestAccountOpeningArgs = {
  input: RequestAccountOpeningInput;
};


/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type MutationResumeApplicationArgs = {
  input: ResumeApplicationInput;
};


/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type MutationRunAdvisoryAgentArgs = {
  input: RunAdvisoryAgentInput;
};


/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type MutationSaveDetailsArgs = {
  input: SaveDetailsInput;
};


/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type MutationSetPasscodeArgs = {
  input: SetPasscodeInput;
};


/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type MutationStartApplicationArgs = {
  input: StartApplicationInput;
};


/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type MutationStartIdentityCheckArgs = {
  input: StartIdentityCheckInput;
};


/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type MutationSubmitFallbackDocumentArgs = {
  input: SubmitFallbackDocumentInput;
};


/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type MutationSubmitFundingArgs = {
  input: SubmitFundingInput;
};


/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type MutationSubmitPayeeArgs = {
  input: SubmitPayeeInput;
};


/**
 * Mutations available to the frontend. Each domain file adds its fields with `extend type Mutation`.
 * Every mutation takes one `input` argument and makes exactly one backend write.
 */
export type MutationVerifyPasscodeArgs = {
  input: VerifyPasscodeInput;
};

export type OfferStatus =
  | 'ACCEPTED'
  | 'DECLINED'
  | 'EXPIRED'
  | 'OFFERED';

export type OpeningReadiness = {
  applicationId: Scalars['ID']['output'];
  gates: Array<GateResult>;
  lifecycleState: LifecycleState;
  openingAllowed: Scalars['Boolean']['output'];
};

/** The account value is never returned, only its masked form. */
export type Payee = {
  applicationId: Scalars['ID']['output'];
  copResult?: Maybe<CopResult>;
  id: Scalars['ID']['output'];
  linked: Scalars['Boolean']['output'];
  linkedAt?: Maybe<Scalars['DateTime']['output']>;
  maskedAccountValue: Scalars['String']['output'];
  payeeName: Scalars['String']['output'];
  payeeStatus: PayeeStatus;
  suppliedAt: Scalars['DateTime']['output'];
};

export type PayeeStatus =
  | 'CHECKED'
  | 'LINKED'
  | 'REJECTED'
  | 'SUPPLIED';

export type PersonalDetails = {
  /** YYYY-MM-DD. */
  dateOfBirth: Scalars['String']['output'];
  familyName: Scalars['String']['output'];
  givenName: Scalars['String']['output'];
  phone: Scalars['String']['output'];
  preferredName?: Maybe<Scalars['String']['output']>;
};

export type PersonalDetailsInput = {
  dateOfBirth: Scalars['String']['input'];
  familyName: Scalars['String']['input'];
  givenName: Scalars['String']['input'];
  phone: Scalars['String']['input'];
  preferredName?: InputMaybe<Scalars['String']['input']>;
};

/** Who the session belongs to. */
export type Principal = {
  /** Set for analysts. */
  analystId?: Maybe<Scalars['ID']['output']>;
  /** Set for applicants. */
  applicantId?: Maybe<Scalars['ID']['output']>;
  displayName: Scalars['String']['output'];
  loginName: Scalars['String']['output'];
  /** APPLICANT or ANALYST. */
  principalType: Scalars['String']['output'];
  roles: Array<Scalars['String']['output']>;
  userId: Scalars['ID']['output'];
};

/** A product with the rate and access terms shown before an application starts. */
export type Product = {
  accessTermsText?: Maybe<Scalars['String']['output']>;
  displayName: Scalars['String']['output'];
  effectiveFrom?: Maybe<Scalars['DateTime']['output']>;
  effectiveTo?: Maybe<Scalars['DateTime']['output']>;
  id: Scalars['ID']['output'];
  isActive: Scalars['Boolean']['output'];
  productCode: Scalars['String']['output'];
  productType: ProductType;
  /** Rate in basis points where a numeric rate applies (50 = 0.50%). */
  rateBasisPoints?: Maybe<Scalars['Int']['output']>;
  rateDescription?: Maybe<Scalars['String']['output']>;
  summaryText?: Maybe<Scalars['String']['output']>;
};

export type ProductPage = {
  items: Array<Product>;
  page: Scalars['Int']['output'];
  pageSize: Scalars['Int']['output'];
  totalCount: Scalars['Int']['output'];
};

export type ProductType =
  | 'BASIC_BANK'
  | 'CURRENT'
  | 'SAVINGS';

/** Applicant-safe progress of a backend check. It never reveals a match type or a risk rating. */
export type ProgressState =
  | 'COMPLETED'
  | 'IN_PROGRESS'
  | 'NEEDS_REVIEW'
  | 'NOT_STARTED';

/** Queries available to the frontend. Each domain file adds its fields with `extend type Query`. */
export type Query = {
  /** Null until the account has been opened. */
  account?: Maybe<Account>;
  /** One application of the signed-in applicant (or any, for an analyst). Null when it does not exist. */
  application?: Maybe<Application>;
  /** The captured details of an application; restores the form on resume. */
  applicationDetails: ApplicationDetails;
  /** Refetched by the client while the state is IDENTITY_PENDING or SCREENING. */
  applicationStatus: ApplicationStatus;
  /** The single current terms version of a product with its ordered disclosures. */
  currentTerms: CurrentTerms;
  /** One decision, batched through the per-request loader. Null when it does not exist. */
  decision?: Maybe<Decision>;
  /** Decisions on an application (the applicant's outcome view). */
  decisions: DecisionPage;
  /**
   * Eligibility questions and declarations from the rules engine. Nullable: when the engine does not answer in time
   * the field is null and the error is reported, so the rest of the page still renders.
   */
  eligibilityRequirements?: Maybe<EligibilityRequirements>;
  /** The current identity outcome, fallback documents and biometric status. */
  identityStatus: IdentityStatus;
  /** The signed-in principal. Fails with UNAUTHENTICATED when the token is missing, expired or revoked. */
  me: Principal;
  /** The signed-in applicant's applications, newest first. */
  myApplications: ApplicationPage;
  openingReadiness: OpeningReadiness;
  payees: Array<Payee>;
  /** One product, or null when it does not exist. */
  product?: Maybe<Product>;
  /** Public catalogue. Lists active products, optionally of one type. */
  products: ProductPage;
  /** One case with its detail. Null when it does not exist. */
  referralCase?: Maybe<ReferralCaseDetail>;
  /** The analyst queue, ordered by decision target date. Open cases unless a status is given. */
  referralQueue: ReferralCasePage;
};


/** Queries available to the frontend. Each domain file adds its fields with `extend type Query`. */
export type QueryAccountArgs = {
  applicationId: Scalars['ID']['input'];
};


/** Queries available to the frontend. Each domain file adds its fields with `extend type Query`. */
export type QueryApplicationArgs = {
  id: Scalars['ID']['input'];
};


/** Queries available to the frontend. Each domain file adds its fields with `extend type Query`. */
export type QueryApplicationDetailsArgs = {
  applicationId: Scalars['ID']['input'];
};


/** Queries available to the frontend. Each domain file adds its fields with `extend type Query`. */
export type QueryApplicationStatusArgs = {
  applicationId: Scalars['ID']['input'];
};


/** Queries available to the frontend. Each domain file adds its fields with `extend type Query`. */
export type QueryCurrentTermsArgs = {
  productId: Scalars['ID']['input'];
};


/** Queries available to the frontend. Each domain file adds its fields with `extend type Query`. */
export type QueryDecisionArgs = {
  id: Scalars['ID']['input'];
};


/** Queries available to the frontend. Each domain file adds its fields with `extend type Query`. */
export type QueryDecisionsArgs = {
  applicationId: Scalars['ID']['input'];
  page?: InputMaybe<Scalars['Int']['input']>;
  size?: InputMaybe<Scalars['Int']['input']>;
};


/** Queries available to the frontend. Each domain file adds its fields with `extend type Query`. */
export type QueryEligibilityRequirementsArgs = {
  productId: Scalars['ID']['input'];
};


/** Queries available to the frontend. Each domain file adds its fields with `extend type Query`. */
export type QueryIdentityStatusArgs = {
  applicationId: Scalars['ID']['input'];
};


/** Queries available to the frontend. Each domain file adds its fields with `extend type Query`. */
export type QueryMyApplicationsArgs = {
  lifecycleState?: InputMaybe<LifecycleState>;
  page?: InputMaybe<Scalars['Int']['input']>;
  size?: InputMaybe<Scalars['Int']['input']>;
};


/** Queries available to the frontend. Each domain file adds its fields with `extend type Query`. */
export type QueryOpeningReadinessArgs = {
  applicationId: Scalars['ID']['input'];
};


/** Queries available to the frontend. Each domain file adds its fields with `extend type Query`. */
export type QueryPayeesArgs = {
  applicationId: Scalars['ID']['input'];
};


/** Queries available to the frontend. Each domain file adds its fields with `extend type Query`. */
export type QueryProductArgs = {
  id: Scalars['ID']['input'];
};


/** Queries available to the frontend. Each domain file adds its fields with `extend type Query`. */
export type QueryProductsArgs = {
  page?: InputMaybe<Scalars['Int']['input']>;
  size?: InputMaybe<Scalars['Int']['input']>;
  type?: InputMaybe<ProductType>;
};


/** Queries available to the frontend. Each domain file adds its fields with `extend type Query`. */
export type QueryReferralCaseArgs = {
  id: Scalars['ID']['input'];
};


/** Queries available to the frontend. Each domain file adds its fields with `extend type Query`. */
export type QueryReferralQueueArgs = {
  assignedToMe?: InputMaybe<Scalars['Boolean']['input']>;
  page?: InputMaybe<Scalars['Int']['input']>;
  size?: InputMaybe<Scalars['Int']['input']>;
  status?: InputMaybe<CaseStatus>;
  trigger?: InputMaybe<ReferralTrigger>;
};

export type RecordSupportNeedInput = {
  applicationId: Scalars['ID']['input'];
  /** Must be true; a marker is never stored without consent. */
  consented: Scalars['Boolean']['input'];
  supportNeedCategory: SupportNeedCategory;
  supportNeedNote?: InputMaybe<Scalars['String']['input']>;
};

export type RecordSupportNeedPayload = {
  marker: VulnerabilityMarker;
};

export type RecordVulnerabilityReviewInput = {
  caseId: Scalars['ID']['input'];
  reviewNote?: InputMaybe<Scalars['String']['input']>;
  reviewOutcome: ReviewOutcome;
  vulnerabilityMarkerId: Scalars['ID']['input'];
};

export type RecordVulnerabilityReviewPayload = {
  review: VulnerabilityReview;
};

export type ReferralAssignment = {
  analystDisplayName?: Maybe<Scalars['String']['output']>;
  analystId: Scalars['ID']['output'];
  assignedAt: Scalars['DateTime']['output'];
  assignedBy: Scalars['String']['output'];
  assignmentReason?: Maybe<Scalars['String']['output']>;
  id: Scalars['ID']['output'];
  unassignedAt?: Maybe<Scalars['DateTime']['output']>;
};

/** A referral case as it appears in the analyst queue. */
export type ReferralCase = {
  /** The application, batched through the per-request loader. */
  application?: Maybe<Application>;
  applicationId: Scalars['ID']['output'];
  caseReference: Scalars['String']['output'];
  caseStatus: CaseStatus;
  consentedVulnerabilityMarker: Scalars['Boolean']['output'];
  createdAt?: Maybe<Scalars['DateTime']['output']>;
  currentAnalystId?: Maybe<Scalars['ID']['output']>;
  decisionTargetAt: Scalars['DateTime']['output'];
  id: Scalars['ID']['output'];
  trigger: ReferralTrigger;
  /** Optimistic-lock version. Send it back as `caseVersion`. */
  version: Scalars['Int']['output'];
};

/** A case with everything the analyst needs. Screening evidence is a separate call and may be null. */
export type ReferralCaseDetail = {
  application: Application;
  assignments: Array<ReferralAssignment>;
  case: ReferralCase;
  caseManagementReference?: Maybe<Scalars['String']['output']>;
  decisions: Array<Decision>;
  eligibility?: Maybe<EligibilityOutcome>;
  identity?: Maybe<IdentityVerification>;
  /** Resolved by its own backend call, so one failure nulls only this field. */
  screening?: Maybe<ScreeningEvidence>;
  supportNeeds: Array<VulnerabilityMarker>;
  vulnerabilityReviews: Array<VulnerabilityReview>;
};

export type ReferralCasePage = {
  items: Array<ReferralCase>;
  page: Scalars['Int']['output'];
  pageSize: Scalars['Int']['output'];
  totalCount: Scalars['Int']['output'];
};

export type ReferralTrigger =
  | 'FAILED_IDENTITY'
  | 'HIGH_RISK'
  | 'PEP'
  | 'VULNERABILITY_REVIEW';

export type RegistrationInput = {
  email: Scalars['String']['input'];
  familyName: Scalars['String']['input'];
  givenName: Scalars['String']['input'];
  password: Scalars['String']['input'];
};

export type RequestAccountOpeningInput = {
  applicationId: Scalars['ID']['input'];
  applicationVersion: Scalars['Int']['input'];
  idempotencyKey: Scalars['String']['input'];
};

/** Either `receipt` (202, opening queued) or `failingGates` (409 GATE_NOT_PASSED, nothing was created). */
export type RequestAccountOpeningPayload = {
  failingGates: Array<GateCode>;
  receipt?: Maybe<WorkItemReceipt>;
};

export type ResumeApplicationInput = {
  resumptionToken: Scalars['String']['input'];
};

export type ReviewOutcome =
  | 'ACCOMMODATION_REQUIRED'
  | 'ESCALATED'
  | 'NO_BARRIER_TO_DECISION';

export type RiskAssessment = {
  assessedAt: Scalars['DateTime']['output'];
  id: Scalars['ID']['output'];
  requiresEdd: Scalars['Boolean']['output'];
  riskRating: RiskRating;
  riskScore?: Maybe<Scalars['Int']['output']>;
};

export type RiskRating =
  | 'HIGH'
  | 'LOW'
  | 'MEDIUM';

export type RunAdvisoryAgentInput = {
  agentType: AgentType;
  applicationId: Scalars['ID']['input'];
  caseId?: InputMaybe<Scalars['ID']['input']>;
  question?: InputMaybe<Scalars['String']['input']>;
};

export type RunAdvisoryAgentPayload = {
  run: AgentRun;
};

export type SaveDetailsInput = {
  addresses: Array<AddressInput>;
  applicationId: Scalars['ID']['input'];
  /** The version last read; a stale value is a CONFLICT. */
  applicationVersion?: InputMaybe<Scalars['Int']['input']>;
  declarations: Array<DeclarationInput>;
  eligibilityAnswers: Array<EligibilityAnswerInput>;
  idempotencyKey: Scalars['String']['input'];
  income: IncomeInput;
  personalDetails: PersonalDetailsInput;
};

export type SaveDetailsPayload = {
  application: Application;
  eligibility: EligibilityOutcome;
};

/** Analyst-only screening evidence. Applicants never receive this type. */
export type ScreeningEvidence = {
  applicationId: Scalars['ID']['output'];
  results: Array<ScreeningResult>;
  risk?: Maybe<RiskAssessment>;
  screeningCompletedAt?: Maybe<Scalars['DateTime']['output']>;
};

export type ScreeningResult = {
  id: Scalars['ID']['output'];
  matchOutcome: MatchOutcome;
  providerReference?: Maybe<Scalars['String']['output']>;
  resultStatus: Scalars['String']['output'];
  screenedAt: Scalars['DateTime']['output'];
  screeningType: ScreeningType;
};

export type ScreeningType =
  | 'ADVERSE_MEDIA'
  | 'PEP'
  | 'SANCTIONS';

export type SetPasscodeInput = {
  /** 6 to 12 digits. */
  passcode: Scalars['String']['input'];
};

export type SetPasscodePayload = {
  success: Scalars['Boolean']['output'];
};

export type StartApplicationInput = {
  /** One per user intent; sent to the backend as the Idempotency-Key header. */
  idempotencyKey: Scalars['String']['input'];
  productId: Scalars['ID']['input'];
  /** Send for a new visitor. Omit when signed in. */
  registration?: InputMaybe<RegistrationInput>;
};

export type StartApplicationPayload = {
  application: Application;
  /** True when an existing application was restored instead of a new one created. */
  restored: Scalars['Boolean']['output'];
  resumptionToken: Scalars['String']['output'];
  resumptionTokenExpiresAt?: Maybe<Scalars['DateTime']['output']>;
  session?: Maybe<StartSession>;
};

export type StartIdentityCheckInput = {
  applicationId: Scalars['ID']['input'];
  idempotencyKey: Scalars['String']['input'];
};

export type StartIdentityCheckPayload = {
  receipt: WorkItemReceipt;
};

/** Present when registration or resumption created a new session. */
export type StartSession = {
  expiresAt: Scalars['DateTime']['output'];
  principal: Principal;
  token: Scalars['String']['output'];
  tokenType: Scalars['String']['output'];
};

export type SubmitFallbackDocumentInput = {
  applicationId: Scalars['ID']['input'];
  captureReference?: InputMaybe<Scalars['String']['input']>;
  documentType: IdentityDocumentType;
  /** YYYY-MM-DD, must be in the future. */
  expiryDate: Scalars['String']['input'];
  idempotencyKey: Scalars['String']['input'];
};

export type SubmitFallbackDocumentPayload = {
  document: IdentityDocument;
  receipt: WorkItemReceipt;
};

export type SubmitFundingInput = {
  amountMinor: Scalars['Int']['input'];
  applicationId: Scalars['ID']['input'];
  currencyCode: Scalars['String']['input'];
  idempotencyKey: Scalars['String']['input'];
  paymentReference?: InputMaybe<Scalars['String']['input']>;
};

export type SubmitFundingPayload = {
  funding: FundingSource;
};

export type SubmitPayeeInput = {
  /** 6 to 34 characters. Sent once, never stored in the clear and never returned. */
  accountValue: Scalars['String']['input'];
  applicationId: Scalars['ID']['input'];
  idempotencyKey: Scalars['String']['input'];
  payeeName: Scalars['String']['input'];
};

export type SubmitPayeePayload = {
  /** True only when a RECORDED Confirmation of Payee MATCH created the link. */
  linked: Scalars['Boolean']['output'];
  payee: Payee;
};

export type SupportNeedCategory =
  | 'EXTRA_DECISION_TIME'
  | 'LARGE_PRINT'
  | 'NAMED_CONTACT'
  | 'OTHER';

export type VerifyPasscodeInput = {
  passcode: Scalars['String']['input'];
};

export type VerifyPasscodePayload = {
  success: Scalars['Boolean']['output'];
};

export type VulnerabilityMarker = {
  applicantId: Scalars['ID']['output'];
  applicationId: Scalars['ID']['output'];
  consented: Scalars['Boolean']['output'];
  consentedAt: Scalars['DateTime']['output'];
  id: Scalars['ID']['output'];
  revokedAt?: Maybe<Scalars['DateTime']['output']>;
  supportNeedCategory: SupportNeedCategory;
  supportNeedNote?: Maybe<Scalars['String']['output']>;
};

export type VulnerabilityReview = {
  analystId: Scalars['ID']['output'];
  applicationId: Scalars['ID']['output'];
  id: Scalars['ID']['output'];
  referralCaseId?: Maybe<Scalars['ID']['output']>;
  reviewNote?: Maybe<Scalars['String']['output']>;
  reviewOutcome: ReviewOutcome;
  reviewedAt: Scalars['DateTime']['output'];
  vulnerabilityMarkerId: Scalars['ID']['output'];
};

/** Receipt for work queued by the backend in the same transaction as the state change. */
export type WorkItemReceipt = {
  acceptedAt: Scalars['DateTime']['output'];
  applicationId: Scalars['ID']['output'];
  applicationState: LifecycleState;
  correlationId: Scalars['String']['output'];
  workItemId: Scalars['ID']['output'];
  workStatus: WorkStatus;
  workType: WorkType;
};

export type WorkStatus =
  | 'CLAIMED'
  | 'COMPLETED'
  | 'FAILED'
  | 'PENDING'
  | 'RETRY_WAIT';

export type WorkType =
  | 'ACCOUNT_OPEN'
  | 'CASE_SYNC'
  | 'EVENT_PUBLISH'
  | 'IDENTITY_CHECK'
  | 'SCREENING_RUN';

export type WithIndex<TObject> = TObject & Record<string, any>;
export type ResolversObject<TObject> = WithIndex<TObject>;

export type ResolverTypeWrapper<T> = Promise<T> | T;


export type ResolverWithResolve<TResult, TParent, TContext, TArgs> = {
  resolve: ResolverFn<TResult, TParent, TContext, TArgs>;
};
export type Resolver<TResult, TParent = {}, TContext = {}, TArgs = {}> = ResolverFn<TResult, TParent, TContext, TArgs> | ResolverWithResolve<TResult, TParent, TContext, TArgs>;

export type ResolverFn<TResult, TParent, TContext, TArgs> = (
  parent: TParent,
  args: TArgs,
  context: TContext,
  info: GraphQLResolveInfo
) => Promise<TResult> | TResult;

export type SubscriptionSubscribeFn<TResult, TParent, TContext, TArgs> = (
  parent: TParent,
  args: TArgs,
  context: TContext,
  info: GraphQLResolveInfo
) => AsyncIterable<TResult> | Promise<AsyncIterable<TResult>>;

export type SubscriptionResolveFn<TResult, TParent, TContext, TArgs> = (
  parent: TParent,
  args: TArgs,
  context: TContext,
  info: GraphQLResolveInfo
) => TResult | Promise<TResult>;

export interface SubscriptionSubscriberObject<TResult, TKey extends string, TParent, TContext, TArgs> {
  subscribe: SubscriptionSubscribeFn<{ [key in TKey]: TResult }, TParent, TContext, TArgs>;
  resolve?: SubscriptionResolveFn<TResult, { [key in TKey]: TResult }, TContext, TArgs>;
}

export interface SubscriptionResolverObject<TResult, TParent, TContext, TArgs> {
  subscribe: SubscriptionSubscribeFn<any, TParent, TContext, TArgs>;
  resolve: SubscriptionResolveFn<TResult, any, TContext, TArgs>;
}

export type SubscriptionObject<TResult, TKey extends string, TParent, TContext, TArgs> =
  | SubscriptionSubscriberObject<TResult, TKey, TParent, TContext, TArgs>
  | SubscriptionResolverObject<TResult, TParent, TContext, TArgs>;

export type SubscriptionResolver<TResult, TKey extends string, TParent = {}, TContext = {}, TArgs = {}> =
  | ((...args: any[]) => SubscriptionObject<TResult, TKey, TParent, TContext, TArgs>)
  | SubscriptionObject<TResult, TKey, TParent, TContext, TArgs>;

export type TypeResolveFn<TTypes, TParent = {}, TContext = {}> = (
  parent: TParent,
  context: TContext,
  info: GraphQLResolveInfo
) => Maybe<TTypes> | Promise<Maybe<TTypes>>;

export type IsTypeOfResolverFn<T = {}, TContext = {}> = (obj: T, context: TContext, info: GraphQLResolveInfo) => boolean | Promise<boolean>;

export type NextResolverFn<T> = () => Promise<T>;

export type DirectiveResolverFn<TResult = {}, TParent = {}, TContext = {}, TArgs = {}> = (
  next: NextResolverFn<TResult>,
  parent: TParent,
  args: TArgs,
  context: TContext,
  info: GraphQLResolveInfo
) => TResult | Promise<TResult>;



/** Mapping between all available schema types and the resolvers types */
export type ResolversTypes = ResolversObject<{
  AcceptTermsInput: AcceptTermsInput;
  AcceptTermsPayload: ResolverTypeWrapper<AcceptTermsPayload>;
  AcceptanceOutcome: AcceptanceOutcome;
  Account: ResolverTypeWrapper<Account>;
  AccountIdentifier: ResolverTypeWrapper<AccountIdentifier>;
  Address: ResolverTypeWrapper<Address>;
  AddressInput: AddressInput;
  AgentRun: ResolverTypeWrapper<AgentRun>;
  AgentRunStatus: AgentRunStatus;
  AgentType: AgentType;
  Application: ResolverTypeWrapper<Application>;
  ApplicationDetails: ResolverTypeWrapper<ApplicationDetails>;
  ApplicationPage: ResolverTypeWrapper<ApplicationPage>;
  ApplicationStatus: ResolverTypeWrapper<ApplicationStatus>;
  AssignReferralCaseInput: AssignReferralCaseInput;
  AssignReferralCasePayload: ResolverTypeWrapper<AssignReferralCasePayload>;
  BasicAccountOffer: ResolverTypeWrapper<BasicAccountOffer>;
  BiometricEnrolment: ResolverTypeWrapper<BiometricEnrolment>;
  Boolean: ResolverTypeWrapper<Scalars['Boolean']['output']>;
  CaseStatus: CaseStatus;
  ConsentChannel: ConsentChannel;
  ConsentEvidence: ResolverTypeWrapper<ConsentEvidence>;
  ConsentRecord: ResolverTypeWrapper<ConsentRecord>;
  CopMatch: CopMatch;
  CopResult: ResolverTypeWrapper<CopResult>;
  CopResultStatus: CopResultStatus;
  CurrentTerms: ResolverTypeWrapper<CurrentTerms>;
  DateTime: ResolverTypeWrapper<Scalars['DateTime']['output']>;
  DecideReferralInput: DecideReferralInput;
  DecideReferralPayload: ResolverTypeWrapper<DecideReferralPayload>;
  Decision: ResolverTypeWrapper<Decision>;
  DecisionOutcome: DecisionOutcome;
  DecisionPage: ResolverTypeWrapper<DecisionPage>;
  DecisionSource: DecisionSource;
  Declaration: ResolverTypeWrapper<Declaration>;
  DeclarationInput: DeclarationInput;
  DeclarationRequirement: ResolverTypeWrapper<DeclarationRequirement>;
  DeclineReason: ResolverTypeWrapper<DeclineReason>;
  DeclineReasonInput: DeclineReasonInput;
  DisclosureKind: DisclosureKind;
  DisclosureRef: ResolverTypeWrapper<DisclosureRef>;
  DocumentValidationStatus: DocumentValidationStatus;
  EligibilityAnswerInput: EligibilityAnswerInput;
  EligibilityOutcome: ResolverTypeWrapper<EligibilityOutcome>;
  EligibilityQuestion: ResolverTypeWrapper<EligibilityQuestion>;
  EligibilityRequirements: ResolverTypeWrapper<EligibilityRequirements>;
  EnrolBiometricInput: EnrolBiometricInput;
  EnrolBiometricPayload: ResolverTypeWrapper<EnrolBiometricPayload>;
  EnrolmentStatus: EnrolmentStatus;
  Float: ResolverTypeWrapper<Scalars['Float']['output']>;
  FundingSource: ResolverTypeWrapper<FundingSource>;
  FundingStatus: FundingStatus;
  GateCode: GateCode;
  GateResult: ResolverTypeWrapper<GateResult>;
  ID: ResolverTypeWrapper<Scalars['ID']['output']>;
  IdentifierStatus: IdentifierStatus;
  IdentifierType: IdentifierType;
  IdentityDocument: ResolverTypeWrapper<IdentityDocument>;
  IdentityDocumentType: IdentityDocumentType;
  IdentityMethod: IdentityMethod;
  IdentityResult: IdentityResult;
  IdentityStatus: ResolverTypeWrapper<IdentityStatus>;
  IdentityVerification: ResolverTypeWrapper<IdentityVerification>;
  Income: ResolverTypeWrapper<Income>;
  IncomeInput: IncomeInput;
  Int: ResolverTypeWrapper<Scalars['Int']['output']>;
  LifecycleState: LifecycleState;
  LoginInput: LoginInput;
  LoginPayload: ResolverTypeWrapper<LoginPayload>;
  LogoutPayload: ResolverTypeWrapper<LogoutPayload>;
  MatchOutcome: MatchOutcome;
  Mutation: ResolverTypeWrapper<{}>;
  OfferStatus: OfferStatus;
  OpeningReadiness: ResolverTypeWrapper<OpeningReadiness>;
  Payee: ResolverTypeWrapper<Payee>;
  PayeeStatus: PayeeStatus;
  PersonalDetails: ResolverTypeWrapper<PersonalDetails>;
  PersonalDetailsInput: PersonalDetailsInput;
  Principal: ResolverTypeWrapper<Principal>;
  Product: ResolverTypeWrapper<Product>;
  ProductPage: ResolverTypeWrapper<ProductPage>;
  ProductType: ProductType;
  ProgressState: ProgressState;
  Query: ResolverTypeWrapper<{}>;
  RecordSupportNeedInput: RecordSupportNeedInput;
  RecordSupportNeedPayload: ResolverTypeWrapper<RecordSupportNeedPayload>;
  RecordVulnerabilityReviewInput: RecordVulnerabilityReviewInput;
  RecordVulnerabilityReviewPayload: ResolverTypeWrapper<RecordVulnerabilityReviewPayload>;
  ReferralAssignment: ResolverTypeWrapper<ReferralAssignment>;
  ReferralCase: ResolverTypeWrapper<ReferralCase>;
  ReferralCaseDetail: ResolverTypeWrapper<ReferralCaseDetail>;
  ReferralCasePage: ResolverTypeWrapper<ReferralCasePage>;
  ReferralTrigger: ReferralTrigger;
  RegistrationInput: RegistrationInput;
  RequestAccountOpeningInput: RequestAccountOpeningInput;
  RequestAccountOpeningPayload: ResolverTypeWrapper<RequestAccountOpeningPayload>;
  ResumeApplicationInput: ResumeApplicationInput;
  ReviewOutcome: ReviewOutcome;
  RiskAssessment: ResolverTypeWrapper<RiskAssessment>;
  RiskRating: RiskRating;
  RunAdvisoryAgentInput: RunAdvisoryAgentInput;
  RunAdvisoryAgentPayload: ResolverTypeWrapper<RunAdvisoryAgentPayload>;
  SaveDetailsInput: SaveDetailsInput;
  SaveDetailsPayload: ResolverTypeWrapper<SaveDetailsPayload>;
  ScreeningEvidence: ResolverTypeWrapper<ScreeningEvidence>;
  ScreeningResult: ResolverTypeWrapper<ScreeningResult>;
  ScreeningType: ScreeningType;
  SetPasscodeInput: SetPasscodeInput;
  SetPasscodePayload: ResolverTypeWrapper<SetPasscodePayload>;
  StartApplicationInput: StartApplicationInput;
  StartApplicationPayload: ResolverTypeWrapper<StartApplicationPayload>;
  StartIdentityCheckInput: StartIdentityCheckInput;
  StartIdentityCheckPayload: ResolverTypeWrapper<StartIdentityCheckPayload>;
  StartSession: ResolverTypeWrapper<StartSession>;
  String: ResolverTypeWrapper<Scalars['String']['output']>;
  SubmitFallbackDocumentInput: SubmitFallbackDocumentInput;
  SubmitFallbackDocumentPayload: ResolverTypeWrapper<SubmitFallbackDocumentPayload>;
  SubmitFundingInput: SubmitFundingInput;
  SubmitFundingPayload: ResolverTypeWrapper<SubmitFundingPayload>;
  SubmitPayeeInput: SubmitPayeeInput;
  SubmitPayeePayload: ResolverTypeWrapper<SubmitPayeePayload>;
  SupportNeedCategory: SupportNeedCategory;
  VerifyPasscodeInput: VerifyPasscodeInput;
  VerifyPasscodePayload: ResolverTypeWrapper<VerifyPasscodePayload>;
  VulnerabilityMarker: ResolverTypeWrapper<VulnerabilityMarker>;
  VulnerabilityReview: ResolverTypeWrapper<VulnerabilityReview>;
  WorkItemReceipt: ResolverTypeWrapper<WorkItemReceipt>;
  WorkStatus: WorkStatus;
  WorkType: WorkType;
}>;

/** Mapping between all available schema types and the resolvers parents */
export type ResolversParentTypes = ResolversObject<{
  AcceptTermsInput: AcceptTermsInput;
  AcceptTermsPayload: AcceptTermsPayload;
  Account: Account;
  AccountIdentifier: AccountIdentifier;
  Address: Address;
  AddressInput: AddressInput;
  AgentRun: AgentRun;
  Application: Application;
  ApplicationDetails: ApplicationDetails;
  ApplicationPage: ApplicationPage;
  ApplicationStatus: ApplicationStatus;
  AssignReferralCaseInput: AssignReferralCaseInput;
  AssignReferralCasePayload: AssignReferralCasePayload;
  BasicAccountOffer: BasicAccountOffer;
  BiometricEnrolment: BiometricEnrolment;
  Boolean: Scalars['Boolean']['output'];
  ConsentEvidence: ConsentEvidence;
  ConsentRecord: ConsentRecord;
  CopResult: CopResult;
  CurrentTerms: CurrentTerms;
  DateTime: Scalars['DateTime']['output'];
  DecideReferralInput: DecideReferralInput;
  DecideReferralPayload: DecideReferralPayload;
  Decision: Decision;
  DecisionPage: DecisionPage;
  Declaration: Declaration;
  DeclarationInput: DeclarationInput;
  DeclarationRequirement: DeclarationRequirement;
  DeclineReason: DeclineReason;
  DeclineReasonInput: DeclineReasonInput;
  DisclosureRef: DisclosureRef;
  EligibilityAnswerInput: EligibilityAnswerInput;
  EligibilityOutcome: EligibilityOutcome;
  EligibilityQuestion: EligibilityQuestion;
  EligibilityRequirements: EligibilityRequirements;
  EnrolBiometricInput: EnrolBiometricInput;
  EnrolBiometricPayload: EnrolBiometricPayload;
  Float: Scalars['Float']['output'];
  FundingSource: FundingSource;
  GateResult: GateResult;
  ID: Scalars['ID']['output'];
  IdentityDocument: IdentityDocument;
  IdentityStatus: IdentityStatus;
  IdentityVerification: IdentityVerification;
  Income: Income;
  IncomeInput: IncomeInput;
  Int: Scalars['Int']['output'];
  LoginInput: LoginInput;
  LoginPayload: LoginPayload;
  LogoutPayload: LogoutPayload;
  Mutation: {};
  OpeningReadiness: OpeningReadiness;
  Payee: Payee;
  PersonalDetails: PersonalDetails;
  PersonalDetailsInput: PersonalDetailsInput;
  Principal: Principal;
  Product: Product;
  ProductPage: ProductPage;
  Query: {};
  RecordSupportNeedInput: RecordSupportNeedInput;
  RecordSupportNeedPayload: RecordSupportNeedPayload;
  RecordVulnerabilityReviewInput: RecordVulnerabilityReviewInput;
  RecordVulnerabilityReviewPayload: RecordVulnerabilityReviewPayload;
  ReferralAssignment: ReferralAssignment;
  ReferralCase: ReferralCase;
  ReferralCaseDetail: ReferralCaseDetail;
  ReferralCasePage: ReferralCasePage;
  RegistrationInput: RegistrationInput;
  RequestAccountOpeningInput: RequestAccountOpeningInput;
  RequestAccountOpeningPayload: RequestAccountOpeningPayload;
  ResumeApplicationInput: ResumeApplicationInput;
  RiskAssessment: RiskAssessment;
  RunAdvisoryAgentInput: RunAdvisoryAgentInput;
  RunAdvisoryAgentPayload: RunAdvisoryAgentPayload;
  SaveDetailsInput: SaveDetailsInput;
  SaveDetailsPayload: SaveDetailsPayload;
  ScreeningEvidence: ScreeningEvidence;
  ScreeningResult: ScreeningResult;
  SetPasscodeInput: SetPasscodeInput;
  SetPasscodePayload: SetPasscodePayload;
  StartApplicationInput: StartApplicationInput;
  StartApplicationPayload: StartApplicationPayload;
  StartIdentityCheckInput: StartIdentityCheckInput;
  StartIdentityCheckPayload: StartIdentityCheckPayload;
  StartSession: StartSession;
  String: Scalars['String']['output'];
  SubmitFallbackDocumentInput: SubmitFallbackDocumentInput;
  SubmitFallbackDocumentPayload: SubmitFallbackDocumentPayload;
  SubmitFundingInput: SubmitFundingInput;
  SubmitFundingPayload: SubmitFundingPayload;
  SubmitPayeeInput: SubmitPayeeInput;
  SubmitPayeePayload: SubmitPayeePayload;
  VerifyPasscodeInput: VerifyPasscodeInput;
  VerifyPasscodePayload: VerifyPasscodePayload;
  VulnerabilityMarker: VulnerabilityMarker;
  VulnerabilityReview: VulnerabilityReview;
  WorkItemReceipt: WorkItemReceipt;
}>;

export type AcceptTermsPayloadResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['AcceptTermsPayload'] = ResolversParentTypes['AcceptTermsPayload']> = ResolversObject<{
  consent?: Resolver<ResolversTypes['ConsentRecord'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type AccountResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['Account'] = ResolversParentTypes['Account']> = ResolversObject<{
  accountStatus?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  applicationId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  identifiers?: Resolver<Array<ResolversTypes['AccountIdentifier']>, ParentType, ContextType>;
  openedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  productId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type AccountIdentifierResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['AccountIdentifier'] = ResolversParentTypes['AccountIdentifier']> = ResolversObject<{
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  identifierStatus?: Resolver<ResolversTypes['IdentifierStatus'], ParentType, ContextType>;
  identifierType?: Resolver<ResolversTypes['IdentifierType'], ParentType, ContextType>;
  issuedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  maskedValue?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type AddressResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['Address'] = ResolversParentTypes['Address']> = ResolversObject<{
  addressLine1?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  addressLine2?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  countryCode?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  isCurrent?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  postcode?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  region?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  residentFrom?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  residentTo?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  townCity?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type AgentRunResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['AgentRun'] = ResolversParentTypes['AgentRun']> = ResolversObject<{
  advisoryOnly?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  agentType?: Resolver<ResolversTypes['AgentType'], ParentType, ContextType>;
  applicationId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  citedSource?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  completedAt?: Resolver<Maybe<ResolversTypes['DateTime']>, ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  inputReference?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  outputText?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  runStatus?: Resolver<ResolversTypes['AgentRunStatus'], ParentType, ContextType>;
  startedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type ApplicationResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['Application'] = ResolversParentTypes['Application']> = ResolversObject<{
  applicantId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  applicationReference?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  lastMeaningfulStage?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  lastResumedAt?: Resolver<Maybe<ResolversTypes['DateTime']>, ParentType, ContextType>;
  lifecycleState?: Resolver<ResolversTypes['LifecycleState'], ParentType, ContextType>;
  product?: Resolver<Maybe<ResolversTypes['Product']>, ParentType, ContextType>;
  productId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  startedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  submittedAt?: Resolver<Maybe<ResolversTypes['DateTime']>, ParentType, ContextType>;
  terminalAt?: Resolver<Maybe<ResolversTypes['DateTime']>, ParentType, ContextType>;
  version?: Resolver<ResolversTypes['Int'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type ApplicationDetailsResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['ApplicationDetails'] = ResolversParentTypes['ApplicationDetails']> = ResolversObject<{
  addresses?: Resolver<Array<ResolversTypes['Address']>, ParentType, ContextType>;
  applicationId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  declarations?: Resolver<Array<ResolversTypes['Declaration']>, ParentType, ContextType>;
  eligibility?: Resolver<Maybe<ResolversTypes['EligibilityOutcome']>, ParentType, ContextType>;
  income?: Resolver<Maybe<ResolversTypes['Income']>, ParentType, ContextType>;
  personalDetails?: Resolver<Maybe<ResolversTypes['PersonalDetails']>, ParentType, ContextType>;
  supportNeeds?: Resolver<Array<ResolversTypes['VulnerabilityMarker']>, ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type ApplicationPageResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['ApplicationPage'] = ResolversParentTypes['ApplicationPage']> = ResolversObject<{
  items?: Resolver<Array<ResolversTypes['Application']>, ParentType, ContextType>;
  page?: Resolver<ResolversTypes['Int'], ParentType, ContextType>;
  pageSize?: Resolver<ResolversTypes['Int'], ParentType, ContextType>;
  totalCount?: Resolver<ResolversTypes['Int'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type ApplicationStatusResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['ApplicationStatus'] = ResolversParentTypes['ApplicationStatus']> = ResolversObject<{
  applicationId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  applicationReference?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  checksDelayed?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  checksProgress?: Resolver<ResolversTypes['ProgressState'], ParentType, ContextType>;
  identityProgress?: Resolver<ResolversTypes['ProgressState'], ParentType, ContextType>;
  lastUpdatedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  lifecycleState?: Resolver<ResolversTypes['LifecycleState'], ParentType, ContextType>;
  referralOpen?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  replyBy?: Resolver<Maybe<ResolversTypes['DateTime']>, ParentType, ContextType>;
  statusLabel?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type AssignReferralCasePayloadResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['AssignReferralCasePayload'] = ResolversParentTypes['AssignReferralCasePayload']> = ResolversObject<{
  detail?: Resolver<ResolversTypes['ReferralCaseDetail'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type BasicAccountOfferResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['BasicAccountOffer'] = ResolversParentTypes['BasicAccountOffer']> = ResolversObject<{
  basicProductId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  offerStatus?: Resolver<ResolversTypes['OfferStatus'], ParentType, ContextType>;
  offeredAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  respondedAt?: Resolver<Maybe<ResolversTypes['DateTime']>, ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type BiometricEnrolmentResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['BiometricEnrolment'] = ResolversParentTypes['BiometricEnrolment']> = ResolversObject<{
  applicantId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  enrolmentStatus?: Resolver<ResolversTypes['EnrolmentStatus'], ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  recordedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  secureStoreReference?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type ConsentEvidenceResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['ConsentEvidence'] = ResolversParentTypes['ConsentEvidence']> = ResolversObject<{
  acceptanceOutcome?: Resolver<ResolversTypes['AcceptanceOutcome'], ParentType, ContextType>;
  acceptedAt?: Resolver<Maybe<ResolversTypes['DateTime']>, ParentType, ContextType>;
  disclosureVersionId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  presentedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type ConsentRecordResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['ConsentRecord'] = ResolversParentTypes['ConsentRecord']> = ResolversObject<{
  applicationId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  channel?: Resolver<Maybe<ResolversTypes['ConsentChannel']>, ParentType, ContextType>;
  consentedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  evidence?: Resolver<Array<ResolversTypes['ConsentEvidence']>, ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  marketingOptIn?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  termsAccepted?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  termsVersionId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type CopResultResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['CopResult'] = ResolversParentTypes['CopResult']> = ResolversObject<{
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  matchClassification?: Resolver<ResolversTypes['CopMatch'], ParentType, ContextType>;
  payeeId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  providerReference?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  resultStatus?: Resolver<ResolversTypes['CopResultStatus'], ParentType, ContextType>;
  returnedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type CurrentTermsResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['CurrentTerms'] = ResolversParentTypes['CurrentTerms']> = ResolversObject<{
  disclosures?: Resolver<Array<ResolversTypes['DisclosureRef']>, ParentType, ContextType>;
  effectiveFrom?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  effectiveTo?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  productId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  termsArtifactReference?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  termsVersionId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  versionNumber?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export interface DateTimeScalarConfig extends GraphQLScalarTypeConfig<ResolversTypes['DateTime'], any> {
  name: 'DateTime';
}

export type DecideReferralPayloadResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['DecideReferralPayload'] = ResolversParentTypes['DecideReferralPayload']> = ResolversObject<{
  application?: Resolver<ResolversTypes['Application'], ParentType, ContextType>;
  case?: Resolver<ResolversTypes['ReferralCase'], ParentType, ContextType>;
  decision?: Resolver<ResolversTypes['Decision'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type DecisionResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['Decision'] = ResolversParentTypes['Decision']> = ResolversObject<{
  analystId?: Resolver<Maybe<ResolversTypes['ID']>, ParentType, ContextType>;
  applicationId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  basicAccountOffer?: Resolver<Maybe<ResolversTypes['BasicAccountOffer']>, ParentType, ContextType>;
  basicAccountOffered?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  decidedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  decisionSource?: Resolver<Maybe<ResolversTypes['DecisionSource']>, ParentType, ContextType>;
  declineReasons?: Resolver<Array<ResolversTypes['DeclineReason']>, ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  outcome?: Resolver<ResolversTypes['DecisionOutcome'], ParentType, ContextType>;
  referralCaseId?: Resolver<Maybe<ResolversTypes['ID']>, ParentType, ContextType>;
  vulnerabilityReviewId?: Resolver<Maybe<ResolversTypes['ID']>, ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type DecisionPageResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['DecisionPage'] = ResolversParentTypes['DecisionPage']> = ResolversObject<{
  items?: Resolver<Array<ResolversTypes['Decision']>, ParentType, ContextType>;
  page?: Resolver<ResolversTypes['Int'], ParentType, ContextType>;
  pageSize?: Resolver<ResolversTypes['Int'], ParentType, ContextType>;
  totalCount?: Resolver<ResolversTypes['Int'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type DeclarationResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['Declaration'] = ResolversParentTypes['Declaration']> = ResolversObject<{
  declarationType?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  declarationVersion?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  isAffirmed?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type DeclarationRequirementResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['DeclarationRequirement'] = ResolversParentTypes['DeclarationRequirement']> = ResolversObject<{
  declarationType?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  declarationVersion?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  text?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type DeclineReasonResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['DeclineReason'] = ResolversParentTypes['DeclineReason']> = ResolversObject<{
  displayOrder?: Resolver<ResolversTypes['Int'], ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  reasonCode?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  reasonText?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type DisclosureRefResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['DisclosureRef'] = ResolversParentTypes['DisclosureRef']> = ResolversObject<{
  artifactReference?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  disclosureKind?: Resolver<ResolversTypes['DisclosureKind'], ParentType, ContextType>;
  disclosureVersionId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  displayOrder?: Resolver<ResolversTypes['Int'], ParentType, ContextType>;
  isRequired?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  title?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  versionLabel?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type EligibilityOutcomeResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['EligibilityOutcome'] = ResolversParentTypes['EligibilityOutcome']> = ResolversObject<{
  assessedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  basicAccountEligible?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  isEligible?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  outcomeReasonCode?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  rulesetVersionLabel?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type EligibilityQuestionResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['EligibilityQuestion'] = ResolversParentTypes['EligibilityQuestion']> = ResolversObject<{
  answerType?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  choices?: Resolver<Array<ResolversTypes['String']>, ParentType, ContextType>;
  prompt?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  questionCode?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  required?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type EligibilityRequirementsResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['EligibilityRequirements'] = ResolversParentTypes['EligibilityRequirements']> = ResolversObject<{
  declarations?: Resolver<Array<ResolversTypes['DeclarationRequirement']>, ParentType, ContextType>;
  productId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  questions?: Resolver<Array<ResolversTypes['EligibilityQuestion']>, ParentType, ContextType>;
  rulesetVersionLabel?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  sourceOfFundsCategories?: Resolver<Array<ResolversTypes['String']>, ParentType, ContextType>;
  supportNeedCategories?: Resolver<Array<ResolversTypes['SupportNeedCategory']>, ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type EnrolBiometricPayloadResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['EnrolBiometricPayload'] = ResolversParentTypes['EnrolBiometricPayload']> = ResolversObject<{
  biometric?: Resolver<ResolversTypes['BiometricEnrolment'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type FundingSourceResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['FundingSource'] = ResolversParentTypes['FundingSource']> = ResolversObject<{
  amountMinor?: Resolver<ResolversTypes['Int'], ParentType, ContextType>;
  applicationId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  confirmedAt?: Resolver<Maybe<ResolversTypes['DateTime']>, ParentType, ContextType>;
  currencyCode?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  fundingStatus?: Resolver<ResolversTypes['FundingStatus'], ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  paymentReference?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  suppliedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type GateResultResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['GateResult'] = ResolversParentTypes['GateResult']> = ResolversObject<{
  gate?: Resolver<ResolversTypes['GateCode'], ParentType, ContextType>;
  passed?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  reason?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type IdentityDocumentResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['IdentityDocument'] = ResolversParentTypes['IdentityDocument']> = ResolversObject<{
  captureReference?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  capturedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  documentType?: Resolver<ResolversTypes['IdentityDocumentType'], ParentType, ContextType>;
  expiryDate?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  identityVerificationId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  validationStatus?: Resolver<ResolversTypes['DocumentValidationStatus'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type IdentityStatusResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['IdentityStatus'] = ResolversParentTypes['IdentityStatus']> = ResolversObject<{
  applicationId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  applicationState?: Resolver<ResolversTypes['LifecycleState'], ParentType, ContextType>;
  biometric?: Resolver<Maybe<ResolversTypes['BiometricEnrolment']>, ParentType, ContextType>;
  documents?: Resolver<Array<ResolversTypes['IdentityDocument']>, ParentType, ContextType>;
  verification?: Resolver<Maybe<ResolversTypes['IdentityVerification']>, ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type IdentityVerificationResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['IdentityVerification'] = ResolversParentTypes['IdentityVerification']> = ResolversObject<{
  applicationId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  failureClassification?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  method?: Resolver<ResolversTypes['IdentityMethod'], ParentType, ContextType>;
  providerReference?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  verificationResult?: Resolver<ResolversTypes['IdentityResult'], ParentType, ContextType>;
  verifiedAt?: Resolver<Maybe<ResolversTypes['DateTime']>, ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type IncomeResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['Income'] = ResolversParentTypes['Income']> = ResolversObject<{
  annualIncomeMinor?: Resolver<ResolversTypes['Float'], ParentType, ContextType>;
  currencyCode?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  openBankingConsentReference?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  sourceOfFundsCategory?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  sourceOfFundsText?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type LoginPayloadResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['LoginPayload'] = ResolversParentTypes['LoginPayload']> = ResolversObject<{
  expiresAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  principal?: Resolver<ResolversTypes['Principal'], ParentType, ContextType>;
  token?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  tokenType?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type LogoutPayloadResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['LogoutPayload'] = ResolversParentTypes['LogoutPayload']> = ResolversObject<{
  success?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type MutationResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['Mutation'] = ResolversParentTypes['Mutation']> = ResolversObject<{
  acceptTerms?: Resolver<ResolversTypes['AcceptTermsPayload'], ParentType, ContextType, RequireFields<MutationAcceptTermsArgs, 'input'>>;
  assignReferralCase?: Resolver<ResolversTypes['AssignReferralCasePayload'], ParentType, ContextType, RequireFields<MutationAssignReferralCaseArgs, 'input'>>;
  decideReferral?: Resolver<ResolversTypes['DecideReferralPayload'], ParentType, ContextType, RequireFields<MutationDecideReferralArgs, 'input'>>;
  enrolBiometric?: Resolver<ResolversTypes['EnrolBiometricPayload'], ParentType, ContextType, RequireFields<MutationEnrolBiometricArgs, 'input'>>;
  login?: Resolver<ResolversTypes['LoginPayload'], ParentType, ContextType, RequireFields<MutationLoginArgs, 'input'>>;
  logout?: Resolver<ResolversTypes['LogoutPayload'], ParentType, ContextType>;
  recordSupportNeed?: Resolver<ResolversTypes['RecordSupportNeedPayload'], ParentType, ContextType, RequireFields<MutationRecordSupportNeedArgs, 'input'>>;
  recordVulnerabilityReview?: Resolver<ResolversTypes['RecordVulnerabilityReviewPayload'], ParentType, ContextType, RequireFields<MutationRecordVulnerabilityReviewArgs, 'input'>>;
  requestAccountOpening?: Resolver<ResolversTypes['RequestAccountOpeningPayload'], ParentType, ContextType, RequireFields<MutationRequestAccountOpeningArgs, 'input'>>;
  resumeApplication?: Resolver<ResolversTypes['StartApplicationPayload'], ParentType, ContextType, RequireFields<MutationResumeApplicationArgs, 'input'>>;
  runAdvisoryAgent?: Resolver<ResolversTypes['RunAdvisoryAgentPayload'], ParentType, ContextType, RequireFields<MutationRunAdvisoryAgentArgs, 'input'>>;
  saveDetails?: Resolver<ResolversTypes['SaveDetailsPayload'], ParentType, ContextType, RequireFields<MutationSaveDetailsArgs, 'input'>>;
  setPasscode?: Resolver<ResolversTypes['SetPasscodePayload'], ParentType, ContextType, RequireFields<MutationSetPasscodeArgs, 'input'>>;
  startApplication?: Resolver<ResolversTypes['StartApplicationPayload'], ParentType, ContextType, RequireFields<MutationStartApplicationArgs, 'input'>>;
  startIdentityCheck?: Resolver<ResolversTypes['StartIdentityCheckPayload'], ParentType, ContextType, RequireFields<MutationStartIdentityCheckArgs, 'input'>>;
  submitFallbackDocument?: Resolver<ResolversTypes['SubmitFallbackDocumentPayload'], ParentType, ContextType, RequireFields<MutationSubmitFallbackDocumentArgs, 'input'>>;
  submitFunding?: Resolver<ResolversTypes['SubmitFundingPayload'], ParentType, ContextType, RequireFields<MutationSubmitFundingArgs, 'input'>>;
  submitPayee?: Resolver<ResolversTypes['SubmitPayeePayload'], ParentType, ContextType, RequireFields<MutationSubmitPayeeArgs, 'input'>>;
  verifyPasscode?: Resolver<ResolversTypes['VerifyPasscodePayload'], ParentType, ContextType, RequireFields<MutationVerifyPasscodeArgs, 'input'>>;
}>;

export type OpeningReadinessResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['OpeningReadiness'] = ResolversParentTypes['OpeningReadiness']> = ResolversObject<{
  applicationId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  gates?: Resolver<Array<ResolversTypes['GateResult']>, ParentType, ContextType>;
  lifecycleState?: Resolver<ResolversTypes['LifecycleState'], ParentType, ContextType>;
  openingAllowed?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type PayeeResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['Payee'] = ResolversParentTypes['Payee']> = ResolversObject<{
  applicationId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  copResult?: Resolver<Maybe<ResolversTypes['CopResult']>, ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  linked?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  linkedAt?: Resolver<Maybe<ResolversTypes['DateTime']>, ParentType, ContextType>;
  maskedAccountValue?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  payeeName?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  payeeStatus?: Resolver<ResolversTypes['PayeeStatus'], ParentType, ContextType>;
  suppliedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type PersonalDetailsResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['PersonalDetails'] = ResolversParentTypes['PersonalDetails']> = ResolversObject<{
  dateOfBirth?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  familyName?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  givenName?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  phone?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  preferredName?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type PrincipalResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['Principal'] = ResolversParentTypes['Principal']> = ResolversObject<{
  analystId?: Resolver<Maybe<ResolversTypes['ID']>, ParentType, ContextType>;
  applicantId?: Resolver<Maybe<ResolversTypes['ID']>, ParentType, ContextType>;
  displayName?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  loginName?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  principalType?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  roles?: Resolver<Array<ResolversTypes['String']>, ParentType, ContextType>;
  userId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type ProductResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['Product'] = ResolversParentTypes['Product']> = ResolversObject<{
  accessTermsText?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  displayName?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  effectiveFrom?: Resolver<Maybe<ResolversTypes['DateTime']>, ParentType, ContextType>;
  effectiveTo?: Resolver<Maybe<ResolversTypes['DateTime']>, ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  isActive?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  productCode?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  productType?: Resolver<ResolversTypes['ProductType'], ParentType, ContextType>;
  rateBasisPoints?: Resolver<Maybe<ResolversTypes['Int']>, ParentType, ContextType>;
  rateDescription?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  summaryText?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type ProductPageResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['ProductPage'] = ResolversParentTypes['ProductPage']> = ResolversObject<{
  items?: Resolver<Array<ResolversTypes['Product']>, ParentType, ContextType>;
  page?: Resolver<ResolversTypes['Int'], ParentType, ContextType>;
  pageSize?: Resolver<ResolversTypes['Int'], ParentType, ContextType>;
  totalCount?: Resolver<ResolversTypes['Int'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type QueryResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['Query'] = ResolversParentTypes['Query']> = ResolversObject<{
  account?: Resolver<Maybe<ResolversTypes['Account']>, ParentType, ContextType, RequireFields<QueryAccountArgs, 'applicationId'>>;
  application?: Resolver<Maybe<ResolversTypes['Application']>, ParentType, ContextType, RequireFields<QueryApplicationArgs, 'id'>>;
  applicationDetails?: Resolver<ResolversTypes['ApplicationDetails'], ParentType, ContextType, RequireFields<QueryApplicationDetailsArgs, 'applicationId'>>;
  applicationStatus?: Resolver<ResolversTypes['ApplicationStatus'], ParentType, ContextType, RequireFields<QueryApplicationStatusArgs, 'applicationId'>>;
  currentTerms?: Resolver<ResolversTypes['CurrentTerms'], ParentType, ContextType, RequireFields<QueryCurrentTermsArgs, 'productId'>>;
  decision?: Resolver<Maybe<ResolversTypes['Decision']>, ParentType, ContextType, RequireFields<QueryDecisionArgs, 'id'>>;
  decisions?: Resolver<ResolversTypes['DecisionPage'], ParentType, ContextType, RequireFields<QueryDecisionsArgs, 'applicationId'>>;
  eligibilityRequirements?: Resolver<Maybe<ResolversTypes['EligibilityRequirements']>, ParentType, ContextType, RequireFields<QueryEligibilityRequirementsArgs, 'productId'>>;
  identityStatus?: Resolver<ResolversTypes['IdentityStatus'], ParentType, ContextType, RequireFields<QueryIdentityStatusArgs, 'applicationId'>>;
  me?: Resolver<ResolversTypes['Principal'], ParentType, ContextType>;
  myApplications?: Resolver<ResolversTypes['ApplicationPage'], ParentType, ContextType, Partial<QueryMyApplicationsArgs>>;
  openingReadiness?: Resolver<ResolversTypes['OpeningReadiness'], ParentType, ContextType, RequireFields<QueryOpeningReadinessArgs, 'applicationId'>>;
  payees?: Resolver<Array<ResolversTypes['Payee']>, ParentType, ContextType, RequireFields<QueryPayeesArgs, 'applicationId'>>;
  product?: Resolver<Maybe<ResolversTypes['Product']>, ParentType, ContextType, RequireFields<QueryProductArgs, 'id'>>;
  products?: Resolver<ResolversTypes['ProductPage'], ParentType, ContextType, Partial<QueryProductsArgs>>;
  referralCase?: Resolver<Maybe<ResolversTypes['ReferralCaseDetail']>, ParentType, ContextType, RequireFields<QueryReferralCaseArgs, 'id'>>;
  referralQueue?: Resolver<ResolversTypes['ReferralCasePage'], ParentType, ContextType, Partial<QueryReferralQueueArgs>>;
}>;

export type RecordSupportNeedPayloadResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['RecordSupportNeedPayload'] = ResolversParentTypes['RecordSupportNeedPayload']> = ResolversObject<{
  marker?: Resolver<ResolversTypes['VulnerabilityMarker'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type RecordVulnerabilityReviewPayloadResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['RecordVulnerabilityReviewPayload'] = ResolversParentTypes['RecordVulnerabilityReviewPayload']> = ResolversObject<{
  review?: Resolver<ResolversTypes['VulnerabilityReview'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type ReferralAssignmentResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['ReferralAssignment'] = ResolversParentTypes['ReferralAssignment']> = ResolversObject<{
  analystDisplayName?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  analystId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  assignedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  assignedBy?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  assignmentReason?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  unassignedAt?: Resolver<Maybe<ResolversTypes['DateTime']>, ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type ReferralCaseResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['ReferralCase'] = ResolversParentTypes['ReferralCase']> = ResolversObject<{
  application?: Resolver<Maybe<ResolversTypes['Application']>, ParentType, ContextType>;
  applicationId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  caseReference?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  caseStatus?: Resolver<ResolversTypes['CaseStatus'], ParentType, ContextType>;
  consentedVulnerabilityMarker?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  createdAt?: Resolver<Maybe<ResolversTypes['DateTime']>, ParentType, ContextType>;
  currentAnalystId?: Resolver<Maybe<ResolversTypes['ID']>, ParentType, ContextType>;
  decisionTargetAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  trigger?: Resolver<ResolversTypes['ReferralTrigger'], ParentType, ContextType>;
  version?: Resolver<ResolversTypes['Int'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type ReferralCaseDetailResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['ReferralCaseDetail'] = ResolversParentTypes['ReferralCaseDetail']> = ResolversObject<{
  application?: Resolver<ResolversTypes['Application'], ParentType, ContextType>;
  assignments?: Resolver<Array<ResolversTypes['ReferralAssignment']>, ParentType, ContextType>;
  case?: Resolver<ResolversTypes['ReferralCase'], ParentType, ContextType>;
  caseManagementReference?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  decisions?: Resolver<Array<ResolversTypes['Decision']>, ParentType, ContextType>;
  eligibility?: Resolver<Maybe<ResolversTypes['EligibilityOutcome']>, ParentType, ContextType>;
  identity?: Resolver<Maybe<ResolversTypes['IdentityVerification']>, ParentType, ContextType>;
  screening?: Resolver<Maybe<ResolversTypes['ScreeningEvidence']>, ParentType, ContextType>;
  supportNeeds?: Resolver<Array<ResolversTypes['VulnerabilityMarker']>, ParentType, ContextType>;
  vulnerabilityReviews?: Resolver<Array<ResolversTypes['VulnerabilityReview']>, ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type ReferralCasePageResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['ReferralCasePage'] = ResolversParentTypes['ReferralCasePage']> = ResolversObject<{
  items?: Resolver<Array<ResolversTypes['ReferralCase']>, ParentType, ContextType>;
  page?: Resolver<ResolversTypes['Int'], ParentType, ContextType>;
  pageSize?: Resolver<ResolversTypes['Int'], ParentType, ContextType>;
  totalCount?: Resolver<ResolversTypes['Int'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type RequestAccountOpeningPayloadResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['RequestAccountOpeningPayload'] = ResolversParentTypes['RequestAccountOpeningPayload']> = ResolversObject<{
  failingGates?: Resolver<Array<ResolversTypes['GateCode']>, ParentType, ContextType>;
  receipt?: Resolver<Maybe<ResolversTypes['WorkItemReceipt']>, ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type RiskAssessmentResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['RiskAssessment'] = ResolversParentTypes['RiskAssessment']> = ResolversObject<{
  assessedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  requiresEdd?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  riskRating?: Resolver<ResolversTypes['RiskRating'], ParentType, ContextType>;
  riskScore?: Resolver<Maybe<ResolversTypes['Int']>, ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type RunAdvisoryAgentPayloadResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['RunAdvisoryAgentPayload'] = ResolversParentTypes['RunAdvisoryAgentPayload']> = ResolversObject<{
  run?: Resolver<ResolversTypes['AgentRun'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type SaveDetailsPayloadResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['SaveDetailsPayload'] = ResolversParentTypes['SaveDetailsPayload']> = ResolversObject<{
  application?: Resolver<ResolversTypes['Application'], ParentType, ContextType>;
  eligibility?: Resolver<ResolversTypes['EligibilityOutcome'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type ScreeningEvidenceResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['ScreeningEvidence'] = ResolversParentTypes['ScreeningEvidence']> = ResolversObject<{
  applicationId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  results?: Resolver<Array<ResolversTypes['ScreeningResult']>, ParentType, ContextType>;
  risk?: Resolver<Maybe<ResolversTypes['RiskAssessment']>, ParentType, ContextType>;
  screeningCompletedAt?: Resolver<Maybe<ResolversTypes['DateTime']>, ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type ScreeningResultResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['ScreeningResult'] = ResolversParentTypes['ScreeningResult']> = ResolversObject<{
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  matchOutcome?: Resolver<ResolversTypes['MatchOutcome'], ParentType, ContextType>;
  providerReference?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  resultStatus?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  screenedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  screeningType?: Resolver<ResolversTypes['ScreeningType'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type SetPasscodePayloadResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['SetPasscodePayload'] = ResolversParentTypes['SetPasscodePayload']> = ResolversObject<{
  success?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type StartApplicationPayloadResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['StartApplicationPayload'] = ResolversParentTypes['StartApplicationPayload']> = ResolversObject<{
  application?: Resolver<ResolversTypes['Application'], ParentType, ContextType>;
  restored?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  resumptionToken?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  resumptionTokenExpiresAt?: Resolver<Maybe<ResolversTypes['DateTime']>, ParentType, ContextType>;
  session?: Resolver<Maybe<ResolversTypes['StartSession']>, ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type StartIdentityCheckPayloadResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['StartIdentityCheckPayload'] = ResolversParentTypes['StartIdentityCheckPayload']> = ResolversObject<{
  receipt?: Resolver<ResolversTypes['WorkItemReceipt'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type StartSessionResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['StartSession'] = ResolversParentTypes['StartSession']> = ResolversObject<{
  expiresAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  principal?: Resolver<ResolversTypes['Principal'], ParentType, ContextType>;
  token?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  tokenType?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type SubmitFallbackDocumentPayloadResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['SubmitFallbackDocumentPayload'] = ResolversParentTypes['SubmitFallbackDocumentPayload']> = ResolversObject<{
  document?: Resolver<ResolversTypes['IdentityDocument'], ParentType, ContextType>;
  receipt?: Resolver<ResolversTypes['WorkItemReceipt'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type SubmitFundingPayloadResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['SubmitFundingPayload'] = ResolversParentTypes['SubmitFundingPayload']> = ResolversObject<{
  funding?: Resolver<ResolversTypes['FundingSource'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type SubmitPayeePayloadResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['SubmitPayeePayload'] = ResolversParentTypes['SubmitPayeePayload']> = ResolversObject<{
  linked?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  payee?: Resolver<ResolversTypes['Payee'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type VerifyPasscodePayloadResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['VerifyPasscodePayload'] = ResolversParentTypes['VerifyPasscodePayload']> = ResolversObject<{
  success?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type VulnerabilityMarkerResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['VulnerabilityMarker'] = ResolversParentTypes['VulnerabilityMarker']> = ResolversObject<{
  applicantId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  applicationId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  consented?: Resolver<ResolversTypes['Boolean'], ParentType, ContextType>;
  consentedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  revokedAt?: Resolver<Maybe<ResolversTypes['DateTime']>, ParentType, ContextType>;
  supportNeedCategory?: Resolver<ResolversTypes['SupportNeedCategory'], ParentType, ContextType>;
  supportNeedNote?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type VulnerabilityReviewResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['VulnerabilityReview'] = ResolversParentTypes['VulnerabilityReview']> = ResolversObject<{
  analystId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  applicationId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  id?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  referralCaseId?: Resolver<Maybe<ResolversTypes['ID']>, ParentType, ContextType>;
  reviewNote?: Resolver<Maybe<ResolversTypes['String']>, ParentType, ContextType>;
  reviewOutcome?: Resolver<ResolversTypes['ReviewOutcome'], ParentType, ContextType>;
  reviewedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  vulnerabilityMarkerId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type WorkItemReceiptResolvers<ContextType = GraphQLContext, ParentType extends ResolversParentTypes['WorkItemReceipt'] = ResolversParentTypes['WorkItemReceipt']> = ResolversObject<{
  acceptedAt?: Resolver<ResolversTypes['DateTime'], ParentType, ContextType>;
  applicationId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  applicationState?: Resolver<ResolversTypes['LifecycleState'], ParentType, ContextType>;
  correlationId?: Resolver<ResolversTypes['String'], ParentType, ContextType>;
  workItemId?: Resolver<ResolversTypes['ID'], ParentType, ContextType>;
  workStatus?: Resolver<ResolversTypes['WorkStatus'], ParentType, ContextType>;
  workType?: Resolver<ResolversTypes['WorkType'], ParentType, ContextType>;
  __isTypeOf?: IsTypeOfResolverFn<ParentType, ContextType>;
}>;

export type Resolvers<ContextType = GraphQLContext> = ResolversObject<{
  AcceptTermsPayload?: AcceptTermsPayloadResolvers<ContextType>;
  Account?: AccountResolvers<ContextType>;
  AccountIdentifier?: AccountIdentifierResolvers<ContextType>;
  Address?: AddressResolvers<ContextType>;
  AgentRun?: AgentRunResolvers<ContextType>;
  Application?: ApplicationResolvers<ContextType>;
  ApplicationDetails?: ApplicationDetailsResolvers<ContextType>;
  ApplicationPage?: ApplicationPageResolvers<ContextType>;
  ApplicationStatus?: ApplicationStatusResolvers<ContextType>;
  AssignReferralCasePayload?: AssignReferralCasePayloadResolvers<ContextType>;
  BasicAccountOffer?: BasicAccountOfferResolvers<ContextType>;
  BiometricEnrolment?: BiometricEnrolmentResolvers<ContextType>;
  ConsentEvidence?: ConsentEvidenceResolvers<ContextType>;
  ConsentRecord?: ConsentRecordResolvers<ContextType>;
  CopResult?: CopResultResolvers<ContextType>;
  CurrentTerms?: CurrentTermsResolvers<ContextType>;
  DateTime?: GraphQLScalarType;
  DecideReferralPayload?: DecideReferralPayloadResolvers<ContextType>;
  Decision?: DecisionResolvers<ContextType>;
  DecisionPage?: DecisionPageResolvers<ContextType>;
  Declaration?: DeclarationResolvers<ContextType>;
  DeclarationRequirement?: DeclarationRequirementResolvers<ContextType>;
  DeclineReason?: DeclineReasonResolvers<ContextType>;
  DisclosureRef?: DisclosureRefResolvers<ContextType>;
  EligibilityOutcome?: EligibilityOutcomeResolvers<ContextType>;
  EligibilityQuestion?: EligibilityQuestionResolvers<ContextType>;
  EligibilityRequirements?: EligibilityRequirementsResolvers<ContextType>;
  EnrolBiometricPayload?: EnrolBiometricPayloadResolvers<ContextType>;
  FundingSource?: FundingSourceResolvers<ContextType>;
  GateResult?: GateResultResolvers<ContextType>;
  IdentityDocument?: IdentityDocumentResolvers<ContextType>;
  IdentityStatus?: IdentityStatusResolvers<ContextType>;
  IdentityVerification?: IdentityVerificationResolvers<ContextType>;
  Income?: IncomeResolvers<ContextType>;
  LoginPayload?: LoginPayloadResolvers<ContextType>;
  LogoutPayload?: LogoutPayloadResolvers<ContextType>;
  Mutation?: MutationResolvers<ContextType>;
  OpeningReadiness?: OpeningReadinessResolvers<ContextType>;
  Payee?: PayeeResolvers<ContextType>;
  PersonalDetails?: PersonalDetailsResolvers<ContextType>;
  Principal?: PrincipalResolvers<ContextType>;
  Product?: ProductResolvers<ContextType>;
  ProductPage?: ProductPageResolvers<ContextType>;
  Query?: QueryResolvers<ContextType>;
  RecordSupportNeedPayload?: RecordSupportNeedPayloadResolvers<ContextType>;
  RecordVulnerabilityReviewPayload?: RecordVulnerabilityReviewPayloadResolvers<ContextType>;
  ReferralAssignment?: ReferralAssignmentResolvers<ContextType>;
  ReferralCase?: ReferralCaseResolvers<ContextType>;
  ReferralCaseDetail?: ReferralCaseDetailResolvers<ContextType>;
  ReferralCasePage?: ReferralCasePageResolvers<ContextType>;
  RequestAccountOpeningPayload?: RequestAccountOpeningPayloadResolvers<ContextType>;
  RiskAssessment?: RiskAssessmentResolvers<ContextType>;
  RunAdvisoryAgentPayload?: RunAdvisoryAgentPayloadResolvers<ContextType>;
  SaveDetailsPayload?: SaveDetailsPayloadResolvers<ContextType>;
  ScreeningEvidence?: ScreeningEvidenceResolvers<ContextType>;
  ScreeningResult?: ScreeningResultResolvers<ContextType>;
  SetPasscodePayload?: SetPasscodePayloadResolvers<ContextType>;
  StartApplicationPayload?: StartApplicationPayloadResolvers<ContextType>;
  StartIdentityCheckPayload?: StartIdentityCheckPayloadResolvers<ContextType>;
  StartSession?: StartSessionResolvers<ContextType>;
  SubmitFallbackDocumentPayload?: SubmitFallbackDocumentPayloadResolvers<ContextType>;
  SubmitFundingPayload?: SubmitFundingPayloadResolvers<ContextType>;
  SubmitPayeePayload?: SubmitPayeePayloadResolvers<ContextType>;
  VerifyPasscodePayload?: VerifyPasscodePayloadResolvers<ContextType>;
  VulnerabilityMarker?: VulnerabilityMarkerResolvers<ContextType>;
  VulnerabilityReview?: VulnerabilityReviewResolvers<ContextType>;
  WorkItemReceipt?: WorkItemReceiptResolvers<ContextType>;
}>;

