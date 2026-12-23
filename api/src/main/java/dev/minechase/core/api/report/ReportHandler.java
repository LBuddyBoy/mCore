package dev.minechase.core.api.report;

import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.backend.document.DocumentHandler;
import dev.minechase.core.api.backend.document.DocumentStore;
import dev.minechase.core.api.backend.document.MongoDocumentStore;
import dev.minechase.core.api.report.model.Report;
import dev.minechase.core.api.report.packet.ReportDeletePacket;
import dev.minechase.core.api.report.packet.ReportUpdatePacket;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ReportHandler extends DocumentHandler<Report> {

    public ReportHandler() {
        this(new MongoDocumentStore<>("Reports", Report::new, ReportUpdatePacket::new, ReportDeletePacket::new));
    }

    public ReportHandler(DocumentStore<Report> store) {
        super("reports", store, Report::new);
    }

    public Map<UUID, Report> getReports() {
        return this.getValues();
    }

    /**
     * Marks a report as resolved, then leaves a message for the player who sent it.
     * If it can't be saved, the future fails, the report stays open and the player isn't told anything.
     */
    public CompletableFuture<Void> pushResolve(Report report, UUID resolvedBy, String message) {
        Report resolved = this.parse(report.toDocument());
        resolved.remove(resolvedBy, message);

        return this.pushUpdate(resolved).thenRun(() -> this.notifySender(resolved));
    }

    private void notifySender(Report report) {
        CoreAPI.getInstance().getUserHandler().getOrCreateAsync(report.getSenderUUID()).whenCompleteAsync((user, throwable) -> {
            if (throwable != null) {
                CoreAPI.getInstance().warning("Couldn't tell " + report.getSenderUUID() + " that their " + report.getType() + " was resolved: " + throwable);
                return;
            }

            user.getPendingMessages().add(report.getResolvedMessage());
            user.save();
        }, CoreAPI.POOL);
    }

}
