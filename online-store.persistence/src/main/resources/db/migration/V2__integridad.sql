-- Las filas que no cumplen las claves foraneas se apartan, no se pierden
CREATE TABLE purchase_product_huerfano AS
  SELECT pp.purchase_id, pp.product_id FROM purchase_product pp
  LEFT JOIN purchase p ON p.id = pp.purchase_id
  LEFT JOIN product pr ON pr.id = pp.product_id
  WHERE p.id IS NULL OR pr.id IS NULL;

DELETE pp FROM purchase_product pp
  LEFT JOIN purchase p ON p.id = pp.purchase_id
  LEFT JOIN product pr ON pr.id = pp.product_id
  WHERE p.id IS NULL OR pr.id IS NULL;

ALTER TABLE purchase_product MODIFY product_id INT UNSIGNED NOT NULL;
ALTER TABLE purchase_product
  ADD CONSTRAINT fk_pp_purchase FOREIGN KEY (purchase_id) REFERENCES purchase (id) ON DELETE CASCADE,
  ADD CONSTRAINT fk_pp_product FOREIGN KEY (product_id) REFERENCES product (id);

UPDATE product pr LEFT JOIN category c ON c.id = pr.category_id SET pr.category_id = NULL WHERE c.id IS NULL;
ALTER TABLE product MODIFY category_id INT UNSIGNED NULL;
ALTER TABLE product
  ADD CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES category (id) ON DELETE SET NULL,
  ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;

UPDATE purchase p LEFT JOIN user u ON u.id = p.fk_purchase_user SET p.fk_purchase_user = NULL WHERE u.id IS NULL;
ALTER TABLE purchase MODIFY fk_purchase_user INT UNSIGNED NULL;
ALTER TABLE purchase
  ADD CONSTRAINT fk_purchase_customer FOREIGN KEY (fk_purchase_user) REFERENCES user (id) ON DELETE SET NULL,
  RENAME COLUMN pruchase_timestamp TO purchase_timestamp,
  ADD COLUMN payment_order_id VARCHAR(64) NULL,
  ADD CONSTRAINT uk_purchase_payment_order UNIQUE (payment_order_id);
