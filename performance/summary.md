# Performance run 20261224-1826

Environment: local Risk Ops (API_DELAY_MS=0)

- k6 load: 6265 requests, p(95) 0.90 ms, error rate 0.00%
- k6 mixed (80% read / 20% write): list p(95) 1.61 ms, create p(95) 1.19 ms, checks passed 3600
- Lighthouse: score 82, LCP 1.9 s, CLS 0, TBT 670 ms

All thresholds and budgets passed.
