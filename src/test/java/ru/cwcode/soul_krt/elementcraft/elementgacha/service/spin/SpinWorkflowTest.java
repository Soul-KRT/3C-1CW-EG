package ru.cwcode.soul_krt.elementcraft.elementgacha.service.spin;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import static org.junit.jupiter.api.Assertions.*;

class SpinWorkflowTest {
    @Test void waitsForCommitBeforeDelivery() {
        List<String> calls = new ArrayList<>();
        CompletableFuture<Long> commit = new CompletableFuture<>();
        var flow = SpinWorkflow.run(() -> CompletableFuture.completedFuture(true), () -> commit,
            id -> { calls.add("deliver:" + id); return CompletableFuture.completedFuture(null); },
            () -> { calls.add("refund"); return CompletableFuture.completedFuture(true); });
        assertFalse(flow.isDone());
        assertTrue(calls.isEmpty());
        commit.complete(42L);
        flow.join();
        assertEquals(List.of("deliver:42"), calls);
    }
    @Test void insufficientBalanceDoesNotPersistOrRefund() {
        List<String> calls = new ArrayList<>();
        SpinWorkflow.run(() -> CompletableFuture.completedFuture(false),
            () -> { calls.add("persist"); return CompletableFuture.completedFuture(1L); },
            id -> { calls.add("deliver"); return CompletableFuture.completedFuture(null); },
            () -> { calls.add("refund"); return CompletableFuture.completedFuture(true); }).join();
        assertTrue(calls.isEmpty());
    }
    @Test void failedPersistenceRefundsExactlyOnceWithoutDelivery() {
        List<String> calls = new ArrayList<>();
        var flow = SpinWorkflow.run(() -> CompletableFuture.completedFuture(true),
            () -> CompletableFuture.<Long>failedFuture(new IllegalStateException("SQL failure")),
            id -> { calls.add("deliver"); return CompletableFuture.completedFuture(null); },
            () -> { calls.add("refund"); return CompletableFuture.completedFuture(true); });
        assertThrows(CompletionException.class, flow::join);
        assertEquals(List.of("refund"), calls);
    }
    @Test void synchronousFailureAfterPaymentAlsoRefunds() {
        List<String> calls = new ArrayList<>();
        var flow = SpinWorkflow.run(() -> CompletableFuture.completedFuture(true),
            () -> { throw new IllegalStateException("animation scheduling failed"); },
            id -> CompletableFuture.completedFuture(null),
            () -> { calls.add("refund"); return CompletableFuture.completedFuture(true); });
        assertThrows(CompletionException.class, flow::join);
        assertEquals(List.of("refund"), calls);
    }
    @Test void failedRefundRemainsVisibleForManualReconciliation() {
        IllegalStateException failure = new IllegalStateException("SQL failure");
        var flow = SpinWorkflow.run(() -> CompletableFuture.completedFuture(true),
            () -> CompletableFuture.failedFuture(failure), id -> CompletableFuture.completedFuture(null),
            () -> CompletableFuture.completedFuture(false));
        assertThrows(CompletionException.class, flow::join);
        assertTrue(failure.getSuppressed()[0].getMessage().contains("refund failed"));
    }
    @Test void failedDeliveryAfterCommitDoesNotRefundPersistedOpening() {
        List<String> calls = new ArrayList<>();
        var flow = SpinWorkflow.run(() -> CompletableFuture.completedFuture(true),
            () -> CompletableFuture.completedFuture(1L),
            id -> CompletableFuture.failedFuture(new IllegalStateException("reward command failed")),
            () -> { calls.add("refund"); return CompletableFuture.completedFuture(true); });
        assertThrows(CompletionException.class, flow::join);
        assertTrue(calls.isEmpty());
    }
    @Test void failedPaymentDoesNotRefundAnUnconfirmedDebit() {
        List<String> calls = new ArrayList<>();
        var flow = SpinWorkflow.run(() -> CompletableFuture.failedFuture(new IllegalStateException("payment failed")),
            () -> { calls.add("persist"); return CompletableFuture.completedFuture(1L); },
            id -> CompletableFuture.completedFuture(null),
            () -> { calls.add("refund"); return CompletableFuture.completedFuture(true); });
        assertThrows(CompletionException.class, flow::join);
        assertTrue(calls.isEmpty());
    }
}
