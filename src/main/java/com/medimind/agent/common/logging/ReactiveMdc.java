package com.medimind.agent.common.logging;

import org.slf4j.MDC;
import reactor.util.context.Context;
import reactor.util.context.ContextView;

import java.util.function.Function;

public final class ReactiveMdc {

    private ReactiveMdc() {
    }

    public static Function<Context, Context> enrichChatContext(String sessionId, String userId) {
        return ctx -> ctx.put(LogContext.SESSION_ID, sessionId)
                .put(LogContext.USER_ID, userId);
    }

    public static void putContext(ContextView context) {
        putString(context, LogContext.TRACE_ID);
        putString(context, LogContext.SESSION_ID);
        putString(context, LogContext.USER_ID);
    }

    public static void clear() {
        MDC.remove(LogContext.TRACE_ID);
        MDC.remove(LogContext.SESSION_ID);
        MDC.remove(LogContext.USER_ID);
    }

    private static void putString(ContextView context, String key) {
        if (!context.hasKey(key)) {
            return;
        }
        context.getOrEmpty(key)
                .map(String::valueOf)
                .ifPresent(value -> MDC.put(key, value));
    }
}
