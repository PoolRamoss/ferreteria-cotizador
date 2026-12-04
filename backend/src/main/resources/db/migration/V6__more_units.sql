-- Más unidades de medida para el catálogo (litro, galón, balde, caja, rollo, par, m², plancha)
ALTER TABLE products ALTER COLUMN unit TYPE VARCHAR(20);
ALTER TABLE quotation_items ALTER COLUMN unit TYPE VARCHAR(20);

ALTER TABLE products DROP CONSTRAINT products_unit_check;
ALTER TABLE products
    ADD CONSTRAINT products_unit_check CHECK (unit IN
        ('UNIT', 'KG', 'BAG', 'METER', 'LITER', 'GALLON', 'BUCKET', 'BOX', 'ROLL', 'PAIR', 'SQUARE_METER', 'SHEET'));
