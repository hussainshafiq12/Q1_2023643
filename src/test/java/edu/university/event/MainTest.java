package edu.university.event;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainTest {
    @Test
    void consoleDemoShowsAllThreeOutcomes() {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        try (PrintStream capturedOut = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(capturedOut);
            Main.main(new String[0]);
        } finally {
            System.setOut(originalOut);
        }

        String demo = output.toString(StandardCharsets.UTF_8);
        assertEquals(4, demo.lines().filter(line -> line.endsWith("| REGISTERED")).count());
        assertEquals(1, demo.lines().filter(line -> line.endsWith("| DUPLICATE")).count());
        assertEquals(2, demo.lines().filter(line -> line.endsWith("| SESSION_FULL")).count());
        assertTrue(demo.contains("Java Concurrency (S1) has 2/2 seats taken."));
        assertTrue(demo.contains("Automated Testing (S2) has 2/3 seats taken."));
    }
}
