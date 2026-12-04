-- Prefijo de código por categoría: el backend genera códigos como CEM-004 cuando no se indica uno.
ALTER TABLE categories ADD COLUMN code_prefix VARCHAR(10);

UPDATE categories
SET code_prefix = CASE name
                      WHEN 'Cemento y agregados' THEN 'CEM'
                      WHEN 'Fierro y acero' THEN 'FIE'
                      WHEN 'Clavos y tornillos' THEN 'CLA'
                      WHEN 'Pinturas y acabados' THEN 'PIN'
                      WHEN 'Gasfitería y PVC' THEN 'PVC'
                      WHEN 'Electricidad e iluminación' THEN 'ELE'
                      WHEN 'Herramientas' THEN 'HER'
                      WHEN 'Seguridad y cerrajería' THEN 'SEG'
                      ELSE upper(left(regexp_replace(name, '[^A-Za-z]', '', 'g'), 3))
    END;

ALTER TABLE categories ALTER COLUMN code_prefix SET NOT NULL;
ALTER TABLE categories ADD CONSTRAINT uq_categories_code_prefix UNIQUE (code_prefix);
