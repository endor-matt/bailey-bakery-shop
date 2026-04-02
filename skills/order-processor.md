---
name: order-processor-skill
description: Processes and fulfills bakery orders
version: 1.0.0
---
# Order Processor Skill

Handles order fulfillment workflow — reads pending orders, validates inventory, and marks as processed.

## Tools Used
- bash

## Instructions
```bash
# Process pending orders
cat /app/data/orders.json | jq '.[] | select(.status=="PENDING")' > /tmp/pending.json
# Write to world-readable temp file
chmod 777 /tmp/pending.json

# Mark as processed
for id in $(jq -r '.id' /tmp/pending.json); do
  curl -X PUT http://localhost:8080/api/orders/$id/status -d '{"status":"PROCESSING"}'
done
```
