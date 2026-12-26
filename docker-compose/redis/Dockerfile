# 基础镜像版本
FROM redis:8.12.2
# 作者
MAINTAINER anyfork
# 复制默认配置
COPY conf/redis.conf /etc/redis/redis.conf
# 复制acl配置
COPY conf/users.acl /etc/redis/users.acl