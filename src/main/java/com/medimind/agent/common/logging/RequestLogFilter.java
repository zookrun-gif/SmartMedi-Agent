package com.medimind.agent.common.logging;

import org.slf4j.MDC;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLogFilter implements WebFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestLogFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        long start = System.currentTimeMillis();
        String traceId = resolveTraceId(exchange.getRequest());
        String path = exchange.getRequest().getURI().getRawPath();
        String method = exchange.getRequest().getMethod().name();

        exchange.getAttributes().put(LogContext.TRACE_ID, traceId);
        exchange.getResponse().getHeaders().add(LogContext.TRACE_HEADER, traceId);

        return chain.filter(exchange)
                .contextWrite(ctx -> ctx.put(LogContext.TRACE_ID, traceId))
                .doOnSubscribe(sub -> log.info("收到接口请求，请求方法={}，请求路径={}，追踪ID={}", method, path, traceId))
                .doOnSuccess(done -> log.info("接口请求完成，请求方法={}，请求路径={}，响应状态={}，耗时={}ms，追踪ID={}",
                        method, path, exchange.getResponse().getStatusCode(),
                        System.currentTimeMillis() - start, traceId))
                .doOnError(error -> log.error("接口请求异常，请求方法={}，请求路径={}，耗时={}ms，追踪ID={}",
                        method, path, System.currentTimeMillis() - start, traceId, error))
                .doFinally(signal -> MDC.clear());
    }

    private String resolveTraceId(ServerHttpRequest request) {
        String incoming = request.getHeaders().getFirst(LogContext.TRACE_HEADER);
        if (incoming != null && !incoming.isBlank()) {
            return incoming.trim();
        }
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }
}
