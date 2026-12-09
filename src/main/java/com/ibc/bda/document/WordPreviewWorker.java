package com.ibc.bda.document;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.*;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** A single bounded worker; tests dispatch jobs explicitly with an isolated renderer. */
@Component
@Profile("!test")
public class WordPreviewWorker {
    private final WordPreviewService service;
    private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor(r->{var t=new Thread(r,"bda-word-preview");t.setDaemon(true);return t;});
    public WordPreviewWorker(WordPreviewService service){this.service=service;}
    @PostConstruct void start(){worker.scheduleWithFixedDelay(()->{try{service.runPending();}catch(Exception ex){org.slf4j.LoggerFactory.getLogger(getClass()).warn("Word preview queue will retry: {}",ex.getClass().getSimpleName());}},5,2,TimeUnit.SECONDS);}
    @PreDestroy void stop(){worker.shutdownNow();}
}
