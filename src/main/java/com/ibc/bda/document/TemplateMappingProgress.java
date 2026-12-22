package com.ibc.bda.document;

import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Ephemeral request progress only. No background jobs, database writes, or business approval state. */
@Component
public class TemplateMappingProgress {
    public enum Action { AUTO_CONFIRM, COMPILE }

    public record Request(String actor, String template, Action action, String token) {
        public Request {
            if (token == null || !token.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "진행 상태 식별값을 확인하세요.");
            }
            token = token.toLowerCase(Locale.ROOT);
        }
    }

    public record Tick(String phase,int processed,int total,int confirmed,int unchanged){}
    public record View(String state,Tick progress,long elapsedMillis){}
    private record Job(Request request, Instant started, Instant updated, String state, Tick tick) {}
    private final Map<String, Job> jobs = new LinkedHashMap<>();
    private final Clock clock;
    public TemplateMappingProgress(){this(Clock.systemUTC());}
    TemplateMappingProgress(Clock clock){this.clock=clock;}

    private void expire() {
        Instant oldest = clock.instant().minus(Duration.ofMinutes(30));
        jobs.values().removeIf(job -> job.updated().isBefore(oldest));
    }

    public synchronized void start(Request request) {
        expire();
        if (jobs.containsKey(request.token())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 사용한 요청입니다. 처리 결과를 확인한 뒤 다시 시도하세요.");
        }
        if (jobs.size() >= 256) {
            var completed = jobs.values().stream().filter(job -> !job.state().equals("RUNNING")).findFirst();
            if (completed.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "진행 중인 작업이 많습니다. 잠시 후 다시 시도하세요.");
            }
            jobs.remove(completed.get().request().token());
        }
        Instant now = clock.instant();
        jobs.put(request.token(), new Job(request, now, now, "RUNNING", new Tick("VALIDATING", 0, 0, 0, 0)));
    }

    public synchronized void update(Request request, Tick tick) {
        var job = jobFor(request);
        if (job != null && job.state().equals("RUNNING")) save(job, "RUNNING", tick);
    }

    public synchronized void complete(Request request) {
        var job = jobFor(request);
        if (job == null || !job.state().equals("RUNNING")) return;
        var tick = job.tick();
        int processed = tick.processed();
        save(job, "COMPLETED", new Tick("COMPLETED", processed, processed, tick.confirmed(), tick.unchanged()));
    }

    public synchronized void fail(Request request) {
        var job = jobFor(request);
        if (job != null && job.state().equals("RUNNING")) save(job, "FAILED", new Tick("FAILED", 0, 0, 0, 0));
    }

    public synchronized View read(Request request) {
        expire();
        var job = jobFor(request);
        // The poll may reach the server before its POST starts. No user/template data is disclosed here.
        if (job == null) return new View("WAITING", new Tick("VALIDATING", 0, 0, 0, 0), 0);
        Instant end = job.state().equals("RUNNING") ? clock.instant() : job.updated();
        return new View(job.state(), job.tick(), Math.max(0, Duration.between(job.started(), end).toMillis()));
    }

    private Job jobFor(Request request) {
        var job = jobs.get(request.token());
        if (job != null && !job.request().equals(request)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "진행 상태를 찾을 수 없습니다.");
        }
        return job;
    }

    private void save(Job job, String state, Tick tick) {
        jobs.put(job.request().token(), new Job(job.request(), job.started(), clock.instant(), state, tick));
    }
}
