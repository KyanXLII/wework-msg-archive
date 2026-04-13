package org.dromara.wework.model;

/**
 * Enumeration of all WeCom (企业微信) chat message types from the finance data API.
 */
public enum MessageType {

    TEXT("text"),
    IMAGE("image"),
    VOICE("voice"),
    VIDEO("video"),
    FILE("file"),
    LINK("link"),
    WEAPP("weapp"),
    CARD("card"),
    EMOTION("emotion"),
    LOCATION("location"),
    MIXED("mixed"),
    REVOKE("revoke"),
    AGREE("agree"),
    DISAGREE("disagree"),
    CHATRECORD("chatrecord"),
    REDPACKET("redpacket"),
    MEETING("meeting"),
    CALENDAR("calendar"),
    COLLECT("collect"),
    DOCMSG("docmsg"),
    MARKDOWN("markdown"),
    NEWS("news"),
    MEETING_VOICE_CALL("meeting_voice_call"),
    VOIP_DOC_SHARE("voip_doc_share"),
    SPHFEED("sphfeed"),
    EXTERNAL_REDPACKET("external_redpacket"),
    SWITCH("switch"),
    VOIPTEXT("voiptext"),
    QYDISKFILE("qydiskfile"),
    SOLITAIRE("solitaire"),
    NOTE("note"),
    MEETING_NOTIFICATION("meeting_notification"),
    UNKNOWN("unknown");

    private final String value;

    MessageType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    /**
     * Resolve a WeCom message type string to the corresponding enum constant.
     * Returns {@link #UNKNOWN} for unrecognized types.
     */
    public static MessageType fromString(String type) {
        if (type == null) {
            return UNKNOWN;
        }
        for (MessageType mt : values()) {
            if (mt.value.equalsIgnoreCase(type)) {
                return mt;
            }
        }
        return UNKNOWN;
    }
}