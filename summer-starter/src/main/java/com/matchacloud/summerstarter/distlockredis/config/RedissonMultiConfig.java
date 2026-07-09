package com.matchacloud.summerstarter.distlockredis.config;



import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RedissonMultiConfig {

    // 第一个客户端 redissonClient1
    // @Bean 不手动指定名称时，默认 beanName = 方法名
    @Bean(destroyMethod = "shutdown")
    public RedissonClient redissonClient1() {
        Config config = new Config();
        // 单节点redis配置，根据你自己redis地址修改
        config.useSingleServer()
                .setAddress("redis://127.0.0.1:6379")
                .setPassword("your-password")
                .setDatabase(0);
        return Redisson.create(config);
    }

    // 第二个客户端 redissonClient2
    @Bean(destroyMethod = "shutdown")
    public RedissonClient redissonClient2() {
        Config config = new Config();
        config.useSingleServer()
                .setAddress("redis://127.0.0.1:6379")
                .setPassword("your-password")
                .setDatabase(1); // 可以连同一个redis不同库，或不同redis实例
        return Redisson.create(config);
    }

    // 第三个客户端 redissonClient3
    @Bean(destroyMethod = "shutdown")
    public RedissonClient redissonClient3() {
        Config config = new Config();
        config.useSingleServer()
                .setAddress("redis://127.0.0.1:6379")
                .setPassword("your-password")
                .setDatabase(2);
        return Redisson.create(config);
    }
}
