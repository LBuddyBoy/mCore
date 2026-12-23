package dev.minechase.core.rest.controller.internal;

import dev.minechase.core.api.rank.RankHandler;
import dev.minechase.core.api.rank.model.Rank;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/internal/ranks")
public class InternalRankController extends InternalCrudController<Rank> {

    public InternalRankController() {
        super("rank");
    }

    @Override
    protected RankHandler handler() {
        return InternalApi.core().getRankHandler();
    }

    @Override
    protected void checkSave(Rank rank) {
        RankHandler rankHandler = this.handler();
        Rank sameName = rankHandler.getRank(rank.getName());

        if (sameName != null && !sameName.getId().equals(rank.getId())) {
            throw InternalApi.conflict("A rank named '" + rank.getName() + "' already exists.");
        }

        Rank current = rankHandler.getRankById(rank.getId());

        if (current != null && current.isDefaultRank() && !rank.isDefaultRank()
                && rankHandler.getRanks().values().stream().noneMatch(other -> other.isDefaultRank() && !other.getId().equals(rank.getId()))) {
            throw InternalApi.conflict("There has to be a default rank. Make another rank the default first.");
        }
    }

    @Override
    protected void checkDelete(Rank rank) {
        if (rank.isDefaultRank()) throw InternalApi.conflict("The default rank can't be deleted.");
    }

}
