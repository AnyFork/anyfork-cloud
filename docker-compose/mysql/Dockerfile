# mysql基础镜像
FROM mysql:8.4
# 复制默认配置到容器
COPY conf/my.cnf /etc/mysql/conf.d/my.cnf
# 复制需要初始化SQL
COPY init/*.sql /docker-entrypoint-initdb.d/
