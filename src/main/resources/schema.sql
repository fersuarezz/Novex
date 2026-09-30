drop table if exists ejemplo;

create table ejemplo (
    id int not null auto_increment primary key,
    nombre varchar(64) not null,
    descripcion varchar(255)
) engine=InnoDB default charset=utf8mb4;
