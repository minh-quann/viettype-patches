package vn.honor.viettype;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.icu.text.BreakIterator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Moves shared graphemes between centered word layouts without moving the suggestion slot. */
final class CandidateWordMotion {
    private static final Pattern LATIN_RUN = Pattern.compile("[\\p{IsLatin}\\p{M}\\p{N}\\p{P}\\p{Zs}]+");
    private final String previous;
    private final String next;
    private final List<Sample> startingFrame;
    private final float startOffset;
    final float clipExpansion;
    private List<Track> tracks;

    CandidateWordMotion(String previous, String next) {
        this(previous, next, 0);
    }

    CandidateWordMotion(String previous, String next, float startOffset) {
        this(previous, next, null, startOffset, Math.abs(startOffset));
    }

    private CandidateWordMotion(String previous, String next, List<Sample> startingFrame,
                                float startOffset, float clipExpansion) {
        this.previous = previous;
        this.next = next;
        this.startingFrame = startingFrame;
        this.startOffset = startOffset;
        this.clipExpansion = clipExpansion;
    }

    boolean isStatic() {
        return startingFrame == null && startOffset == 0 && previous.equals(next);
    }

    CandidateWordMotion retarget(String word, float progress, float offset) {
        List<Sample> visible = tracks == null ? startingFrame : frame(progress);
        float remainingOffset = tracks == null ? startOffset : startOffset * (1 - Track.smooth(progress));
        return new CandidateWordMotion(previous, word, shifted(visible, offset),
            remainingOffset + offset, clipExpansion + Math.abs(offset));
    }

    void draw(Canvas canvas, Paint paint, float center, float baseline, float progress) {
        if (tracks == null) buildTracks(paint);
        int alpha = paint.getAlpha();
        try {
            for (Track track : tracks) {
                int opacity = Math.round(alpha * track.opacity(progress));
                if (opacity == 0) continue;
                paint.setAlpha(opacity);
                Glyph glyph = track.from.glyph;
                float x = center + track.x(progress);
                float y = baseline + track.y(progress);
                if (glyph.fullWord()) {
                    canvas.drawText(glyph.word, x, y, paint);
                } else {
                    canvas.drawTextRun(glyph.word, glyph.start, glyph.end, 0, glyph.word.length(),
                        x, y, false, paint);
                }
            }
        } finally {
            paint.setAlpha(alpha);
        }
    }

    List<Sample> frame(float progress) {
        List<Sample> samples = new ArrayList<>(tracks.size());
        for (Track track : tracks) {
            float opacity = track.opacity(progress);
            if (opacity > 0.02f) {
                samples.add(new Sample(track.from.glyph, track.x(progress), track.y(progress), opacity,
                    track.xVelocity(progress), track.yVelocity(progress)));
            }
        }
        samples.sort(Comparator.comparingDouble(sample -> sample.x));
        return samples;
    }

    void buildTracks(Paint paint) {
        List<Sample> old = startingFrame != null ? startingFrame : shifted(layout(previous, paint), startOffset);
        List<Sample> target = layout(next, paint);
        tracks = new ArrayList<>(old.size() + target.size());
        float drift = paint.getTextSize() * 0.12f;
        int[][] matches = commonSuffixLengths(old, target);
        int i = 0, j = 0;
        while (i < old.size() || j < target.size()) {
            if (i < old.size() && j < target.size() && sameGlyph(old.get(i), target.get(j))) {
                Sample from = old.get(i++), to = target.get(j++);
                tracks.add(new Track(from, to.x, 0, 1f, 0));
            } else if (i < old.size() && (j == target.size() || matches[i + 1][j] >= matches[i][j + 1])) {
                Sample from = old.get(i++);
                tracks.add(new Track(from, (from.x - startOffset) * 0.90f - drift,
                    -drift * 0.35f, 0, 0));
            } else {
                Sample to = target.get(j++);
                float delay = 0.12f * (j - 1) / Math.max(1, target.size() - 1);
                Sample from = new Sample(to.glyph, startOffset + to.x * 0.90f + drift,
                    drift * 0.45f, 0);
                tracks.add(new Track(from, to.x, 0, 1f, delay));
            }
        }
    }

    private static List<Sample> shifted(List<Sample> samples, float offset) {
        if (samples == null || offset == 0) return samples;
        List<Sample> result = new ArrayList<>(samples.size());
        for (Sample sample : samples) {
            result.add(new Sample(sample.glyph, sample.x + offset, sample.y, sample.alpha,
                sample.xVelocity, sample.yVelocity));
        }
        return result;
    }

    private static List<Sample> layout(String word, Paint paint) {
        List<Sample> glyphs = new ArrayList<>();
        if (word.isEmpty()) return glyphs;
        float left = -paint.measureText(word) / 2f;
        // Keep contextual scripts, emoji and unusually long strings together when drawing.
        if (word.length() > 48 || !LATIN_RUN.matcher(word).matches()) {
            glyphs.add(new Sample(new Glyph(word, 0, word.length()), left, 0, 1f));
            return glyphs;
        }
        BreakIterator breaks = BreakIterator.getCharacterInstance(Locale.ROOT);
        breaks.setText(word);
        for (int start = breaks.first(), end = breaks.next(); end != BreakIterator.DONE;
                start = end, end = breaks.next()) {
            float advance = paint.getRunAdvance(word, 0, word.length(), 0, word.length(), false, start);
            glyphs.add(new Sample(new Glyph(word, start, end), left + advance, 0, 1f));
        }
        return glyphs;
    }

    private static int[][] commonSuffixLengths(List<Sample> old, List<Sample> target) {
        int[][] lengths = new int[old.size() + 1][target.size() + 1];
        for (int i = old.size() - 1; i >= 0; i--) {
            for (int j = target.size() - 1; j >= 0; j--) {
                lengths[i][j] = sameGlyph(old.get(i), target.get(j)) ? 1 + lengths[i + 1][j + 1]
                    : Math.max(lengths[i + 1][j], lengths[i][j + 1]);
            }
        }
        return lengths;
    }

    private static boolean sameGlyph(Sample a, Sample b) {
        return a.glyph.key.equals(b.glyph.key);
    }

    private static final class Glyph {
        final String word, key;
        final int start, end;

        Glyph(String word, int start, int end) {
            this.word = word;
            this.start = start;
            this.end = end;
            key = Normalizer.normalize(word.substring(start, end), Normalizer.Form.NFC);
        }

        boolean fullWord() { return start == 0 && end == word.length(); }
    }

    static final class Sample {
        private final Glyph glyph;
        final float x, y, alpha, xVelocity, yVelocity;

        Sample(Glyph glyph, float x, float y, float alpha) {
            this(glyph, x, y, alpha, 0, 0);
        }

        Sample(Glyph glyph, float x, float y, float alpha, float xVelocity, float yVelocity) {
            this.glyph = glyph;
            this.x = x;
            this.y = y;
            this.alpha = alpha;
            this.xVelocity = xVelocity;
            this.yVelocity = yVelocity;
        }

        String text() { return glyph.key; }
    }

    private static final class Track {
        final Sample from;
        final float x, y, alpha, delay;

        Track(Sample from, float x, float y, float alpha, float delay) {
            this.from = from;
            this.x = x;
            this.y = y;
            this.alpha = alpha;
            this.delay = delay;
        }

        float x(float time) { return position(from.x, x, from.xVelocity, time); }
        float y(float time) { return position(from.y, y, from.yVelocity, time); }
        float xVelocity(float time) { return velocity(x - from.x, from.xVelocity, time); }
        float yVelocity(float time) { return velocity(y - from.y, from.yVelocity, time); }

        float opacity(float time) {
            float t = Math.max(0, (time - delay) / (1f - delay));
            return from.alpha + (alpha - from.alpha) * smooth(t);
        }

        // Cubic Hermite interpolation carries the current velocity into a new target.
        private static float position(float from, float to, float speed, float t) {
            return from + (to - from) * smooth(t) + speed * t * (1 - t) * (1 - t);
        }

        private static float velocity(float distance, float speed, float t) {
            return 6 * distance * t * (1 - t) + speed * (1 - t) * (1 - 3 * t);
        }

        private static float smooth(float t) {
            return t * t * (3 - 2 * t);
        }
    }
}
