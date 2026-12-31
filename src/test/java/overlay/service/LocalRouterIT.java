package overlay.service;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

/** Opt in to local inference only. Uses synthetic input and logs timings only. */
public class LocalRouterIT {
    @Test public void roundTrip() throws Exception {
        assumeTrue(Boolean.getBoolean("naqal.localSmoke"));
        assertTrue(new RequirementsService().inspect().contains("Text ready"));
        AnswerService service = new AnswerService();
        for (int i=0; i<2; i++) {
            long start = System.nanoTime();
            AtomicLong first = new AtomicLong();
            service.onPartial(text -> first.compareAndSet(0, System.nanoTime()));
            String answer = service.ask("What is 2 plus 2? Reply with only the digit.", List.of());
            assertEquals("4", answer.strip());
            assertTrue(first.get() > 0);
            System.out.printf("Synthetic text run %d, first token %d ms, total %d ms%n",
                    i+1, (first.get()-start)/1000000, (System.nanoTime()-start)/1000000);
            service.release();
        }
    }
}
