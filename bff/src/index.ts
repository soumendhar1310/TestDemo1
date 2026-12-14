import http from 'node:http';
import { ApolloServerPluginDrainHttpServer } from '@apollo/server/plugin/drainHttpServer';
import { expressMiddleware } from '@as-integrations/express5';
import cors from 'cors';
import express from 'express';
import pino from 'pino';
import { loadConfigOrExit } from './config.js';
import { buildContext, type GraphQLContext } from './context.js';
import { healthRouter } from './health.js';
import { buildServer } from './server.js';

const config = loadConfigOrExit();
const logger = pino({ level: config.logLevel, redact: ['req.headers.authorization'] });

const app = express();
const httpServer = http.createServer(app);
const server = buildServer(config, [ApolloServerPluginDrainHttpServer({ httpServer })]);

await server.start();

app.disable('x-powered-by');
app.use(healthRouter(config));
app.use(
  '/graphql',
  cors({ origin: [...config.corsOrigins], methods: ['POST', 'GET', 'OPTIONS'] }),
  express.json({ limit: config.bodyLimit }),
  expressMiddleware(server, {
    context: async ({ req }): Promise<GraphQLContext> => {
      const headers: Record<string, string | undefined> = {};
      for (const [name, value] of Object.entries(req.headers)) {
        headers[name] = Array.isArray(value) ? value.join(', ') : value;
      }
      return buildContext({ config, logger }, headers, req.socket.remoteAddress);
    },
  }),
);

httpServer.listen(config.port, () => {
  logger.info({ port: config.port, backendUrl: config.backendUrl }, 'bff listening');
});

let shuttingDown = false;
async function shutdown(signal: string): Promise<void> {
  if (shuttingDown) return;
  shuttingDown = true;
  logger.info({ signal }, 'draining');
  const force = setTimeout(() => process.exit(1), 10_000);
  force.unref();
  await server.stop();
  process.exit(0);
}
process.on('SIGTERM', () => void shutdown('SIGTERM'));
process.on('SIGINT', () => void shutdown('SIGINT'));
