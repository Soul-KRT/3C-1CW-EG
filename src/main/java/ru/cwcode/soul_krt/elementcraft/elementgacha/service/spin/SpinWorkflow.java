package ru.cwcode.soul_krt.elementcraft.elementgacha.service.spin;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Function;
import java.util.function.Supplier;

/** Compensates only failures before a confirmed history commit. */
final class SpinWorkflow {
    private SpinWorkflow() {}

    static <T> CompletableFuture<Void> run(Supplier<CompletableFuture<Boolean>> payment,
                                          Supplier<CompletableFuture<T>> persist,
                                          Function<T, CompletableFuture<Void>> delivery,
                                          Supplier<CompletableFuture<Boolean>> refund) {
        return invoke(payment).thenCompose(paid -> {
            if (!paid) return CompletableFuture.completedFuture(null);
            return invoke(persist).handle((result, failure) -> {
                if (failure == null) return invoke(() -> delivery.apply(result));
                return invoke(refund).handle((refunded, refundFailure) -> {
                    if (refundFailure != null) failure.addSuppressed(refundFailure);
                    else if (!Boolean.TRUE.equals(refunded)) failure.addSuppressed(new IllegalStateException("Payment refund failed; manual reconciliation required"));
                    throw new CompletionException(failure);
                }).thenApply(ignored -> (Void) null);
            }).thenCompose(Function.identity());
        });
    }

    private static <T> CompletableFuture<T> invoke(Supplier<CompletableFuture<T>> action) {
        try { return action.get(); }
        catch (Throwable failure) { return CompletableFuture.failedFuture(failure); }
    }
}
