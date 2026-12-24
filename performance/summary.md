# Performance run 20261224-1747

Environment: local Risk Ops (API_DELAY_MS=0)

- k6 load: 6265 requests, p(95) 1.03 ms, error rate 0.00%
- k6 mixed (80% read / 20% write): list p(95) 1.93 ms, create p(95) 1.74 ms, checks passed 3599
- Lighthouse: score 79, LCP 1.0 s, CLS 0, TBT 950 ms

FAILED: lighthouse budget values
