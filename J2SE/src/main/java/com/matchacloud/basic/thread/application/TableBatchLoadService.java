package com.matchacloud.basic.thread.application;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

/**
 * 场景：并发读数据库中客户表、物料表、供应商表，全读到内存后，再下一步操作
 * 注意点：
 * 1.查询db返回数据极大可能OOM 生产环境优先推荐分页 / 流式读取
 * 如果数据量大：改用分页分批读取，或者 mybatis 流式查询@ResultType(ResultSet.class)，不要一次性全放入内存
 * 2.数据库连接池：并发读 3 张表，会同时占用 3 个数据库连接，连接池最小配置要大于等于 3
 * <p>
 * 改进版本：大表防 OOM 的流式并发读取
 */
public class TableBatchLoadService {

    // 自定义线程池，不要直接用ForkJoinPool.commonPool，业务代码推荐自定义
    private static final ExecutorService executor = Executors.newFixedThreadPool(3);

    /**
     * 并发读取三张表，全部加载到内存，全部完成后执行业务
     */
    public void loadAllTableInMemory() throws ExecutionException, InterruptedException, TimeoutException {

        // 1.提交3个并发任务，每张表全表查询
        CompletableFuture<List<Map<String, Object>>> customerFuture = CompletableFuture.supplyAsync(() -> {
            // 全表查询，注意：大表会OOM！
            return new ArrayList<>();//todo 这里实际替换成db查询返回的数据
        }, executor);

        CompletableFuture<List<Map<String, Object>>> materialFuture = CompletableFuture.supplyAsync(() -> {
            return new ArrayList<>();//todo 这里实际替换成db查询返回的数据
        }, executor);

        CompletableFuture<List<Map<String, Object>>> supplierFuture = CompletableFuture.supplyAsync(() -> {
            return new ArrayList<>();//todo 这里实际替换成db查询返回的数据
        }, executor);

        // 等待三个任务全部执行完成
        CompletableFuture<Void> allFuture = CompletableFuture.allOf(customerFuture, materialFuture, supplierFuture);
        // 阻塞，直到所有任务结束 可以设置超时时间，防止查询卡死
        allFuture.get(30, TimeUnit.SECONDS); //30秒超时

        // =========全部读取完成，数据全部在内存中=========
        List<Map<String, Object>> customerList = customerFuture.get();
        List<Map<String, Object>> materialList = materialFuture.get();
        List<Map<String, Object>> supplierList = supplierFuture.get();

        System.out.println("客户表数量：" + customerList.size());
        System.out.println("物料表数量：" + materialList.size());
        System.out.println("供应商表数量：" + supplierList.size());

        // -------------------下一步业务操作-------------------
        doNextBusiness(customerList, materialList, supplierList);
    }


    /**
     * 后续业务逻辑，三张完整数据集入参
     */
    private void doNextBusiness(List<Map<String, Object>> customerList,
                                List<Map<String, Object>> materialList,
                                List<Map<String, Object>> supplierList) {
        // 你的业务逻辑，所有数据都在内存List中
    }

    // 服务销毁关闭线程池
    public void shutdown() {
        executor.shutdown();
    }
}
