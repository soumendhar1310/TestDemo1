// Copies the SDL next to the compiled output so buildSchema() finds it at run time.
import { cpSync, mkdirSync } from 'node:fs';

mkdirSync('dist', { recursive: true });
cpSync('src/schema', 'dist/schema', { recursive: true });
