create sequence if not exists shipment_seq start with 1001;

create table if not exists shipments (
    id          varchar(64) primary key,
    carrier     varchar(64),
    origin      varchar(255) not null,
    destination varchar(255) not null,
    status      varchar(32) not null,
    detail      varchar(1000),
    updated_at  timestamp with time zone not null
);
