-- Troca o caminho local das imagens de produtos e estilos pela URL completa do objeto no armazenamento.

update produto
set imagem_url = trim(trailing '/' from '${imagens-endpoint}') || '/${imagens-bucket}/'
    || regexp_replace(imagem_url, '^.*/', '')
where imagem_url like '/imagens/%';

update estilo
set imagem_url = trim(trailing '/' from '${imagens-endpoint}') || '/${imagens-bucket}/'
    || regexp_replace(imagem_url, '^.*/', '')
where imagem_url like '/imagens/%';
