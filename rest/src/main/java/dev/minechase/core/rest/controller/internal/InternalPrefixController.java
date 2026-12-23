package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.prefix.PrefixHandler;
import dev.minechase.core.api.prefix.model.Prefix;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/internal/prefixes")
public class InternalPrefixController extends InternalCrudController<Prefix> {

    public InternalPrefixController() {
        super("prefix");
    }

    @Override
    protected PrefixHandler handler() {
        return InternalApi.core().getPrefixHandler();
    }

}
