package dev.sandonjacobs;

import dev.sandonjacobs.model.UserProfile;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.reactive.messaging.Incoming;

@ApplicationScoped
public class UserMessaging {

    /**
     * Event-streaming use case for UserProfile events.
     *
     * @param message
     */
    @Incoming("user-avro")
    public void asConsumerGroup(UserProfile message) {
        System.out.println(">> Consumer Group Consumer says: >> " + message.getId());
    }


    /**
     * Basic Share Group use case for UserProfile events.
     *
     * @param message
     */
    @Incoming("user-avro-queue")
    public void asShareGroup(UserProfile message) {
        System.out.println(">> Share Group Consumer says: >> " + message.getId());
    }

}
