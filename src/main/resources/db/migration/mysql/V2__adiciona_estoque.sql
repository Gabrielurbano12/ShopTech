ALTER TABLE product
    ADD COLUMN estoque INT NOT NULL DEFAULT 0,
  ADD CONSTRAINT chk_product_estoque CHECK (estoque >= 0);