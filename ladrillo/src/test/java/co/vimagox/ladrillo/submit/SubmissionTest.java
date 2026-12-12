package co.vimagox.ladrillo.submit;

import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;
import javafx.util.Duration;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static co.vimagox.ladrillo.submit.Settlement.Reason.*;
import static co.vimagox.ladrillo.submit.Submission.State.IDLE;
import static co.vimagox.ladrillo.submit.Submission.State.SUBMITTING;
import static org.junit.Assert.*;

public class SubmissionTest {

    private final List<Integer> sent = new ArrayList<>();
    private final List<Settlement<Integer>> settled = new ArrayList<>();

    private Submission<Integer> submission(Integer answered) {
        Submission<Integer> s = new Submission<>(answered, sent::add);
        s.addSettlementListener(settled::add);
        return s;
    }

    private static <T> T fx(Callable<T> work) throws Exception {
        FxToolkit.registerPrimaryStage();
        try {
            return WaitForAsyncUtils.asyncFx(work).get(30, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    @Test
    public void aRequestWaitsForItsAnswerAndIsConfirmed() throws Exception {
        fx(() -> {
            Submission<Integer> s = submission(1);
            assertTrue(s.submit(5));
            assertEquals(SUBMITTING, s.getState());
            assertEquals(Integer.valueOf(5), s.getRequested());
            assertEquals(Integer.valueOf(1), s.getAnswered());
            s.answer(5);
            assertEquals(IDLE, s.getState());
            assertEquals(Integer.valueOf(5), s.getAnswered());
            assertNull(s.getRequested());
            assertEquals(CONFIRMED, settled.get(0).getReason());
            assertEquals(Integer.valueOf(5), settled.get(0).getRequested());
            return null;
        });
    }

    @Test
    public void anotherAnswerIsACorrectionAndTheValueFollowsIt() throws Exception {
        fx(() -> {
            Submission<Integer> s = submission(1);
            s.submit(5);
            s.answer(4);
            assertEquals(CORRECTED, settled.get(0).getReason());
            assertEquals(Integer.valueOf(4), s.getAnswered());
            return null;
        });
    }

    @Test
    public void anAnswerWithNoRequestOutIsAnUpdate() throws Exception {
        fx(() -> {
            Submission<Integer> s = submission(1);
            s.answer(7);
            assertEquals(UPDATED, settled.get(0).getReason());
            assertNull(settled.get(0).getRequested());
            assertEquals(Integer.valueOf(7), s.getAnswered());
            return null;
        });
    }

    @Test
    public void aSecondRequestIsRefusedWhileOneIsOut() throws Exception {
        fx(() -> {
            Submission<Integer> s = submission(1);
            assertTrue(s.submit(5));
            assertFalse(s.submit(6));
            assertEquals(1, sent.size());
            assertEquals(Integer.valueOf(5), s.getRequested());
            return null;
        });
    }

    @Test
    public void aSenderMayAnswerBeforeItReturns() throws Exception {
        fx(() -> {
            Submission<Integer> s = new Submission<>(1);
            s.addSettlementListener(settled::add);
            s.setSender(v -> s.answer(v == 9 ? 8 : v));
            assertTrue(s.submit(9));
            assertEquals(IDLE, s.getState());
            assertEquals(1, settled.size());
            assertEquals(CORRECTED, settled.get(0).getReason());
            assertEquals(Integer.valueOf(8), s.getAnswered());
            assertTrue(s.submit(3));                         // and the next request goes too
            assertEquals(CONFIRMED, settled.get(1).getReason());
            return null;
        });
    }

    @Test
    public void noAnswerInTimeKeepsTheOldValueAndALateAnswerIsAnUpdate() throws Exception {
        Submission<Integer> s = fx(() -> {
            Submission<Integer> x = submission(1);
            x.setTimeout(Duration.millis(100));
            x.submit(5);
            return x;
        });
        Thread.sleep(600);
        fx(() -> {
            assertEquals(IDLE, s.getState());
            assertEquals(Integer.valueOf(1), s.getAnswered());
            assertEquals(TIMED_OUT, settled.get(0).getReason());
            assertEquals(Integer.valueOf(5), settled.get(0).getRequested());
            s.answer(5);
            assertEquals(UPDATED, settled.get(1).getReason());
            return null;
        });
    }

    @Test
    public void anAnsweredRequestDoesNotTimeOutLater() throws Exception {
        Submission<Integer> s = fx(() -> {
            Submission<Integer> x = submission(1);
            x.setTimeout(Duration.millis(150));
            x.submit(5);
            x.answer(5);
            x.submit(6);                                     // a new request, with a timer of its own
            return x;
        });
        Thread.sleep(80);
        fx(() -> {
            assertEquals(SUBMITTING, s.getState());
            return null;
        });
        Thread.sleep(400);
        fx(() -> {
            assertEquals(2, settled.size());
            assertEquals(TIMED_OUT, settled.get(1).getReason());
            assertEquals(Integer.valueOf(5), s.getAnswered());
            return null;
        });
    }

    @Test
    public void aSenderThatThrowsDropsTheRequest() throws Exception {
        fx(() -> {
            Submission<Integer> s = new Submission<>(1, v -> {
                throw new IllegalStateException("gone");
            });
            s.addSettlementListener(settled::add);
            assertTrue(s.submit(5));
            assertEquals(IDLE, s.getState());
            assertEquals(FAILED, settled.get(0).getReason());
            assertEquals("gone", settled.get(0).getError().getMessage());
            assertEquals(Integer.valueOf(1), s.getAnswered());
            return null;
        });
    }

    @Test
    public void anAnswerFromAnotherThreadIsTakenOnTheFxThread() throws Exception {
        Submission<Integer> s = fx(() -> {
            Submission<Integer> x = submission(1);
            x.submit(5);
            return x;
        });
        Thread t = new Thread(() -> s.answer(5));
        t.start();
        t.join();
        Thread.sleep(200);
        fx(() -> {
            assertEquals(IDLE, s.getState());
            assertEquals(CONFIRMED, settled.get(0).getReason());
            return null;
        });
    }

    @Test
    public void theSameAnswerTwiceIsTwoSettlements() throws Exception {
        fx(() -> {
            Submission<Integer> s = submission(1);
            s.answer(2);
            s.answer(2);
            assertEquals(2, settled.size());
            assertNotSame(settled.get(0), s.lastSettlementProperty().get());
            return null;
        });
    }

    @Test
    public void aCancelledRequestKeepsTheValueAndItsTimerNeverFires() throws Exception {
        Submission<Integer> s = fx(() -> {
            Submission<Integer> x = submission(1);
            x.setTimeout(Duration.millis(100));
            x.submit(5);
            x.cancel();
            assertEquals(CANCELLED, settled.get(0).getReason());
            assertEquals(IDLE, x.getState());
            return x;
        });
        Thread.sleep(400);
        fx(() -> {
            assertEquals(1, settled.size());
            assertEquals(Integer.valueOf(1), s.getAnswered());
            return null;
        });
    }

    @Test(expected = IllegalStateException.class)
    public void submitIsForTheFxThread() {
        new Submission<Integer>(1, v -> { }).submit(2);
    }
}
