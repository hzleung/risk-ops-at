import http from 'k6/http';
import { check, sleep } from 'k6';
import exec from 'k6/execution';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:3333';
const HEADERS = { 'Content-Type': 'application/json', 'x-user-role': 'reviewer' };

export const options = {
  scenarios: {
    read_cases: {
      executor: 'ramping-vus',
      exec: 'readCases',
      startVUs: 0,
      stages: [
        { duration: '30s', target: 16 },
        { duration: '1m', target: 16 },
        { duration: '30s', target: 0 },
      ],
    },
    create_cases: {
      executor: 'ramping-vus',
      exec: 'createCase',
      startVUs: 0,
      stages: [
        { duration: '30s', target: 4 },
        { duration: '1m', target: 4 },
        { duration: '30s', target: 0 },
      ],
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    'http_req_duration{name:list}': ['p(95)<100'],
    'http_req_duration{name:create}': ['p(95)<150'],
    checks: ['rate>0.99'],
  },
};

export function setup() {
  http.post(`${BASE_URL}/api/__reset`, null, { headers: HEADERS });
}

export function readCases() {
  const res = http.get(`${BASE_URL}/api/cases`, { tags: { name: 'list' } });
  check(res, { 'list status 200': (r) => r.status === 200 });
  sleep(0.5);
}

export function createCase() {
  const title = `Perf case VU${exec.vu.idInTest}-${exec.vu.iterationInScenario}-${Date.now()}`;
  const res = http.post(
    `${BASE_URL}/api/cases`,
    JSON.stringify({ title, riskLevel: 'low', note: 'k6 mixed scenario' }),
    { headers: HEADERS, tags: { name: 'create' } },
  );
  check(res, { 'create status 201': (r) => r.status === 201 });
  sleep(0.5);
}

export function teardown() {
  http.post(`${BASE_URL}/api/__reset`, null, { headers: HEADERS });
}