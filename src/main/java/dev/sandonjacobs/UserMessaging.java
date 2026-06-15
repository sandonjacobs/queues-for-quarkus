package dev.sandonjacobs;

import dev.sandonjacobs.model.UserProfile;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.reactive.messaging.Incoming;

@ApplicationScoped
public class UserMessaging {

    @Incoming("user-avro-queue")
    public void asShareGroup(UserProfile message) {
        System.out.println(">> Share Group Consumer says: >> " + message.getId());
    }
}
