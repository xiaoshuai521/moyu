# erp_order_query Skill 配置文件 (Updated for OpenClaw integration)

> 订单查询 Skill：查询订单明细、营业额、毛利、销量、合作情况、开票、付款、应收、排名等
> 工具名：`erp_get_order_total`
>
> 说明：此版本在原有规则与触发策略不变的基础上，增加了若干 metadata 与候选字段，以便后端（OpenClaw-first 模式）能安全可靠地直接采纳 hints、做审计与回退判断。

---

## 重要变更摘要
- 增加必带/可选 metadata：`_source`（字符串）、`_confidence`（0-1 浮点）
- 增加 per-slot 抽取细节字段 `extraction_details`（可选）用于审计与回溯
- 支持候选列表字段：`dealerCandidates`、`goodsCandidates`、`salesCandidates`（含 id/score），便于后端做精确映射或返回候选确认
- 支持 `suggested_subDimensions`（ranking 歧义时 LLM 提示候选子维度）
- 保持原有 ranking 优先、时间解析、字段优先级等规则不变

---

## 一、基础信息

| 字段 | 值 |
|------|-----|
| **Skill名称** | erp_order_query |
| **工具名称** | erp_get_order_total |
| **描述** | 订单查询工具：查询订单明细、营业额、毛利、销量、合作业务、开票情况、付款情况、应收对账、排名对比等。凡涉及订单、下单、成交、业绩、营业额、销售额、毛利、利润、销量、合作、交易、开票、发票、付款、回款、收款、应收、对账、欠款、排名、对比相关内容，均调用此工具。 |
| **参数类型** | object |
| **必传参数** | `startTime`, `endTime`, `dimension` |

---

## 二、Parameters 定义（Updated）

```json
{
  "type": "object",
  "required": ["startTime", "endTime", "dimension"],
  "properties": {
    "startTime": {
      "type": "string",
      "description": "订单查询起始时间，格式yyyy-MM-dd HH:mm:ss，无时间时后端将按策略填默认（1900-01-01 00:00:00 或本月，依场景而定）"
    },
    "endTime": {
      "type": "string",
      "description": "订单查询截止时间，格式yyyy-MM-dd HH:mm:ss，无时间时后端将按策略填默认（2099-12-31 23:59:59 或本月结尾）"
    },
    "orderId": {
      "type": "string",
      "description": "业务订单唯一编号，建议规范为纯15位数字格式（正则 ^\\d{15}$），若非标准字符串请同时传原文与 normalized 字段"
    },
    "dealerName": {"type":"string"},
    "dealerCandidates": {
      "type":"array",
      "items": {"type":"object", "properties": {"id":{"type":"string"}, "name":{"type":"string"}, "score":{"type":"number"}}},
      "description": "可选候选列表（优先使用 id），便于后端做精确匹配或提示确认"
    },
    "goodsName": {"type":"string"},
    "goodsCandidates": {"type":"array","items": {"type":"object","properties": {"id":{"type":"string"},"name":{"type":"string"},"score":{"type":"number"}}}},
    "salesName": {"type":"string"},
    "salesCandidates": {"type":"array","items": {"type":"object","properties": {"id":{"type":"string"},"name":{"type":"string"},"score":{"type":"number"}}}},
    "serviceName": {"type":"string"},
    "userName": {"type":"string"},
    "goodsName": {"type":"string"},
    "dimension": {
      "type": "string",
      "enum": ["count", "revenue", "grossProfit", "netProfit", "quantity", "summary", "invoice", "payment", "receivable", "ranking"],
      "description": "查询维度。count=数量 revenue=营业额 grossProfit=毛利 netProfit=净利润 quantity=销量 summary=综合详情 invoice=开票情况 payment=付款/回款情况 receivable=应收/对账 ranking=排名对比"
    },
    "subDimension": {"type":"string","enum":["sales","dealer","goods"],"description":"子维度（ranking时必填）：sales=销售排行 dealer=客户排行 goods=商品排行"},

    "_source": {"type":"string","description":"数据来源，例如 'openclaw'（后端会优先信任来自可信来源的 hints）"},
    "_confidence": {"type":"number","minimum":0,"maximum":1,"description":"整体置信度（0-1），后端根据阈值决定是否直接采纳 hints 或回退到本地规则/NLP"},
    "extraction_details": {
      "type": "array",
      "items": {"type":"object","properties": {"slot":{"type":"string"},"value":{},"score":{"type":"number"},"method":{"type":"string"},"normalized":{"type":"string"}}},
      "description": "每个槽位的抽取细节（可选），用于审计与模型回溯"
    },
    "suggested_subDimensions": {"type":"array","items":{"type":"string"},"description":"在 ranking 歧义时 LLM 可提供候选子维度，后端可据此推断或触发确认"},
    "requestId": {"type":"string","description":"请求 id，建议透传用于端到端追踪"}
  }
}
```

---

## 三、触发条件与时间解析、字段优先级
（原规则保持不变：ranking 优先全局扫描、时间解析表、字段优先级 orderId > dealerName > salesName > serviceName > goodsName > userName）

> 说明：OpenClaw 在发现 ranking 歧义时，应优先做一次澄清交互并将用户选择结果返回为 `subDimension`；若不想打断对话，可在 hints 中填入 `suggested_subDimensions` 以便后端尝试上下文推断。

---

## 四、示例 Payload（推荐）

- 明确场景（可直接执行）

```json
{
  "requestId":"r-100",
  "query":"给我看2026年6月华夏科技的销售额",
  "hints":{
    "_source":"openclaw",
    "_confidence":0.92,
    "startTime":"2026-06-01 00:00:00",
    "endTime":"2026-06-30 23:59:59",
    "dimension":"revenue",
    "dealerName":"华夏科技",
    "dealerCandidates":[{"id":"d-123","name":"华夏科技","score":0.98}]
  }
}
```

- ranking 歧义场景（建议先向用户澄清或返回 suggested_subDimensions）

```json
{
  "requestId":"r-200",
  "query":"业绩最高的前10名",
  "hints":{
    "_source":"openclaw",
    "_confidence":0.85,
    "dimension":"ranking",
    "suggested_subDimensions":["sales","dealer","goods"],
    "extraction_details":[{"slot":"dimension","value":"ranking","score":0.85,"method":"kw_rule"}]
  }
}
```

---

## 五、对接约定（建议发送给 OpenClaw 团队）
1. 每次调用尽量透传 `_source` 与 `_confidence`，后端将根据置信度阈值（默认 0.6）决定是否直接采纳。若无法保证，后端会回退到本地规则/NLP。  
2. 在存在明确定义实体（orderId、dealer、goods、sales）时，优先返回 `id`（若 OpenClaw 内部有映射），或附带 `*_Candidates` 候选列表以便后端做精确映射或触发确认。  
3. 在 ranking 歧义场景，建议 LLM 主动澄清；若不想打断，可用 `suggested_subDimensions` 给出候选并在后端触发上下文推断。  
4. 透传 `requestId` 以便后端/审计系统关联日志与后续回溯。  

---

## 六、后端处理期望（简述）
- 后端将进行严格校验（时间格式、orderId 格式、dimension 白名单等），并记录审计（原始 hints、采纳决策、route、执行 SQL hash）。  
- 当 `_source=='openclaw'` 且 `_confidence >= 阈值` 时，后端会优先采纳 hints；否则后端将 fallback 到 rule-engine 或本地 NLP 进行补充并可能触发澄清。  

---

*配置版本: v6.2+openclaw_meta*  
*更新日期: 2026-07-22*  

