import { expect, test } from './_pipeline_guard';
import { loginThroughForm } from './support/login';
import { readDevEnv } from './support/seed';

const password = readDevEnv().APP_SEED_PASSWORD;

test('applicant fixes an invalid postcode, saves, and reaches identity with Details captured', async ({ page }) => {
  await loginThroughForm(page, { loginName: 'ben.carter@demo.local', password });
  await page.goto('/');
  await page.getByRole('heading', { name: 'Welcome back' }).locator('xpath=ancestor::section[1]').getByRole('button', { name: 'Resume this application' }).click();
  await expect(page).toHaveURL(/\/apply\/[^/]+\/details$/);
  const applicationId = /\/apply\/([^/]+)\/details/.exec(page.url())?.[1] ?? '';

  await page.getByLabel('First name').fill('Ben');
  await page.getByLabel('Last name').fill('Carter');
  await page.getByLabel('Date of birth').fill('14 06 1994');
  await page.getByLabel('Mobile number').fill('07700 900123');
  await page.getByLabel('Address line 1').fill('14 Mill Lane');
  await page.getByLabel('Town or city').fill('Leeds');
  await page.getByLabel('Postcode').fill('LS1');
  await page.getByLabel('Living here since').fill('03 2021');
  await page.getByLabel('Annual income before tax (GBP)').fill('32,000');
  await page.getByLabel('I am opening this account for myself, and not on behalf of anyone else.').check();
  await page.getByLabel('I am resident in the UK for tax purposes only.').check();
  await page.getByLabel('The information I have given is accurate and complete.').check();
  await page.getByRole('button', { name: 'Save and continue' }).click();

  await expect(page.getByRole('alert').filter({ hasText: 'to fix before you can continue' })).toBeVisible();
  await expect(page.getByText('Error: enter a full UK postcode, for example LS1 4AP')).toBeVisible();
  await expect(page.getByLabel('Postcode')).toHaveAttribute('aria-invalid', 'true');

  await page.getByLabel('Postcode').fill('LS1 4AP');
  await page.getByRole('button', { name: 'Save and continue' }).click();

  const summary = page.getByRole('heading', { name: 'Your application' }).locator('xpath=ancestor::section[1]');
  await expect(summary.getByText('Details captured')).toBeVisible();
  await expect(page).toHaveURL(new RegExp(`/apply/${applicationId}/identity$`));
});
