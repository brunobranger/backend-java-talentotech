-- Catálogo de demostración: categorías, productos e imágenes.
-- Las imágenes viven en media/products y se sirven en /images/products/.
-- Este seed se aplica una sola vez por Flyway.

INSERT INTO categories (name)
SELECT 'Remeras'
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Remeras');

INSERT INTO categories (name)
SELECT 'Camperas'
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Camperas');

INSERT INTO categories (name)
SELECT 'Jeans'
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Jeans');

INSERT INTO categories (name)
SELECT 'Calzado'
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Calzado');

INSERT INTO categories (name)
SELECT 'Buzos y Sweaters'
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Buzos y Sweaters');

INSERT INTO products (name, description, price, stock, category_id, audience)
VALUES
    ('Remera térmica manga larga dama',
     'Remera térmica de manga larga, calce ajustado y tela suave para los días fríos.',
     28900.00, 12, (SELECT id FROM categories WHERE name = 'Remeras'), 'MUJER'),
    ('Remera Baby Tee Morley mujer',
     'Remera baby tee de calce corto y tela elastizada, ideal para combinar con tiro alto.',
     24900.00, 18, (SELECT id FROM categories WHERE name = 'Remeras'), 'MUJER'),
    ('Remera cropped fit oversize crema',
     'Remera cropped de calce oversize en color crema, tela liviana y caída suave.',
     26900.00, 10, (SELECT id FROM categories WHERE name = 'Remeras'), 'MUJER'),
    ('Remera crop Freekick mujer',
     'Remera crop deportiva con estampa Freekick, ideal para entrenar o usar casual.',
     25900.00, 8, (SELECT id FROM categories WHERE name = 'Remeras'), 'MUJER'),
    ('Remera oversize negra hombre',
     'Remera oversize negra de algodón pesado, calce amplio y hombros caídos.',
     27900.00, 15, (SELECT id FROM categories WHERE name = 'Remeras'), 'HOMBRE'),
    ('Campera de cuero biker stone',
     'Campera biker de cuero sintético con cierre asimétrico y detalles metálicos.',
     149900.00, 5, (SELECT id FROM categories WHERE name = 'Camperas'), 'MUJER'),
    ('Campera canguro Roxy Surf Stoked',
     'Campera canguro Roxy con capucha y bolsillos, abrigo liviano para media estación.',
     89900.00, 7, (SELECT id FROM categories WHERE name = 'Camperas'), 'MUJER'),
    ('Campera 47 Street Slide mujer',
     'Campera 47 Street de calce relajado con capucha y cierre frontal.',
     99900.00, 6, (SELECT id FROM categories WHERE name = 'Camperas'), 'MUJER'),
    ('Campera deportiva rompeviento',
     'Campera rompeviento liviana, resistente al agua y con capucha desmontable.',
     79900.00, 9, (SELECT id FROM categories WHERE name = 'Camperas'), 'HOMBRE'),
    ('Campera Oakley FZ Hoodie Running',
     'Campera Oakley con capucha para running, tela técnica y bolsillos con cierre.',
     119900.00, 4, (SELECT id FROM categories WHERE name = 'Camperas'), 'UNISEX'),
    ('Jeans baggy azul claro',
     'Jean baggy de tiro alto en azul claro, calce amplio y denim rígido.',
     64900.00, 11, (SELECT id FROM categories WHERE name = 'Jeans'), 'HOMBRE'),
    ('Jeans baggy azul oscuro',
     'Jean baggy en azul oscuro con lavado vintage y calce holgado.',
     64900.00, 13, (SELECT id FROM categories WHERE name = 'Jeans'), 'HOMBRE'),
    ('Botas elegantes con cierre',
     'Botas de caña media con cierre lateral y taco bajo, ideales para todos los días.',
     109900.00, 6, (SELECT id FROM categories WHERE name = 'Calzado'), 'MUJER'),
    ('Botas de cuero elegantes',
     'Botas de cuero con punta redonda y taco bajo, terminación premium.',
     119900.00, 5, (SELECT id FROM categories WHERE name = 'Calzado'), 'MUJER'),
    ('Suéter de punto gris',
     'Suéter de punto gris de textura suave, cuello redondo y calce regular.',
     54900.00, 9, (SELECT id FROM categories WHERE name = 'Buzos y Sweaters'), 'HOMBRE'),
    ('Buzo blanco',
     'Buzo blanco de frisa con capucha, bolsillo canguro y puños elastizados.',
     49900.00, 14, (SELECT id FROM categories WHERE name = 'Buzos y Sweaters'), 'UNISEX');

INSERT INTO images (url, product_id)
VALUES
    ('/images/products/remera-termica-manga-larga-dama.webp',
     (SELECT id FROM products WHERE name = 'Remera térmica manga larga dama')),
    ('/images/products/remera-baby-tee-morley-mujer.webp',
     (SELECT id FROM products WHERE name = 'Remera Baby Tee Morley mujer')),
    ('/images/products/remera-cropped-fit-crema-oversize.webp',
     (SELECT id FROM products WHERE name = 'Remera cropped fit oversize crema')),
    ('/images/products/remera-crop-freekick-mujer.webp',
     (SELECT id FROM products WHERE name = 'Remera crop Freekick mujer')),
    ('/images/products/remera-oversize-negra-hombre.webp',
     (SELECT id FROM products WHERE name = 'Remera oversize negra hombre')),
    ('/images/products/campera-cuero-biker-stone.webp',
     (SELECT id FROM products WHERE name = 'Campera de cuero biker stone')),
    ('/images/products/campera-canguro-roxy-surf-stoked.webp',
     (SELECT id FROM products WHERE name = 'Campera canguro Roxy Surf Stoked')),
    ('/images/products/campera-47-street-slide-mujer.webp',
     (SELECT id FROM products WHERE name = 'Campera 47 Street Slide mujer')),
    ('/images/products/campera-deportiva-rompeviento.webp',
     (SELECT id FROM products WHERE name = 'Campera deportiva rompeviento')),
    ('/images/products/campera-oakley-fz-hoodie-running.webp',
     (SELECT id FROM products WHERE name = 'Campera Oakley FZ Hoodie Running')),
    ('/images/products/jeans-baggy-azul-claro.webp',
     (SELECT id FROM products WHERE name = 'Jeans baggy azul claro')),
    ('/images/products/jeans-baggy-azul-oscuro.webp',
     (SELECT id FROM products WHERE name = 'Jeans baggy azul oscuro')),
    ('/images/products/botas-elegantes-cierre.webp',
     (SELECT id FROM products WHERE name = 'Botas elegantes con cierre')),
    ('/images/products/botas-cuero-elegantes.webp',
     (SELECT id FROM products WHERE name = 'Botas de cuero elegantes')),
    ('/images/products/sueter-punto-gris.webp',
     (SELECT id FROM products WHERE name = 'Suéter de punto gris')),
    ('/images/products/buzo-blanco.webp',
     (SELECT id FROM products WHERE name = 'Buzo blanco'));
