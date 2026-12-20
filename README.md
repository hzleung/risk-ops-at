# risk-ops-at

Risk Ops Platform 的 E2E 自动化测试框架：Java 21 + JUnit 6 + Cucumber BDD + Playwright + REST Assured + Allure。

## 本地运行

前置：Risk Ops 已启动（host 4200、cases-remote 4201、API 3333），JDK 21。

```powershell
# 冒烟
.\mvnw.cmd -pl test-suites -am verify "-Dcucumber.filter.tags=@smoke and not @wip and not @quarantine"

# 全量回归
.\mvnw.cmd -pl test-suites -am clean verify "-Dcucumber.filter.tags=@regression and not @wip and not @quarantine"

# Allure 报告
.\mvnw.cmd -pl test-suites allure:report
```

## 规则

- 数据准备优先级：API > DB > UI。普通场景用唯一业务键隔离，不靠清理。
- `POST /api/__reset`、改全局配置、批处理等共享资源操作必须打 `@isolated`。
- 并行只由 Cucumber/JUnit Platform 场景级并行负责，Failsafe `forkCount=1`，不要叠乘。
- 浏览器在环境准备阶段预装，运行期禁止自动下载：`PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD=1`。
- 标签：`@smoke` 合并门禁，`@regression` 全量，`@api/@ui/@db` 分层，`@e2e` 跨层，`@wip/@quarantine` 默认不跑。
