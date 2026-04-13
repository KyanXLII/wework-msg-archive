package org.dromara.wework.model.content;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class FileContent {

    private String md5sum;
    private String filename;
    private String fileext;
    private long filesize;
    private String sdkfileid;
}