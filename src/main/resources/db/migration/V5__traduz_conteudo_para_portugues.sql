-- Traduz para o português do Brasil os nomes das categorias, produtos, seções e estilos carregados na V3, sem mudar slugs, preços nem imagens.

update categoria set nome = 'Camisetas' where slug = 't-shirts';
update categoria set nome = 'Calças jeans' where slug = 'jeans';
update categoria set nome = 'Camisas' where slug = 'shirts';
update categoria set nome = 'Bermudas' where slug = 'shorts';

update produto
set nome = 'Camiseta com detalhes em faixa',
    descricao = 'Camiseta de algodão com faixa contrastante nos ombros e caimento solto para o dia a dia.'
where nome = 'T-shirt with Tape Details';

update produto
set nome = 'Calça jeans skinny',
    descricao = 'Calça jeans com elastano, perna justa e o clássico modelo de cinco bolsos.'
where nome = 'Skinny Fit Jeans';

update produto
set nome = 'Camisa xadrez',
    descricao = 'Camisa xadrez de manga longa em algodão macio, para usar aberta ou abotoada.'
where nome = 'Checkered Shirt';

update produto
set nome = 'Camiseta com mangas listradas',
    descricao = 'Camiseta gola redonda com mangas listradas, para um visual esportivo e casual.'
where nome = 'Sleeve Striped T-shirt';

update produto
set nome = 'Camisa com listras verticais',
    descricao = 'Camisa de manga curta com listras verticais, em tecido leve e fresco.'
where nome = 'Vertical Striped Shirt';

update produto
set nome = 'Camiseta estampada Courage',
    descricao = 'Camiseta de algodão macio com a estampa Courage em destaque na frente.'
where nome = 'Courage Graphic T-shirt';

update produto
set nome = 'Bermuda jeans de caimento solto',
    descricao = 'Bermuda jeans na altura do joelho, com caimento solto e confortável.'
where nome = 'Loose Fit Bermuda Shorts';

update produto
set nome = 'Calça jeans skinny desbotada',
    descricao = 'Calça jeans skinny com lavagem desbotada e elasticidade na medida para o conforto o dia todo.'
where nome = 'Faded Skinny Jeans';

update secao set titulo = 'Novidades' where slug = 'new-arrivals';
update secao set titulo = 'Mais vendidos' where slug = 'top-selling';
update secao set titulo = 'Encontre seu estilo' where slug = 'dress-style';
update secao set titulo = 'Clientes satisfeitos' where slug = 'happy-customers';

update estilo set nome = 'Casual' where slug = 'casual';
update estilo set nome = 'Social' where slug = 'formal';
update estilo set nome = 'Festa' where slug = 'party';
update estilo set nome = 'Academia' where slug = 'gym';
