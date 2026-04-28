-- 1. Enable the vector extension (requires PostgreSQL 12+)
CREATE EXTENSION IF NOT EXISTS vector;

-- 2. Create the standard Spring AI PgVector table
CREATE TABLE IF NOT EXISTS vector_store (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    content TEXT,
    metadata JSONB,
    embedding vector(768) -- 768 matches the 'nomic-embed-text' dimensions
);

-- 3. Add an HNSW index for high-speed AI retrieval
CREATE INDEX ON vector_store USING hnsw (embedding vector_cosine_ops);
