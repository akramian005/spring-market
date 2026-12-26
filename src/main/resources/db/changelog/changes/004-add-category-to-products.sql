--liquibase formatted sql

--changeset akramian005:004-add-category-to-products
alter table products add column category_id bigint not null references categories;
create index products_category_id_idx on products (category_id);
--rollback alter table products drop column category_id;
