import { test } from 'node:test';
import assert from 'node:assert/strict';

import { buildReport, createHandler } from './index.mjs';

const STATS = {
  totalBooks: 8,
  byStatus: { WANT_TO_READ: 3, READING: 1, READ: 4 },
  byGenre: { FANTASY: 4, CLASSICS: 2, POETRY: 2 },
  pagesRead: 1712,
  averageRating: 4.25,
  year: 2026,
  finishedThisYear: 3,
};
const NOW = new Date('2026-12-17T12:00:00Z');

const jsonResponse = (status, body) => ({ ok: status >= 200 && status < 300, status, json: async () => body });

test('buildReport derives completion rate and top genre', () => {
  const report = buildReport(STATS, NOW);
  assert.equal(report.completionRate, 50);
  assert.equal(report.topGenre, 'FANTASY');
  assert.equal(report.generatedAt, '2026-12-17T12:00:00.000Z');
  assert.equal(report.finishedThisYear, 3);
});

test('buildReport handles an empty shelf', () => {
  const report = buildReport({ totalBooks: 0, byStatus: {}, byGenre: {}, pagesRead: 0, averageRating: null, year: 2026 }, NOW);
  assert.equal(report.completionRate, 0);
  assert.equal(report.topGenre, null);
  assert.equal(report.averageRating, null);
});

test('handler calls /api/stats and returns the report', async () => {
  let requested;
  const handler = createHandler({
    baseUrl: 'https://bookcloud.example.com/',
    fetchImpl: async (url) => { requested = url.href; return jsonResponse(200, STATS); },
    clock: () => NOW,
  });

  const result = await handler({});

  assert.equal(requested, 'https://bookcloud.example.com/api/stats');
  assert.equal(result.statusCode, 200);
  assert.equal(result.headers['Content-Type'], 'application/json');
  assert.equal(JSON.parse(result.body).totalBooks, 8);
});

test('handler reports missing configuration', async () => {
  const result = await createHandler({ baseUrl: undefined })({});
  assert.equal(result.statusCode, 500);
});

test('handler maps upstream errors to 502', async () => {
  const handler = createHandler({ baseUrl: 'https://x.test', fetchImpl: async () => jsonResponse(503, {}) });
  const result = await handler({});
  assert.equal(result.statusCode, 502);
  assert.match(JSON.parse(result.body).error, /503/);
});

test('handler maps timeouts to 504 and network failures to 502', async () => {
  const timeout = Object.assign(new Error('timed out'), { name: 'TimeoutError' });
  const refused = Object.assign(new Error('ECONNREFUSED'), { name: 'TypeError' });
  const quiet = console.error;
  console.error = () => {};
  try {
    assert.equal((await createHandler({ baseUrl: 'https://x.test', fetchImpl: async () => { throw timeout; } })({})).statusCode, 504);
    assert.equal((await createHandler({ baseUrl: 'https://x.test', fetchImpl: async () => { throw refused; } })({})).statusCode, 502);
  } finally {
    console.error = quiet;
  }
});
