import { expect, type Page } from '@playwright/test';

/** Signs in through the login form, exactly as a user does. */
export async function loginThroughForm(page: Page, credentials: { loginName: string; password: string }): Promise<void> {
  await page.goto('/login');
  await page.getByLabel('Login name').fill(credentials.loginName);
  await page.getByLabel('Password').fill(credentials.password);
  await page.getByRole('button', { name: 'Sign in' }).click();
  await expect(page.getByTestId('signed-in-as')).toBeVisible();
}
