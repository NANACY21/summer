package com.matchacloud.summerstarter.distlockredis;

import org.redisson.RedissonMultiLock;
import org.redisson.RedissonRedLock;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 分布式锁介绍：
 * 1.分布式锁适用于业务服务实例集群场景，业务服务单实例使用JVM锁即可
 * 2.原始基础实现：setnx命令，获取到锁，执行。获取不到锁，阻塞/返回/重试 思考：lock和trylock的区别
 * <p>
 * redis分布式锁可能存在的问题：
 * 1.锁续期问题：业务耗时长 锁过期续期
 * 2.redis集群某实例宕机导致分布式锁失效：
 * 缓存集群为主从架构(最终一致性)，线程A获取到锁(主节点写入)后主挂了，从变成主但是没主从复制，线程B获取锁成功->分布式锁失效
 * 3.线程1释放锁 释放的是线程2持有的锁 因为锁是同一把(redis的同一个key)。一把锁的获取/释放操作必须是同一个线程
 * <p>
 * Redisson介绍：
 * 1.Redisson：Redis提供的分布式锁框架
 * 2.获取锁是自旋锁机制
 * <p>
 * Redisson能规避的问题：
 * 1.Redisson是线程id和uuid绑定一起，从而保证线程不会释放另一个线程的锁
 * 2.续期问题：watch dog看门狗
 */
@Service
public class RedisDistLock {

    @Autowired
    @Qualifier("redissonClient1")
    RedissonClient redissonClient;

    // 注入第一个客户端 redissonClient1
    @Autowired
    //todo
    @Qualifier("redissonClient1")
    private RedissonClient redissonClient1;

    @Autowired
    @Qualifier("redissonClient2")
    private RedissonClient redissonClient2;

    @Autowired
    @Qualifier("redissonClient3")
    private RedissonClient redissonClient3;

    public void testRLock() throws InterruptedException {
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

    /**
     * 三个 RedissonClient 是三个独立连接池，即使连同一台 Redis、同一个 key order_lock，三把锁互相独立，互不阻塞；
     *
     * @throws InterruptedException
     */
    public void testRedLock() throws InterruptedException {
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

    public void testMultiLock() throws InterruptedException {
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

}
