package org.dromara.wework.model.content;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class LinkContent {

    private String title;
    private String description;
    @JsonProperty("link_url")
    private String linkUrl;
    @JsonProperty("image_url")
    private String imageUrl;
}