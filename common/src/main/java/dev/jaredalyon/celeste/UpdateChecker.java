package dev.jaredalyon.celeste;

import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Notify-only update check. At startup and every 24 hours it asks api.github.com for the commit behind this
 * platform's release tag (v3.0-paper, v3.0-fabric-26.4, ...) and compares it with the commit this jar was built
 * from. It never downloads anything. Disabled with check-for-updates: false.
 */
public final class UpdateChecker {
    private static final String REPO = "jaredlyon/celeste-updated";
    private final String tag;
    private final String builtSha;
    private final Log log;
    private final boolean debug;
    private final ScheduledExecutorService timer;
    private volatile boolean newer;

    /**
     * @param version  the jar version, e.g. 3.0-jl.1a2b3c4d
     * @param platform "paper" or "fabric-26.4"
     * @return null for builds without an embedded commit (dev and CI builds)
     */
    public static UpdateChecker start(String version, String platform, Log log, boolean debug) {
        int jl = version.indexOf("-jl.");
        if (jl < 0) return null;
        return new UpdateChecker("v" + version.substring(0, jl) + "-" + platform, version.substring(jl + 4), log, debug);
    }

    private UpdateChecker(String tag, String builtSha, Log log, boolean debug) {
        this.tag = tag;
        this.builtSha = builtSha;
        this.log = log;
        this.debug = debug;
        timer = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "Celeste update check");
            t.setDaemon(true);
            return t;
        });
        timer.scheduleAtFixedRate(this::check, 0, 24, TimeUnit.HOURS);
    }

    private String url() {
        return "https://github.com/" + REPO + "/releases/tag/" + tag;
    }

    private void check() {
        try {
            HttpURLConnection c = (HttpURLConnection) URI.create("https://api.github.com/repos/" + REPO + "/commits/" + tag).toURL().openConnection();
            c.setRequestProperty("Accept", "application/vnd.github.sha");
            c.setRequestProperty("User-Agent", "celeste-updated");
            c.setConnectTimeout(10000);
            c.setReadTimeout(10000);
            if (c.getResponseCode() != 200) {
                log.info("Cannot look for updates: HTTP " + c.getResponseCode() + " for " + tag);
                return;
            }
            String sha = new String(c.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            boolean wasNewer = newer;
            newer = sha.length() >= 7 && !sha.startsWith(builtSha);
            if (newer && !wasNewer) {
                log.info("A newer build of Celeste is available: " + url());
            } else if (!newer && debug) {
                log.info("Celeste build " + builtSha + " is the latest for " + tag);
            }
        } catch (Exception e) {
            log.info("Cannot look for updates: " + e);
        }
    }

    /** The message to show ops when they join, or null if this build is current. */
    public String notice() {
        return newer ? "[Celeste] A newer build is available: " + url() : null;
    }

    public void stop() {
        timer.shutdownNow();
    }
}
