package org.dromara.wework.model.content;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ImageContent {

    private String md5sum;
    private long filesize;
    private String sdkfileid;
}