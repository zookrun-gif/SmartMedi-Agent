package com.medimind.agent.ai.support;

import dev.langchain4j.reactor.TokenStreamToFluxAdapter;
import dev.langchain4j.service.TokenStream;
import reactor.core.publisher.Flux;

public final class TokenStreamFlux {

    private static final TokenStreamToFluxAdapter ADAPTER = new TokenStreamToFluxAdapter();

    private TokenStreamFlux() {
    }

    @SuppressWarnings("unchecked")
    public static Flux<String> toFlux(TokenStream tokenStream) {
        return (Flux<String>) ADAPTER.adapt(tokenStream);
    }
}
