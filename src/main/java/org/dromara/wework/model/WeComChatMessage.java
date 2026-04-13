package org.dromara.wework.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class WeComChatMessage {

    @JsonProperty("msgid")
    private String msgId;

    @JsonProperty("action")
    private String action;

    @JsonProperty("from")
    private String from;

    @JsonProperty("tolist")
    private List<String> toList;

    @JsonProperty("roomid")
    private String roomId;

    @JsonProperty("msgtime")
    private Long msgTime;

    @JsonProperty("msgtype")
    private String msgType;

    private final Map<String, Object> typeSpecificContent = new HashMap<>();

    @JsonAnySetter
    public void setTypeSpecificField(String key, Object value) {
        if (!isCommonField(key)) {
            typeSpecificContent.put(key, value);
        }
    }

    @JsonAnyGetter
    public Map<String, Object> getTypeSpecificContent() {
        return typeSpecificContent;
    }

    public MessageType resolveType() {
        return MessageType.fromString(msgType);
    }

    private static boolean isCommonField(String key) {
        return switch (key) {
            case "msgid", "action", "from", "tolist", "roomid", "msgtime", "msgtype" -> true;
            default -> false;
        };
    }
}