package com.medimind.agent.biz.config;

import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RedissonConfig {

    @Bean(destroyMethod = "shutdown")
    @ConditionalOnProperty(name = "medimind.redis.mode", havingValue = "cluster")
    public RedissonClient clusterRedissonClient(
            @Value("${spring.data.redis.host}") String host,
            @Value("${spring.data.redis.port:6379}") int port,
            @Value("${spring.data.redis.password:}") String password
    ) {
        Config config = new Config();
        var clusterConfig = config.useClusterServers()
                .addNodeAddress("redis://" + host + ":" + port)
                .setScanInterval(2000)
                .setConnectTimeout(10000)
                .setTimeout(3000)
                .setRetryAttempts(3)
                .setRetryInterval(1500);
        if (password != null && !password.isBlank()) {
            clusterConfig.setPassword(password);
        }
        return Redisson.create(config);
    }

    @Bean(destroyMethod = "shutdown")
    @ConditionalOnProperty(name = "medimind.redis.mode", havingValue = "single", matchIfMissing = true)
    public RedissonClient singleRedissonClient(
            @Value("${spring.data.redis.host:localhost}") String host,
            @Value("${spring.data.redis.port:6379}") int port,
            @Value("${spring.data.redis.password:}") String password
    ) {
        Config config = new Config();
        var singleConfig = config.useSingleServer()
                .setAddress("redis://" + host + ":" + port)
                .setConnectTimeout(10000)
                .setTimeout(3000);
        if (password != null && !password.isBlank()) {
            singleConfig.setPassword(password);
        }
        return Redisson.create(config);
    }
}
