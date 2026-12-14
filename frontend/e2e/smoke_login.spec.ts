import { expect, test } from './_pipeline_guard';
import { loginThroughForm } from './support/login';
import { seed } from './support/seed';

test('applicant signs in through the login form and sees the signed-in header', async ({ page }) => {
  await loginThroughForm(page, seed.applicant);
  await expect(page).toHaveURL(/\/$/);
  // The header text comes from the principal the backend returned through the BFF.
  await expect(page.getByTestId('signed-in-as')).toContainText('Signed in as');
  await expect(page.getByRole('button', { name: 'Sign out' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Skip to main content' })).toBeVisible();
});
