import { expect, test } from './_pipeline_guard';
import { loginThroughForm } from './support/login';
import { readDevEnv } from './support/seed';

const password = readDevEnv().APP_SEED_PASSWORD;

test('applicant signs in, sets a passcode, sees the expired-document error and starts the identity check', async ({ page }) => {
  await loginThroughForm(page, { loginName: 'chloe.evans@demo.local', password });
  await page.goto('/');
  await page.getByRole('heading', { name: 'Welcome back' }).locator('xpath=ancestor::section[1]').getByRole('button', { name: 'Resume this application' }).click();
  await expect(page).toHaveURL(/\/apply\/[^/]+\/details$/);
  const applicationId = /\/apply\/([^/]+)\/details/.exec(page.url())?.[1] ?? '';
  await page.goto(`/apply/${applicationId}/identity`);

  await expect(page.getByRole('heading', { name: 'Confirm who you are' })).toBeVisible();
  await expect(page.getByText('You are signed in as chloe.evans@demo.local.')).toBeVisible();

  await page.getByLabel('Create a passcode').fill('482915');
  await page.getByLabel('Confirm your passcode').fill('482915');
  await page.getByLabel('Confirm your passcode').blur();
  await expect(page.getByText('Passcode set', { exact: true })).toBeVisible();

  await page.getByLabel('Expiry date').fill('12 2023');
  await page.getByRole('button', { name: 'Submit document' }).click();
  await expect(page.getByText('Error: this document has expired. Enter a valid date or choose another document.')).toBeVisible();

  await page.getByRole('button', { name: 'Start identity check' }).click();
  const statusCard = page.getByRole('heading', { name: 'Your identity status' }).locator('xpath=ancestor::section[1]');
  await expect(statusCard.getByText('Identity pending')).toBeVisible();
});
