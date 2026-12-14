import { Router } from 'express';
import type { Config } from './config.js';

type FetchFn = typeof fetch;

/** GET /health is liveness (unconditional); GET /health/ready asks the backend's readiness endpoint. */
export function healthRouter(config: Config, fetchFn: FetchFn = fetch): Router {
  const router = Router();

  router.get('/health', (_req, res) => {
    res.json({ status: 'UP' });
  });

  router.get('/health/ready', async (_req, res) => {
    try {
      const response = await fetchFn(`${config.backendUrl}/actuator/health/readiness`, {
        signal: AbortSignal.timeout(Math.min(config.backendTimeoutMs, 3000)),
      });
      if (response.ok) {
        res.json({ status: 'UP', backend: 'UP' });
        return;
      }
      res.status(503).json({ status: 'DOWN', backend: 'DOWN' });
    } catch {
      res.status(503).json({ status: 'DOWN', backend: 'UNREACHABLE' });
    }
  });

  return router;
}
