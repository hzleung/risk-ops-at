@regression
Feature: 案件落库与审计校验（DB 示例）

  @db @technical
  Scenario: 案件状态流转后落库并产生审计记录
    Given 数据库中有一件唯一的高风险待复核案件
    When 该案件在数据库中流转到复核中
    Then 数据库应保存复核中状态
    And 审计表应记录一次开始复核