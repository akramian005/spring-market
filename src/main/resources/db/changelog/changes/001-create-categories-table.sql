--liquibase formatted sql

--changeset akramian005:001-create-categories-table
create table categories (
    id   bigint generated always as identity primary key,
    name varchar(100) not null unique
);
--rollback drop table categories;
