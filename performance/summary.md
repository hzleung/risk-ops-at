# Performance run 20261224-1510

Environment: local Risk Ops (API_DELAY_MS=0)

- k6 load: 6265 requests, p(95) 0.97 ms, error rate 0.00%
- k6 mixed (80% read / 20% write): list p(95) 1.78 ms, create p(95) 1.20 ms, checks passed 3600
- Lighthouse: score 86, LCP 0.9 s, CLS 0, TBT 570 ms

All thresholds and budgets passed.
