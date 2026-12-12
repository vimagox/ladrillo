package co.vimagox.ladrillo;

import co.vimagox.ladrillo.field.Converters;
import co.vimagox.ladrillo.field.LadSpinner;
import co.vimagox.ladrillo.field.LadTextField;
import co.vimagox.ladrillo.field.Validators;
import javafx.util.StringConverter;
import org.junit.After;
import org.junit.Test;

import java.util.ListResourceBundle;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.Properties;
import java.util.TreeSet;

import static org.junit.Assert.*;

public class WordsTest {

    private static <T> T fx(java.util.concurrent.Callable<T> work) throws Exception {
        org.testfx.api.FxToolkit.registerPrimaryStage();
        try {
            return org.testfx.util.WaitForAsyncUtils.asyncFx(work).get(30, java.util.concurrent.TimeUnit.SECONDS);
        } catch (java.util.concurrent.ExecutionException e) {
            throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        }
    }

    @After
    public void backToTheJvms() {
        Words.reset();
    }

    @Test
    public void everyTranslationHasEveryKeyAndNoOther() {
        Properties english = Words.ownWords(Locale.ROOT);
        assertFalse(english.isEmpty());
        for (Locale l : new Locale[]{new Locale("es")}) {
            Properties other = Words.ownWords(l);
            assertEquals(l + " has the same keys", new TreeSet<>(english.stringPropertyNames()),
                    new TreeSet<>(other.stringPropertyNames()));
            for (String key : english.stringPropertyNames()) {
                assertEquals(l + ": the same values in " + key, count(english.getProperty(key)), count(other.getProperty(key)));
            }
        }
    }

    private static int count(String sentence) {
        int n = 0;
        for (int i = 0; i < 4; i++) {
            n += sentence.contains("{" + i + "}") ? 1 : 0;
        }
        return n;
    }

    @Test
    public void englishByDefaultAndAnotherLanguageWhenSet() {
        Words.setLocale(Locale.ENGLISH);
        assertEquals("At most 5", Words.get("field.atMost", "5"));
        Words.setLocale(new Locale("es", "MX"));
        assertEquals("a country falls back to its language", "Como máximo 5", Words.get("field.atMost", "5"));
        Words.setLocale(Locale.FRENCH);
        assertEquals("a language Ladrillo has not: English, never another", "At most 5", Words.get("field.atMost", "5"));
    }

    @Test
    public void theJvmsLanguageWhenNoneIsSet() {
        Locale was = Locale.getDefault(Locale.Category.DISPLAY);
        try {
            Locale.setDefault(Locale.Category.DISPLAY, new Locale("es"));
            assertEquals("Obligatorio", Words.get("field.required"));
            Locale.setDefault(Locale.Category.DISPLAY, Locale.GERMAN);
            assertEquals("Required", Words.get("field.required"));
        } finally {
            Locale.setDefault(Locale.Category.DISPLAY, was);
        }
    }

    @Test
    public void anAppsWordsWinKeyByKey() {
        Words.setLocale(Locale.ENGLISH);
        Runnable away = Words.addBundle(l -> new ListResourceBundle() {
            @Override
            protected Object[][] getContents() {
                return new Object[][]{{"field.required", "Fill this in"}};
            }
        });
        assertEquals("Fill this in", Words.get("field.required"));
        assertEquals("a key it has not: Ladrillo's", "At most 5", Words.get("field.atMost", "5"));
        Words.addBundle(l -> {
            throw new MissingResourceException("none", "x", "y");
        });
        assertEquals("a bundle with no words for the language is passed over", "Fill this in", Words.get("field.required"));
        Words.put("field.required", "Needed");
        assertEquals("a sentence beats every bundle", "Needed", Words.get("field.required"));
        Words.put("field.required", null);
        away.run();
        assertEquals("Required", Words.get("field.required"));
    }

    @Test
    public void valuesGoInByPositionAndNothingElseIsSpecial() {
        Words.put("x", "It isn't {1} but {0}, {2} and {} stay");
        assertEquals("It isn't b but a, {2} and {} stay", Words.get("x", "a", "b"));
        assertEquals("an unknown key shows as itself", "no.such.key", Words.get("no.such.key"));
    }

    @Test
    public void ladrillosMessagesAreWrittenWhenNeededInTheLanguageOfTheMoment() throws Exception {
        StringConverter<Double> number = Converters.decimal("0.0", "");
        Words.setLocale(Locale.ENGLISH);
        assertEquals("Not a number", message(() -> number.fromString("x")));
        assertEquals("At most 5", Validators.<Integer>atMost(5).validate(7).getText());
        Words.setLocale(new Locale("es"));
        assertEquals("No es un número", message(() -> number.fromString("x")));
        assertEquals("Como máximo 5", Validators.<Integer>atMost(5).validate(7).getText());
        assertEquals("Obligatorio", Validators.required().validate(null).getText());
        assertEquals("Buscar", fx(() -> new co.vimagox.ladrillo.search.LadSearchField().getPromptText()));
    }

    private static String message(Runnable r) {
        try {
            r.run();
            return null;
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
    }

    @Test
    public void decimalsTheWayALanguageWritesThem() {
        StringConverter<Double> es = Converters.decimal("#,##0.0#", new Locale("es", "ES"));
        assertEquals("2,5", es.toString(2.5));
        assertEquals("1.250,5", es.toString(1250.5));
        assertEquals(Double.valueOf(2.5), es.fromString("2,5"));
        assertEquals(Double.valueOf(1250.5), es.fromString("1.250,5"));
        assertEquals("grouping left out", Double.valueOf(1250.5), es.fromString("1250,5"));
        assertEquals(Double.valueOf(-1250.0), es.fromString("-1.250"));
        for (String wrong : new String[]{"2.5", "1.25,5", "2,5,1", "2,5.1", "abc"}) {
            assertEquals(wrong, "Not a number", message(() -> es.fromString(wrong)));
        }
        StringConverter<Double> en = Converters.decimal("#,##0.0#", Locale.US);
        assertEquals("1,250.5", en.toString(1250.5));
        assertEquals(Double.valueOf(2.5), en.fromString("2.5"));
        assertEquals("2,5 in English is not a number", "Not a number", message(() -> en.fromString("2,5")));
        StringConverter<Double> fr = Converters.decimal("#,##0.0#", Locale.FRANCE);
        assertEquals("a space groups, typed as a plain space", Double.valueOf(1250.5), fr.fromString("1 250,5"));
    }

    @Test
    public void aFieldInAnotherLanguage() throws Exception {
        fx(() -> {
            LadTextField<Double> f = new LadTextField<>(Converters.decimal("0.0##", new Locale("es")));
            f.setUnit("kg");
            f.setValue(2.5);
            assertEquals("2,5", f.getText());
            f.setText("3,75 kg");
            assertEquals(Double.valueOf(3.75), f.getValue());
            LadSpinner<Double> s = new LadSpinner<>(co.vimagox.ladrillo.field.Steps.decimals(0, 10, 0.5),
                    Converters.decimal("0.0", new Locale("es")), 1.0);
            Words.setLocale(new Locale("es"));
            s.getEditor().setText("12");
            assertEquals("De 0,0 a 10,0", s.getMessages().get(0).getText());
            return null;
        });
    }
}
