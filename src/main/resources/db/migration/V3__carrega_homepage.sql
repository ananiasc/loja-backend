-- Carrega as categorias, os produtos, as seções e os estilos iniciais da Homepage.

insert into categoria (nome, slug) values
    ('T-shirts', 't-shirts'),
    ('Jeans', 'jeans'),
    ('Shirts', 'shirts'),
    ('Shorts', 'shorts');

insert into produto (nome, descricao, preco, preco_original, nota, estoque, imagem_url, categoria_id) values
    ('T-shirt with Tape Details',
     'Cotton T-shirt with contrast tape along the shoulders and a relaxed everyday fit.',
     120.00, null, 4.5, 50, '/imagens/produtos/t-shirt-with-tape-details.avif',
     (select id from categoria where slug = 't-shirts')),
    ('Skinny Fit Jeans',
     'Stretch denim jeans with a skinny leg and a classic five-pocket design.',
     240.00, 260.00, 3.5, 50, '/imagens/produtos/skinny-fit-jeans.avif',
     (select id from categoria where slug = 'jeans')),
    ('Checkered Shirt',
     'Long-sleeve checkered shirt in soft brushed cotton, easy to wear open or buttoned.',
     180.00, null, 4.5, 50, '/imagens/produtos/checkered-shirt.avif',
     (select id from categoria where slug = 'shirts')),
    ('Sleeve Striped T-shirt',
     'Crew neck T-shirt with striped sleeves for a sporty, casual look.',
     130.00, 160.00, 4.5, 50, '/imagens/produtos/sleeve-striped-t-shirt.avif',
     (select id from categoria where slug = 't-shirts')),
    ('Vertical Striped Shirt',
     'Short-sleeve shirt with vertical stripes in a light and breathable fabric.',
     212.00, 232.00, 5.0, 50, '/imagens/produtos/vertical-striped-shirt.avif',
     (select id from categoria where slug = 'shirts')),
    ('Courage Graphic T-shirt',
     'Soft cotton T-shirt with a bold courage graphic printed on the front.',
     145.00, null, 4.0, 50, '/imagens/produtos/courage-graphic-t-shirt.avif',
     (select id from categoria where slug = 't-shirts')),
    ('Loose Fit Bermuda Shorts',
     'Knee-length denim Bermuda shorts with a comfortable loose fit.',
     80.00, null, 3.0, 50, '/imagens/produtos/loose-fit-bermuda-shorts.avif',
     (select id from categoria where slug = 'shorts')),
    ('Faded Skinny Jeans',
     'Skinny jeans with a faded wash and just enough stretch for all-day comfort.',
     210.00, null, 4.5, 50, '/imagens/produtos/faded-skinny-jeans.avif',
     (select id from categoria where slug = 'jeans'));

insert into secao (slug, titulo, tipo, ordem) values
    ('new-arrivals', 'New Arrivals', 'PRODUTOS', 1),
    ('top-selling', 'Top Selling', 'PRODUTOS', 2),
    ('dress-style', 'Browse by dress style', 'ESTILOS', 3),
    ('happy-customers', 'Our happy customers', 'AVALIACOES', 4);

insert into secao_produto (secao_id, produto_id, ordem) values
    ((select id from secao where slug = 'new-arrivals'),
     (select id from produto where nome = 'T-shirt with Tape Details'), 1),
    ((select id from secao where slug = 'new-arrivals'),
     (select id from produto where nome = 'Skinny Fit Jeans'), 2),
    ((select id from secao where slug = 'new-arrivals'),
     (select id from produto where nome = 'Checkered Shirt'), 3),
    ((select id from secao where slug = 'new-arrivals'),
     (select id from produto where nome = 'Sleeve Striped T-shirt'), 4),
    ((select id from secao where slug = 'top-selling'),
     (select id from produto where nome = 'Vertical Striped Shirt'), 1),
    ((select id from secao where slug = 'top-selling'),
     (select id from produto where nome = 'Courage Graphic T-shirt'), 2),
    ((select id from secao where slug = 'top-selling'),
     (select id from produto where nome = 'Loose Fit Bermuda Shorts'), 3),
    ((select id from secao where slug = 'top-selling'),
     (select id from produto where nome = 'Faded Skinny Jeans'), 4);

insert into estilo (nome, slug, imagem_url, ordem) values
    ('Casual', 'casual', '/imagens/estilos/casual.avif', 1),
    ('Formal', 'formal', '/imagens/estilos/formal.avif', 2),
    ('Party', 'party', '/imagens/estilos/party.avif', 3),
    ('Gym', 'gym', '/imagens/estilos/gym.avif', 4);
