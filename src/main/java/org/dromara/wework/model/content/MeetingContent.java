package org.dromara.wework.model.content;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MeetingContent {

    private String topic;
    private long starttime;
    private long endtime;
    private String address;
    private String remarks;
    private long meetingid;
}