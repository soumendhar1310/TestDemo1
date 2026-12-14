/* eslint-disable */
import type { TypedDocumentNode as DocumentNode } from '@graphql-typed-document-node/core';
export type Maybe<T> = T | null;
export type InputMaybe<T> = Maybe<T>;
export type Exact<T extends { [key: string]: unknown }> = { [K in keyof T]: T[K] };
export type MakeOptional<T, K extends keyof T> = Omit<T, K> & { [SubKey in K]?: Maybe<T[SubKey]> };
export type MakeMaybe<T, K extends keyof T> = Omit<T, K> & { [SubKey in K]: Maybe<T[SubKey]> };
export type MakeEmpty<T extends { [key: string]: unknown }, K extends keyof T> = { [_ in K]?: never };
export type Incremental<T> = T | { [P in keyof T]?: P extends ' $fragmentName' | '__typename' ? T[P] : never };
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
  __typename?: 'AcceptTermsPayload';
  consent: ConsentRecord;
};

export type AcceptanceOutcome =
  | 'ACCEPTED'
  | 'NOT_ACCEPTED';

export type Account = {
  __typename?: 'Account';
  accountStatus: Scalars['String']['output'];
  applicationId: Scalars['ID']['output'];
  id: Scalars['ID']['output'];
  identifiers: Array<AccountIdentifier>;
  openedAt: Scalars['DateTime']['output'];
  productId: Scalars['ID']['output'];
};

/** Only the masked form of an identifier is ever returned. */
export type AccountIdentifier = {
  __typename?: 'AccountIdentifier';
  id: Scalars['ID']['output'];
  identifierStatus: IdentifierStatus;
  identifierType: IdentifierType;
  issuedAt: Scalars['DateTime']['output'];
  maskedValue: Scalars['String']['output'];
};

export type Address = {
  __typename?: 'Address';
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
  __typename?: 'AgentRun';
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
  __typename?: 'Application';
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
  __typename?: 'ApplicationDetails';
  addresses: Array<Address>;
  applicationId: Scalars['ID']['output'];
  declarations: Array<Declaration>;
  eligibility?: Maybe<EligibilityOutcome>;
  income?: Maybe<Income>;
  personalDetails?: Maybe<PersonalDetails>;
  supportNeeds: Array<VulnerabilityMarker>;
};

export type ApplicationPage = {
  __typename?: 'ApplicationPage';
  items: Array<Application>;
  page: Scalars['Int']['output'];
  pageSize: Scalars['Int']['output'];
  totalCount: Scalars['Int']['output'];
};

/** Progress only. There is no screening detail here and no screening page. */
export type ApplicationStatus = {
  __typename?: 'ApplicationStatus';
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
  __typename?: 'AssignReferralCasePayload';
  detail: ReferralCaseDetail;
};

export type BasicAccountOffer = {
  __typename?: 'BasicAccountOffer';
  basicProductId: Scalars['ID']['output'];
  id: Scalars['ID']['output'];
  offerStatus: OfferStatus;
  offeredAt: Scalars['DateTime']['output'];
  respondedAt?: Maybe<Scalars['DateTime']['output']>;
};

export type BiometricEnrolment = {
  __typename?: 'BiometricEnrolment';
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
  __typename?: 'ConsentEvidence';
  acceptanceOutcome: AcceptanceOutcome;
  acceptedAt?: Maybe<Scalars['DateTime']['output']>;
  disclosureVersionId: Scalars['ID']['output'];
  id: Scalars['ID']['output'];
  presentedAt: Scalars['DateTime']['output'];
};

export type ConsentRecord = {
  __typename?: 'ConsentRecord';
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
  __typename?: 'CopResult';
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
  __typename?: 'CurrentTerms';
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
  __typename?: 'DecideReferralPayload';
  application: Application;
  case: ReferralCase;
  decision: Decision;
};

/** An applicant sees outcome, reasons and any offer. The analyst and rule evidence are null for applicants. */
export type Decision = {
  __typename?: 'Decision';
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
  __typename?: 'DecisionPage';
  items: Array<Decision>;
  page: Scalars['Int']['output'];
  pageSize: Scalars['Int']['output'];
  totalCount: Scalars['Int']['output'];
};

export type DecisionSource =
  | 'ANALYST'
  | 'STATE_MACHINE';

export type Declaration = {
  __typename?: 'Declaration';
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
  __typename?: 'DeclarationRequirement';
  declarationType: Scalars['String']['output'];
  declarationVersion: Scalars['String']['output'];
  text: Scalars['String']['output'];
};

export type DeclineReason = {
  __typename?: 'DeclineReason';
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
  __typename?: 'DisclosureRef';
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
  __typename?: 'EligibilityOutcome';
  assessedAt: Scalars['DateTime']['output'];
  basicAccountEligible: Scalars['Boolean']['output'];
  isEligible: Scalars['Boolean']['output'];
  outcomeReasonCode?: Maybe<Scalars['String']['output']>;
  rulesetVersionLabel: Scalars['String']['output'];
};

export type EligibilityQuestion = {
  __typename?: 'EligibilityQuestion';
  /** BOOLEAN, TEXT or CHOICE. */
  answerType: Scalars['String']['output'];
  choices: Array<Scalars['String']['output']>;
  prompt: Scalars['String']['output'];
  questionCode: Scalars['String']['output'];
  required: Scalars['Boolean']['output'];
};

export type EligibilityRequirements = {
  __typename?: 'EligibilityRequirements';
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
  __typename?: 'EnrolBiometricPayload';
  biometric: BiometricEnrolment;
};

export type EnrolmentStatus =
  | 'ENROLLED'
  | 'NOT_ENROLLED'
  | 'REVOKED';

export type FundingSource = {
  __typename?: 'FundingSource';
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
  __typename?: 'GateResult';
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
  __typename?: 'IdentityDocument';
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
  __typename?: 'IdentityStatus';
  applicationId: Scalars['ID']['output'];
  applicationState: LifecycleState;
  biometric?: Maybe<BiometricEnrolment>;
  documents: Array<IdentityDocument>;
  /** Null until a check has been started. A missing record is never a pass. */
  verification?: Maybe<IdentityVerification>;
};

export type IdentityVerification = {
  __typename?: 'IdentityVerification';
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
  __typename?: 'Income';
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
  __typename?: 'LoginPayload';
  expiresAt: Scalars['DateTime']['output'];
  principal: Principal;
  /** Session bearer token. The frontend sends it as `Authorization: Bearer <token>`. */
  token: Scalars['String']['output'];
  tokenType: Scalars['String']['output'];
};

export type LogoutPayload = {
  __typename?: 'LogoutPayload';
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
  __typename?: 'Mutation';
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
  __typename?: 'OpeningReadiness';
  applicationId: Scalars['ID']['output'];
  gates: Array<GateResult>;
  lifecycleState: LifecycleState;
  openingAllowed: Scalars['Boolean']['output'];
};

/** The account value is never returned, only its masked form. */
export type Payee = {
  __typename?: 'Payee';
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
  __typename?: 'PersonalDetails';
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
  __typename?: 'Principal';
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
  __typename?: 'Product';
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
  __typename?: 'ProductPage';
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
  __typename?: 'Query';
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
  __typename?: 'RecordSupportNeedPayload';
  marker: VulnerabilityMarker;
};

export type RecordVulnerabilityReviewInput = {
  caseId: Scalars['ID']['input'];
  reviewNote?: InputMaybe<Scalars['String']['input']>;
  reviewOutcome: ReviewOutcome;
  vulnerabilityMarkerId: Scalars['ID']['input'];
};

export type RecordVulnerabilityReviewPayload = {
  __typename?: 'RecordVulnerabilityReviewPayload';
  review: VulnerabilityReview;
};

export type ReferralAssignment = {
  __typename?: 'ReferralAssignment';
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
  __typename?: 'ReferralCase';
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
  __typename?: 'ReferralCaseDetail';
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
  __typename?: 'ReferralCasePage';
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
  __typename?: 'RequestAccountOpeningPayload';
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
  __typename?: 'RiskAssessment';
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
  __typename?: 'RunAdvisoryAgentPayload';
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
  __typename?: 'SaveDetailsPayload';
  application: Application;
  eligibility: EligibilityOutcome;
};

/** Analyst-only screening evidence. Applicants never receive this type. */
export type ScreeningEvidence = {
  __typename?: 'ScreeningEvidence';
  applicationId: Scalars['ID']['output'];
  results: Array<ScreeningResult>;
  risk?: Maybe<RiskAssessment>;
  screeningCompletedAt?: Maybe<Scalars['DateTime']['output']>;
};

export type ScreeningResult = {
  __typename?: 'ScreeningResult';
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
  __typename?: 'SetPasscodePayload';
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
  __typename?: 'StartApplicationPayload';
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
  __typename?: 'StartIdentityCheckPayload';
  receipt: WorkItemReceipt;
};

/** Present when registration or resumption created a new session. */
export type StartSession = {
  __typename?: 'StartSession';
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
  __typename?: 'SubmitFallbackDocumentPayload';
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
  __typename?: 'SubmitFundingPayload';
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
  __typename?: 'SubmitPayeePayload';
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
  __typename?: 'VerifyPasscodePayload';
  success: Scalars['Boolean']['output'];
};

export type VulnerabilityMarker = {
  __typename?: 'VulnerabilityMarker';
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
  __typename?: 'VulnerabilityReview';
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
  __typename?: 'WorkItemReceipt';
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

export type MyApplicationsQueryVariables = Exact<{ [key: string]: never; }>;


export type MyApplicationsQuery = { __typename?: 'Query', myApplications: { __typename?: 'ApplicationPage', items: Array<{ __typename?: 'Application', id: string, applicationReference: string, productId: string, lifecycleState: LifecycleState, startedAt: string, version: number, product?: { __typename?: 'Product', id: string, displayName: string } | null }> } };

export type ApplicationQueryVariables = Exact<{
  id: Scalars['ID']['input'];
}>;


export type ApplicationQuery = { __typename?: 'Query', application?: { __typename?: 'Application', id: string, applicationReference: string, productId: string, lifecycleState: LifecycleState, version: number, product?: { __typename?: 'Product', id: string, displayName: string } | null } | null };

export type StartApplicationMutationVariables = Exact<{
  input: StartApplicationInput;
}>;


export type StartApplicationMutation = { __typename?: 'Mutation', startApplication: { __typename?: 'StartApplicationPayload', restored: boolean, resumptionToken: string, application: { __typename?: 'Application', id: string, applicationReference: string, productId: string, lifecycleState: LifecycleState, version: number }, session?: { __typename?: 'StartSession', token: string, tokenType: string, expiresAt: string, principal: { __typename?: 'Principal', userId: string, loginName: string, displayName: string, principalType: string, roles: Array<string>, applicantId?: string | null, analystId?: string | null } } | null } };

export type ResumeApplicationMutationVariables = Exact<{
  input: ResumeApplicationInput;
}>;


export type ResumeApplicationMutation = { __typename?: 'Mutation', resumeApplication: { __typename?: 'StartApplicationPayload', restored: boolean, application: { __typename?: 'Application', id: string, applicationReference: string, productId: string, lifecycleState: LifecycleState, version: number }, session?: { __typename?: 'StartSession', token: string, tokenType: string, expiresAt: string, principal: { __typename?: 'Principal', userId: string, loginName: string, displayName: string, principalType: string, roles: Array<string>, applicantId?: string | null, analystId?: string | null } } | null } };

export type ApplicationDetailsQueryVariables = Exact<{
  applicationId: Scalars['ID']['input'];
}>;


export type ApplicationDetailsQuery = { __typename?: 'Query', applicationDetails: { __typename?: 'ApplicationDetails', applicationId: string, personalDetails?: { __typename?: 'PersonalDetails', givenName: string, familyName: string, dateOfBirth: string, phone: string } | null, addresses: Array<{ __typename?: 'Address', addressLine1: string, townCity: string, postcode: string, countryCode: string, residentFrom: string, isCurrent: boolean }>, income?: { __typename?: 'Income', annualIncomeMinor: number, currencyCode: string, sourceOfFundsCategory: string, sourceOfFundsText?: string | null } | null, declarations: Array<{ __typename?: 'Declaration', declarationType: string, declarationVersion: string, isAffirmed: boolean }>, eligibility?: { __typename?: 'EligibilityOutcome', isEligible: boolean, outcomeReasonCode?: string | null } | null, supportNeeds: Array<{ __typename?: 'VulnerabilityMarker', id: string, supportNeedCategory: SupportNeedCategory, consented: boolean, revokedAt?: string | null }> } };

export type SaveDetailsMutationVariables = Exact<{
  input: SaveDetailsInput;
}>;


export type SaveDetailsMutation = { __typename?: 'Mutation', saveDetails: { __typename?: 'SaveDetailsPayload', application: { __typename?: 'Application', id: string, applicationReference: string, lifecycleState: LifecycleState, version: number }, eligibility: { __typename?: 'EligibilityOutcome', isEligible: boolean, outcomeReasonCode?: string | null } } };

export type RecordSupportNeedMutationVariables = Exact<{
  input: RecordSupportNeedInput;
}>;


export type RecordSupportNeedMutation = { __typename?: 'Mutation', recordSupportNeed: { __typename?: 'RecordSupportNeedPayload', marker: { __typename?: 'VulnerabilityMarker', id: string, supportNeedCategory: SupportNeedCategory, consented: boolean } } };

export type LoginMutationVariables = Exact<{
  input: LoginInput;
}>;


export type LoginMutation = { __typename?: 'Mutation', login: { __typename?: 'LoginPayload', token: string, tokenType: string, expiresAt: string, principal: { __typename?: 'Principal', userId: string, loginName: string, displayName: string, principalType: string, roles: Array<string>, applicantId?: string | null, analystId?: string | null } } };

export type LogoutMutationVariables = Exact<{ [key: string]: never; }>;


export type LogoutMutation = { __typename?: 'Mutation', logout: { __typename?: 'LogoutPayload', success: boolean } };

export type MeQueryVariables = Exact<{ [key: string]: never; }>;


export type MeQuery = { __typename?: 'Query', me: { __typename?: 'Principal', userId: string, loginName: string, displayName: string, principalType: string, roles: Array<string>, applicantId?: string | null, analystId?: string | null } };

export type DecisionsQueryVariables = Exact<{
  applicationId: Scalars['ID']['input'];
}>;


export type DecisionsQuery = { __typename?: 'Query', decisions: { __typename?: 'DecisionPage', items: Array<{ __typename?: 'Decision', id: string, outcome: DecisionOutcome, decidedAt: string, basicAccountOffered: boolean, declineReasons: Array<{ __typename?: 'DeclineReason', id: string, reasonText: string, displayOrder: number }>, basicAccountOffer?: { __typename?: 'BasicAccountOffer', id: string, basicProductId: string, offerStatus: OfferStatus } | null }> } };

export type RunCustomerHelpMutationVariables = Exact<{
  input: RunAdvisoryAgentInput;
}>;


export type RunCustomerHelpMutation = { __typename?: 'Mutation', runAdvisoryAgent: { __typename?: 'RunAdvisoryAgentPayload', run: { __typename?: 'AgentRun', id: string, outputText: string, advisoryOnly: boolean } } };

export type IdentityStatusQueryVariables = Exact<{
  applicationId: Scalars['ID']['input'];
}>;


export type IdentityStatusQuery = { __typename?: 'Query', identityStatus: { __typename?: 'IdentityStatus', applicationId: string, applicationState: LifecycleState, verification?: { __typename?: 'IdentityVerification', id: string, verificationResult: IdentityResult, verifiedAt?: string | null, method: IdentityMethod, failureClassification?: string | null } | null, documents: Array<{ __typename?: 'IdentityDocument', id: string, documentType: IdentityDocumentType, expiryDate: string, validationStatus: DocumentValidationStatus }>, biometric?: { __typename?: 'BiometricEnrolment', id: string, enrolmentStatus: EnrolmentStatus } | null } };

export type SetPasscodeMutationVariables = Exact<{
  input: SetPasscodeInput;
}>;


export type SetPasscodeMutation = { __typename?: 'Mutation', setPasscode: { __typename?: 'SetPasscodePayload', success: boolean } };

export type VerifyPasscodeMutationVariables = Exact<{
  input: VerifyPasscodeInput;
}>;


export type VerifyPasscodeMutation = { __typename?: 'Mutation', verifyPasscode: { __typename?: 'VerifyPasscodePayload', success: boolean } };

export type EnrolBiometricMutationVariables = Exact<{
  input: EnrolBiometricInput;
}>;


export type EnrolBiometricMutation = { __typename?: 'Mutation', enrolBiometric: { __typename?: 'EnrolBiometricPayload', biometric: { __typename?: 'BiometricEnrolment', id: string, enrolmentStatus: EnrolmentStatus } } };

export type StartIdentityCheckMutationVariables = Exact<{
  input: StartIdentityCheckInput;
}>;


export type StartIdentityCheckMutation = { __typename?: 'Mutation', startIdentityCheck: { __typename?: 'StartIdentityCheckPayload', receipt: { __typename?: 'WorkItemReceipt', workItemId: string, workStatus: WorkStatus, applicationState: LifecycleState } } };

export type SubmitFallbackDocumentMutationVariables = Exact<{
  input: SubmitFallbackDocumentInput;
}>;


export type SubmitFallbackDocumentMutation = { __typename?: 'Mutation', submitFallbackDocument: { __typename?: 'SubmitFallbackDocumentPayload', document: { __typename?: 'IdentityDocument', id: string, documentType: IdentityDocumentType, expiryDate: string, validationStatus: DocumentValidationStatus }, receipt: { __typename?: 'WorkItemReceipt', workItemId: string, workStatus: WorkStatus, applicationState: LifecycleState } } };

export type ProductsQueryVariables = Exact<{ [key: string]: never; }>;


export type ProductsQuery = { __typename?: 'Query', products: { __typename?: 'ProductPage', items: Array<{ __typename?: 'Product', id: string, productCode: string, productType: ProductType, displayName: string, summaryText?: string | null, rateDescription?: string | null, rateBasisPoints?: number | null, accessTermsText?: string | null }> } };

export type EligibilityRequirementsQueryVariables = Exact<{
  productId: Scalars['ID']['input'];
}>;


export type EligibilityRequirementsQuery = { __typename?: 'Query', eligibilityRequirements?: { __typename?: 'EligibilityRequirements', productId: string, rulesetVersionLabel: string, sourceOfFundsCategories: Array<string>, declarations: Array<{ __typename?: 'DeclarationRequirement', declarationType: string, declarationVersion: string, text: string }> } | null };

export type ReferralQueueQueryVariables = Exact<{ [key: string]: never; }>;


export type ReferralQueueQuery = { __typename?: 'Query', referralQueue: { __typename?: 'ReferralCasePage', totalCount: number, items: Array<{ __typename?: 'ReferralCase', id: string, caseReference: string, trigger: ReferralTrigger, caseStatus: CaseStatus, decisionTargetAt: string, currentAnalystId?: string | null, application?: { __typename?: 'Application', id: string, applicationReference: string } | null }> } };

export type ReferralCaseQueryVariables = Exact<{
  id: Scalars['ID']['input'];
}>;


export type ReferralCaseQuery = { __typename?: 'Query', referralCase?: { __typename?: 'ReferralCaseDetail', case: { __typename?: 'ReferralCase', id: string, caseReference: string, applicationId: string, trigger: ReferralTrigger, caseStatus: CaseStatus, decisionTargetAt: string, currentAnalystId?: string | null, consentedVulnerabilityMarker: boolean, version: number }, application: { __typename?: 'Application', id: string, applicationReference: string, product?: { __typename?: 'Product', id: string, displayName: string } | null }, identity?: { __typename?: 'IdentityVerification', verificationResult: IdentityResult } | null, eligibility?: { __typename?: 'EligibilityOutcome', isEligible: boolean, basicAccountEligible: boolean } | null, supportNeeds: Array<{ __typename?: 'VulnerabilityMarker', id: string, supportNeedCategory: SupportNeedCategory, consented: boolean, revokedAt?: string | null }>, vulnerabilityReviews: Array<{ __typename?: 'VulnerabilityReview', id: string, vulnerabilityMarkerId: string, reviewOutcome: ReviewOutcome }>, decisions: Array<{ __typename?: 'Decision', id: string, outcome: DecisionOutcome }>, screening?: { __typename?: 'ScreeningEvidence', results: Array<{ __typename?: 'ScreeningResult', id: string, screeningType: ScreeningType, matchOutcome: MatchOutcome }>, risk?: { __typename?: 'RiskAssessment', riskRating: RiskRating } | null } | null } | null };

export type AssignReferralCaseMutationVariables = Exact<{
  input: AssignReferralCaseInput;
}>;


export type AssignReferralCaseMutation = { __typename?: 'Mutation', assignReferralCase: { __typename?: 'AssignReferralCasePayload', detail: { __typename?: 'ReferralCaseDetail', case: { __typename?: 'ReferralCase', id: string, caseStatus: CaseStatus, currentAnalystId?: string | null, version: number } } } };

export type RecordVulnerabilityReviewMutationVariables = Exact<{
  input: RecordVulnerabilityReviewInput;
}>;


export type RecordVulnerabilityReviewMutation = { __typename?: 'Mutation', recordVulnerabilityReview: { __typename?: 'RecordVulnerabilityReviewPayload', review: { __typename?: 'VulnerabilityReview', id: string, vulnerabilityMarkerId: string, reviewOutcome: ReviewOutcome } } };

export type DecideReferralMutationVariables = Exact<{
  input: DecideReferralInput;
}>;


export type DecideReferralMutation = { __typename?: 'Mutation', decideReferral: { __typename?: 'DecideReferralPayload', decision: { __typename?: 'Decision', id: string, outcome: DecisionOutcome }, case: { __typename?: 'ReferralCase', id: string, caseStatus: CaseStatus, version: number }, application: { __typename?: 'Application', id: string, lifecycleState: LifecycleState } } };

export type RunReferralSummaryMutationVariables = Exact<{
  input: RunAdvisoryAgentInput;
}>;


export type RunReferralSummaryMutation = { __typename?: 'Mutation', runAdvisoryAgent: { __typename?: 'RunAdvisoryAgentPayload', run: { __typename?: 'AgentRun', id: string, outputText: string, citedSource?: string | null, startedAt: string, advisoryOnly: boolean } } };

export type ApplicationStatusQueryVariables = Exact<{
  applicationId: Scalars['ID']['input'];
}>;


export type ApplicationStatusQuery = { __typename?: 'Query', applicationStatus: { __typename?: 'ApplicationStatus', applicationId: string, applicationReference: string, lifecycleState: LifecycleState, statusLabel: string, identityProgress: ProgressState, checksProgress: ProgressState, referralOpen: boolean, replyBy?: string | null, checksDelayed: boolean, lastUpdatedAt: string } };

export type StatusOverviewQueryVariables = Exact<{
  id: Scalars['ID']['input'];
  applicationId: Scalars['ID']['input'];
}>;


export type StatusOverviewQuery = { __typename?: 'Query', application?: { __typename?: 'Application', id: string, applicationReference: string, startedAt: string, lifecycleState: LifecycleState, product?: { __typename?: 'Product', id: string, displayName: string } | null } | null, applicationDetails: { __typename?: 'ApplicationDetails', applicationId: string, supportNeeds: Array<{ __typename?: 'VulnerabilityMarker', id: string, supportNeedCategory: SupportNeedCategory, consented: boolean, revokedAt?: string | null }> } };

export type TermsOverviewQueryVariables = Exact<{
  id: Scalars['ID']['input'];
}>;


export type TermsOverviewQuery = { __typename?: 'Query', application?: { __typename?: 'Application', id: string, applicationReference: string, lifecycleState: LifecycleState, version: number, productId: string, product?: { __typename?: 'Product', id: string, displayName: string, rateDescription?: string | null, accessTermsText?: string | null } | null } | null };

export type CurrentTermsQueryVariables = Exact<{
  productId: Scalars['ID']['input'];
}>;


export type CurrentTermsQuery = { __typename?: 'Query', currentTerms: { __typename?: 'CurrentTerms', termsVersionId: string, productId: string, versionNumber: string, effectiveFrom: string, termsArtifactReference: string, disclosures: Array<{ __typename?: 'DisclosureRef', disclosureVersionId: string, disclosureKind: DisclosureKind, title: string, versionLabel: string, displayOrder: number, isRequired: boolean }> } };

export type AcceptTermsMutationVariables = Exact<{
  input: AcceptTermsInput;
}>;


export type AcceptTermsMutation = { __typename?: 'Mutation', acceptTerms: { __typename?: 'AcceptTermsPayload', consent: { __typename?: 'ConsentRecord', id: string, termsVersionId: string, termsAccepted: boolean, marketingOptIn: boolean } } };

export type PayeesQueryVariables = Exact<{
  applicationId: Scalars['ID']['input'];
}>;


export type PayeesQuery = { __typename?: 'Query', payees: Array<{ __typename?: 'Payee', id: string, payeeName: string, maskedAccountValue: string, payeeStatus: PayeeStatus, linked: boolean, copResult?: { __typename?: 'CopResult', id: string, resultStatus: CopResultStatus, matchClassification: CopMatch } | null }> };

export type SubmitPayeeMutationVariables = Exact<{
  input: SubmitPayeeInput;
}>;


export type SubmitPayeeMutation = { __typename?: 'Mutation', submitPayee: { __typename?: 'SubmitPayeePayload', linked: boolean, payee: { __typename?: 'Payee', id: string, payeeName: string, maskedAccountValue: string, payeeStatus: PayeeStatus, linked: boolean, copResult?: { __typename?: 'CopResult', id: string, resultStatus: CopResultStatus, matchClassification: CopMatch } | null } } };

export type SubmitFundingMutationVariables = Exact<{
  input: SubmitFundingInput;
}>;


export type SubmitFundingMutation = { __typename?: 'Mutation', submitFunding: { __typename?: 'SubmitFundingPayload', funding: { __typename?: 'FundingSource', id: string, amountMinor: number, fundingStatus: FundingStatus } } };

export type OpeningReadinessQueryVariables = Exact<{
  applicationId: Scalars['ID']['input'];
}>;


export type OpeningReadinessQuery = { __typename?: 'Query', openingReadiness: { __typename?: 'OpeningReadiness', applicationId: string, lifecycleState: LifecycleState, openingAllowed: boolean, gates: Array<{ __typename?: 'GateResult', gate: GateCode, passed: boolean, reason?: string | null }> } };

export type RequestAccountOpeningMutationVariables = Exact<{
  input: RequestAccountOpeningInput;
}>;


export type RequestAccountOpeningMutation = { __typename?: 'Mutation', requestAccountOpening: { __typename?: 'RequestAccountOpeningPayload', failingGates: Array<GateCode>, receipt?: { __typename?: 'WorkItemReceipt', workItemId: string, workStatus: WorkStatus } | null } };

export type AccountQueryVariables = Exact<{
  applicationId: Scalars['ID']['input'];
}>;


export type AccountQuery = { __typename?: 'Query', account?: { __typename?: 'Account', id: string, accountStatus: string, openedAt: string, identifiers: Array<{ __typename?: 'AccountIdentifier', id: string, identifierType: IdentifierType, maskedValue: string, identifierStatus: IdentifierStatus }> } | null };


export const MyApplicationsDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"MyApplications"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"myApplications"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"page"},"value":{"kind":"IntValue","value":"0"}},{"kind":"Argument","name":{"kind":"Name","value":"size"},"value":{"kind":"IntValue","value":"20"}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"items"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"applicationReference"}},{"kind":"Field","name":{"kind":"Name","value":"productId"}},{"kind":"Field","name":{"kind":"Name","value":"lifecycleState"}},{"kind":"Field","name":{"kind":"Name","value":"startedAt"}},{"kind":"Field","name":{"kind":"Name","value":"version"}},{"kind":"Field","name":{"kind":"Name","value":"product"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"displayName"}}]}}]}}]}}]}}]} as unknown as DocumentNode<MyApplicationsQuery, MyApplicationsQueryVariables>;
export const ApplicationDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"Application"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"id"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"application"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"id"},"value":{"kind":"Variable","name":{"kind":"Name","value":"id"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"applicationReference"}},{"kind":"Field","name":{"kind":"Name","value":"productId"}},{"kind":"Field","name":{"kind":"Name","value":"lifecycleState"}},{"kind":"Field","name":{"kind":"Name","value":"version"}},{"kind":"Field","name":{"kind":"Name","value":"product"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"displayName"}}]}}]}}]}}]} as unknown as DocumentNode<ApplicationQuery, ApplicationQueryVariables>;
export const StartApplicationDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"StartApplication"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"StartApplicationInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"startApplication"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"restored"}},{"kind":"Field","name":{"kind":"Name","value":"resumptionToken"}},{"kind":"Field","name":{"kind":"Name","value":"application"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"applicationReference"}},{"kind":"Field","name":{"kind":"Name","value":"productId"}},{"kind":"Field","name":{"kind":"Name","value":"lifecycleState"}},{"kind":"Field","name":{"kind":"Name","value":"version"}}]}},{"kind":"Field","name":{"kind":"Name","value":"session"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"token"}},{"kind":"Field","name":{"kind":"Name","value":"tokenType"}},{"kind":"Field","name":{"kind":"Name","value":"expiresAt"}},{"kind":"Field","name":{"kind":"Name","value":"principal"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"userId"}},{"kind":"Field","name":{"kind":"Name","value":"loginName"}},{"kind":"Field","name":{"kind":"Name","value":"displayName"}},{"kind":"Field","name":{"kind":"Name","value":"principalType"}},{"kind":"Field","name":{"kind":"Name","value":"roles"}},{"kind":"Field","name":{"kind":"Name","value":"applicantId"}},{"kind":"Field","name":{"kind":"Name","value":"analystId"}}]}}]}}]}}]}}]} as unknown as DocumentNode<StartApplicationMutation, StartApplicationMutationVariables>;
export const ResumeApplicationDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"ResumeApplication"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ResumeApplicationInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"resumeApplication"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"restored"}},{"kind":"Field","name":{"kind":"Name","value":"application"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"applicationReference"}},{"kind":"Field","name":{"kind":"Name","value":"productId"}},{"kind":"Field","name":{"kind":"Name","value":"lifecycleState"}},{"kind":"Field","name":{"kind":"Name","value":"version"}}]}},{"kind":"Field","name":{"kind":"Name","value":"session"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"token"}},{"kind":"Field","name":{"kind":"Name","value":"tokenType"}},{"kind":"Field","name":{"kind":"Name","value":"expiresAt"}},{"kind":"Field","name":{"kind":"Name","value":"principal"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"userId"}},{"kind":"Field","name":{"kind":"Name","value":"loginName"}},{"kind":"Field","name":{"kind":"Name","value":"displayName"}},{"kind":"Field","name":{"kind":"Name","value":"principalType"}},{"kind":"Field","name":{"kind":"Name","value":"roles"}},{"kind":"Field","name":{"kind":"Name","value":"applicantId"}},{"kind":"Field","name":{"kind":"Name","value":"analystId"}}]}}]}}]}}]}}]} as unknown as DocumentNode<ResumeApplicationMutation, ResumeApplicationMutationVariables>;
export const ApplicationDetailsDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"ApplicationDetails"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"applicationId"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"applicationDetails"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"applicationId"},"value":{"kind":"Variable","name":{"kind":"Name","value":"applicationId"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"applicationId"}},{"kind":"Field","name":{"kind":"Name","value":"personalDetails"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"givenName"}},{"kind":"Field","name":{"kind":"Name","value":"familyName"}},{"kind":"Field","name":{"kind":"Name","value":"dateOfBirth"}},{"kind":"Field","name":{"kind":"Name","value":"phone"}}]}},{"kind":"Field","name":{"kind":"Name","value":"addresses"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"addressLine1"}},{"kind":"Field","name":{"kind":"Name","value":"townCity"}},{"kind":"Field","name":{"kind":"Name","value":"postcode"}},{"kind":"Field","name":{"kind":"Name","value":"countryCode"}},{"kind":"Field","name":{"kind":"Name","value":"residentFrom"}},{"kind":"Field","name":{"kind":"Name","value":"isCurrent"}}]}},{"kind":"Field","name":{"kind":"Name","value":"income"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"annualIncomeMinor"}},{"kind":"Field","name":{"kind":"Name","value":"currencyCode"}},{"kind":"Field","name":{"kind":"Name","value":"sourceOfFundsCategory"}},{"kind":"Field","name":{"kind":"Name","value":"sourceOfFundsText"}}]}},{"kind":"Field","name":{"kind":"Name","value":"declarations"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"declarationType"}},{"kind":"Field","name":{"kind":"Name","value":"declarationVersion"}},{"kind":"Field","name":{"kind":"Name","value":"isAffirmed"}}]}},{"kind":"Field","name":{"kind":"Name","value":"eligibility"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"isEligible"}},{"kind":"Field","name":{"kind":"Name","value":"outcomeReasonCode"}}]}},{"kind":"Field","name":{"kind":"Name","value":"supportNeeds"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"supportNeedCategory"}},{"kind":"Field","name":{"kind":"Name","value":"consented"}},{"kind":"Field","name":{"kind":"Name","value":"revokedAt"}}]}}]}}]}}]} as unknown as DocumentNode<ApplicationDetailsQuery, ApplicationDetailsQueryVariables>;
export const SaveDetailsDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"SaveDetails"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"SaveDetailsInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"saveDetails"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"application"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"applicationReference"}},{"kind":"Field","name":{"kind":"Name","value":"lifecycleState"}},{"kind":"Field","name":{"kind":"Name","value":"version"}}]}},{"kind":"Field","name":{"kind":"Name","value":"eligibility"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"isEligible"}},{"kind":"Field","name":{"kind":"Name","value":"outcomeReasonCode"}}]}}]}}]}}]} as unknown as DocumentNode<SaveDetailsMutation, SaveDetailsMutationVariables>;
export const RecordSupportNeedDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"RecordSupportNeed"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"RecordSupportNeedInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"recordSupportNeed"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"marker"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"supportNeedCategory"}},{"kind":"Field","name":{"kind":"Name","value":"consented"}}]}}]}}]}}]} as unknown as DocumentNode<RecordSupportNeedMutation, RecordSupportNeedMutationVariables>;
export const LoginDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"Login"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"LoginInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"login"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"token"}},{"kind":"Field","name":{"kind":"Name","value":"tokenType"}},{"kind":"Field","name":{"kind":"Name","value":"expiresAt"}},{"kind":"Field","name":{"kind":"Name","value":"principal"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"userId"}},{"kind":"Field","name":{"kind":"Name","value":"loginName"}},{"kind":"Field","name":{"kind":"Name","value":"displayName"}},{"kind":"Field","name":{"kind":"Name","value":"principalType"}},{"kind":"Field","name":{"kind":"Name","value":"roles"}},{"kind":"Field","name":{"kind":"Name","value":"applicantId"}},{"kind":"Field","name":{"kind":"Name","value":"analystId"}}]}}]}}]}}]} as unknown as DocumentNode<LoginMutation, LoginMutationVariables>;
export const LogoutDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"Logout"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"logout"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"success"}}]}}]}}]} as unknown as DocumentNode<LogoutMutation, LogoutMutationVariables>;
export const MeDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"Me"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"me"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"userId"}},{"kind":"Field","name":{"kind":"Name","value":"loginName"}},{"kind":"Field","name":{"kind":"Name","value":"displayName"}},{"kind":"Field","name":{"kind":"Name","value":"principalType"}},{"kind":"Field","name":{"kind":"Name","value":"roles"}},{"kind":"Field","name":{"kind":"Name","value":"applicantId"}},{"kind":"Field","name":{"kind":"Name","value":"analystId"}}]}}]}}]} as unknown as DocumentNode<MeQuery, MeQueryVariables>;
export const DecisionsDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"Decisions"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"applicationId"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"decisions"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"applicationId"},"value":{"kind":"Variable","name":{"kind":"Name","value":"applicationId"}}},{"kind":"Argument","name":{"kind":"Name","value":"page"},"value":{"kind":"IntValue","value":"0"}},{"kind":"Argument","name":{"kind":"Name","value":"size"},"value":{"kind":"IntValue","value":"10"}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"items"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"outcome"}},{"kind":"Field","name":{"kind":"Name","value":"decidedAt"}},{"kind":"Field","name":{"kind":"Name","value":"basicAccountOffered"}},{"kind":"Field","name":{"kind":"Name","value":"declineReasons"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"reasonText"}},{"kind":"Field","name":{"kind":"Name","value":"displayOrder"}}]}},{"kind":"Field","name":{"kind":"Name","value":"basicAccountOffer"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"basicProductId"}},{"kind":"Field","name":{"kind":"Name","value":"offerStatus"}}]}}]}}]}}]}}]} as unknown as DocumentNode<DecisionsQuery, DecisionsQueryVariables>;
export const RunCustomerHelpDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"RunCustomerHelp"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"RunAdvisoryAgentInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"runAdvisoryAgent"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"run"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"outputText"}},{"kind":"Field","name":{"kind":"Name","value":"advisoryOnly"}}]}}]}}]}}]} as unknown as DocumentNode<RunCustomerHelpMutation, RunCustomerHelpMutationVariables>;
export const IdentityStatusDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"IdentityStatus"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"applicationId"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"identityStatus"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"applicationId"},"value":{"kind":"Variable","name":{"kind":"Name","value":"applicationId"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"applicationId"}},{"kind":"Field","name":{"kind":"Name","value":"applicationState"}},{"kind":"Field","name":{"kind":"Name","value":"verification"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"verificationResult"}},{"kind":"Field","name":{"kind":"Name","value":"verifiedAt"}},{"kind":"Field","name":{"kind":"Name","value":"method"}},{"kind":"Field","name":{"kind":"Name","value":"failureClassification"}}]}},{"kind":"Field","name":{"kind":"Name","value":"documents"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"documentType"}},{"kind":"Field","name":{"kind":"Name","value":"expiryDate"}},{"kind":"Field","name":{"kind":"Name","value":"validationStatus"}}]}},{"kind":"Field","name":{"kind":"Name","value":"biometric"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"enrolmentStatus"}}]}}]}}]}}]} as unknown as DocumentNode<IdentityStatusQuery, IdentityStatusQueryVariables>;
export const SetPasscodeDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"SetPasscode"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"SetPasscodeInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"setPasscode"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"success"}}]}}]}}]} as unknown as DocumentNode<SetPasscodeMutation, SetPasscodeMutationVariables>;
export const VerifyPasscodeDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"VerifyPasscode"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"VerifyPasscodeInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"verifyPasscode"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"success"}}]}}]}}]} as unknown as DocumentNode<VerifyPasscodeMutation, VerifyPasscodeMutationVariables>;
export const EnrolBiometricDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"EnrolBiometric"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"EnrolBiometricInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"enrolBiometric"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"biometric"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"enrolmentStatus"}}]}}]}}]}}]} as unknown as DocumentNode<EnrolBiometricMutation, EnrolBiometricMutationVariables>;
export const StartIdentityCheckDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"StartIdentityCheck"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"StartIdentityCheckInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"startIdentityCheck"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"receipt"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"workItemId"}},{"kind":"Field","name":{"kind":"Name","value":"workStatus"}},{"kind":"Field","name":{"kind":"Name","value":"applicationState"}}]}}]}}]}}]} as unknown as DocumentNode<StartIdentityCheckMutation, StartIdentityCheckMutationVariables>;
export const SubmitFallbackDocumentDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"SubmitFallbackDocument"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"SubmitFallbackDocumentInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"submitFallbackDocument"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"document"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"documentType"}},{"kind":"Field","name":{"kind":"Name","value":"expiryDate"}},{"kind":"Field","name":{"kind":"Name","value":"validationStatus"}}]}},{"kind":"Field","name":{"kind":"Name","value":"receipt"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"workItemId"}},{"kind":"Field","name":{"kind":"Name","value":"workStatus"}},{"kind":"Field","name":{"kind":"Name","value":"applicationState"}}]}}]}}]}}]} as unknown as DocumentNode<SubmitFallbackDocumentMutation, SubmitFallbackDocumentMutationVariables>;
export const ProductsDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"Products"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"products"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"page"},"value":{"kind":"IntValue","value":"0"}},{"kind":"Argument","name":{"kind":"Name","value":"size"},"value":{"kind":"IntValue","value":"20"}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"items"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"productCode"}},{"kind":"Field","name":{"kind":"Name","value":"productType"}},{"kind":"Field","name":{"kind":"Name","value":"displayName"}},{"kind":"Field","name":{"kind":"Name","value":"summaryText"}},{"kind":"Field","name":{"kind":"Name","value":"rateDescription"}},{"kind":"Field","name":{"kind":"Name","value":"rateBasisPoints"}},{"kind":"Field","name":{"kind":"Name","value":"accessTermsText"}}]}}]}}]}}]} as unknown as DocumentNode<ProductsQuery, ProductsQueryVariables>;
export const EligibilityRequirementsDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"EligibilityRequirements"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"productId"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"eligibilityRequirements"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"productId"},"value":{"kind":"Variable","name":{"kind":"Name","value":"productId"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"productId"}},{"kind":"Field","name":{"kind":"Name","value":"rulesetVersionLabel"}},{"kind":"Field","name":{"kind":"Name","value":"declarations"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"declarationType"}},{"kind":"Field","name":{"kind":"Name","value":"declarationVersion"}},{"kind":"Field","name":{"kind":"Name","value":"text"}}]}},{"kind":"Field","name":{"kind":"Name","value":"sourceOfFundsCategories"}}]}}]}}]} as unknown as DocumentNode<EligibilityRequirementsQuery, EligibilityRequirementsQueryVariables>;
export const ReferralQueueDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"ReferralQueue"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"referralQueue"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"page"},"value":{"kind":"IntValue","value":"0"}},{"kind":"Argument","name":{"kind":"Name","value":"size"},"value":{"kind":"IntValue","value":"50"}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"totalCount"}},{"kind":"Field","name":{"kind":"Name","value":"items"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"caseReference"}},{"kind":"Field","name":{"kind":"Name","value":"trigger"}},{"kind":"Field","name":{"kind":"Name","value":"caseStatus"}},{"kind":"Field","name":{"kind":"Name","value":"decisionTargetAt"}},{"kind":"Field","name":{"kind":"Name","value":"currentAnalystId"}},{"kind":"Field","name":{"kind":"Name","value":"application"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"applicationReference"}}]}}]}}]}}]}}]} as unknown as DocumentNode<ReferralQueueQuery, ReferralQueueQueryVariables>;
export const ReferralCaseDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"ReferralCase"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"id"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"referralCase"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"id"},"value":{"kind":"Variable","name":{"kind":"Name","value":"id"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"case"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"caseReference"}},{"kind":"Field","name":{"kind":"Name","value":"applicationId"}},{"kind":"Field","name":{"kind":"Name","value":"trigger"}},{"kind":"Field","name":{"kind":"Name","value":"caseStatus"}},{"kind":"Field","name":{"kind":"Name","value":"decisionTargetAt"}},{"kind":"Field","name":{"kind":"Name","value":"currentAnalystId"}},{"kind":"Field","name":{"kind":"Name","value":"consentedVulnerabilityMarker"}},{"kind":"Field","name":{"kind":"Name","value":"version"}}]}},{"kind":"Field","name":{"kind":"Name","value":"application"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"applicationReference"}},{"kind":"Field","name":{"kind":"Name","value":"product"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"displayName"}}]}}]}},{"kind":"Field","name":{"kind":"Name","value":"identity"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"verificationResult"}}]}},{"kind":"Field","name":{"kind":"Name","value":"eligibility"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"isEligible"}},{"kind":"Field","name":{"kind":"Name","value":"basicAccountEligible"}}]}},{"kind":"Field","name":{"kind":"Name","value":"supportNeeds"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"supportNeedCategory"}},{"kind":"Field","name":{"kind":"Name","value":"consented"}},{"kind":"Field","name":{"kind":"Name","value":"revokedAt"}}]}},{"kind":"Field","name":{"kind":"Name","value":"vulnerabilityReviews"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"vulnerabilityMarkerId"}},{"kind":"Field","name":{"kind":"Name","value":"reviewOutcome"}}]}},{"kind":"Field","name":{"kind":"Name","value":"decisions"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"outcome"}}]}},{"kind":"Field","name":{"kind":"Name","value":"screening"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"results"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"screeningType"}},{"kind":"Field","name":{"kind":"Name","value":"matchOutcome"}}]}},{"kind":"Field","name":{"kind":"Name","value":"risk"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"riskRating"}}]}}]}}]}}]}}]} as unknown as DocumentNode<ReferralCaseQuery, ReferralCaseQueryVariables>;
export const AssignReferralCaseDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"AssignReferralCase"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"AssignReferralCaseInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"assignReferralCase"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"detail"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"case"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"caseStatus"}},{"kind":"Field","name":{"kind":"Name","value":"currentAnalystId"}},{"kind":"Field","name":{"kind":"Name","value":"version"}}]}}]}}]}}]}}]} as unknown as DocumentNode<AssignReferralCaseMutation, AssignReferralCaseMutationVariables>;
export const RecordVulnerabilityReviewDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"RecordVulnerabilityReview"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"RecordVulnerabilityReviewInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"recordVulnerabilityReview"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"review"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"vulnerabilityMarkerId"}},{"kind":"Field","name":{"kind":"Name","value":"reviewOutcome"}}]}}]}}]}}]} as unknown as DocumentNode<RecordVulnerabilityReviewMutation, RecordVulnerabilityReviewMutationVariables>;
export const DecideReferralDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"DecideReferral"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"DecideReferralInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"decideReferral"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"decision"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"outcome"}}]}},{"kind":"Field","name":{"kind":"Name","value":"case"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"caseStatus"}},{"kind":"Field","name":{"kind":"Name","value":"version"}}]}},{"kind":"Field","name":{"kind":"Name","value":"application"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"lifecycleState"}}]}}]}}]}}]} as unknown as DocumentNode<DecideReferralMutation, DecideReferralMutationVariables>;
export const RunReferralSummaryDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"RunReferralSummary"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"RunAdvisoryAgentInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"runAdvisoryAgent"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"run"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"outputText"}},{"kind":"Field","name":{"kind":"Name","value":"citedSource"}},{"kind":"Field","name":{"kind":"Name","value":"startedAt"}},{"kind":"Field","name":{"kind":"Name","value":"advisoryOnly"}}]}}]}}]}}]} as unknown as DocumentNode<RunReferralSummaryMutation, RunReferralSummaryMutationVariables>;
export const ApplicationStatusDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"ApplicationStatus"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"applicationId"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"applicationStatus"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"applicationId"},"value":{"kind":"Variable","name":{"kind":"Name","value":"applicationId"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"applicationId"}},{"kind":"Field","name":{"kind":"Name","value":"applicationReference"}},{"kind":"Field","name":{"kind":"Name","value":"lifecycleState"}},{"kind":"Field","name":{"kind":"Name","value":"statusLabel"}},{"kind":"Field","name":{"kind":"Name","value":"identityProgress"}},{"kind":"Field","name":{"kind":"Name","value":"checksProgress"}},{"kind":"Field","name":{"kind":"Name","value":"referralOpen"}},{"kind":"Field","name":{"kind":"Name","value":"replyBy"}},{"kind":"Field","name":{"kind":"Name","value":"checksDelayed"}},{"kind":"Field","name":{"kind":"Name","value":"lastUpdatedAt"}}]}}]}}]} as unknown as DocumentNode<ApplicationStatusQuery, ApplicationStatusQueryVariables>;
export const StatusOverviewDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"StatusOverview"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"id"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}},{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"applicationId"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"application"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"id"},"value":{"kind":"Variable","name":{"kind":"Name","value":"id"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"applicationReference"}},{"kind":"Field","name":{"kind":"Name","value":"startedAt"}},{"kind":"Field","name":{"kind":"Name","value":"lifecycleState"}},{"kind":"Field","name":{"kind":"Name","value":"product"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"displayName"}}]}}]}},{"kind":"Field","name":{"kind":"Name","value":"applicationDetails"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"applicationId"},"value":{"kind":"Variable","name":{"kind":"Name","value":"applicationId"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"applicationId"}},{"kind":"Field","name":{"kind":"Name","value":"supportNeeds"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"supportNeedCategory"}},{"kind":"Field","name":{"kind":"Name","value":"consented"}},{"kind":"Field","name":{"kind":"Name","value":"revokedAt"}}]}}]}}]}}]} as unknown as DocumentNode<StatusOverviewQuery, StatusOverviewQueryVariables>;
export const TermsOverviewDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"TermsOverview"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"id"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"application"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"id"},"value":{"kind":"Variable","name":{"kind":"Name","value":"id"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"applicationReference"}},{"kind":"Field","name":{"kind":"Name","value":"lifecycleState"}},{"kind":"Field","name":{"kind":"Name","value":"version"}},{"kind":"Field","name":{"kind":"Name","value":"productId"}},{"kind":"Field","name":{"kind":"Name","value":"product"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"displayName"}},{"kind":"Field","name":{"kind":"Name","value":"rateDescription"}},{"kind":"Field","name":{"kind":"Name","value":"accessTermsText"}}]}}]}}]}}]} as unknown as DocumentNode<TermsOverviewQuery, TermsOverviewQueryVariables>;
export const CurrentTermsDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"CurrentTerms"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"productId"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"currentTerms"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"productId"},"value":{"kind":"Variable","name":{"kind":"Name","value":"productId"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"termsVersionId"}},{"kind":"Field","name":{"kind":"Name","value":"productId"}},{"kind":"Field","name":{"kind":"Name","value":"versionNumber"}},{"kind":"Field","name":{"kind":"Name","value":"effectiveFrom"}},{"kind":"Field","name":{"kind":"Name","value":"termsArtifactReference"}},{"kind":"Field","name":{"kind":"Name","value":"disclosures"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"disclosureVersionId"}},{"kind":"Field","name":{"kind":"Name","value":"disclosureKind"}},{"kind":"Field","name":{"kind":"Name","value":"title"}},{"kind":"Field","name":{"kind":"Name","value":"versionLabel"}},{"kind":"Field","name":{"kind":"Name","value":"displayOrder"}},{"kind":"Field","name":{"kind":"Name","value":"isRequired"}}]}}]}}]}}]} as unknown as DocumentNode<CurrentTermsQuery, CurrentTermsQueryVariables>;
export const AcceptTermsDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"AcceptTerms"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"AcceptTermsInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"acceptTerms"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"consent"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"termsVersionId"}},{"kind":"Field","name":{"kind":"Name","value":"termsAccepted"}},{"kind":"Field","name":{"kind":"Name","value":"marketingOptIn"}}]}}]}}]}}]} as unknown as DocumentNode<AcceptTermsMutation, AcceptTermsMutationVariables>;
export const PayeesDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"Payees"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"applicationId"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"payees"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"applicationId"},"value":{"kind":"Variable","name":{"kind":"Name","value":"applicationId"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"payeeName"}},{"kind":"Field","name":{"kind":"Name","value":"maskedAccountValue"}},{"kind":"Field","name":{"kind":"Name","value":"payeeStatus"}},{"kind":"Field","name":{"kind":"Name","value":"linked"}},{"kind":"Field","name":{"kind":"Name","value":"copResult"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"resultStatus"}},{"kind":"Field","name":{"kind":"Name","value":"matchClassification"}}]}}]}}]}}]} as unknown as DocumentNode<PayeesQuery, PayeesQueryVariables>;
export const SubmitPayeeDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"SubmitPayee"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"SubmitPayeeInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"submitPayee"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"linked"}},{"kind":"Field","name":{"kind":"Name","value":"payee"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"payeeName"}},{"kind":"Field","name":{"kind":"Name","value":"maskedAccountValue"}},{"kind":"Field","name":{"kind":"Name","value":"payeeStatus"}},{"kind":"Field","name":{"kind":"Name","value":"linked"}},{"kind":"Field","name":{"kind":"Name","value":"copResult"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"resultStatus"}},{"kind":"Field","name":{"kind":"Name","value":"matchClassification"}}]}}]}}]}}]}}]} as unknown as DocumentNode<SubmitPayeeMutation, SubmitPayeeMutationVariables>;
export const SubmitFundingDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"SubmitFunding"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"SubmitFundingInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"submitFunding"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"funding"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"amountMinor"}},{"kind":"Field","name":{"kind":"Name","value":"fundingStatus"}}]}}]}}]}}]} as unknown as DocumentNode<SubmitFundingMutation, SubmitFundingMutationVariables>;
export const OpeningReadinessDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"OpeningReadiness"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"applicationId"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"openingReadiness"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"applicationId"},"value":{"kind":"Variable","name":{"kind":"Name","value":"applicationId"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"applicationId"}},{"kind":"Field","name":{"kind":"Name","value":"lifecycleState"}},{"kind":"Field","name":{"kind":"Name","value":"openingAllowed"}},{"kind":"Field","name":{"kind":"Name","value":"gates"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"gate"}},{"kind":"Field","name":{"kind":"Name","value":"passed"}},{"kind":"Field","name":{"kind":"Name","value":"reason"}}]}}]}}]}}]} as unknown as DocumentNode<OpeningReadinessQuery, OpeningReadinessQueryVariables>;
export const RequestAccountOpeningDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"mutation","name":{"kind":"Name","value":"RequestAccountOpening"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"input"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"RequestAccountOpeningInput"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"requestAccountOpening"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"input"},"value":{"kind":"Variable","name":{"kind":"Name","value":"input"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"failingGates"}},{"kind":"Field","name":{"kind":"Name","value":"receipt"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"workItemId"}},{"kind":"Field","name":{"kind":"Name","value":"workStatus"}}]}}]}}]}}]} as unknown as DocumentNode<RequestAccountOpeningMutation, RequestAccountOpeningMutationVariables>;
export const AccountDocument = {"kind":"Document","definitions":[{"kind":"OperationDefinition","operation":"query","name":{"kind":"Name","value":"Account"},"variableDefinitions":[{"kind":"VariableDefinition","variable":{"kind":"Variable","name":{"kind":"Name","value":"applicationId"}},"type":{"kind":"NonNullType","type":{"kind":"NamedType","name":{"kind":"Name","value":"ID"}}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"account"},"arguments":[{"kind":"Argument","name":{"kind":"Name","value":"applicationId"},"value":{"kind":"Variable","name":{"kind":"Name","value":"applicationId"}}}],"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"accountStatus"}},{"kind":"Field","name":{"kind":"Name","value":"openedAt"}},{"kind":"Field","name":{"kind":"Name","value":"identifiers"},"selectionSet":{"kind":"SelectionSet","selections":[{"kind":"Field","name":{"kind":"Name","value":"id"}},{"kind":"Field","name":{"kind":"Name","value":"identifierType"}},{"kind":"Field","name":{"kind":"Name","value":"maskedValue"}},{"kind":"Field","name":{"kind":"Name","value":"identifierStatus"}}]}}]}}]}}]} as unknown as DocumentNode<AccountQuery, AccountQueryVariables>;