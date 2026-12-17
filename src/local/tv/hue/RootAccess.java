package local.tv.hue;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/** Only a fixed identity check. Never accept commands or paths from callers. */
final class RootAccess {
    enum Status { UNCHECKED, CHECKING, GRANTED, UNAVAILABLE, TIMEOUT }
    private RootAccess() {}

    static String executable() {
        for (String dir : new String[]{"/system/bin/", "/system_ext/bin/", "/system/xbin/", "/sbin/", "/vendor/bin/"}) {
            File file = new File(dir,"su");
            if (file.isFile() && file.canExecute()) return file.getPath();
        }
        return null;
    }

    static Status check() {
        String path = executable();
        if (path == null) return Status.UNAVAILABLE;
        try {
            Process p = new ProcessBuilder(path, "-c", "/system/bin/id -u").start();
            return verify(p, 20000);
        } catch (IOException | SecurityException e) {
            return Status.UNAVAILABLE;
        }
    }

    static Status verify(Process p, long timeoutMs) {
        try (InputStream out = p.getInputStream(); InputStream err = p.getErrorStream()) {
            p.getOutputStream().close();
            if (!p.waitFor(timeoutMs, TimeUnit.MILLISECONDS)) return Status.TIMEOUT;
            if (p.exitValue() != 0 || out.read() != '0') return Status.UNAVAILABLE;
            int end = out.read();
            if (end == '\n') end = out.read();
            return end == -1 ? Status.GRANTED : Status.UNAVAILABLE;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return Status.UNAVAILABLE;
        } catch (IOException failure) {
            return Status.UNAVAILABLE;
        } finally {
            if (p.isAlive()) p.destroyForcibly();
        }
    }
}
