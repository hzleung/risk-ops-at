@api @regression
Feature: 案件接口与跨层流转

  @smoke
  Scenario: 审核员创建高风险案件后状态为待复核
    Given 审核员通过接口准备一笔待复核的高风险案件
    Then 接口查询案件状态应为 "pending"

  Scenario: 分析员没有写权限
    When 分析员尝试通过接口创建案件
    Then 接口应返回状态码 403

  Scenario: 已关闭案件不能再流转
    When 对已关闭案件发起状态流转
    Then 接口应返回状态码 409

  @smoke @ui @e2e
  Scenario: 界面上开始复核后接口状态同步流转
    Given 审核员通过接口准备一笔待复核的高风险案件
    When 审核员在案件详情页点击开始复核
    Then 接口查询案件状态应为 "reviewing"

  @isolated
  Scenario: 回种子状态时独占运行
    When 重置案件数据到种子状态
    Then 种子案件总数应为 8

  @contract
  Scenario: 审核员流转案件时接口响应符合契约
    Given 审核员通过接口准备一笔待复核的高风险案件
    When 审核员通过接口将当前案件流转到 "reviewing"
    Then 最近一次接口响应符合案件状态契约