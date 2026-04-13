package org.dromara.wework.scheduler;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.dromara.wework.service.ChatDataSyncService;
import org.dromara.wework.service.MediaDownloadService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ChatDataSyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(ChatDataSyncScheduler.class);

    private final ChatDataSyncService chatDataSyncService;
    private final MediaDownloadService mediaDownloadService;

    public ChatDataSyncScheduler(ChatDataSyncService chatDataSyncService,
                                 MediaDownloadService mediaDownloadService) {
        this.chatDataSyncService = chatDataSyncService;
        this.mediaDownloadService = mediaDownloadService;
    }

    @Scheduled(cron = "${wecom.sync.cron}")
    @SchedulerLock(name = "chatDataSync", lockAtMostFor = "PT5M", lockAtLeastFor = "PT4M")
    public void syncChatData() {
        try {
            log.info("Starting chat data sync");
            chatDataSyncService.syncMessages();
            log.info("Chat data sync completed");
        } catch (Exception e) {
            log.error("Chat data sync failed", e);
        }
    }

    @Scheduled(fixedDelay = 300000, initialDelay = 60000)
    @SchedulerLock(name = "mediaDownloadSync", lockAtMostFor = "PT5M", lockAtLeastFor = "PT4M")
    public void syncMediaDownloads() {
        try {
            log.info("Starting media download sync");
            mediaDownloadService.processPendingDownloads();
            log.info("Media download sync completed");
        } catch (Exception e) {
            log.error("Media download sync failed", e);
        }
    }
}
