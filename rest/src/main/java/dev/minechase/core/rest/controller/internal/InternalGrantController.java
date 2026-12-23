package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.grant.GrantHandler;
import dev.minechase.core.api.grant.model.Grant;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/internal/grants")
public class InternalGrantController extends InternalPlayerDocumentController<Grant> {

    public InternalGrantController() {
        super("grant");
    }

    @Override
    protected GrantHandler handler() {
        return InternalApi.core().getGrantHandler();
    }

    /**
     * Every player's grants of one rank, without the removed ones.
     */
    @GetMapping(params = "rank", produces = MediaType.APPLICATION_JSON_VALUE)
    public String findByRank(@RequestParam UUID rank) {
        return InternalApi.toJson(InternalApi.loaded(this.handler()).getStore().fetchByRank(rank).join());
    }

}
