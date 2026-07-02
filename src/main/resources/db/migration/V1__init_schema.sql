-- Product metadata. Source of truth for category/brand.
CREATE TABLE products (
    product_id  VARCHAR(64)  NOT NULL,
    category    VARCHAR(128),
    brand       VARCHAR(128),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_products PRIMARY KEY (product_id)
);

-- Shopper's personalized shelf, DENORMALIZED with category/brand copied from
-- products at write time. This is a deliberate read-optimization: the external
-- interface is real-time and filters by shopperId + category + brand, so we
-- avoid a join on the hot read path entirely.
--
-- No foreign key to products(product_id) on purpose: the data team's feeds for
-- shelf data and product metadata are independent and may arrive out of order.
-- A shelf entry for a product that hasn't had its metadata ingested yet is
-- still valid (category/brand will be NULL until backfilled - see
-- ProductMetadataService, which updates matching shopper_products rows when
-- metadata arrives late).
CREATE TABLE shopper_products (
    shopper_id       VARCHAR(64)      NOT NULL,
    product_id       VARCHAR(64)      NOT NULL,
    relevancy_score  DOUBLE PRECISION NOT NULL,
    category         VARCHAR(128),
    brand            VARCHAR(128),
    updated_at       TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT pk_shopper_products PRIMARY KEY (shopper_id, product_id)
);

-- Covering index for the external read path: WHERE shopper_id = ? [AND category = ?]
-- [AND brand = ?] ORDER BY relevancy_score DESC LIMIT ?.
-- INCLUDE columns are carried in the index leaf pages so a well-targeted query
-- can be satisfied via an index-only scan without touching the heap at all.
CREATE INDEX idx_shopper_products_read
    ON shopper_products (shopper_id, category, brand, relevancy_score DESC)
    INCLUDE (product_id);

-- Speeds up the metadata-backfill UPDATE (WHERE product_id = ?) run whenever
-- product metadata arrives after shelf data referencing it.
CREATE INDEX idx_shopper_products_product_id
    ON shopper_products (product_id);