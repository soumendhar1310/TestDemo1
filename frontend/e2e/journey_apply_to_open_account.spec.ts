import { expect, test } from './_pipeline_guard';
import { completeDetails, newcomer, registerAndStart, setPasscodeAndStartIdentity } from './support/journey';

test('visitor registers, is approved automatically, accepts terms, funds and opens the account', async ({ page }) => {
  test.setTimeout(150_000);
  const who = newcomer('journey');

  // FR-001: register on the products page and start the Easy Access Saver.
  const applicationId = await registerAndStart(page, who, 'Easy Access Saver');
  const summary = page.getByRole('heading', { name: 'Your application' }).locator('xpath=ancestor::section[1]');
  await expect(summary).toContainText('Easy Access Saver');

  // FR-002: details, then FR-003: passcode and identity check, which starts without any extra navigation.
  await completeDetails(page, who, applicationId);
  await setPasscodeAndStartIdentity(page);

  // FR-004 / FR-005: the status page follows the backend until screening completes and approval is automatic.
  await expect(page).toHaveURL(new RegExp(`/apply/${applicationId}/status$`), { timeout: 60_000 });
  await expect(page.getByRole('heading', { name: 'Your application has been approved' })).toBeVisible({ timeout: 90_000 });
  await page.getByRole('link', { name: 'Go on to terms and opening' }).click();

  // FR-006: terms, the name check and opening.
  await expect(page).toHaveURL(new RegExp(`/apply/${applicationId}/terms$`));
  await expect(page.getByRole('heading', { name: 'Review your terms and open your account' })).toBeVisible();
  await expect(page.getByText(/terms, version 3\.2/).first()).toBeVisible({ timeout: 20_000 });
  const open = page.getByRole('button', { name: 'Open my account' });
  await expect(open).toHaveAttribute('aria-disabled', 'true');

  await page.getByLabel(/I have read and I accept the/).check();
  await page.getByLabel('No, do not contact me about offers').check();
  await page.getByRole('button', { name: 'Save my choices' }).click();
  await expect(page.getByText('Your terms and choice are saved.')).toBeVisible();

  await page.getByLabel('Name on the account').fill(`${who.givenName} ${who.familyName}`);
  await page.getByLabel('Sort code').fill('00-00-01');
  await page.getByLabel('Account number').fill('87654321');
  await page.getByLabel('First deposit (GBP)').fill('100.00');
  await page.getByRole('button', { name: 'Check the name' }).click();
  await expect(page.getByText('Name check result: match.')).toBeVisible();
  await expect(open).toHaveAttribute('aria-disabled', 'false');

  await open.click();
  const opened = page.getByRole('heading', { name: 'Your account is open' }).locator('xpath=ancestor::section[1]');
  await expect(opened).toBeVisible({ timeout: 30_000 });
  await expect(opened.getByText('Account opened')).toBeVisible();
  // The identifiers come from the backend and are shown masked.
  await expect(opened.getByText(/\*+.*\d{2}$|\*\*-\*\*-\d{2}/).first()).toBeVisible();
  await expect(opened.getByText(/\*{4}\d{4}/)).toBeVisible();
});
