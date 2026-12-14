import { expect, test, type Page } from './_pipeline_guard';
import { loginThroughForm } from './support/login';
import { readDevEnv } from './support/seed';

const env = readDevEnv();
const password = env.APP_SEED_PASSWORD;
const analystPassword = env.APP_SEED_ANALYST_PASSWORD;

/** The signed-in applicant's only application, read through the BFF with the session the login form created. */
async function applicationIdFromHome(page: Page): Promise<string> {
  await expect
    .poll(
      () =>
        page.evaluate(async () => {
          const raw = sessionStorage.getItem('onboarding.auth.token') ?? '{}';
          const token = (JSON.parse(raw) as { token?: string }).token ?? '';
          const res = await fetch('/graphql', {
            method: 'POST',
            headers: { 'content-type': 'application/json', authorization: `Bearer ${token}` },
            body: JSON.stringify({ query: '{ myApplications(page: 0, size: 5) { items { id } } }' }),
          });
          const body = (await res.json()) as { data: { myApplications: { items: { id: string }[] } } | null };
          return body.data?.myApplications.items[0]?.id ?? '';
        }),
      { timeout: 15_000 },
    )
    .not.toBe('');
  return page.evaluate(async () => {
    const token = (JSON.parse(sessionStorage.getItem('onboarding.auth.token') ?? '{}') as { token?: string }).token ?? '';
    const res = await fetch('/graphql', {
      method: 'POST',
      headers: { 'content-type': 'application/json', authorization: `Bearer ${token}` },
      body: JSON.stringify({ query: '{ myApplications(page: 0, size: 5) { items { id } } }' }),
    });
    return ((await res.json()) as { data: { myApplications: { items: { id: string }[] } } }).data.myApplications.items[0].id;
  });
}

test('applicant sees the decline reasons and the Basic Bank Account offer from the backend', async ({ page }) => {
  await loginThroughForm(page, { loginName: 'iris.novak@demo.local', password });
  const id = await applicationIdFromHome(page);
  await page.goto(`/apply/${id}/status`);
  await expect(page.getByRole('heading', { name: 'Your application status' })).toBeVisible();
  await expect(page.getByText(/We are sorry. We cannot open an .* for you at this time/)).toBeVisible();
  await expect(page.getByText('We could not match the address you gave with the records we hold for you.')).toBeVisible();
  await expect(page.getByText('We were not able to confirm the source of the money you plan to pay in.')).toBeVisible();
  await expect(page.getByRole('heading', { name: 'You may be able to have a Basic Bank Account' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Choose Basic Bank Account' })).toBeVisible();
  await expect(page.getByText('No thanks')).toBeVisible();
  const summary = page.getByRole('heading', { name: 'Your application', exact: true }).locator('xpath=ancestor::section[1]');
  await expect(summary.getByText('Declined')).toBeVisible();
});

test('analyst sees the queue ordered by target date and records a decline on RC-1060', async ({ page }) => {
  await loginThroughForm(page, { loginName: 'analyst@demo.local', password: analystPassword });
  await page.getByRole('link', { name: 'Referral queue' }).click();
  await expect(page).toHaveURL(/\/analyst\/queue$/);
  const table = page.getByRole('table', { name: 'Open referral cases' });
  await expect(table).toBeVisible();
  const refs = (await table.locator('tbody tr td:first-child').allInnerTexts()).map((t) => t.trim());
  const wanted = ['RC-1042', 'RC-1051', 'RC-1057', 'RC-1060'];
  expect(refs.filter((r) => wanted.includes(r))).toEqual(wanted);

  await table.getByRole('link', { name: 'RC-1060' }).click();
  await expect(page).toHaveURL(/\/analyst\/cases\/[^/]+$/);
  await expect(page.getByRole('heading', { name: 'Case RC-1060', exact: true }).first()).toBeVisible();
  await expect(page.getByText('Summary suggestion from the Referral summary agent (advice only)')).toBeVisible();

  await page.getByRole('button', { name: 'Assign to me' }).click();
  await expect(page.getByRole('button', { name: 'Assign to me' })).toHaveCount(0);

  await page.getByLabel('Decline').check();
  await expect(page.getByText('This applicant has a consented support need. Confirm you have reviewed it before declining.')).toBeVisible();
  await page.getByLabel('I have reviewed the consented support need').check();
  await expect(page.getByLabel('I have reviewed the consented support need')).toBeChecked();

  await page.getByRole('button', { name: 'Record decision' }).click();
  await expect(page.getByText('Error: a decline needs at least one reason in plain words.')).toBeVisible();

  await page.getByLabel('Reason shown to the applicant').fill('We could not confirm the details you gave us.');
  await page.getByRole('button', { name: 'Record decision' }).click();
  const recorded = page.getByRole('heading', { name: 'Decision recorded' }).locator('xpath=ancestor::section[1]');
  await expect(recorded).toBeVisible();
  await expect(recorded.getByText('DECIDED')).toBeVisible();
});
