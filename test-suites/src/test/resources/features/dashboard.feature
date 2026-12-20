@ui @regression
Feature: 工作台

  @smoke
  Scenario: 工作台显示待处理汇总
    When 打开工作台
    Then 应看到待处理汇总