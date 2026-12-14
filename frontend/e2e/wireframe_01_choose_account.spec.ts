import { expect, test } from './_pipeline_guard';
import { loginThroughForm } from './support/login';
import { readDevEnv } from './support/seed';

const password = readDevEnv().APP_SEED_PASSWORD;

test('applicant sees the resume card, resumes, and lands on the same application', async ({ page }) => {
  await loginThroughForm(page, { loginName: 'amara.okafor@demo.local', password });
  await page.goto('/');

  await expect(page.getByRole('heading', { name: 'Choose the account that suits you' })).toBeVisible();
  const resume = page.getByRole('heading', { name: 'Welcome back' }).locator('xpath=ancestor::section[1]');
  await expect(resume).toContainText('APP-48213');
  await expect(resume).toContainText('Everyday Current Account');
  await expect(resume.getByText('Started', { exact: true })).toBeVisible();

  await resume.getByRole('button', { name: 'Resume this application' }).click();

  await expect(page).toHaveURL(/\/apply\/[^/]+\/details$/);
  const summary = page.getByRole('heading', { name: 'Your application' }).locator('xpath=ancestor::section[1]');
  await expect(summary).toContainText('APP-48213');
  await expect(summary).toContainText('Everyday Current Account');
});
