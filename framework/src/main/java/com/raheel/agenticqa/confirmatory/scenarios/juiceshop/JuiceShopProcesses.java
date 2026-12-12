package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Operating-system access of the Juice Shop fault controller: running commands, starting long-lived processes
 * detached from the harness, finding the process that owns a port and plain HTTP reads.
 *
 * <p>Output of a started command goes to a file, never to a pipe: an application started by the harness would
 * keep an inherited pipe open for as long as it runs, and the harness would wait on it forever. HTTP uses
 * {@link HttpURLConnection} because the JDK HTTP client cannot create its selector on the study host.
 */
final class JuiceShopProcesses {
    record Result(int exitCode, String output) { }

    private static final Pattern LISTENER_LINE = Pattern.compile("^\\s*TCP\\s+\\S+:(\\d+)\\s+\\S+\\s+LISTENING\\s+(\\d+)\\s*$");
    private static final File NULL_DEVICE = new File("NUL");

    private JuiceShopProcesses() { }

    /** Runs a command to completion; a timeout kills the whole process tree and is reported as a failure. */
    static Result run(List<String> command, Path directory, Duration timeout, Path prependToPath)
            throws IOException, InterruptedException {
        Path log = Files.createTempFile("juice-fault-", ".log");
        try {
            ProcessBuilder builder = new ProcessBuilder(command).directory(directory.toFile())
                    .redirectErrorStream(true).redirectOutput(log.toFile()).redirectInput(ProcessBuilder.Redirect.from(NULL_DEVICE));
            if (prependToPath != null) {
                builder.environment().merge("PATH", prependToPath.toString(), (old, added) -> added + File.pathSeparator + old);
            }
            Process process = builder.start();
            if (!process.waitFor(timeout.toSeconds(), TimeUnit.SECONDS)) {
                process.descendants().forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly();
                throw new IllegalStateException("Command timed out after " + timeout.toSeconds() + " s: " + command);
            }
            return new Result(process.exitValue(), new String(Files.readAllBytes(log), StandardCharsets.UTF_8));
        } finally {
            Files.deleteIfExists(log);
        }
    }

    /** Starts a process that outlives this call; it inherits no pipe and writes to the given log files. */
    static void startDetached(List<String> command, Path directory, Path outLog, Path errLog) throws IOException {
        new ProcessBuilder(command).directory(directory.toFile())
                .redirectInput(ProcessBuilder.Redirect.from(NULL_DEVICE))
                .redirectOutput(outLog.toFile()).redirectError(errLog.toFile()).start();
    }

    /** The process listening on the TCP port, read from {@code netstat}, which needs no elevated rights. */
    static OptionalInt listenerPid(int port) throws IOException, InterruptedException {
        Result result = run(List.of("netstat.exe", "-ano", "-p", "TCP"), Path.of("").toAbsolutePath(), Duration.ofSeconds(30), null);
        for (String line : result.output().split("\\R")) {
            Matcher matcher = LISTENER_LINE.matcher(line);
            if (matcher.matches() && Integer.parseInt(matcher.group(1)) == port) {
                return OptionalInt.of(Integer.parseInt(matcher.group(2)));
            }
        }
        return OptionalInt.empty();
    }

    static boolean isListening(int port) throws IOException, InterruptedException {
        return listenerPid(port).isPresent();
    }

    /** Executable image of a process; a pid file can outlive its process and the number can be reused. */
    static Optional<Path> image(long pid) {
        return ProcessHandle.of(pid).flatMap(handle -> handle.info().command()).map(Path::of);
    }

    static boolean sameImage(Path actual, Path expected) {
        return actual.toAbsolutePath().normalize().toString().toLowerCase(Locale.ROOT)
                .equals(expected.toAbsolutePath().normalize().toString().toLowerCase(Locale.ROOT));
    }

    static boolean imageNameIs(long pid, String fileName) {
        return image(pid).map(path -> path.getFileName().toString().equalsIgnoreCase(fileName)).orElse(false);
    }

    static void stop(long pid) throws InterruptedException {
        ProcessHandle.of(pid).ifPresent(handle -> {
            handle.destroyForcibly();
            try {
                handle.onExit().get(15, TimeUnit.SECONDS);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException ignored) {
                // The caller re-checks the port, which is the real evidence that the process is gone.
            }
        });
        if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
    }

    static String httpGet(String url, int timeoutMillis) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) URI.create(url).toURL().openConnection();
        connection.setConnectTimeout(timeoutMillis);
        connection.setReadTimeout(timeoutMillis);
        try {
            if (connection.getResponseCode() / 100 != 2) throw new IOException("HTTP " + connection.getResponseCode() + " from " + url);
            return new String(connection.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } finally {
            connection.disconnect();
        }
    }
}
