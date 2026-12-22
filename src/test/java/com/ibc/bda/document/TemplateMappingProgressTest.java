package com.ibc.bda.document;

import com.ibc.bda.document.TemplateMappingProgress.Action;
import com.ibc.bda.document.TemplateMappingProgress.Request;
import java.time.*;import java.util.*;import org.junit.jupiter.api.Test;import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class TemplateMappingProgressTest {
    static final class TestClock extends Clock {Instant now=Instant.parse("2026-12-16T00:00:00Z");public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId z){return this;}public Instant instant(){return now;}}
    @Test void progressIsUncommittedUntilControllerPublishesCompletion(){
        var clock = new TestClock();
        var tracker = new TemplateMappingProgress(clock);
        var request = new Request("author", "template", Action.AUTO_CONFIRM, UUID.randomUUID().toString());
        tracker.start(request);
        assertEquals("VALIDATING", tracker.read(request).progress().phase());
        clock.now = clock.now.plusSeconds(2);
        tracker.update(request, new TemplateMappingProgress.Tick("CONNECTING", 2, 4, 1, 1));
        assertEquals(2000, tracker.read(request).elapsedMillis());
        tracker.update(request, new TemplateMappingProgress.Tick("COMMITTING", 4, 5, 2, 2));
        assertEquals("RUNNING", tracker.read(request).state());
        tracker.complete(request);
        assertEquals("COMPLETED", tracker.read(request).state());
        assertEquals(4, tracker.read(request).progress().total());
        assertEquals(2, tracker.read(request).progress().confirmed());
    }
    @Test void ownershipDuplicatesAndFailuresNeverExposeAnotherRequestsCounts(){
        var tracker = new TemplateMappingProgress();
        String token = UUID.randomUUID().toString();
        var request = new Request("author", "template", Action.COMPILE, token);
        tracker.start(request);
        for (var other : List.of(
                new Request("other", "template", Action.COMPILE, token),
                new Request("author", "other-template", Action.COMPILE, token),
                new Request("author", "template", Action.AUTO_CONFIRM, token))) {
            assertEquals(404, assertThrows(ResponseStatusException.class, () -> tracker.read(other)).getStatusCode().value());
        }
        assertEquals(409, assertThrows(ResponseStatusException.class, () -> tracker.start(request)).getStatusCode().value());
        tracker.update(request, new TemplateMappingProgress.Tick("COMMITTING", 4, 4, 0, 0));
        tracker.fail(request);
        assertEquals("FAILED", tracker.read(request).state());
        assertEquals(0, tracker.read(request).progress().processed());
    }
    @Test void pendingPollAndExpiredProgressDoNotRecreateJobs(){
        var clock = new TestClock();
        var tracker = new TemplateMappingProgress(clock);
        var request = new Request("author", "template", Action.AUTO_CONFIRM, UUID.randomUUID().toString());
        assertEquals("WAITING", tracker.read(request).state());
        tracker.start(request);
        clock.now = clock.now.plus(Duration.ofMinutes(31));
        assertEquals("WAITING", tracker.read(request).state());
        assertThrows(ResponseStatusException.class, () -> new Request("author", "template", Action.COMPILE, "not-a-token"));
    }
}
