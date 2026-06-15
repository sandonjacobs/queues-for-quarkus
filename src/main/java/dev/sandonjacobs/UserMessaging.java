package dev.sandonjacobs;

import dev.sandonjacobs.model.UserProfile;
import io.smallrye.common.annotation.Blocking;
import io.smallrye.reactive.messaging.kafka.queues.ShareGroupAcknowledgement;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.slf4j.Logger;

import java.util.Random;

/**
 * Demonstrates three distinct Kafka consumption patterns using SmallRye Reactive Messaging,
 * all consuming Avro-serialized {@link UserProfile} records from the {@code user-profile-avro} topic.
 *
 * <ul>
 *   <li><b>Classic Consumer Group</b> — partitions are statically assigned across group members;
 *       each partition is owned by exactly one consumer at a time.</li>
 *   <li><b>Share Group (queue semantics)</b> — records are dynamically dispatched to any available
 *       consumer in the group, enabling true work-queue behavior (KIP-932 / Kafka 4.x).</li>
 *   <li><b>Share Group with manual acknowledgement</b> — extends share-group behavior with
 *       explicit accept/reject control so failed records can be redelivered.</li>
 *   <li><b>Share Group with blocking processing</b> — uses {@code @Blocking} to move slow/blocking
 *       work off the Vert.x event loop, preventing the share-group renewal timer from starving.</li>
 * </ul>
 */
@ApplicationScoped
public class UserMessaging {

    private static final Logger log = org.slf4j.LoggerFactory.getLogger(UserMessaging.class);

    /**
     * Classic Kafka consumer-group listener bound to the {@code user-avro} channel.
     *
     * <p>Configured in {@code application.yaml} as group {@code user-avro-group}, consuming from
     * the {@code user-profile-avro} topic with offset reset set to {@code earliest}. Partition
     * assignments are negotiated via the standard consumer-group rebalance protocol, so each
     * partition is processed by exactly one instance at a time.
     *
     * @param message the deserialized {@link UserProfile} Avro record
     */
    @Incoming("user-avro")
    public void asConsumerGroup(UserProfile message) {
        log.info(">> Consumer Group Consumer says: >> {}", message.getId());
    }

    /**
     * Share-group listener bound to the {@code user-avro-queue} channel.
     *
     * <p>Configured in {@code application.yaml} with {@code share-group: true} and group id
     * {@code user-avro-queue-group}. Unlike a classic consumer group, the broker dynamically
     * dispatches individual records to whichever consumer is available, providing work-queue
     * (competing-consumer) semantics without partition pinning.
     *
     * @param message the deserialized {@link UserProfile} Avro record
     */
    @Incoming("user-avro-queue")
    public void asShareGroup(UserProfile message) {
        log.info(">> Share Group Consumer says: >> {}", message.getId());
    }

    /**
     * Share-group listener with manual acknowledgement, bound to the {@code user-avro-queue-email} channel.
     *
     * <p>Configured in {@code application.yaml} with {@code share-group: true} and group id
     * {@code user-avro-queue-email-group}. Each record is explicitly accepted or rejected via the
     * injected {@link ShareGroupAcknowledgement}:
     * <ul>
     *   <li>{@code ack.accept()} — record is acknowledged and will not be redelivered.</li>
     *   <li>{@code ack.reject()} — record is negatively acknowledged and will be redelivered
     *       to another consumer, allowing a different instance (or a later retry) to process it.</li>
     * </ul>
     *
     * @param message the deserialized {@link UserProfile} Avro record
     * @param ack     the share-group acknowledgement handle for this record
     */
    @Incoming("user-avro-queue-email")
    public void emailUser(UserProfile message, ShareGroupAcknowledgement ack) {

        if (null == message.getSecondaryEmail()) {
            log.warn(">>> No secondary email for user {}, REJECT this message!", message.getId());
            ack.reject();
        } else {
            log.info("* Emailing user {} at {}", message.getId(), message.getSecondaryEmail());
            ack.accept();
        }
    }

    /**
     * Share-group listener that simulates slow processing, bound to the {@code user-avro-queue-sleepy} channel.
     *
     * <p>Configured in {@code application.yaml} with {@code share-group: true}, {@code concurrency: 3},
     * {@code max.poll.records: 3}, and group id {@code user-avro-queue-sleepy-group}. Sleeps for a random
     * duration (1–10 s) to mimic I/O-bound or CPU-bound work.
     *
     * <p>{@code @Blocking} is required here. Without it, SmallRye Reactive Messaging invokes this method
     * on the Vert.x event loop thread. {@link Thread#sleep} on the event loop blocks all other tasks
     * scheduled to that thread — including the share-group acknowledgement renewal timer. When that timer
     * cannot fire, the broker-side processing lease eventually expires (default 60 s) and the record is
     * reported as failed. {@code @Blocking} moves execution to a worker thread, keeping the event loop
     * free to handle renewals and I/O.
     *
     * @param message the deserialized {@link UserProfile} Avro record
     * @param ack     the share-group acknowledgement handle for this record
     */
    @Blocking
    @Incoming("user-avro-queue-sleepy")
    public void sleepyQueue(UserProfile message, ShareGroupAcknowledgement ack) throws InterruptedException {
        final long sleepTime = new Random().nextLong(1000, 10000);
        log.debug(">>> Sleepy Queue processor will sleep for {} milliseconds", sleepTime);
        Thread.sleep(sleepTime);
        log.info(">>> Sleepy queue processing user {}...", message.getId());
        ack.accept();
    }

}
