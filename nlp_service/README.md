# NLP microservice

This is a minimal FastAPI NLP microservice used by the Order Query backend.

Endpoint:
- POST /nlp/classify_extract
  - Request: { "text": "...", "context": [...] }
  - Response: { "intent": "...", "confidence": 0.9, "slots": { ... } }

This service uses simple rule-based extraction and dateparser for time parsing. It's intended as a POC and should be extended with ML models for production.

Build & run:
  docker build -t order-nlp:latest ./nlp_service
  docker run -p 8000:8000 order-nlp:latest

