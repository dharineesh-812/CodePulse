package com.codepulse.core.scheduler;

import com.codepulse.core.email.service.DailyEmailDeliveryService;
import com.codepulse.core.integration.common.QuestionPlatform;
import com.codepulse.core.question.service.DailyQuestionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "codepulse.core.email.scheduler-enabled", havingValue = "true")
public class DailyChallengeScheduler {

    private static final Logger log = LoggerFactory.getLogger(DailyChallengeScheduler.class);
    private static final ZoneId UTC = ZoneId.of("UTC");
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final DailyQuestionService dailyQuestionService;
    private final DailyEmailDeliveryService deliveryService;
    private final Clock clock;

    public DailyChallengeScheduler(
            DailyQuestionService dailyQuestionService,
            DailyEmailDeliveryService deliveryService,
            Clock clock
    ) {
        this.dailyQuestionService = dailyQuestionService;
        this.deliveryService = deliveryService;
        this.clock = clock;
    }

    @Scheduled(cron = "${codepulse.core.email.leetcode-fetch-cron:0 0 6 * * *}", zone = "${codepulse.core.email.timezone:Asia/Kolkata}")
    public void fetchLeetCodeDaily() {
        log.info("Scheduled fetch started: LEETCODE");
        dailyQuestionService.getDailyQuestion(QuestionPlatform.LEETCODE);
    }

    @Scheduled(cron = "${codepulse.core.email.gfg-fetch-cron:0 0 6 * * *}", zone = "${codepulse.core.email.timezone:Asia/Kolkata}")
    public void fetchGfgDaily() {
        log.info("Scheduled fetch started: GEEKSFORGEEKS");
        dailyQuestionService.getDailyQuestion(QuestionPlatform.GEEKSFORGEEKS);
    }

    @Scheduled(cron = "${codepulse.core.email.leetcode-email-cron:0 0 7 * * *}", zone = "${codepulse.core.email.timezone:Asia/Kolkata}")
    public void sendLeetCodeDailyEmails() {
        LocalDate todayUtc = LocalDate.now(clock.withZone(UTC));
        deliveryService.deliverForPlatform(QuestionPlatform.LEETCODE, todayUtc);
    }

    @Scheduled(cron = "${codepulse.core.email.gfg-email-cron:0 0 7 * * *}", zone = "${codepulse.core.email.timezone:Asia/Kolkata}")
    public void sendGfgDailyEmails() {
        LocalDate todayIst = LocalDate.now(clock.withZone(IST));
        deliveryService.deliverForPlatform(QuestionPlatform.GEEKSFORGEEKS, todayIst);
    }

    @Scheduled(cron = "${codepulse.core.email.retry-cron:0 */30 * * * *}", zone = "${codepulse.core.email.timezone:Asia/Kolkata}")
    public void retryFailedDeliveries() {
        deliveryService.retryEligibleFailures();
    }
}
