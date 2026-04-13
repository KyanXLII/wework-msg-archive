package org.dromara.wework.model.content;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class DocMsgContent {

    private String title;
    @JsonProperty("doc_creator")
    private String docCreator;
    @JsonProperty("link_url")
    private String linkUrl;
}