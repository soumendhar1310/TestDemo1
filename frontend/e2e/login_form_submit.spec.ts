import { expect, test } from './_pipeline_guard';
import { seed } from './support/seed';

test('analyst opens a protected page, signs in through the form and lands back on it', async ({ page }) => {
  await page.goto('/analyst/queue');
  await expect(page).toHaveURL(/\/login/);

  await page.getByLabel('Login name').fill(seed.analyst.loginName);
  await page.getByLabel('Password').fill(seed.analyst.password);
  await page.getByRole('button', { name: 'Sign in' }).click();

  await expect(page).not.toHaveURL(/\/login/);
  await expect(page).toHaveURL(/\/analyst\/queue/);
  await expect(page.getByRole('heading', { name: 'Referral queue', level: 1 })).toBeVisible();
});
