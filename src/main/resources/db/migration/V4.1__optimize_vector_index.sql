-- Optimization: Replace basic HNSW index with tuned parameters for better RAG performance
-- This improves semantic search speed as the knowledge base grows.

-- Drop the basic index if it exists (created in V4)
DROP INDEX IF EXISTS vector_store_embedding_idx CASCADE;

-- Create optimized HNSW index with tuned parameters
-- m=16: Number of bidirectional links per node (balance between search quality and memory usage)
-- ef_construction=64: Size of the dynamic list during construction (higher = better recall, slower build)
CREATE INDEX IF NOT EXISTS idx_vector_store_hnsw 
ON vector_store USING hnsw (embedding vector_cosine_ops)
WITH (m = 16, ef_construction = 64);

-- Clustering hint for storage efficiency
CLUSTER vector_store USING idx_vector_store_hnsw;
