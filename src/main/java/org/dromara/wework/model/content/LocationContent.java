package org.dromara.wework.model.content;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class LocationContent {

    private double longitude;
    private double latitude;
    private String address;
    private String title;
    private int zoom;
}