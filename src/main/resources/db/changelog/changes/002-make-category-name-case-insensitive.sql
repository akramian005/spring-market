--liquibase formatted sql

--changeset akramian005:002-make-category-name-case-insensitive
alter table categories drop constraint categories_name_key;
create unique index categories_name_lower_key on categories (lower(name));
--rollback drop index categories_name_lower_key;
--rollback alter table categories add constraint categories_name_key unique (name);
