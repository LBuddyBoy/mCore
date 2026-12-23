package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.punishment.PunishmentHandler;
import dev.minechase.core.api.punishment.model.Punishment;
import dev.minechase.core.api.punishment.model.PunishmentType;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/internal/punishments")
public class InternalPunishmentController extends InternalPlayerDocumentController<Punishment> {

    public InternalPunishmentController() {
        super("punishment");
    }

    @Override
    protected PunishmentHandler handler() {
        return InternalApi.core().getPunishmentHandler();
    }

    /**
     * The IP punishments given to an IP, whoever they were for.
     */
    @GetMapping(params = "ip", produces = MediaType.APPLICATION_JSON_VALUE)
    public String findByIp(@RequestParam String ip) {
        return InternalApi.toJson(InternalApi.loaded(this.handler()).getStore().fetchByIp(ip).join());
    }

    /**
     * Every player's punishments that weren't removed, for commands such as /voidbans.
     */
    @GetMapping(value = "/not-removed", produces = MediaType.APPLICATION_JSON_VALUE)
    public String findNotRemoved(@RequestParam(required = false) PunishmentType type) {
        return InternalApi.toJson(InternalApi.loaded(this.handler()).getStore().fetchNotRemoved(type).join());
    }

}
