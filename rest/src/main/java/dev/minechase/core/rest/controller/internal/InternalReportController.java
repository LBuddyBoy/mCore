package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.report.ReportHandler;
import dev.minechase.core.api.report.model.Report;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Reports and help requests.
 */
@RestController
@RequestMapping("/api/internal/reports")
public class InternalReportController extends InternalCrudController<Report> {

    public InternalReportController() {
        super("report");
    }

    @Override
    protected ReportHandler handler() {
        return InternalApi.core().getReportHandler();
    }

}
