// Starts the packaged backend jar, building it first. Playwright's webServer runs this from frontend/.
// Usage: node e2e/support/launch-backend.mjs
import { spawn, spawnSync } from 'node:child_process';
import { existsSync, rmSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const backendDir = resolve(here, '../../../backend');
const isWindows = process.platform === 'win32';
const mvnw = resolve(backendDir, isWindows ? 'mvnw.cmd' : 'mvnw');

const build = spawnSync(mvnw, ['-B', '-ntp', '-q', '-DskipTests', 'package'], { cwd: backendDir, stdio: 'inherit', shell: isWindows });
if (build.status !== 0) {
  console.error('Backend build failed');
  process.exit(build.status ?? 1);
}
const jar = resolve(backendDir, 'target/onboarding-backend.jar');
if (!existsSync(jar)) {
  console.error(`Missing ${jar}`);
  process.exit(1);
}

// Every run starts from an empty database so specs that advance an application stay repeatable.
const dbMatch = /^jdbc:sqlite:([^?]+)/.exec(process.env.DATABASE_URL ?? '');
if (dbMatch) {
  const dbFile = resolve(backendDir, dbMatch[1]);
  for (const suffix of ['', '-wal', '-shm', '-journal']) rmSync(dbFile + suffix, { force: true });
}

const child = spawn('java', ['-jar', jar], { cwd: backendDir, stdio: 'inherit', env: process.env });
for (const sig of ['SIGINT', 'SIGTERM']) process.on(sig, () => child.kill(sig));
child.on('exit', (code) => process.exit(code ?? 0));
