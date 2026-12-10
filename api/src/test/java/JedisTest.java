//import com.google.gson.JsonObject;
//import dev.lbuddyboy.commons.api.APIConstants;
//import dev.lbuddyboy.commons.api.CommonsAPI;
//import dev.lbuddyboy.commons.api.cache.UUIDCache;
//import dev.lbuddyboy.commons.api.util.HTTPUtils;
//import dev.minechase.core.api.util.ExceptedFuture;
//
//import static dev.minechase.core.api.util.UUIDUtils.UUID_PATTERN;
//
//void main() {
//    UUID playerUUID = fetchHytaleUUID("LBuddyBoy").whenCompleteExcept((uuid -> {
//        System.out.println(uuid);
//    }), (Throwable::printStackTrace)).join();
//
//    String playerName = fetchHytaleName(playerUUID).whenCompleteExcept((name) -> {
//        System.out.println(name);
//    }, Throwable::printStackTrace).join();
//}
//
//public static ExceptedFuture<String> fetchHytaleName(UUID uuid) {
//    return new ExceptedFuture<>(HTTPUtils.requestAsync("https://playerdb.co/api/player/hytale/" + uuid.toString()).thenApplyAsync(
//            (jsonResponse) -> {
//                if (jsonResponse == null) {
//                    return null;
//                }
//
//                JsonObject json = APIConstants.PARSER.parse(jsonResponse).getAsJsonObject();
//                String name = json.getAsJsonObject("data").getAsJsonObject("player").get("username").getAsString();
//
//                return name;
//            }
//    ).exceptionally(throwable -> {
//        if (throwable != null) throwable.printStackTrace();
//
//        return null;
//    }));
//}
//
//public static ExceptedFuture<UUID> fetchHytaleUUID(String name) {
//    System.out.println("Fetching...");
//    return new ExceptedFuture<>(HTTPUtils.requestAsync("https://playerdb.co/api/player/hytale/" + name).thenApplyAsync(
//            (jsonResponse) -> {
//                if (jsonResponse == null) {
//                    return null;
//                }
//
//                JsonObject json = APIConstants.PARSER.parse(jsonResponse).getAsJsonObject();
//                String uuidString = UUID_PATTERN.matcher(json.getAsJsonObject("data").getAsJsonObject("player").get("id").getAsString()).replaceAll("$1-$2-$3-$4-$5");
//                UUID uuid = UUID.fromString(uuidString);
//
//                return uuid;
//            }
//    ).exceptionally(throwable -> {
//        if (throwable != null) throwable.printStackTrace();
//
//        return null;
//    }));
//}