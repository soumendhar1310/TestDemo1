import DataLoader from 'dataloader';

/** Backend batch lookups accept at most 100 ids (policy api.batch_ids.max). */
export const MAX_BATCH = 100;

/**
 * A per-request loader over a backend `?ids=` call. Keys are chunked at 100, results come back in key order and a
 * missing id is `null`. `fetchPage` makes one backend call per chunk.
 */
export function byIdLoader<T extends { id?: string }>(
  fetchPage: (ids: readonly string[]) => Promise<{ items?: T[] }>,
): DataLoader<string, T | null> {
  return new DataLoader<string, T | null>(
    async (keys) => {
      const found = new Map<string, T>();
      for (let i = 0; i < keys.length; i += MAX_BATCH) {
        const page = await fetchPage(keys.slice(i, i + MAX_BATCH));
        for (const item of page.items ?? []) {
          if (item.id) found.set(item.id, item);
        }
      }
      return keys.map((key) => found.get(key) ?? null);
    },
    { maxBatchSize: MAX_BATCH },
  );
}

/**
 * Payees are listed under their application, so a key is `applicationId:payeeId`. A batch is grouped by
 * application and makes one backend call per application (chunked at 100 ids).
 */
export function payeeLoader<T extends { id?: string }>(api: {
  listByIds(applicationId: string, ids: readonly string[]): Promise<{ items?: T[] }>;
}): DataLoader<string, T | null> {
  return new DataLoader<string, T | null>(
    async (keys) => {
      const byApplication = new Map<string, string[]>();
      for (const key of keys) {
        const [applicationId, payeeId] = key.split(':');
        if (!applicationId || !payeeId) continue;
        byApplication.set(applicationId, [...(byApplication.get(applicationId) ?? []), payeeId]);
      }
      const found = new Map<string, T>();
      for (const [applicationId, ids] of byApplication) {
        for (let i = 0; i < ids.length; i += MAX_BATCH) {
          const page = await api.listByIds(applicationId, ids.slice(i, i + MAX_BATCH));
          for (const item of page.items ?? []) {
            if (item.id) found.set(`${applicationId}:${item.id}`, item);
          }
        }
      }
      return keys.map((key) => found.get(key) ?? null);
    },
    { maxBatchSize: MAX_BATCH },
  );
}
