package com.learnhub.notificationservice.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import ch.qos.logback.core.encoder.Encoder;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.cloudwatchlogs.CloudWatchLogsClient;
import software.amazon.awssdk.services.cloudwatchlogs.model.CreateLogGroupRequest;
import software.amazon.awssdk.services.cloudwatchlogs.model.CreateLogStreamRequest;
import software.amazon.awssdk.services.cloudwatchlogs.model.InputLogEvent;
import software.amazon.awssdk.services.cloudwatchlogs.model.PutLogEventsRequest;
import software.amazon.awssdk.services.cloudwatchlogs.model.ResourceAlreadyExistsException;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class CloudWatchLogAppender extends AppenderBase<ILoggingEvent> {

    private static final int MAX_BATCH_SIZE = 50;
    private static final long FLUSH_INTERVAL_MS = 2000;
    private static final int QUEUE_CAPACITY = 10_000;

    private String region;
    private String logGroup;
    private Encoder<ILoggingEvent> encoder;

    private CloudWatchLogsClient client;
    private String logStreamName;
    private final BlockingQueue<InputLogEvent> queue = new LinkedBlockingQueue<>(QUEUE_CAPACITY);
    private Thread flushThread;
    private volatile boolean running;

    public void setRegion(String region) {
        this.region = region;
    }

    public void setLogGroup(String logGroup) {
        this.logGroup = logGroup;
    }

    public void setEncoder(Encoder<ILoggingEvent> encoder) {
        this.encoder = encoder;
    }

    @Override
    public void start() {
        if (encoder == null) {
            addError("No encoder configured for CloudWatchLogAppender");
            return;
        }
        try {
            client = CloudWatchLogsClient.builder()
                    .region(Region.of(region))
                    .credentialsProvider(DefaultCredentialsProvider.create())
                    .build();
            logStreamName = System.currentTimeMillis() + "-" + UUID.randomUUID();
            ensureLogGroupAndStream();
        } catch (Exception e) {

            addWarn("Failed to initialize CloudWatch Logs client; logging will continue without it", e);
            client = null;
        }

        running = true;
        flushThread = new Thread(this::flushLoop, "cloudwatch-log-appender");
        flushThread.setDaemon(true);
        flushThread.start();
        super.start();
    }

    @Override
    public void stop() {
        running = false;
        if (flushThread != null) {
            flushThread.interrupt();
        }
        super.stop();
    }

    @Override
    protected void append(ILoggingEvent event) {
        if (client == null) {
            return;
        }
        InputLogEvent logEvent = InputLogEvent.builder()
                .timestamp(event.getTimeStamp())
                .message(new String(encoder.encode(event), StandardCharsets.UTF_8))
                .build();
        if (!queue.offer(logEvent)) {
            addWarn("CloudWatch log queue is full; dropping event");
        }
    }

    private void flushLoop() {
        while (running) {
            try {
                Thread.sleep(FLUSH_INTERVAL_MS);
                flush();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        flush();
    }

    private void flush() {
        List<InputLogEvent> batch = new ArrayList<>(MAX_BATCH_SIZE);
        queue.drainTo(batch, MAX_BATCH_SIZE);
        if (batch.isEmpty()) {
            return;
        }
        batch.sort(Comparator.comparingLong(InputLogEvent::timestamp));
        try {
            client.putLogEvents(PutLogEventsRequest.builder()
                    .logGroupName(logGroup)
                    .logStreamName(logStreamName)
                    .logEvents(batch)
                    .build());
        } catch (Exception e) {
            addWarn("Failed to publish log events to CloudWatch", e);
        }
    }

    private void ensureLogGroupAndStream() {
        try {
            client.createLogGroup(CreateLogGroupRequest.builder().logGroupName(logGroup).build());
        } catch (ResourceAlreadyExistsException ignored) {

        }
        try {
            client.createLogStream(CreateLogStreamRequest.builder()
                    .logGroupName(logGroup)
                    .logStreamName(logStreamName)
                    .build());
        } catch (ResourceAlreadyExistsException ignored) {

        }
    }
}
