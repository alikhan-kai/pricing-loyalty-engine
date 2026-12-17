import http from 'k6/http';
import { check } from 'k6';

// Нагрузочный профиль "Kaspi Жұма" с жестким SLA p99 < 15ms
export const options = {
  stages: [
    { duration: '30s', target: 200 },
    { duration: '1m', target: 1000 },
    { duration: '30s', target: 0 },
  ],
  thresholds: {
    http_req_duration: ['p(95)<10', 'p(99)<15'],
    http_req_failed: ['rate<0.001'],
  },
};

const BASE_URL = __ENV.GATEWAY_URL || 'http://localhost:8080';
const CITIES = ['Almaty', 'Astana', 'Shymkent', 'Karaganda', 'Aktobe'];
const CATEGORIES = ['ELECTRONICS', 'GROCERY', 'CLOTHING', 'RESTAURANT', 'SERVICES'];
const METHODS = ['KASPI_QR_GOLD', 'KASPI_RED_PLUS', 'KASPI_KREDIT', 'KASPI_ALAQAN'];

function randomUuid() {
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    const v = c === 'x' ? r : (r & 0x3) | 0x8;
    return v.toString(16);
  });
}

export default function () {
  const method = METHODS[Math.floor(Math.random() * METHODS.length)];
  const payload = JSON.stringify({
    transactionId: randomUuid(),
    userId: Math.floor(Math.random() * 100000) + 1,
    merchantId: Math.floor(Math.random() * 5000) + 1,
    amount: (Math.floor(Math.random() * 250000) + 1000).toFixed(2),
    paymentMethod: method,
    category: CATEGORIES[Math.floor(Math.random() * CATEGORIES.length)],
    city: CITIES[Math.floor(Math.random() * CITIES.length)],
    installmentMonths: method === 'KASPI_KREDIT' ? 24 : method === 'KASPI_RED_PLUS' ? 3 : 0,
  });

  const res = http.post(`${BASE_URL}/v1/pricing/evaluate`, payload, {
    headers: { 'Content-Type': 'application/json' },
  });

  check(res, {
    'status is 200': (r) => r.status === 200,
    'latency < 15ms': (r) => r.timings.duration < 15,
  });
}
