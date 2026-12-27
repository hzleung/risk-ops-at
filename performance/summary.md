# Performance run 20261227-2254

Environment: local Risk Ops (API_DELAY_MS=0)

- k6 load: 6260 requests, p(95) 1.41 ms, error rate 0.00%
- k6 mixed (80% read / 20% write): list p(95) 2.12 ms, create p(95) 1.86 ms, checks passed 3599
- Lighthouse: score 84, LCP 1.8 s, CLS 0, TBT 590 ms

All thresholds and budgets passed.
