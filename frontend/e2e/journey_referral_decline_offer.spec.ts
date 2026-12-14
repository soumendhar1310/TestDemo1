import { expect, test } from './_pipeline_guard';
import { loginThroughForm } from './support/login';
import { completeDetails, newcomer, readToken, registerAndStart, setPasscodeAndStartIdentity } from './support/journey';
import { readDevEnv } from './support/seed';

const analystPassword = readDevEnv().APP_SEED_ANALYST_PASSWORD;

test('PEP applicant lands in manual review, the analyst declines, and the applicant sees reasons and the offer', async ({ page, browser, baseURL }) => {
  test.setTimeout(180_000);
  const who = newcomer('pep');

  // Applicant: register, consent to a support need, complete details and identity.
  const applicationId = await registerAndStart(page, who, 'Easy Access Saver');
  await page.getByLabel('Large print documents').check();
  await page.getByLabel('I agree that you can record and use this information').check();
  await completeDetails(page, who, applicationId);
  await setPasscodeAndStartIdentity(page);

  // The PEP screening result sends the application to manual review; the applicant sees only progress and a reply-by date.
  await expect(page).toHaveURL(new RegExp(`/apply/${applicationId}/status$`), { timeout: 60_000 });
  await expect(page.getByRole('heading', { name: 'A person is looking at your application' })).toBeVisible({ timeout: 90_000 });
  await expect(page.getByText(/We aim to give you an answer by/)).toBeVisible();
  const body = (await page.locator('main').innerText()).toLowerCase();
  for (const word of ['sanction', 'pep', 'adverse']) expect(body).not.toContain(word);
  const token = await readToken(page);
  expect(token).not.toBe('');

  // Analyst: a separate browser context, so the two sessions never mix.
  const analystContext = await browser.newContext({ baseURL: baseURL ?? undefined });
  try {
    const analyst = await analystContext.newPage();
    await loginThroughForm(analyst, { loginName: 'analyst@demo.local', password: analystPassword });
    await analyst.getByRole('link', { name: 'Referral queue' }).click();
    await expect(analyst).toHaveURL(/\/analyst\/queue$/);
    const table = analyst.getByRole('table', { name: 'Open referral cases' });
    await expect(table).toBeVisible();

    // The queue lists case references only, so the case for this application is found through the same BFF the page uses.
    const caseReference = await analyst.evaluate(async (appId) => {
      const raw = sessionStorage.getItem('onboarding.auth.token') ?? '{}';
      const analystToken = (JSON.parse(raw) as { token?: string }).token ?? '';
      const res = await fetch('/graphql', {
        method: 'POST',
        headers: { 'content-type': 'application/json', authorization: `Bearer ${analystToken}` },
        body: JSON.stringify({ query: '{ referralQueue(page: 0, size: 50) { items { caseReference application { id } } } }' }),
      });
      const json = (await res.json()) as { data: { referralQueue: { items: { caseReference: string; application: { id: string } }[] } } };
      return json.data.referralQueue.items.find((c) => c.application.id === appId)?.caseReference ?? '';
    }, applicationId);
    expect(caseReference).not.toBe('');

    await table.getByRole('link', { name: caseReference }).click();
    await expect(analyst.getByRole('heading', { name: `Case ${caseReference}`, exact: true }).first()).toBeVisible();
    await analyst.getByRole('button', { name: 'Assign to me' }).click();
    await expect(analyst.getByRole('button', { name: 'Assign to me' })).toHaveCount(0);

    // A decline is refused until the consented support need has been reviewed.
    await analyst.getByLabel('Decline').check();
    await analyst.getByLabel('Reason shown to the applicant').fill('We could not confirm the details you gave us.');
    await analyst.getByRole('button', { name: 'Record decision' }).click();
    await expect(analyst.getByText('Confirm you have reviewed the consented support need before declining.')).toBeVisible();

    await analyst.getByLabel('I have reviewed the consented support need').check();
    await expect(analyst.getByLabel('I have reviewed the consented support need')).toBeChecked();
    await analyst.getByRole('button', { name: 'Record decision' }).click();
    const recorded = analyst.getByRole('heading', { name: 'Decision recorded' }).locator('xpath=ancestor::section[1]');
    await expect(recorded).toBeVisible();
    await expect(recorded.getByText('DECIDED')).toBeVisible();
  } finally {
    await analystContext.close();
  }

  // Applicant: the decision and the offer arrive from the backend.
  await page.goto(`/apply/${applicationId}/status`);
  await expect(page.getByText(/We are sorry. We cannot open an .* for you at this time/)).toBeVisible({ timeout: 30_000 });
  await expect(page.getByText('We could not confirm the details you gave us.')).toBeVisible();
  await expect(page.getByRole('heading', { name: 'You may be able to have a Basic Bank Account' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Choose Basic Bank Account' })).toBeVisible();
});
