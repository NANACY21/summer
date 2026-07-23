package com.matchacloud.basic.thread.collect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 集合的线程安全：
 * 1.集合线程不安全场景：仅并发写、读写混合会出现线程安全问题；单纯多线程并发读取无安全风险
 * 2.Vector 是线程安全集合，全部方法通过 synchronized 悲观锁实现同步，锁粒度大，并发执行性能差，不推荐使用
 * 3.CopyOnWriteArrayList 线程安全，底层采用写时复制（COW）机制：写操作通过 ReentrantLock 悲观锁独占执行，先复制一份新数组完成修改，再替换原有底层数组；读操作无锁，读取旧数组快照，适合读多写少场景，并非乐观锁
 * 4.HashMap、HashSet 均为非线程安全集合；解决方案区分：HashSet 选用 CopyOnWriteArraySet，HashMap 高并发场景优先使用 ConcurrentHashMap
 */
public class ThreadSafe {

    //线程不安全 底层动态数组 读写快，多线程并发读写报错
    ArrayList<String> list;

    //线程安全 写时复制数组 读极快、写很慢，读多写少首选
    CopyOnWriteArrayList safeList;

    public static List syncList(ArrayList list) {
        //线程安全 包装 ArrayList，全方法锁 读写都串行，并发性能差 遍历的时候仍要手动加锁，否则依然报并发修改异常
        return Collections.synchronizedList(list);
    }

}
