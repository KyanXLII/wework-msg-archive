package org.dromara.wework.model.content;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MixedContent {

    private List<MixedItem> item;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MixedItem {

        private int type;
        private String content;
    }
}