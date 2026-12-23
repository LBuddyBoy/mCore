package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.tag.TagHandler;
import dev.minechase.core.api.tag.model.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/internal/tags")
public class InternalTagController extends InternalCrudController<Tag> {

    public InternalTagController() {
        super("tag");
    }

    @Override
    protected TagHandler handler() {
        return InternalApi.core().getTagHandler();
    }

}
