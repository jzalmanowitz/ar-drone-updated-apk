package org.freeflight.link;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.Test;

public class FlightJournalTest extends LinkTestBase {
    private final List<String> log = new CopyOnWriteArrayList<>();
    private final FlightJournal journal = new FlightJournal(log::add);

    private boolean logged(String part) {
        journal.update(link.navdata(), link.alertCode(), link.flight().isStartRequested());
        return log.stream().anyMatch(l -> l.contains(part));
    }

    @Test
    public void tellsTheStoryOfAFlight() throws Exception {
        open("2.4.8");
        await("landed", () -> logged("Drone: landed, battery 77 %"));
        press();
        await("flying", () -> logged("Drone: flying"));
        link.flight().emergency();
        await("emergency", () -> logged("EMERGENCY: stopped by the pilot, battery 77 %"));
        assertTrue(log.toString(), log.stream().noneMatch(l -> l.contains("did not take off")));
        int lines = log.size();
        for (int i = 0; i < 20; i++) {
            journal.update(link.navdata(), link.alertCode(), false);
        }
        assertEquals("nothing new, nothing written", lines, log.size());
    }

    @Test
    public void saysThatTheDroneRefusedToTakeOff() throws Exception {
        open("2.4.8");
        journal.update(link.navdata(), 0, false);
        journal.update(link.navdata(), 2, true);
        journal.update(link.navdata(), 0, false);
        assertTrue(log.toString(), log.contains("The drone did not take off; the request has ended, battery 77 %"));
    }

    @Test
    public void survivesAMissingDrone() {
        journal.update(null, 1, false);
        assertEquals("[Alert: no connection to the drone]", log.toString());
    }
}
