-- The 360 degree view: pictures taken around a product, in the order of the turn.
create table product_spin_images (
    product_id bigint       not null constraint fk_spin_images_product references products,
    position   integer      not null,
    url        varchar(255) not null,
    primary key (product_id, position)
);

-- The sample products that still have their drawings get 24 rendered pictures.
insert into product_spin_images (product_id, position, url)
select i.product_id, t.turn_part * 6 + o.step,
       replace(replace(i.url, '/images/products/', '/images/spin/'), '-a.svg', '-')
           || case when t.turn_part * 6 + o.step < 10 then '0' else '' end || cast(t.turn_part * 6 + o.step as varchar(2)) || '.webp'
from product_images i
         cross join (select 0 as turn_part union all select 1 union all select 2 union all select 3) t
         cross join (select 0 as step union all select 1 union all select 2 union all select 3 union all select 4 union all select 5) o
where i.url like '/images/products/%-a.svg';
