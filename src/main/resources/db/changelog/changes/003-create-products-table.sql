--liquibase formatted sql

--changeset akramian005:003-create-products-table
create table products (
    id    bigint generated always as identity primary key,
    name  varchar(200)   not null,
    price numeric(12, 2) not null check (price > 0)
);
--rollback drop table products;
