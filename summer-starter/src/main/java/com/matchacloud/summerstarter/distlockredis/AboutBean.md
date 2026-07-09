## 1. 写3个`@Bean RedissonClient`方法 + 引入redisson-spring-boot-starter
容器内 **一共3个RedissonClient Bean**，starter的自动装配不会再生成额外的RedissonClient。
### 原因：SpringBoot自动配置的条件注解
Redisson自动配置类 `RedissonAutoConfiguration` 核心条件：
```java
@ConditionalOnMissingBean(RedissonClient.class)
```
含义：**只有容器里不存在任何RedissonClient类型Bean时，才自动创建1个**。
你手动定义了3个同类型@Bean，容器已经存在该类型Bean，`@ConditionalOnMissingBean` 不满足，自动装配失效，不会额外新增。

## 2. 不写任何RedissonClient的@Bean方法 + 引入redisson-spring-boot-starter
容器自动生成 **1个RedissonClient Bean**。
满足`@ConditionalOnMissingBean`，自动配置生效，只实例化一个。

## 补充关键细节
1. 3个手动Bean互相独立，Bean名称为对应方法名，注入时必须搭配`@Qualifier("方法名")`区分；
2. `@Bean`默认单例，三个方法各执行一次，生成3个独立对象；
3. 冲突逻辑总结：
    - 手动定义同类型Bean > 自动配置；
    - 只要容器已有目标类型Bean，`@ConditionalOnMissingBean` 自动配置直接跳过。

## 极简总结
- 不可能同时出现自动生成的1个 + 自定义3个，二者互斥。