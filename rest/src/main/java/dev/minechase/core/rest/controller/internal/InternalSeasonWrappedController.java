package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.season.SeasonWrappedHandler;
import dev.minechase.core.api.season.model.SeasonWrapped;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/internal/season-wrapped")
public class InternalSeasonWrappedController extends InternalSeasonController<SeasonWrapped> {

    public InternalSeasonWrappedController() {
        super("season wrapped");
    }

    @Override
    protected SeasonWrappedHandler handler() {
        return InternalApi.core().getSeasonWrappedHandler();
    }

}
