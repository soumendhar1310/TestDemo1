import { expect, test } from './_pipeline_guard';
import { loginThroughForm } from './support/login';
import { readDevEnv } from './support/seed';

const password = readDevEnv().APP_SEED_PASSWORD;

test('applicant accepts terms, passes the name check and opens the account', async ({ page }) => {
  await loginThroughForm(page, { loginName: 'jonas.weber@demo.local', password });
  await page.goto('/');
  await page.getByRole('heading', { name: 'Welcome back' }).locator('xpath=ancestor::section[1]').getByRole('button', { name: 'Resume this application' }).click();
  await expect(page).toHaveURL(/\/apply\/[^/]+\/details$/);
  const id = /\/apply\/([^/]+)\/details/.exec(page.url())?.[1] ?? '';
  await page.goto(`/apply/${id}/terms`);

  await expect(page.getByRole('heading', { name: 'Review your terms and open your account' })).toBeVisible();
  await expect(page.getByText(/terms, version 3\.2/).first()).toBeVisible({ timeout: 20_000 });
  const open = page.getByRole('button', { name: 'Open my account' });
  await expect(open).toHaveAttribute('aria-disabled', 'true');

  await page.getByLabel(/I have read and I accept the/).check();
  await page.getByLabel('No, do not contact me about offers').check();
  await page.getByRole('button', { name: 'Save my choices' }).click();
  await expect(page.getByText('Your terms and choice are saved.')).toBeVisible();

  const name = page.getByLabel('Name on the account');
  const exact = 'Jonas Weber';
  await name.fill('Jonas Webber');
  await page.getByLabel('Sort code').fill('00-00-01');
  await page.getByLabel('Account number').fill('87654321');
  await page.getByLabel('First deposit (GBP)').fill('100.00');
  await page.getByRole('button', { name: 'Check the name' }).click();
  await expect(page.getByText('Name check result: close match.')).toBeVisible();
  await expect(open).toHaveAttribute('aria-disabled', 'true');

  await name.fill(exact);
  await page.getByRole('button', { name: 'Check the name again' }).click();
  await expect(page.getByText('Name check result: match.')).toBeVisible();
  await expect(open).toHaveAttribute('aria-disabled', 'false');

  await open.click();
  const opened = page.getByRole('heading', { name: 'Your account is open' }).locator('xpath=ancestor::section[1]');
  await expect(opened).toBeVisible({ timeout: 20_000 });
  await expect(opened.getByText('Account opened')).toBeVisible();
  await expect(opened.getByText(/^\*+.*\d{2}$|\*\*-\*\*-\d{2}/).first()).toBeVisible();
  await expect(opened.getByText(/\*{4}\d{4}/)).toBeVisible();
});
