# Redisson分布式锁全解：架构匹配锁、优缺点、宕机/续期/一致性、依赖代码、扩展场景
## 一、核心锁区分（先分清3种锁定义）
1. **RLock（普通可重入锁 `redissonClient.getLock("key")`）**
   作用：单个Redis节点上锁，支持可重入、自动续期、公平锁/非公平锁；底层Lua脚本保证原子加解锁。
2. **MultiLock（多锁聚合 `RedissonMultiLock`）**
   作用：同时持有**多个独立RLock**（多把锁全部拿到才算成功，释放必须全部释放）；无过半机制，所有节点全部成功才上锁。
3. **RedLock（红锁 `RedissonRedLock`）**
   作用：基于Redis官方Redlock算法，N个独立节点中**过半成功上锁**即获取锁，容错过半节点宕机。

## 二、5种Redis架构 -> 对应推荐锁、优缺点、续期/宕机/数据一致性方案
### 1）单实例Redis（单机单节点）
#### 推荐锁：RLock
##### 优缺点
- 优点：实现简单、性能最高、自动续期开箱即用、可重入；无网络多节点开销。
- 缺点：单点故障，Redis宕机锁直接丢失，分布式锁失效。
##### 续期解决
RLock内置**WatchDog看门狗**：默认锁超时30s，业务未执行完时，后台线程每10s自动续期；手动指定leaseTime时看门狗失效，需业务自行续期。
##### 宕机问题
Redis进程宕机/断电：锁直接消失，并发安全失效；解决方案：开启RDB/AOF持久化，AOF always最大程度避免锁丢失，但仍有极小丢数据窗口；生产不建议单机做分布式锁。
##### 数据准确性
单节点Lua原子操作，加锁、解锁、重入全部原子，无并发超抢问题；无主从同步延迟问题。

### 2）主从复制模式（1主N从，无哨兵自动切换）
#### 推荐锁：RLock
##### 优缺点
- 优点：主从数据备份，读走从库，分担压力；使用简单，和单机RLock代码一致。
- 致命缺点：**主从同步延迟 + 主节点宕机未同步锁**会丢锁：主刚加锁还没同步到从，主宕机，从晋升为主，锁直接消失，并发冲突。
##### 续期
同单机RLock，看门狗自动续期；续期命令只发送主节点，异步同步到从。
##### 宕机问题
1. 主宕机，从未同步锁：锁丢失，安全失效；
2. 解决方案：1. 不使用单纯主从做分布式锁；2. 改用哨兵/集群+RedLock；3. 业务增加幂等兜底。
##### 数据准确性
主从异步同步存在短暂数据不一致窗口，锁有失效风险；无过半容错机制。
##### 单主从架构下，如何安全使用 RLock（最优方案）
1. 持久化开启 开启 RDB+AOF everysec，主节点宕机尽量保留锁数据
2. 写入同步等待 Redis WAIT numreplicas timeout：加锁成功后，强制等待至少 1 个从节点同步完锁数据再返回客户端
3. 锁过期时间留缓冲 业务执行时间远小于锁 TTL，避免任务没做完锁自动释放
4. 哨兵切换限流 主从切换期间短暂拒绝加锁请求，规避切换间隙重复加锁

### 3）哨兵模式（1主N从+哨兵自动故障转移）
#### 推荐锁：RLock（不推荐RedLock）
##### 优缺点
- 优点：自动故障转移，主宕机哨兵自动选从升主；运维简单，社区最常用；看门狗自动续期。
- 缺点：依然存在**主从同步延迟丢锁**核心问题，哨兵只能切换节点，无法解决同步延迟；哨兵集群本身故障会导致切换失效。
##### 续期
RLock看门狗仅向当前主节点发送续期Lua；主切换后Redisson自动重连新主，续期逻辑无感。
##### 宕机问题
- 主宕机、锁未同步从：新主无锁，并发击穿；
- 缓解方案：Redis配置 `min-replicas-to-write` 强制主写入至少同步N个从才返回成功，降低丢锁概率，但无法彻底杜绝。
##### 数据准确性
异步主从同步天然存在一致性缺口，锁不能保证绝对安全，仅适用于允许极小概率并发冲突业务（非资金、订单核心场景）。

### 4）Redis Cluster集群（分片集群，16384槽，每槽主从）
#### 推荐锁：RLock（锁key固定落在某一个分片主节点）
##### 优缺点
- 优点：分片扩容，海量key支持；集群自带主从+故障转移；代码仍使用RLock，无需改造。
- 缺点：
    1. 锁key只存在单个分片主节点，该分片主从同步延迟宕机依旧丢锁；
    2. 跨分片无法用一把RLock锁住多个key；多key并发需MultiLock。
##### 续期
看门狗只向锁key所在分片主节点续期；集群槽迁移时Redisson自动适配节点。
##### 宕机问题
锁所在分片主宕机，未同步锁到从 -> 锁丢失；解决方案同哨兵，min-replicas-to-write + 业务幂等。
##### 数据准确性
仅单分片原子，跨分片无原子性；集群不支持RedLock，RedLock要求节点完全独立、无槽分配。

### 5）多个完全独立Redis实例（无主从、无集群、互相隔离N个单机）
分两种场景：
#### 场景A：需要极高锁安全性（资金、订单、库存）-> 推荐 RedLock（红锁）
##### 优缺点
- 优点：过半机制容错，最多(N-1)/2台节点宕机锁不丢失；彻底规避单节点/主从同步丢锁问题；分布式锁理论安全。
- 缺点：多节点网络往返，性能损耗大；时钟漂移会影响锁失效判断；运维复杂，需维护多套独立Redis。
##### 续期
RedLock底层封装多个RLock，每个独立节点各自触发WatchDog看门狗自动续期；任意节点续期失败不影响整体锁，只要过半节点持有锁就有效。
##### 宕机问题
最多允许一半以下节点宕机，锁依旧安全；超过半数节点宕机锁自动释放，防止死锁。
##### 数据准确性
过半节点成功加锁才算持有锁，单节点丢失锁不影响整体一致性；无主从同步延迟漏洞。

#### 场景B：必须同时锁定多个业务资源（多key跨独立实例）-> 推荐 MultiLock
##### 优缺点
- 优点：批量锁定多把独立RLock，适用于多资源同时占用场景；兼容可重入。
- 缺点：无过半容错，任意一个节点宕机/锁获取失败，整体上锁失败；性能比RedLock更差。
##### 续期
所有子锁各自看门狗独立续期，任意节点续期失败不会释放整体锁，只有主动unlock才释放。
##### 宕机问题
其中一个Redis节点宕机、锁无法释放，会导致MultiLock永久占用，必须设置leaseTime兜底超时。
##### 数据准确性
强一致要求所有节点同时持有锁，一致性最强，但可用性最低。

## 三、Redis架构模式是否会频繁变动？
1. **线上生产环境几乎不会频繁变动**
    - 单实例、主从、哨兵、集群架构是基础设施层固定部署方案，上线后长期稳定；扩容/迁移/切换属于重大运维操作，按月/季度级别。
2. **仅以下场景会变动**
    - 集群分片扩容、节点下线；哨兵主自动故障转移（宕机才触发，低频）；机房迁移、Redis版本升级；测试环境频繁启停节点。
3. **影响**
   Redisson内置自动重连、集群槽路由、哨兵主自动发现，架构小幅变动业务代码无需修改锁逻辑；仅部署架构切换（单机->集群->独立多实例）才需要更换锁实现。

## 四、完整使用方式：Maven依赖 + Java代码
### 1）Maven依赖
```xml
<!-- SpringBoot整合Redisson，推荐 -->
<dependency>
    <groupId>org.redisson</groupId>
    <artifactId>redisson-spring-boot-starter</artifactId>
    <version>3.23.5</version>
</dependency>
```
纯Java原生不依赖Spring：
```xml
<dependency>
    <groupId>org.redisson</groupId>
    <artifactId>redisson</artifactId>
    <version>3.23.5</version>
</dependency>
```

### 2）基础配置（application.yml哨兵示例，集群/单机可切换）
```yaml
spring:
  redis:
    redisson:
      config: |
        sentinelServersConfig:
          masterName: "mymaster"
          password: 123456
          sentinelAddresses:
            - "redis://127.0.0.1:26379"
            - "redis://127.0.0.1:26380"
          minIdleConnections: 5
```

### 3）代码示例
#### 1. RLock 通用锁（单机/主从/哨兵/集群）
```java
@Autowired
RedissonClient redissonClient;

public void testRLock() {
    String lockKey = "stock_lock_1001";
    RLock lock = redissonClient.getLock(lockKey);
    try {
        // 尝试加锁，等待10s，看门狗自动续期
        boolean acquire = lock.tryLock(10, TimeUnit.SECONDS);
        if (acquire) {
            // 业务逻辑
            System.out.println("执行业务");
        }
    } finally {
        // 必须判断当前持有锁才释放，防止释放别人锁
        if (lock.isHeldByCurrentThread()) {
            lock.unlock();
        }
    }
}
```

#### 2. RedLock 红锁（多独立Redis实例）
```java
public void testRedLock() {
    RLock lock1 = redissonClient1.getLock("order_lock");
    RLock lock2 = redissonClient2.getLock("order_lock");
    RLock lock3 = redissonClient3.getLock("order_lock");
    RedissonRedLock redLock = new RedissonRedLock(lock1, lock2, lock3);

    try {
        boolean ok = redLock.tryLock(10, 30, TimeUnit.SECONDS);
        if (ok) {
            // 高安全业务
        }
    } finally {
        if (redLock.isHeldByCurrentThread()) {
            redLock.unlock();
        }
    }
}
```

#### 3. MultiLock 多锁聚合（多资源同时锁定）
```java
public void testMultiLock() {
    RLock lockA = redissonClient.getLock("goodsA");
    RLock lockB = redissonClient.getLock("goodsB");
    RedissonMultiLock multiLock = new RedissonMultiLock(lockA, lockB);

    try {
        boolean lock = multiLock.tryLock(5, TimeUnit.SECONDS);
        if (lock) {
            // 同时操作A、B两个资源
        }
    } finally {
        if (multiLock.isHeldByCurrentThread()) {
            multiLock.unlock();
        }
    }
}
```

## 五、续期、宕机、数据准确性统一总结
### 1）续期统一机制
1. 不传leaseTime（只传等待时间）：开启**WatchDog看门狗**，默认锁30s，每10s自动续期；
2. 手动指定leaseTime：关闭看门狗，锁到期自动释放，长业务需手动定时续期；
3. RedLock/MultiLock：内部每个子RLock独立看门狗续期，互不干扰。

### 2）宕机兜底方案通用
1. 单机/主从/哨兵/集群：主从同步延迟丢锁风险，业务层增加**幂等校验**兜底；配置min-replicas-to-write降低丢锁概率；开启AOF持久化。
2. 多独立实例RedLock：过半容错，单节点宕机不失效；
3. MultiLock：任一节点宕机锁卡死，必须设置leaseTime超时自动释放。

### 3）数据准确性分级
1. 最高安全：独立多实例 + RedLock（资金、库存、扣减）
2. 中等安全：哨兵/集群 RLock（普通业务、活动抽奖）
3. 低安全：单机/单纯主从（测试、内部非核心任务）

## 六、Redisson除分布式锁外常用场景（精简）
1. 分布式信号量 RSemaphore：限流、并发控制（接口限流、任务并发数）
2. 分布式读写锁 RReadWriteLock：读多写少场景（缓存更新、商品详情）
3. 公平锁/联锁/可重入锁：复杂多资源竞争
4. 分布式限流器 RRateLimiter：API限流、令牌桶限流
5. 分布式队列（RQueue/RBlockingQueue）：延时队列、消息队列、异步任务
6. 分布式Map/缓存 RMap：本地缓存替代、分布式共享对象
7. 分布式定时任务、延时任务 RDelayedQueue：订单超时取消、超时通知
8. 分布式原子计数器 RAtomicLong：分布式自增ID、库存扣减计数
9. 分布式栅栏 RCountDownLatch：多线程任务等待聚合
10. 布隆过滤器 RBloomFilter：缓存穿透拦截、黑名单过滤