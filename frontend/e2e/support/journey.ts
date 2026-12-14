import { expect, type Page } from '@playwright/test';

export interface Newcomer {
  givenName: string;
  familyName: string;
  email: string;
  password: string;
}

/** A unique applicant per run, so the journeys never collide with seeded personas or with each other. */
export function newcomer(prefix: string): Newcomer {
  return { givenName: 'Journey', familyName: 'Tester', email: `${prefix}.${Date.now()}@demo.local`, password: 'Journey-Pass-2024!' };
}

/** Registers on the ProductsPage and starts the named account; ends on the details page. */
export async function registerAndStart(page: Page, who: Newcomer, productName: string): Promise<string> {
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'Choose the account that suits you' })).toBeVisible();
  await page.getByLabel(new RegExp(productName)).check();
  await page.getByLabel('Given name').fill(who.givenName);
  await page.getByLabel('Family name').fill(who.familyName);
  await page.getByLabel('Email address').fill(who.email);
  await page.getByLabel('Password', { exact: true }).fill(who.password);
  await page.getByRole('button', { name: 'Start my application' }).click();
  await expect(page).toHaveURL(/\/apply\/[^/]+\/details$/);
  return /\/apply\/([^/]+)\/details/.exec(page.url())?.[1] ?? '';
}

/** Completes the details form with valid data. */
export async function completeDetails(page: Page, who: Newcomer, applicationId: string): Promise<void> {
  await page.getByLabel('First name').fill(who.givenName);
  await page.getByLabel('Last name').fill(who.familyName);
  await page.getByLabel('Date of birth').fill('14 06 1994');
  await page.getByLabel('Mobile number').fill('07700 900123');
  await page.getByLabel('Address line 1').fill('14 Mill Lane');
  await page.getByLabel('Town or city').fill('Leeds');
  await page.getByLabel('Postcode').fill('LS1 4AP');
  await page.getByLabel('Living here since').fill('03 2021');
  await page.getByLabel('Annual income before tax (GBP)').fill('32,000');
  await page.getByLabel('I am opening this account for myself, and not on behalf of anyone else.').check();
  await page.getByLabel('I am resident in the UK for tax purposes only.').check();
  await page.getByLabel('The information I have given is accurate and complete.').check();
  await page.getByRole('button', { name: 'Save and continue' }).click();
  await expect(page).toHaveURL(new RegExp(`/apply/${applicationId}/identity$`));
}

/** Sets a passcode and starts the identity check (the sandbox answers PASSED for an ordinary address). */
export async function setPasscodeAndStartIdentity(page: Page): Promise<void> {
  await expect(page.getByRole('heading', { name: 'Confirm who you are' })).toBeVisible();
  await page.getByLabel('Create a passcode').fill('482915');
  await page.getByLabel('Confirm your passcode').fill('482915');
  await page.getByLabel('Confirm your passcode').blur();
  await expect(page.getByText('Passcode set', { exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Start identity check' }).click();
}

/** Reads the signed-in applicant's session token the way the app stores it. */
export function readToken(page: Page): Promise<string> {
  return page.evaluate(() => (JSON.parse(sessionStorage.getItem('onboarding.auth.token') ?? '{}') as { token?: string }).token ?? '');
}
