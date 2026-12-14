import { describe, expect, it } from 'vitest';
import { harness, jsonResponse, problemResponse, type RecordedCall } from './helpers.js';

const SAVER = '33333333-3333-4333-8333-333333333333';
const CURRENT = '44444444-4444-4444-8444-444444444444';

const product = (id: string, name: string) => ({
  id,
  productCode: name.toUpperCase().replace(/ /g, '_'),
  productType: id === SAVER ? 'SAVINGS' : 'CURRENT',
  displayName: name,
  rateDescription: id === SAVER ? '4.10% AER (variable)' : '0.50% AER (variable)',
  rateBasisPoints: id === SAVER ? 410 : 50,
  accessTermsText: 'Access terms',
  isActive: true,
});

const application = (id: string, productId: string) => ({
  id,
  applicationReference: `APP-${id.slice(0, 5)}`,
  applicantId: '55555555-5555-4555-8555-555555555555',
  productId,
  lifecycleState: 'STARTED',
  startedAt: '2025-12-09T10:00:00Z',
  version: 0,
});

const page = (items: unknown[]) => ({ items, page: 0, pageSize: items.length || 1, totalCount: items.length });

const PRODUCTS = `query { products { totalCount pageSize items { id displayName rateDescription rateBasisPoints accessTermsText } } }`;

describe('products query', () => {
  it('maps the catalogue and calls the backend once', async () => {
    const h = harness(() => jsonResponse(200, page([product(CURRENT, 'Everyday Current Account'), product(SAVER, 'Easy Access Saver')])));
    const res = await h.run(PRODUCTS);
    expect(res.errors).toBeUndefined();
    expect(res.data?.products).toMatchObject({
      totalCount: 2,
      items: [{ displayName: 'Everyday Current Account', rateBasisPoints: 50 }, { rateDescription: '4.10% AER (variable)' }],
    });
    expect(h.calls).toHaveLength(1);
    expect(h.calls[0]).toMatchObject({ method: 'GET', url: 'http://backend.test:8080/api/v1/products' });
  });

  it('returns null for a product that does not exist', async () => {
    const h = harness(() => problemResponse(404, { code: 'NOT_FOUND', detail: 'Product not found' }));
    const res = await h.run(`query { product(id: "${SAVER}") { id } }`);
    expect(res.errors).toBeUndefined();
    expect(res.data?.product).toBeNull();
  });

  it('maps a 500 to a generic INTERNAL_SERVER_ERROR', async () => {
    const h = harness(() => problemResponse(500, { code: 'INTERNAL_ERROR', detail: 'SQL exploded' }));
    const res = await h.run(PRODUCTS);
    expect(res.errors?.[0]?.extensions?.code).toBe('INTERNAL_SERVER_ERROR');
    expect(res.errors?.[0]?.message).not.toContain('SQL');
  });
});

describe('eligibilityRequirements', () => {
  const requirements = {
    productId: SAVER,
    rulesetVersionLabel: 'ELIG-2025.1',
    questions: [{ questionCode: 'UK_RESIDENT_18_PLUS', prompt: 'Are you 18 or over and living in the UK?', answerType: 'BOOLEAN', choices: ['true', 'false'], required: true }],
    declarations: [{ declarationType: 'OWN_BEHALF', declarationVersion: '1.0', text: 'I am opening this account for myself.' }],
    sourceOfFundsCategories: ['SALARY'],
    supportNeedCategories: ['LARGE_PRINT'],
  };
  const QUERY = `query { product(id: "${SAVER}") { id } eligibilityRequirements(productId: "${SAVER}") { rulesetVersionLabel questions { questionCode required } declarations { declarationType } supportNeedCategories } }`;

  it('returns the requirements', async () => {
    const h = harness((call) =>
      call.url.endsWith('/eligibility-requirements') ? jsonResponse(200, requirements) : jsonResponse(200, product(SAVER, 'Easy Access Saver')),
    );
    const res = await h.run(QUERY);
    expect(res.errors).toBeUndefined();
    expect(res.data?.eligibilityRequirements).toMatchObject({
      rulesetVersionLabel: 'ELIG-2025.1',
      questions: [{ questionCode: 'UK_RESIDENT_18_PLUS', required: true }],
      supportNeedCategories: ['LARGE_PRINT'],
    });
  });

  it('nulls only this field with an error when the engine times out (503)', async () => {
    const h = harness((call) =>
      call.url.endsWith('/eligibility-requirements')
        ? problemResponse(503, { code: 'DEPENDENCY_UNAVAILABLE', detail: 'engine down', correlationId: 'corr-engine-1' })
        : jsonResponse(200, product(SAVER, 'Easy Access Saver')),
    );
    const res = await h.run(QUERY);
    expect(res.data?.eligibilityRequirements).toBeNull();
    expect(res.data?.product).toMatchObject({ id: SAVER });
    expect(res.errors).toHaveLength(1);
    expect(res.errors?.[0]).toMatchObject({ path: ['eligibilityRequirements'] });
    expect(res.errors?.[0]?.extensions).toMatchObject({ code: 'INTERNAL_SERVER_ERROR', correlationId: 'corr-engine-1' });
    expect(res.errors?.[0]?.message).not.toContain('engine down');
  });
});

describe('loaders', () => {
  it('batches the products of many applications into one backend call', async () => {
    const ids = [CURRENT, SAVER, CURRENT, SAVER];
    const h = harness((call) => {
      if (call.url.includes('/products')) return jsonResponse(200, page([product(CURRENT, 'Everyday Current Account'), product(SAVER, 'Easy Access Saver')]));
      return jsonResponse(200, page(ids.map((p, i) => application(`00000000-0000-4000-8000-${String(i).padStart(12, '0')}`, p))));
    });
    const res = await h.run(`query { myApplications { items { id product { id displayName } } } }`);
    expect(res.errors).toBeUndefined();
    const items = (res.data?.myApplications as { items: { product: { displayName: string } }[] }).items;
    expect(items.map((i) => i.product.displayName)).toEqual([
      'Everyday Current Account', 'Easy Access Saver', 'Everyday Current Account', 'Easy Access Saver',
    ]);
    const productCalls = h.calls.filter((c) => c.url.includes('/api/v1/products'));
    expect(productCalls).toHaveLength(1);
    expect(productCalls[0]?.url).toContain('ids=');
    expect(decodeURIComponent(productCalls[0]?.url ?? '')).toContain(`${CURRENT},${SAVER}`);
    expect(h.calls).toHaveLength(2);
  });

  it('batches applications looked up by id into one call and returns null for a missing id', async () => {
    const present = '00000000-0000-4000-8000-000000000000';
    const h = harness((call) => {
      if (call.url.includes('/products')) return jsonResponse(200, page([product(SAVER, 'Easy Access Saver')]));
      return jsonResponse(200, page([application(present, SAVER)]));
    });
    const two = await h.run(
      `query { a: application(id: "${present}") { id product { id } } b: application(id: "00000000-0000-4000-8000-0000000000ff") { id } }`,
    );
    expect(two.errors).toBeUndefined();
    expect(two.data?.a).toMatchObject({ id: present, product: { id: SAVER } });
    expect(two.data?.b).toBeNull();
    const applicationCalls = h.calls.filter((c) => c.url.includes('/api/v1/applications'));
    expect(applicationCalls).toHaveLength(1);
  });

  it('splits more than 100 ids into chunks of 100', async () => {
    const h = harness((call) => {
      const ids = decodeURIComponent(new URL(call.url).searchParams.get('ids') ?? '').split(',').filter(Boolean);
      return jsonResponse(200, page(ids.map((id) => application(id, SAVER))));
    });
    const ids = Array.from({ length: 250 }, (_v, i) => `00000000-0000-4000-8000-${String(i).padStart(12, '0')}`);
    const query = `query { ${ids.map((id, i) => `a${i}: application(id: "${id}") { id }`).join(' ')} }`;
    const res = await h.run(query);
    expect(res.errors).toBeUndefined();
    expect(Object.keys(res.data ?? {})).toHaveLength(250);
    expect(h.calls).toHaveLength(3);
    const sizes = h.calls.map((c: RecordedCall) => decodeURIComponent(new URL(c.url).searchParams.get('ids') ?? '').split(',').length);
    expect(sizes.sort((a, b) => b - a)).toEqual([100, 100, 50]);
  });
});

describe('header forwarding', () => {
  it('forwards the bearer token and correlation id and nothing else sensitive', async () => {
    const h = harness(() => jsonResponse(200, page([])));
    await h.run(PRODUCTS, { headers: { authorization: 'Bearer tok-1', 'x-correlation-id': 'corr-12345678', cookie: 'secret=1', 'x-other': 'no' } });
    expect(h.calls[0]?.headers).toMatchObject({ authorization: 'Bearer tok-1', 'x-correlation-id': 'corr-12345678' });
    expect(h.calls[0]?.headers).not.toHaveProperty('cookie');
    expect(h.calls[0]?.headers).not.toHaveProperty('x-other');
  });
});
