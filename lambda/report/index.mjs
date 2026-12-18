/**
 * BookCloud reading report: AWS Lambda behind API Gateway (GET /report).
 *
 * Reads live statistics from the BookCloud JSON API (GET /api/stats) and returns a compact
 * report. Configuration comes from environment variables:
 *   BOOKCLOUD_API_URL  base URL of the BookCloud service, e.g. https://bookcloud.example.com
 *   REQUEST_TIMEOUT_MS optional, defaults to 5000
 *
 * No dependencies: uses the global fetch available in the Node.js 20+ Lambda runtimes.
 */

const DEFAULT_TIMEOUT_MS = 5000;

/** Pure transformation from the API's stats payload to the report body. */
export function buildReport(stats, now = new Date()) {
  const total = stats.totalBooks ?? 0;
  const read = stats.byStatus?.READ ?? 0;
  const [topGenre = null] = Object.keys(stats.byGenre ?? {});
  return {
    generatedAt: now.toISOString(),
    totalBooks: total,
    byStatus: stats.byStatus ?? {},
    completionRate: total === 0 ? 0 : Math.round((read / total) * 1000) / 10,
    pagesRead: stats.pagesRead ?? 0,
    averageRating: stats.averageRating ?? null,
    year: stats.year,
    finishedThisYear: stats.finishedThisYear ?? 0,
    topGenre,
  };
}

function respond(statusCode, body) {
  return {
    statusCode,
    headers: { 'Content-Type': 'application/json', 'Cache-Control': 'no-store' },
    body: JSON.stringify(body),
  };
}

/** Builds a handler with injectable dependencies, so it can be tested without network access. */
export function createHandler({ baseUrl, fetchImpl = globalThis.fetch, timeoutMs = DEFAULT_TIMEOUT_MS, clock = () => new Date() }) {
  return async () => {
    if (!baseUrl) {
      return respond(500, { error: 'BOOKCLOUD_API_URL is not configured' });
    }
    const url = new URL('/api/stats', baseUrl);
    let response;
    try {
      response = await fetchImpl(url, {
        headers: { Accept: 'application/json' },
        signal: AbortSignal.timeout(timeoutMs),
      });
    } catch (error) {
      const timedOut = error?.name === 'TimeoutError' || error?.name === 'AbortError';
      console.error('BookCloud API unreachable', { url: url.href, reason: error?.message });
      return respond(timedOut ? 504 : 502, { error: timedOut ? 'BookCloud API timed out' : 'BookCloud API unreachable' });
    }
    if (!response.ok) {
      console.error('BookCloud API error', { url: url.href, status: response.status });
      return respond(502, { error: `BookCloud API answered ${response.status}` });
    }
    return respond(200, buildReport(await response.json(), clock()));
  };
}

export const handler = createHandler({
  baseUrl: process.env.BOOKCLOUD_API_URL,
  timeoutMs: Number(process.env.REQUEST_TIMEOUT_MS) || DEFAULT_TIMEOUT_MS,
});
