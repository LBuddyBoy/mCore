package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.tag.KillTagHandler;
import dev.minechase.core.api.tag.model.KillTag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/internal/kill-tags")
public class InternalKillTagController extends InternalCrudController<KillTag> {

    public InternalKillTagController() {
        super("kill tag");
    }

    @Override
    protected KillTagHandler handler() {
        return InternalApi.core().getKillTagHandler();
    }

}
