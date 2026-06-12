package dev.sandonjacobs;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;

import java.util.stream.Stream;

@Path("/hello")
public class GreetingResource {

    @Channel("words-out")
    Emitter<String> emitter;

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public String hello() {
        return "Hello from Quarkus REST";
    }

    @GET
    @Path("/send")
    @Produces(MediaType.TEXT_PLAIN)
    public String send() {
        Stream.of("Hello", "Share", "Group", "Test").forEach(emitter::send);
        return "Sent 4 messages";
    }
}
