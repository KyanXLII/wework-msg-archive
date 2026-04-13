package org.dromara.wework.model.content;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class EmotionContent {

    private int type;
    private int width;
    private int height;
    private long imagesize;
    private String md5sum;
    private String sdkfileid;
}