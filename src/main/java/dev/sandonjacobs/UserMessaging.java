package dev.sandonjacobs;

import dev.sandonjacobs.model.UserProfile;
import io.smallrye.reactive.messaging.kafka.queues.ShareGroupAcknowledgement;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.slf4j.Logger;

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
        log.debug("Consumer Group Consumer says: >> {}", message.getId());
        processUserProfile(message);
    }

    private void processUserProfile(UserProfile userProfile) {
        log.info(userProfile.toString());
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
        log.info("Share Group Consumer says: >> {}", message.getId());
        processUserProfile(message);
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
    @Incoming("user-avro-queue-explicit")
    public void asShareGroupExplicit(UserProfile message, ShareGroupAcknowledgement ack) {

        if (null == message.getSecondaryEmail()) {
            log.warn("No secondary email for user {}, REJECT this message!", message.getId());
            ack.reject();
        } else {
            log.info("Emailing user {} at {}", message.getId(), message.getSecondaryEmail());
            processUserProfile(message);
            ack.accept();
        }
    }
}
