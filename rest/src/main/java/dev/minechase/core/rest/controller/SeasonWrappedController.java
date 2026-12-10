package dev.minechase.core.rest.controller;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import dev.lbuddyboy.commons.api.APIConstants;
import dev.lbuddyboy.commons.api.util.TimeUtils;
import dev.minechase.core.api.CoreAPI;
import dev.minechase.core.api.season.model.SeasonWrapped;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/wrapped")
public class SeasonWrappedController {

    @GetMapping("/{id}")
    public ResponseEntity<SeasonWrapped> getWrapped(
            @PathVariable String id
    ) {
        Document document = CoreAPI.getInstance().getSeasonWrappedHandler().getCollection().find(Filters.eq("id", id)).first();

        if (document == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(new SeasonWrapped(document));
    }

}
