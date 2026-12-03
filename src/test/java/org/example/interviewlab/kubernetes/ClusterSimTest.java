package org.example.interviewlab.kubernetes;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClusterSimTest {

    @Test
    void defaultDeploymentIsFullyReady() {
        ClusterSim cluster = new ClusterSim();
        assertEquals(4, cluster.pods().size());
        assertEquals(4, cluster.readyCount());
    }

    @Test
    void oversizedRequestsCausePendingPods() {
        ClusterSim cluster = new ClusterSim();
        cluster.setResources(2000, 512, 512);
        cluster.scale(12);
        assertTrue(cluster.pods().stream().anyMatch(pod -> pod.phase().equals("Pending")),
                "При requests 2000m двенадцать подов не помещаются в три узла");
        assertTrue(cluster.events().stream().anyMatch(event -> event.contains("Pending")));
    }

    @Test
    void readinessFailureKeepsPodsRunningButNotReady() {
        ClusterSim cluster = new ClusterSim();
        cluster.breakReadiness(true);
        assertEquals(0, cluster.readyCount());
        assertTrue(cluster.pods().stream().allMatch(pod -> pod.phase().equals("Running")));
        cluster.breakReadiness(false);
        assertEquals(4, cluster.readyCount());
    }

    @Test
    void limitBelowRequestProducesOomKilled() {
        ClusterSim cluster = new ClusterSim();
        cluster.setResources(500, 1024, 256);
        assertEquals(0, cluster.readyCount());
        assertTrue(cluster.pods().stream().anyMatch(pod -> pod.phase().equals("OOMKilled")));
    }

    @Test
    void badImageCrashesAndRollbackRecovers() {
        ClusterSim cluster = new ClusterSim();
        cluster.setBadImage(true);
        assertTrue(cluster.pods().stream().anyMatch(pod -> pod.phase().equals("CrashLoopBackOff")));
        cluster.rollback();
        assertEquals(4, cluster.readyCount());
    }

    @Test
    void nodeLossTriggersRescheduling() {
        ClusterSim cluster = new ClusterSim();
        cluster.loseNode(1);
        assertTrue(cluster.events().stream().anyMatch(event -> event.contains("потерян")));
        assertTrue(cluster.pods().stream().noneMatch(pod -> "node-2".equals(pod.node())));
    }
}
