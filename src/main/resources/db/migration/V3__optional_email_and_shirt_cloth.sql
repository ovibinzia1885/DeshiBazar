-- Customers register with name, username and phone. The email address is optional.
alter table users alter column email drop not null;

-- The cloth is for panjabi and for shirts.
update categories set name = 'Than Kapor' where name = 'Panjabi Than Kapor';

-- A formal shirt needs less cloth than a panjabi.
insert into product_lengths (product_id, position, yards)
select p.id, coalesce((select max(l.position) + 1 from product_lengths l where l.product_id = p.id), 0), 2
from products p join categories c on c.id = p.category_id
where c.type = 'FABRIC' and not exists (select 1 from product_lengths l where l.product_id = p.id and l.yards = 2);

insert into product_lengths (product_id, position, yards)
select p.id, coalesce((select max(l.position) + 1 from product_lengths l where l.product_id = p.id), 0), 2.25
from products p join categories c on c.id = p.category_id
where c.type = 'FABRIC' and not exists (select 1 from product_lengths l where l.product_id = p.id and l.yards = 2.25);
