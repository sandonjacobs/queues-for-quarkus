package dev.sandonjacobs;

import dev.sandonjacobs.model.Location;
import dev.sandonjacobs.model.MD5;
import dev.sandonjacobs.model.UserProfile;
import dev.sandonjacobs.model.UserStatus;
import io.smallrye.reactive.messaging.Messages;
import io.smallrye.reactive.messaging.OutgoingMessageMetadata;
import io.smallrye.reactive.messaging.kafka.Record;
import io.smallrye.reactive.messaging.kafka.api.OutgoingKafkaRecordMetadata;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import net.datafaker.Faker;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.eclipse.microprofile.reactive.messaging.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

@Path("/user-profile")
public class UserProfileResource {

    private static final Logger log = LoggerFactory.getLogger(UserProfileResource.class);

    @Channel("user-profile-avro-out")
    Emitter<UserProfile> userProfileEmitter;

    @GET
    @Path("/send")
    @Produces(MediaType.TEXT_PLAIN)
    public String send() {

        generateProfiles(100).forEach(profile -> {
            var id = profile.getId();
            OutgoingKafkaRecordMetadata<String> metadata = OutgoingKafkaRecordMetadata.<String>builder()
                    .withKey(id)
                    .build();
            log.info("sending user profile avro id {}", id);
            userProfileEmitter.send(Message.of(profile).addMetadata(metadata));
        });

        return "sent...";
    }

    @GET
    @Path("/generate")
    @Produces(MediaType.APPLICATION_JSON)
    public List<UserProfile> generate(@QueryParam("count") @DefaultValue("10") int count) {
        return generateProfiles(count);
    }

    private List<UserProfile> generateProfiles(int count) {
        Faker faker = new Faker();
        Random random = new Random();
        UserStatus[] statuses = UserStatus.values();

        return IntStream.range(0, count)
                .mapToObj(i -> {
                    byte[] fingerprintBytes = new byte[16];
                    random.nextBytes(fingerprintBytes);

                    Location location = Location.newBuilder()
                            .setCity(faker.address().city())
                            .setCountry(faker.address().country())
                            .setLatitude(Float.parseFloat(faker.address().latitude()))
                            .setLongitude(Float.parseFloat(faker.address().longitude()))
                            .build();

                    final String username = faker.internet().username();
                    return UserProfile.newBuilder()
                            .setId(UUID.randomUUID().toString())
                            .setUsername(username)
                            .setSignupTimestamp(faker.timeAndDate().past(5 * 365, TimeUnit.DAYS).toEpochMilli())
                            .setIsPremium(faker.bool().bool())
                            .setAccountStatus(statuses[random.nextInt(statuses.length)])
                            .setFingerprint(new MD5(fingerprintBytes))
                            .setDateOfBirth(faker.timeAndDate().birthday(18, 80))
                            .setLastLoginTime(faker.timeAndDate().past(30, TimeUnit.DAYS))
                            .setPrimaryLocation(location)
                            .setRoles(List.of(faker.options().option("admin", "user", "viewer", "editor", "moderator")))
                            .setMetadata(Map.of(
                                    "source", faker.options().option("web", "mobile", "api"),
                                    "tier", faker.options().option("free", "basic", "pro")
                            ))
                            .setMiddleName(faker.bool().bool() ? faker.name().firstName() : null)
                            .setSecondaryEmail(faker.bool().bool() ? faker.internet().emailAddress(username) : null)
                            .build();
                })
                .toList();
    }
}
