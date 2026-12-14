import react from '@vitejs/plugin-react';
import { configDefaults, defineConfig } from 'vitest/config';

export default defineConfig({
  plugins: [react()],
  define: {
    __SEED_HINT__: JSON.stringify({
      applicant: { loginName: 'applicant@test.local', password: 'Applicant-Pass1!' },
      analyst: { loginName: 'analyst@test.local', password: 'Analyst-Pass1!' },
    }),
  },
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: ['./src/test/setup.ts'],
    include: ['src/**/*.test.{ts,tsx}'],
    exclude: [...configDefaults.exclude, 'e2e/**'],
  },
});
