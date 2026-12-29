# 一 网关层IP黑白名单规范文档

## 1. 网关层IP黑白名单

网关层内置了全局级和路由级IP黑白名单过滤器，可以灵活组合配置，实现复杂的网关层面IP访问控制。黑名单具备IP访问拦截单一功能，白名单可以通过`mode`属性控制白名单准入或者豁免功能。网关层黑白名单都是针对少数IP进行控制，不宜配置大量IP，使用原则: 白名单准入、黑名单拦截。

## 2. IP黑白名单过滤器

全局过滤器通过实现`Ordered`接口或者`@Order`注解来配置过滤器执行顺序，`order`值越小越先执行，路由级过滤器执行顺序由在路由配置中注册的先后顺序决定。目前网关层全局白名单先于全局黑名单执行，路由级可以灵活组合，一般业务基本白名单优先。

| 序号 | 过滤器              | Order                 | 说明                                                        |
| ---- | ------------------- | --------------------- | ----------------------------------------------------------- |
| 1    | UidBlackGlobbalFilter | Integer.MIN_VALUE     | 全局白名单（`PASS` 豁免 / `ACCESS` 强准入）                 |
| 2    | IpBlackGlobalFilter | Integer.MIN_VALUE + 1 | 全局黑名单，命中直接拦截                                    |
| 3    | RouteWhiteIp        | 路由内顺序            | 路由白名单`RouteWhiteIp` 按 yaml `filters` 从上往下依次执行 |
| 4    | RouteBlackIp        | 路由内顺序            | 路由黑名单`RouteBlackIp` 按 yaml `filters` 从上往下依次执行 |

> 说明：路由过滤器没有统一order，Gateway 在单条路由内严格按列表顺序串行执行。

## 3. 白名单模式定义

白名单存在两种模式，必须明确配置 `mode`。

### PASS（豁免模式，推荐）

- 命中白名单：放行，继续往下执行后续过滤器（全局黑名单、路由策略继续校验）
- 未命中：进入下一条校验逻辑

### ACCESS（强准入模式）

- 命中白名单：放行，继续往下执行
- 未命中：直接拒绝，链路中断，后续所有过滤器不再执行
- 风险提示：开启后，后置黑名单策略基本失去作用，适合严格隔离场景

## 4. 黑名单行为定义

全局黑名单、路由黑名单统一规则，无 mode：

- 命中黑名单：拦截，链路中断，不再执行后续过滤器
- 未命中：放行，继续下一条校验

## 5. 配置示例
全局配置

```yaml
anyfork:
  global:
    ip:
      white:
        enabled: true
        mode: PASS
        ip-list: ["127.0.0.1"]
      black:
        enabled: true
        ip-list: ["10.0.0.0/24"]
```

路由配置

```yaml
routes:
  filters:
    - name: RouteWhiteIp
      args:
        enabled: true
        mode: ACCESS
        ip-list:
          - 192.168.1.10
          - 198.51.100.0/24
    - name: RouteBlackIp
      args:
        enabled: true
        ip-list:
          - 192.168.1.10
```

路由简化配置

```yaml
routes:
  filters:
    - RouteBlackIp=true,["192.168.1.200"]
```
