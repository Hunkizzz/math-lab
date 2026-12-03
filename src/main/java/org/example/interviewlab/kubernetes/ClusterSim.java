package org.example.interviewlab.kubernetes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Teaching model of a small Kubernetes cluster.
 *
 * <p>It models scheduling against requests, readiness, CrashLoopBackOff, OOMKilled, node loss and
 * rolling updates. It is explicitly <em>not</em> a real cluster: no control plane, no kubelet, no
 * CNI/CSI. The goal is to make the causal chains visible.</p>
 */
public final class ClusterSim {

    private final List<NodeState> nodes = new ArrayList<>();
    private final List<Pod> pods = new ArrayList<>();
    private final List<String> events = new ArrayList<>();
    private final Map<String, Integer> restarts = new LinkedHashMap<>();
    private int replicas = 4;
    private int cpuRequest = 500;
    private int memRequest = 512;
    private int memLimit = 512;
    private String image = "checkout:1.4.2";
    private String previousImage = "checkout:1.4.1";
    private boolean readinessBroken;
    private boolean badImage;
    public ClusterSim() {
        reset();
    }

    public void reset() {
        nodes.clear();
        nodes.add(new NodeState("node-1", 4000, 8192, true));
        nodes.add(new NodeState("node-2", 4000, 8192, true));
        nodes.add(new NodeState("node-3", 4000, 8192, true));
        replicas = 4;
        cpuRequest = 500;
        memRequest = 512;
        memLimit = 512;
        image = "checkout:1.4.2";
        previousImage = "checkout:1.4.1";
        readinessBroken = false;
        badImage = false;
        restarts.clear();
        events.clear();
        log("Deployment checkout-api создан: replicas=" + replicas + ", image=" + image);
        reconcile();
    }

    public List<NodeState> nodes() {
        return List.copyOf(nodes);
    }

    public List<Pod> pods() {
        return List.copyOf(pods);
    }

    public List<String> events() {
        return List.copyOf(events);
    }

    public int replicas() {
        return replicas;
    }

    public int cpuRequest() {
        return cpuRequest;
    }

    public int memRequest() {
        return memRequest;
    }

    public int memLimit() {
        return memLimit;
    }

    public String image() {
        return image;
    }

    public boolean readinessBroken() {
        return readinessBroken;
    }

    public boolean badImage() {
        return badImage;
    }

    public void scale(int newReplicas) {
        replicas = Math.max(0, Math.min(12, newReplicas));
        log("kubectl scale deployment/checkout-api --replicas=" + replicas);
        reconcile();
    }

    public void setResources(int cpuMilli, int memMb, int limitMb) {
        cpuRequest = Math.max(50, cpuMilli);
        memRequest = Math.max(64, memMb);
        memLimit = Math.max(32, limitMb);
        log("resources обновлены: requests cpu=" + cpuRequest + "m mem=" + memRequest
                + "Mi, limits mem=" + memLimit + "Mi");
        reconcile();
    }

    // ------------------------------------------------------------------ actions

    public void breakReadiness(boolean broken) {
        readinessBroken = broken;
        log(broken ? "readinessProbe указывает на несуществующий /healthz"
                : "readinessProbe восстановлен на /health");
        reconcile();
    }

    public void setBadImage(boolean bad) {
        badImage = bad;
        if (bad) {
            image = "checkout:2.0.0-broken";
            log("образ обновлён на " + image + " (приложение падает на старте)");
        } else {
            image = "checkout:2.0.0";
            log("образ обновлён на " + image);
        }
        reconcile();
    }

    public void killPod(int index) {
        if (index < 0 || index >= pods.size()) {
            return;
        }
        Pod pod = pods.get(index);
        restarts.merge(pod.name(), 1, Integer::sum);
        log("kubectl delete pod " + pod.name() + " → ReplicaSet создал замену");
        reconcile();
    }

    public void loseNode(int index) {
        if (index < 0 || index >= nodes.size()) {
            return;
        }
        NodeState node = nodes.get(index);
        if (!node.alive()) {
            return;
        }
        nodes.set(index, new NodeState(node.name(), node.cpuMilli(), node.memMb(), false));
        log("node " + node.name() + " потерян (NotReady) → поды будут пересозданы");
        reconcile();
    }

    public void restoreNodes() {
        for (int i = 0; i < nodes.size(); i++) {
            NodeState node = nodes.get(i);
            nodes.set(i, new NodeState(node.name(), node.cpuMilli(), node.memMb(), true));
        }
        log("все узлы вернулись в Ready");
        reconcile();
    }

    public void rollout(String newImage) {
        previousImage = image;
        image = newImage;
        log("kubectl set image deployment/checkout-api app=" + image + " → rolling update");
        reconcile();
    }

    public void rollback() {
        String old = image;
        image = previousImage;
        previousImage = old;
        badImage = image.contains("broken");
        log("kubectl rollout undo deployment/checkout-api → " + image);
        reconcile();
    }

    /**
     * Simple first-fit scheduler; rebuilds pods from the deployment spec.
     */
    private void reconcile() {
        pods.clear();
        int[] usedCpu = new int[nodes.size()];
        int[] usedMem = new int[nodes.size()];
        for (int i = 0; i < replicas; i++) {
            String podName = "checkout-api-" + String.format("%05d", i + 1) + "-x" + (char) ('a' + i % 4);
            int nodeIndex = -1;
            for (int n = 0; n < nodes.size(); n++) {
                NodeState node = nodes.get(n);
                if (!node.alive()) {
                    continue;
                }
                if (usedCpu[n] + cpuRequest <= node.cpuMilli()
                        && usedMem[n] + memRequest <= node.memMb()) {
                    nodeIndex = n;
                    break;
                }
            }
            int restarted = restarts.getOrDefault(podName, 0);
            if (nodeIndex < 0) {
                pods.add(new Pod(podName, "", "Pending", false, restarted,
                        "FailedScheduling: Insufficient cpu/memory", image, cpuRequest, memRequest));
                log("Pod " + podName + " Pending: недостаточно ресурсов для requests "
                        + cpuRequest + "m/" + memRequest + "Mi");
                continue;
            }
            usedCpu[nodeIndex] += cpuRequest;
            usedMem[nodeIndex] += memRequest;
            String phase;
            String reason = "";
            boolean ready;
            if (badImage) {
                phase = "CrashLoopBackOff";
                ready = false;
                reason = "Back-off restarting failed container";
                restarted++;
            } else if (memLimit < memRequest) {
                phase = "OOMKilled";
                ready = false;
                reason = "Container limit " + memLimit + "Mi < request " + memRequest + "Mi";
                restarted++;
            } else if (readinessBroken) {
                phase = "Running";
                ready = false;
                reason = "Readiness probe failed: 404 /healthz";
            } else {
                phase = "Running";
                ready = true;
                reason = "";
            }
            pods.add(new Pod(podName, nodes.get(nodeIndex).name(), phase, ready, restarted,
                    reason, image, cpuRequest, memRequest));
        }
        long ready = pods.stream().filter(Pod::ready).count();
        log("Состояние: " + ready + "/" + pods.size() + " Ready, image=" + image);
    }

    private void log(String message) {
        events.add(message);
        if (events.size() > 200) {
            events.remove(0);
        }
    }

    // ------------------------------------------------------------------ reconciliation

    public long readyCount() {
        return pods.stream().filter(Pod::ready).count();
    }

    public String summary() {
        return "Replicas: " + pods.size() + " · Ready: " + readyCount()
                + " · image: " + image + (readinessBroken ? " · readiness сломан" : "")
                + (badImage ? " · образ не стартует" : "");
    }

    public record NodeState(String name, int cpuMilli, int memMb, boolean alive) {
    }

    public record Pod(String name, String node, String phase, boolean ready, int restarts,
                      String reason, String image, int cpuMilli, int memMb) {
        public String shortStatus() {
            if (!ready && "Running".equals(phase)) {
                return phase + " (0/1 Ready)";
            }
            return phase;
        }
    }
}
