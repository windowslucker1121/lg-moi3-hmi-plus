package moi3.performance;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/** Atomic storage for the held-key choices; all disk access runs outside the HMI event thread. */
final class HoldChargePreference implements HoldCharge.Preference {
    private final Path file;
    private volatile boolean loaded;
    private volatile HoldChargeOptions options = HoldChargeOptions.DEFAULT;
    private volatile String failure;
    private HoldChargeOptions queued;

    HoldChargePreference(Path file) {
        this.file = file;
        Thread worker = new Thread(new Runnable() {public void run() {work();}}, "HMI+ hold charge preference");
        worker.setDaemon(true);
        worker.start();
    }

    static Path file() {
        String explicit = System.getProperty("moi3.holdcharge.settings.file", "");
        if (!explicit.isEmpty()) return Paths.get(explicit);
        return Boolean.getBoolean("moi3.oncar") ? Paths.get("/vw/moi3-hmi-trial/hold-charge.properties") :
            Paths.get(System.getProperty("moi3.local.root", "") + "/tmp/hold-charge.properties");
    }

    public boolean loaded() {return loaded;}
    public HoldChargeOptions options() {return options;}
    public String failure() {return failure;}

    /** Applies at once, so switching off never waits for the disk. */
    public synchronized void save(HoldChargeOptions next) {
        if (!loaded) return;
        options = next;
        queued = next;
        notifyAll();
    }

    private void work() {
        try {
            if (Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.size(file) > 128) throw new IOException("Invalid hold charge file");
                HoldChargeOptions saved = HoldChargeOptions.parse(new String(Files.readAllBytes(file), StandardCharsets.US_ASCII));
                if (saved == null) throw new IOException("Invalid hold charge preference");
                options = saved;
            }
        } catch (IOException problem) {
            failure = "Preference not loaded";
            System.err.println("[HOLD CHARGE] " + problem);
        }
        loaded = true;
        for (;;) {
            HoldChargeOptions next;
            synchronized (this) {
                while (queued == null) try {wait();} catch (InterruptedException done) {return;}
                next = queued;
                queued = null;
            }
            Path temporary = null;
            try {
                Path parent = file.toAbsolutePath().getParent();
                Files.createDirectories(parent);
                if (Files.isSymbolicLink(file)) throw new IOException("Symbolic hold charge file");
                temporary = Files.createTempFile(parent, ".hold-charge-", ".tmp");
                try (FileOutputStream out = new FileOutputStream(temporary.toFile())) {
                    out.write(next.format().getBytes(StandardCharsets.US_ASCII));
                    out.getFD().sync();
                }
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                failure = null;
            } catch (IOException problem) {
                failure = "Preference not saved";
                System.err.println("[HOLD CHARGE] " + problem);
            } finally {
                if (temporary != null) try {Files.deleteIfExists(temporary);} catch (IOException ignored) {}
            }
        }
    }
}
