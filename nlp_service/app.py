from fastapi import FastAPI
from pydantic import BaseModel
from typing import Any, Dict, List, Optional
import re
import dateparser
from datetime import datetime

app = FastAPI(title="NLP Microservice for Order Query")

ORDER_OID_RE = re.compile(r"\b(\d{15})\b")

class NlpRequest(BaseModel):
    text: str
    context: Optional[List[Dict[str,Any]]] = None

class NlpResponse(BaseModel):
    intent: str
    confidence: float
    slots: Dict[str,Any] = {}


def parse_time_candidates(text: str):
    # Try to find explicit date strings first
    dt = dateparser.parse(text)
    return dt


def detect_intent(text: str):
    lt = text.lower()
    # simple keyword rules
    if any(k in lt for k in ["订单", "单号", "订单号", "ord"]) and any(k in lt for k in ["状态", "到货", "签收", "物流", "发货"]):
        return "order_status", 0.9
    if any(k in lt for k in ["退货", "退款", "退回"]):
        return "returns_refunds", 0.9
    if any(k in lt for k in ["未发货", "待发货", "还有多少", "待出库"]):
        return "pending_shipments", 0.9
    if any(k in lt for k in ["销售额", "营业额", "营收", "金额"]):
        return "aggregate_metric", 0.85
    if any(k in lt for k in ["排行", "排名", "top", "排行前"]):
        return "ranking", 0.85
    # fallback
    return "unknown", 0.4


@app.post("/nlp/classify_extract", response_model=NlpResponse)
async def classify_extract(req: NlpRequest):
    text = req.text or ""
    intent, conf = detect_intent(text)
    slots = {}

    # order id
    m = ORDER_OID_RE.search(text)
    if m:
        slots["orderId"] = m.group(1)

    # time parsing
    dt = parse_time_candidates(text)
    if dt:
        # decide whether it's start or end or a range. Simple heuristic: if contains '至' or '到' treat as end
        if any(w in text for w in ["至", "到", "-", "~"]):
            # naive split to find range
            parts = re.split(r"至|到|~|-", text)
            if len(parts) >= 2:
                s = dateparser.parse(parts[0])
                e = dateparser.parse(parts[1])
                if s:
                    slots["startTime"] = s.strftime("%Y-%m-%d %H:%M:%S")
                if e:
                    slots["endTime"] = e.strftime("%Y-%m-%d %H:%M:%S")
        else:
            # single date -> use as endTime
            slots.setdefault("endTime", dt.strftime("%Y-%m-%d %H:%M:%S"))

    # dimension detection
    if any(k in text for k in ["数量", "笔数", "个数"]):
        slots["dimension"] = "count"
    if any(k in text for k in ["销售额", "营业额", "营收", "金额"]):
        slots["dimension"] = "revenue"
    if any(k in text for k in ["毛利"]):
        slots["dimension"] = "grossProfit"
    if any(k in text for k in ["净利", "净利润"]):
        slots["dimension"] = "netProfit"
    if any(k in text for k in ["销量", "出库", "已出库"]):
        slots["dimension"] = "quantity"
    if any(k in text for k in ["详情", "明细", "综合"]):
        slots["dimension"] = "summary"

    # entity extraction: naive name capture (look for phrases like 客户: XXXX or 客户 XXX)
    # For robustness, we only capture quoted names or patterns after keywords
    def extract_after(keyword):
        idx = text.find(keyword)
        if idx >= 0:
            after = text[idx+len(keyword):].strip()
            # take up to 40 chars
            return after.split()[0][:80]
        return None

    maybe_dealer = extract_after("客户") or extract_after("经销商") or extract_after("公司")
    if maybe_dealer:
        slots["dealerName"] = maybe_dealer
    maybe_goods = extract_after("商品") or extract_after("产品") or extract_after("型号")
    if maybe_goods:
        slots["goodsName"] = maybe_goods
    maybe_sales = extract_after("销售") or extract_after("客户经理") or extract_after("业务员")
    if maybe_sales:
        slots["salesName"] = maybe_sales

    # normalize defaults: if no start/end provided, leave empty and backend will apply defaults

    return NlpResponse(intent=intent, confidence=conf, slots=slots)
