package com.matchacloud.summerstarter.distlock;

/**
 * 分布式锁基于mysql实现方案：
 * 1.基于mysql悲观锁：
 * 类似多线程并发的同步关键字，多个客户端请求同时访问不同进程，
 * 多个进程并发访问数据库，对于修改的记录(共享资源)，修改前加排他锁，类似同步锁，
 * 进程1获取到了锁执行sql，(其实本质就是mysql多个连接的并发) 进程2获取不到锁则作出响应。
 * mysql innodb存储引擎，select for update，查询结果的数据被锁定(启用了排他锁 获取到了锁)，
 * 必须当前事务提交之后释放锁，这时其他阻塞的连接才能执行
 * 2.基于mysql乐观锁：
 * 乐观并发控制，不使用锁，使用版本号的概念，
 * 每次数据更新会伴随一个版本号。有点像cas，volatile
 * 3.基于mysql唯一索引：
 * (本案例)DistributeLockUtil分布式锁使用方式
 */
public class LockTest {

    // 全局唯一业务锁Key（不同业务使用不同key）
    private static final String BUSINESS_LOCK_KEY = "order:pay:lock_001";

    public static void main(String[] args) {
        // 模拟集群多个线程/实例并发抢锁
        for (int i = 0; i < 5; i++) {
            new Thread(LockTest::businessTask, "biz-thread-" + i).start();
        }
    }

    /**
     * 需互斥执行的业务逻辑
     */
    private static void businessTask() {
        // 1. 创建分布式锁实例
        DistributeLockUtil lock = DistributeLockUtil.create(BUSINESS_LOCK_KEY, null);
        try {
            // 2. 阻塞加锁，获取成功才往下执行
            lock.lock();
            System.out.println(Thread.currentThread().getName() + " 获取到分布式锁，开始执行业务");

            // ====================== 你的互斥业务逻辑 ======================
            // 模拟长耗时业务（超过初始过期时间，测试续期效果）
            try {
                Thread.sleep(400 * 1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            // ===========================================================

            System.out.println(Thread.currentThread().getName() + " 业务执行完成");
        } finally {
            // 3. 【强制】finally中释放锁，保证无论正常/异常都释锁
            lock.unlock();
            System.out.println(Thread.currentThread().getName() + " 已释放分布式锁");
        }
    }
}
