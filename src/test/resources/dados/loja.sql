-- Carrega nos testes o catálogo e a Homepage de exemplo, com os mesmos dados do script de carga da loja.

insert into categoria (nome, slug) values
    ('Camisetas', 't-shirts'),
    ('Calças jeans', 'jeans'),
    ('Camisas', 'shirts'),
    ('Bermudas', 'shorts');

insert into produto (nome, descricao, preco, preco_original, nota, estoque, ativo, imagem_url, categoria_id) values
    ('Camiseta com detalhes em faixa',
     'Camiseta de algodão com faixa contrastante nos ombros e caimento solto para o dia a dia.',
     120.00, null, 4.5, 50, true, 'http://localhost:1/bucket-de-teste/t-shirt-with-tape-details.avif',
     (select id from categoria where slug = 't-shirts')),
    ('Calça jeans skinny',
     'Calça jeans com elastano, perna justa e o clássico modelo de cinco bolsos.',
     240.00, 260.00, 3.5, 50, true, 'http://localhost:1/bucket-de-teste/skinny-fit-jeans.avif',
     (select id from categoria where slug = 'jeans')),
    ('Camisa xadrez',
     'Camisa xadrez de manga longa em algodão macio, para usar aberta ou abotoada.',
     180.00, null, 4.5, 50, true, 'http://localhost:1/bucket-de-teste/checkered-shirt.avif',
     (select id from categoria where slug = 'shirts')),
    ('Camiseta com mangas listradas',
     'Camiseta gola redonda com mangas listradas, para um visual esportivo e casual.',
     130.00, 160.00, 4.5, 50, true, 'http://localhost:1/bucket-de-teste/sleeve-striped-t-shirt.avif',
     (select id from categoria where slug = 't-shirts')),
    ('Camisa com listras verticais',
     'Camisa de manga curta com listras verticais, em tecido leve e fresco.',
     212.00, 232.00, 5.0, 50, true, 'http://localhost:1/bucket-de-teste/vertical-striped-shirt.avif',
     (select id from categoria where slug = 'shirts')),
    ('Camiseta estampada Courage',
     'Camiseta de algodão macio com a estampa Courage em destaque na frente.',
     145.00, null, 4.0, 50, true, 'http://localhost:1/bucket-de-teste/courage-graphic-t-shirt.avif',
     (select id from categoria where slug = 't-shirts')),
    ('Bermuda jeans de caimento solto',
     'Bermuda jeans na altura do joelho, com caimento solto e confortável.',
     80.00, null, 3.0, 50, true, 'http://localhost:1/bucket-de-teste/loose-fit-bermuda-shorts.avif',
     (select id from categoria where slug = 'shorts')),
    ('Calça jeans skinny desbotada',
     'Calça jeans skinny com lavagem desbotada e elasticidade na medida para o conforto o dia todo.',
     210.00, null, 4.5, 50, true, 'http://localhost:1/bucket-de-teste/faded-skinny-jeans.avif',
     (select id from categoria where slug = 'jeans'));

insert into secao (slug, titulo, tipo, ordem, ativa) values
    ('new-arrivals', 'Novidades', 'PRODUTOS', 1, true),
    ('top-selling', 'Mais vendidos', 'PRODUTOS', 2, true),
    ('dress-style', 'Encontre seu estilo', 'ESTILOS', 3, true),
    ('happy-customers', 'Clientes satisfeitos', 'AVALIACOES', 4, true);

insert into secao_produto (secao_id, produto_id, ordem) values
    ((select id from secao where slug = 'new-arrivals'),
     (select id from produto where nome = 'Camiseta com detalhes em faixa'), 1),
    ((select id from secao where slug = 'new-arrivals'),
     (select id from produto where nome = 'Calça jeans skinny'), 2),
    ((select id from secao where slug = 'new-arrivals'),
     (select id from produto where nome = 'Camisa xadrez'), 3),
    ((select id from secao where slug = 'new-arrivals'),
     (select id from produto where nome = 'Camiseta com mangas listradas'), 4),
    ((select id from secao where slug = 'top-selling'),
     (select id from produto where nome = 'Camisa com listras verticais'), 1),
    ((select id from secao where slug = 'top-selling'),
     (select id from produto where nome = 'Camiseta estampada Courage'), 2),
    ((select id from secao where slug = 'top-selling'),
     (select id from produto where nome = 'Bermuda jeans de caimento solto'), 3),
    ((select id from secao where slug = 'top-selling'),
     (select id from produto where nome = 'Calça jeans skinny desbotada'), 4);

insert into estilo (nome, slug, imagem_url, ordem) values
    ('Casual', 'casual', 'http://localhost:1/bucket-de-teste/casual.avif', 1),
    ('Social', 'formal', 'http://localhost:1/bucket-de-teste/formal.avif', 2),
    ('Festa', 'party', 'http://localhost:1/bucket-de-teste/party.avif', 3),
    ('Academia', 'gym', 'http://localhost:1/bucket-de-teste/gym.avif', 4);
