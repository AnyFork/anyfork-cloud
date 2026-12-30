#  **Spring Cloud Gateway功能分析汇总**

## 1. **网关功能设计总览**

网关核心职责聚焦于**入口共性治理**：访问日志记录收集、黑白名单访问控制、统一访问认证、全局异常处理。整体如下：

- **logback异步日志**：采用`AsyncAppender`异步记录网关日志和访问日志，日志记录不阻塞主链路，按功能分类记录，实现日志物理隔离。
- **多功能黑白名单自由组合**：定义多功能黑白名单，通过`Order` 固定黑白名单执行顺序，开关只控制启用状态，可灵活组合实现网关层复杂功能。
- **全局统一访问认证**：全局URL白名单豁免放行和JWT统一认证逻辑处理。
- **自定义异常处理器**，自定义网关层全局异常处理器，处理不同类型异常，包装异常信息，返回友好的提示信息。

## **2. 网关过滤器设计**

网关过滤器分为：全局访问日志过滤器（AccessLogGlobalFilter）、全局 IP 黑名单过滤器（IpBlackGlobalFilter）、全局 URL 黑名单过滤器（UrlBlackGlobalFilter）、全局 UID 黑名单过滤器（UidBlackGlobalFilter）、全局认证过滤器（AuthGlobalFilter，内置全局URL白名单豁免认证逻辑）和路由 IP/URL/UID 白名单（RouteWhiteFilterFactory）。每个过滤器根据功能可自由配置，通过 enabled 开关控制启停。

2.1 **过滤器组合与执行顺序**

| 顺序 | 过滤器 | 核心功能 | 时机 | 备注 |
| --- | --- | --- | --- | --- |
| -700 | AccessLogGlobalFilter | 记录访问日志 | 最外层 | 生成 / 透传 traceId，记录全量访问 |
| -600 | IpBlackGlobalFilter | IP黑名单拦截 | 认证前 | CIDR / 裸 IP，零分配位运算匹配 |
| -500 | UrlBlackGlobalFilter | URL黑名单拦截 | 认证前 | PathPattern 预解析匹配 |
| -400 | AuthGlobalFilter | JWT统一认证 | 认证中 | 内嵌全局URL白名单豁免 + JWT 校验 |
| -300 | UidBlackGlobalFilter | UID黑名单拦截 | 认证后 | UID黑名单采用Set存储，Set O (1) 查找 |
| -200 | RouteWhiteFilterFactory | 路由白名单豁免 | 认证后 | 单工厂支持 IP/URL/UID，多配置取交集 |

> 说明：
> 1、过滤器按顺序从上往下执行，除了`AccessLogGlobalFilter`之外，其他过滤器均默认关闭。
> 2、`AccessLogGlobalFilter`过滤器生成全局唯一链路追踪traceId, 同时透传到请求头和响应头，响应头同时暴露了`X-Trace-Id`字段
> 3、`AccessLogGlobalFilter`过滤器通过`exchange.getAttributes().put(GatewayAttributes.IP, clientIp);`向后透传IP，避免重复获取。
> 4、`AuthGlobalFilter`过滤器对URL白名单进行了豁免进入处理，JWT校验通过后，通过`exchange.getAttributes().put(GatewayAttributes.UID, uid);`向下透传UID，避免重复解析jwt.

2.2 **过滤器核心实现要点**

- **IP 匹配**：`CidrBlockMatcher`IP匹配器，采用平行`long[]` 存储 IPv4/IPv6 网段与掩码，纯位运算零分配，判断IP是否在预设名单。
- **URL 匹配**：`PathPatternParser` 预解析，请求时 `PathContainer.parsePath` 复用容器；非法模式跳过并 warn。
- **UID 匹配**：`Set.copyOf` 不可变集合；未认证请求 UID 为空直接放行，由认证拦截。
- **路由白名单**：通过`mode`区分维度，将IP、URL和UID白名单逻辑合并一个`FilterFactory`，可以配置多组不同的白名单，实现功能灵活组合数。
- **配置刷新**：`volatile` 字段 + `List.copyOf`/`Set.copyOf` 不可变快照，Nacos 刷新时在 setter 中重建 matcher，保证可见性与线程安全。
- **路由白名单多配置**：同一路由挂多个`RouteWhiteList` 为交集语义，全部命中才放行。

## 3. **网关异常处理设计**

自定义全局异常类 `GatewayExceptionHandler` 并实现 `ErrorWebExceptionHandler` 接口，覆写异常处理逻辑；通过自定义配置类 `GatewayExceptionConfig` 声明 `ErrorWebExceptionHandler` Bean 实例，以此覆盖 `DefaultErrorWebExceptionHandler` 默认异常处理逻辑。

- **按异常分类处理**：按异常类别`NoResourceFoundException` → `NotFoundException` → `ConnectException` → `ResponseStatusException` → 兜底，避免子类被父类吃掉。
- **异常日志打印**：统一采用error级别打印日志，便于统一分析处理。
- **统一带traceId**: 异常日志携带 `traceId`，并将异常分类写入 `BLOCK_REASON` attribute 供访问日志关联。
- **已提交响应处理**: 过滤器中若已封装提交响应，异常处理里判断 `response.isCommitted()`，已提交则直接 `Mono.error(ex)` 不再写响应。
- **异常状态码处理**: 获取不同异常的 `HttpStatus`，设置为 `ServerHttpResponse` 响应状态码和接口逻辑响应码，保证 HTTP 状态码与业务响应码一致。

## 4. **日志体系设计**

4.1  **四类日志文件职责**

| **日志文件** | **日志记录内容** | **写入方** | **保留** |
| :--- | :--- | :--- | :--- |
| `gateway-all.log` | 除访问 / 拦截外的所有应用与框架日志（INFO+） | root | 15 天 / 5GB |
| `gateway-access.log` | 仅 `GATEWAY_ACCESS` 的 JSON 行 | AccessLogGlobalFilter | 7 天 / 10GB |
| `gateway-block.log` | 仅 filter 包的 INFO/WARN 拦截日志 | 黑白名单过滤器 | 30 天 / 5GB |
| `gateway-error.log` | 仅 ERROR 级别（含 filter 包 ERROR） | root + filter logger | 30 天 / 3GB |

4.2 注意事项

- GATEWAY\_ACCESS 与 com.anyfork.gateway.filter 均设 additivity="false"，全量日志不包含访问和拦截，四类物理隔离。
- BLOCK\_FILE 用两个 LevelFilter 串联：WARN ACCEPT、INFO ACCEPT、其余 DENY，确保 ERROR 不进 block。
- ERROR\_FILE 用 ThresholdFilter level=ERROR。
- 所有文件走 AsyncAppender，neverBlock=true、discardingThreshold=0，队列满丢日志不阻塞 Netty。
