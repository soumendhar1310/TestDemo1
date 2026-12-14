import type { FieldIssue } from './errors';

export interface DeclarationCopy {
  declarationType: string;
  declarationVersion: string;
  text: string;
  /** Short wording for the error summary. */
  summary: string;
}

export const FALLBACK_DECLARATIONS: DeclarationCopy[] = [
  { declarationType: 'OWN_BEHALF', declarationVersion: '1.0', text: 'I am opening this account for myself, and not on behalf of anyone else.', summary: 'confirm you are opening this account for yourself' },
  { declarationType: 'UK_TAX_RESIDENT', declarationVersion: '1.0', text: 'I am resident in the UK for tax purposes only.', summary: 'confirm the tax residency statement' },
  { declarationType: 'INFORMATION_ACCURATE', declarationVersion: '1.0', text: 'The information I have given is accurate and complete.', summary: 'confirm the information is accurate and complete' },
];

const SUMMARY_BY_TYPE = new Map(FALLBACK_DECLARATIONS.map((d) => [d.declarationType, d.summary]));

export function toDeclarationDefs(fromEngine: { declarationType: string; declarationVersion: string; text: string }[] | undefined | null): DeclarationCopy[] {
  if (!fromEngine || fromEngine.length === 0) return FALLBACK_DECLARATIONS;
  return fromEngine.map((d) => ({ ...d, summary: SUMMARY_BY_TYPE.get(d.declarationType) ?? 'confirm this statement' }));
}

export const FALLBACK_SOURCES = ['SALARY', 'SAVINGS', 'PENSION', 'GIFT_OR_INHERITANCE'];

const SOURCE_LABELS: Record<string, string> = {
  SALARY: 'Salary from employment',
  SAVINGS: 'Savings',
  PENSION: 'Pension',
  GIFT_OR_INHERITANCE: 'Gift or inheritance',
};

export function sourceLabel(code: string): string {
  return SOURCE_LABELS[code] ?? code.charAt(0) + code.slice(1).toLowerCase().replace(/_/g, ' ');
}

export type SupportKey = 'LARGE_PRINT' | 'EXTRA_DECISION_TIME' | 'NAMED_CONTACT';

export interface DetailsForm {
  ukResident: boolean;
  existingCustomer: boolean;
  title: string;
  givenName: string;
  familyName: string;
  dob: string;
  phone: string;
  addressLine1: string;
  town: string;
  postcode: string;
  since: string;
  annualIncome: string;
  sourceOfFunds: string;
  sourceText: string;
  declarations: Record<string, boolean>;
  support: Record<SupportKey, boolean>;
  supportConsent: boolean;
}

export const EMPTY_FORM: DetailsForm = {
  ukResident: true,
  existingCustomer: false,
  title: 'Ms',
  givenName: '',
  familyName: '',
  dob: '',
  phone: '',
  addressLine1: '',
  town: '',
  postcode: '',
  since: '',
  annualIncome: '',
  sourceOfFunds: 'SALARY',
  sourceText: '',
  declarations: {},
  support: { LARGE_PRINT: false, EXTRA_DECISION_TIME: false, NAMED_CONTACT: false },
  supportConsent: false,
};

export interface SectionProps {
  form: DetailsForm;
  set: (patch: Partial<DetailsForm>) => void;
  errors: Record<string, string>;
}

/** Field id -> label used in the error summary. */
export const FIELD_LABELS: Record<string, string> = {
  'uk-yes': 'Eligibility',
  'ex-yes': 'Eligibility',
  first: 'First name',
  last: 'Last name',
  dob: 'Date of birth',
  phone: 'Mobile number',
  addr1: 'Address line 1',
  town: 'Town or city',
  postcode: 'Postcode',
  since: 'Living here since',
  income: 'Annual income',
  sof: 'Source of funds',
  's-consent': 'Support',
};

export function declarationId(index: number): string {
  return `declare-${index}`;
}

/** Maps a backend field path onto the id of the control that owns it. */
export function fieldIdFor(path: string, defs: DeclarationCopy[]): string | null {
  if (path.startsWith('eligibilityAnswers.EXISTING_CUSTOMER')) return 'ex-yes';
  if (path.startsWith('eligibilityAnswers')) return 'uk-yes';
  if (path.startsWith('declarations.')) {
    const type = path.slice('declarations.'.length);
    const index = defs.findIndex((d) => d.declarationType === type);
    return index >= 0 ? declarationId(index) : null;
  }
  const direct: [string, string][] = [
    ['personalDetails.givenName', 'first'],
    ['personalDetails.familyName', 'last'],
    ['personalDetails.dateOfBirth', 'dob'],
    ['personalDetails.phone', 'phone'],
    ['income.annualIncomeMinor', 'income'],
    ['income.sourceOfFundsCategory', 'sof'],
    ['income.currencyCode', 'income'],
    ['income', 'income'],
  ];
  for (const [prefix, id] of direct) if (path.startsWith(prefix)) return id;
  const address = /^addresses(?:\[\d+\])?\.?(.*)$/.exec(path);
  if (address) {
    const leaf = address[1];
    if (leaf.startsWith('addressLine1')) return 'addr1';
    if (leaf.startsWith('townCity')) return 'town';
    if (leaf.startsWith('postcode')) return 'postcode';
    return 'since';
  }
  return null;
}

/** The backend's message, rewritten to the wireframe's wording where the wireframe fixes it. */
export function messageFor(id: string, issue: FieldIssue): string {
  if (id === 'postcode') return 'enter a full UK postcode, for example LS1 4AP';
  if (id.startsWith('declare-')) return 'tick this box to confirm, or tell us if it is not true';
  const text = issue.message.trim();
  if (!text) return 'check this answer';
  return text.charAt(0).toLowerCase() + text.slice(1).replace(/\.$/, '');
}

/** "27 03 1990" (or 27/03/1990, 27-03-1990) -> "1990-03-27"; null when it does not parse. */
export function parseDayMonthYear(text: string): string | null {
  const m = /^\s*(\d{1,2})[\s/.-]+(\d{1,2})[\s/.-]+(\d{4})\s*$/.exec(text);
  if (!m) return null;
  const [d, mo, y] = [Number(m[1]), Number(m[2]), Number(m[3])];
  const date = new Date(Date.UTC(y, mo - 1, d));
  if (date.getUTCFullYear() !== y || date.getUTCMonth() !== mo - 1 || date.getUTCDate() !== d) return null;
  return `${y}-${String(mo).padStart(2, '0')}-${String(d).padStart(2, '0')}`;
}

/** "03 2021" -> "2021-03-01"; null when it does not parse. */
export function parseMonthYear(text: string): string | null {
  const m = /^\s*(\d{1,2})[\s/.-]+(\d{4})\s*$/.exec(text);
  if (!m) return null;
  const mo = Number(m[1]);
  if (mo < 1 || mo > 12) return null;
  return `${m[2]}-${String(mo).padStart(2, '0')}-01`;
}

export function isoToDayMonthYear(iso: string): string {
  const [y, m, d] = iso.split('-');
  return y && m && d ? `${d} ${m} ${y}` : iso;
}

export function isoToMonthYear(iso: string): string {
  const [y, m] = iso.split('-');
  return y && m ? `${m} ${y}` : iso;
}

/** "32,000" or "32000.50" -> minor units (pence); null when it is not a non-negative amount. */
export function parseMoneyToMinor(text: string): number | null {
  const cleaned = text.replace(/[£,\s]/g, '');
  if (!/^\d+(\.\d{1,2})?$/.test(cleaned)) return null;
  return Math.round(Number(cleaned) * 100);
}
