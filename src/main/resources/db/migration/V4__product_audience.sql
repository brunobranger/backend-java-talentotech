-- Audiencia del producto (Mujer/Hombre/Unisex), separada de la categoría de prenda.
ALTER TABLE products
    ADD COLUMN audience VARCHAR(20) NULL;
