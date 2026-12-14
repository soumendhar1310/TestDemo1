import { expect, test, type Page } from './_pipeline_guard';
import { loginThroughForm } from './support/login';
import { readDevEnv } from './support/seed';

const password = readDevEnv().APP_SEED_PASSWORD;

async function openStatus(page: Page, loginName: string): Promise<void> {
  await loginThroughForm(page, { loginName, password });
  await page.goto('/');
  await page.getByRole('heading', { name: 'Welcome back' }).locator('xpath=ancestor::section[1]').getByRole('button', { name: 'Resume this application' }).click();
  await expect(page).toHaveURL(/\/apply\/[^/]+\/details$/);
  const applicationId = /\/apply\/([^/]+)\/details/.exec(page.url())?.[1] ?? '';
  await page.goto(`/apply/${applicationId}/status`);
}

test('applicant sees progress only, with no screening detail, and refreshes', async ({ page }) => {
  await openStatus(page, 'dev.patel@demo.local');
  await expect(page.getByRole('heading', { name: 'We are checking your application' })).toBeVisible();
  const summary = page.getByRole('heading', { name: 'Your application', exact: true }).locator('xpath=ancestor::section[1]');
  await expect(summary.getByText('Checks in progress')).toBeVisible();
  await expect(summary).toContainText('APP-48216');
  await expect(page.getByText('One of our checks is taking longer than expected.')).toHaveCount(0);

  const body = (await page.locator('main').innerText()).toLowerCase();
  for (const word of ['sanction', 'pep', 'risk', 'adverse']) expect(body).not.toContain(word);

  const refreshed = page.waitForResponse((r) => r.url().includes('/graphql') && (r.request().postData() ?? '').includes('ApplicationStatus'));
  await page.getByRole('button', { name: 'Refresh my status' }).click();
  await refreshed;
  await expect(summary.getByText('Checks in progress')).toBeVisible();
});

test('applicant sees the delayed-checks alert when a check is retrying', async ({ page }) => {
  await openStatus(page, 'unavail.erin.walsh@demo.local');
  await expect(page.getByRole('heading', { name: 'We are checking your application' })).toBeVisible();
  await expect(page.getByText('One of our checks is taking longer than expected.')).toBeVisible();
});
