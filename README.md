# order-query (POC) - MyBatis-Plus version

This project is a POC Spring Boot service exposing POST /api/v1/order/query.

Quick start:
1. Create or ensure your materialized view `view_order_goods_statistic` exists in Postgres.
2. Set env vars before running:
   - JDBC_URL (e.g. jdbc:postgresql://localhost:5432/orders_db)
   - JDBC_USER
   - JDBC_PASSWORD
3. Build & run:
   - mvn package
   - java -jar target/order-query-0.1.0.jar

Notes:
- This branch uses MyBatis-Plus and a Mapper (OrderViewMapper) for simple read queries.
- NLP client and RAG are stubs; implement or wire to your NLP/LLM services.
- Add SQL mapper XML files under resources/mapper if you want complex dynamic SQL.
