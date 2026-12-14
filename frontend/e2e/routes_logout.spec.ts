import { expect, test } from './_pipeline_guard';
import { loginThroughForm } from './support/login';
import { seed } from './support/seed';

test('analyst visits the analyst routes, then signs out and is gated again', async ({ page }) => {
  await loginThroughForm(page, seed.analyst);
  await page.goto('/analyst');
  await expect(page.getByRole('link', { name: 'Referral queue' })).toBeVisible();
  await page.goto('/analyst/queue');
  await expect(page.getByRole('table', { name: 'Open referral cases' })).toBeVisible();
  await page.goto('/');
  await expect(page.getByTestId('signed-in-as')).toBeVisible();
  await page.getByRole('button', { name: 'Sign out' }).click();
  await expect(page.getByTestId('signed-in-as')).toHaveCount(0);
  await page.goto('/analyst/queue');
  await expect(page).toHaveURL(/\/login/);
});

test('signed-out visitor sees the products page and the login form', async ({ page }) => {
  await page.goto('/');
  await expect(page.getByRole('heading').first()).toBeVisible();
  await page.goto('/login');
  await expect(page.getByLabel('Login name')).toBeVisible();
});
