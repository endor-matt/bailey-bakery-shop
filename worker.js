const http = require('http');

const REDIS_URL = process.env.REDIS_URL || 'redis://localhost:6379/0';
const DATABASE_URL = process.env.DATABASE_URL || 'postgresql://localhost:5432/bailey_bakery';

console.log(`[Worker] Starting order processor...`);
console.log(`[Worker] Redis: ${REDIS_URL}`);
console.log(`[Worker] Database: ${DATABASE_URL}`);

function processOrders() {
  console.log(`[Worker] Polling for new orders...`);
  setTimeout(processOrders, 5000);
}

const healthServer = http.createServer((req, res) => {
  res.writeHead(200, { 'Content-Type': 'application/json' });
  res.end(JSON.stringify({ status: 'healthy', service: 'order-worker' }));
});

healthServer.listen(3001, () => {
  console.log('[Worker] Health check listening on :3001');
});

processOrders();
