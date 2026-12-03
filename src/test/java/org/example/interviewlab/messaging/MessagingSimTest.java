package org.example.interviewlab.messaging;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessagingSimTest {

    @Test
    void sameKeyGoesToSamePartition() {
        MessagingSim.Kafka kafka = new MessagingSim.Kafka(3, 1);
        MessagingSim.KafkaRecord first = kafka.produce("user-42", "a");
        MessagingSim.KafkaRecord second = kafka.produce("user-42", "b");
        assertEquals(first.partition(), second.partition());
        assertEquals(2, kafka.totalMessages());
        assertEquals(2, kafka.lag());
    }

    @Test
    void commitReducesLagAndCrashReplaysUncommitted() {
        MessagingSim.Kafka kafka = new MessagingSim.Kafka(1, 1);
        kafka.produce("k", "one");
        kafka.produce("k", "two");
        assertNotNull(kafka.poll("consumer-1"));
        kafka.commit("consumer-1", false);
        assertEquals(1, kafka.lag());

        kafka.produce("k", "three");
        kafka.poll("consumer-1");
        kafka.crash("consumer-1");
        kafka.restart("consumer-1");
        MessagingSim.KafkaRecord redelivered = kafka.poll("consumer-1");
        assertNotNull(redelivered, "После падения до commit сообщение должно быть доставлено повторно");
        assertTrue(redelivered.payload().equals("two") || redelivered.payload().equals("three"));
    }

    @Test
    void rebalanceAssignsEveryPartitionOnce() {
        MessagingSim.Kafka kafka = new MessagingSim.Kafka(4, 2);
        kafka.produce("a", "x");
        Map<String, List<Integer>> assignment = kafka.assignment();
        assertEquals(2, assignment.size());
        assertTrue(assignment.values().stream().mapToInt(List::size).sum() == 4);
    }

    @Test
    void rabbitTopicRoutingAndDeadLetter() {
        MessagingSim.Rabbit rabbit = new MessagingSim.Rabbit(MessagingSim.ExchangeType.TOPIC);
        int routed = rabbit.publish("order.created", "{\"id\":1}");
        assertEquals(2, routed, "order.created должен попасть в orders.created и orders.audit");
        assertEquals(1, rabbit.queues().get("orders.created").size());

        rabbit.consume("orders.created", false);
        assertEquals(1, rabbit.deadLetters().size());
        assertTrue(rabbit.log().stream().anyMatch(line -> line.contains("DLQ")));
    }

    @Test
    void directExchangeIgnoresNonMatchingKeys() {
        MessagingSim.Rabbit rabbit = new MessagingSim.Rabbit(MessagingSim.ExchangeType.DIRECT);
        assertEquals(0, rabbit.publish("unknown.key", "body"));
        assertEquals(1, rabbit.publish("order.created", "body"));
    }

    @Test
    void failureScenariosCoverTheCoreRisks() {
        assertTrue(MessagingSim.failureScenarios().size() >= 6);
        assertFalse(MessagingSim.failureScenarios().get(0).takeaway().isBlank());
    }
}
