package net.ridez.horror.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// A trader's conversation, read from assets/<namespace>/dialogue/<trader>.json (read again every time a conversation
// starts, so F3+T picks up changes):
//   {
//     "start": "<the first line's id>",
//     "lines": {
//       "<id>": { "text": "<what the trader says>",
//                 "responses": [ { "text": "<what the player can answer>", "next": "<the id of the trader's reply>",
//                                  "action": "<optional: what choosing it does>" },
//                                ... up to four ] },
//       ...
//     }
//   }
// A response without "next" ends the conversation, and so does a line without responses (the player clicks on to
// leave). Lines can lead back to earlier ones. Actions: "start_quest" (the player agrees to the character's quest).
// The Talk button's conversation is dialogue/<trader>.json; the Quest button's is dialogue/<trader>_quest.json.
public record TraderDialogue(String start, Map<String, Line> lines) {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final int MAX_RESPONSES = 4;

    public record Line(String text, List<Response> responses) {
    }

    public record Response(String text, @Nullable String next, @Nullable String action) {
    }

    @Nullable
    public Line line(@Nullable String pId) {
        return pId == null ? null : this.lines.get(pId);
    }

    // The trader's conversation, or null if it's missing or can't be read (logged).
    @Nullable
    public static TraderDialogue load(ResourceLocation pTrader, String pConversation) {
        ResourceLocation file = ResourceLocation.fromNamespaceAndPath(pTrader.getNamespace(), "dialogue/" + pTrader.getPath() + pConversation + ".json");
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(file);
        if (resource.isEmpty()) {
            LOGGER.warn("No conversation for {} ({} is missing)", pTrader, file);
            return null;
        }
        try (Reader reader = resource.get().openAsReader()) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            Map<String, Line> lines = new HashMap<>();
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("lines").entrySet()) {
                JsonObject line = entry.getValue().getAsJsonObject();
                List<Response> responses = new ArrayList<>();
                if (line.has("responses")) {
                    for (JsonElement r : line.getAsJsonArray("responses")) {
                        JsonObject response = r.getAsJsonObject();
                        responses.add(new Response(response.get("text").getAsString(),
                                response.has("next") ? response.get("next").getAsString() : null,
                                response.has("action") ? response.get("action").getAsString() : null));
                    }
                }
                if (responses.size() > MAX_RESPONSES) {
                    LOGGER.warn("{}: line '{}' has {} responses; only the first {} are shown", file, entry.getKey(), responses.size(), MAX_RESPONSES);
                    responses = responses.subList(0, MAX_RESPONSES);
                }
                lines.put(entry.getKey(), new Line(line.get("text").getAsString(), List.copyOf(responses)));
            }
            TraderDialogue dialogue = new TraderDialogue(root.get("start").getAsString(), lines);
            if (dialogue.line(dialogue.start) == null) {
                LOGGER.warn("{}: the start line '{}' doesn't exist", file, dialogue.start);
                return null;
            }
            for (Map.Entry<String, Line> entry : lines.entrySet()) {
                for (Response response : entry.getValue().responses()) {
                    if (response.next() != null && !lines.containsKey(response.next())) {
                        LOGGER.warn("{}: line '{}' leads to '{}', which doesn't exist (it ends the conversation)", file, entry.getKey(), response.next());
                    }
                }
            }
            return dialogue;
        } catch (Exception e) {
            LOGGER.error("Couldn't read the conversation {}", file, e);
            return null;
        }
    }
}
