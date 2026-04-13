package org.dromara.wework.model.content;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class VoiceContent {

    private String md5sum;
    private long voiceSize;
    private int playLength;
    private String sdkfileid;
}