package dev.eternalblade2.client;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * The ending, once the player has stepped out of the Fold (gate/SteppingOut), ported from The Eternal Blade: three
 * cards first (the way out, Ada, home), each a picture and a line, then the pack's name and its last words rolling up
 * the screen like the credits, over the dark. Its text is lang entries: the cards' {@code ending.eternalblade2.card.<n>},
 * and the roll's {@code ending.eternalblade2.<n>} from 1 on, a paragraph each; one starting {@code "# "} is a heading,
 * centered, one starting {@code "* "} a line centered right under the one before (a name in a list), and a run starting
 * {@code "+ "} names two to a row (the pack's mods).
 * <p>
 * "The Final Homecoming" plays under it from the top ({@link ScreenSong}), and the roll keeps time to it: after the
 * cards, it scrolls at whatever pace brings the last line ("The End") to the middle of the screen {@link #TAIL} ticks
 * before the song ends, and stays there until the song has. Space or Ctrl moves on to the next card, and speeds the roll
 * up (it still waits for the song at the end); Escape ends it.
 */
public class EndingScreen extends Screen {
    private static final Identifier VIGNETTE = Identifier.withDefaultNamespace("textures/misc/credits_vignette.png");
    private static final int WIDTH = 256, LINE = 12, TITLE_SCALE = 3, TEXT_TOP = 70, GUTTER = 6;
    private static final int TITLE_COLOR = 0xFFE8D9FF, HEADING_COLOR = 0xFFC9A6FF, TEXT_COLOR = 0xFFFFFFFF, NAME_COLOR = 0xFFD8D0E8;
    /** Pixels a tick: the pace with no song to keep to, the slowest and fastest it will go to keep to one, and holding space. */
    private static final float SPEED = 0.5F, MIN_SPEED = 0.25F, MAX_SPEED = 1.0F, FAST = 6.0F;
    /** How long "The End" should have to itself before the song ends; how long it stays at least, and after the song. */
    private static final int TAIL = 500, HOLD = 60, QUIET = 40;
    /** Each card's time on screen, how long it fades in and out, how slowly its picture draws closer, and the words' delay. */
    private static final int CARD = 220, FADE = 30, WORDS_AFTER = 20;
    private static final float DRIFT = 0.06F;
    private static boolean pending;

    /** The cards before the roll: the way out, Ada, home (textures/gui/ending, from tools/gen/ending_art.py). */
    private record Card(Identifier picture, Component words) {}

    private final List<Card> cards = List.of(
            new Card(EternalBlade2.id("textures/gui/ending/way_out.png"), Component.translatable("ending.eternalblade2.card.1")),
            new Card(EternalBlade2.id("textures/gui/ending/ada.png"), Component.translatable("ending.eternalblade2.card.2")),
            new Card(EternalBlade2.id("textures/gui/ending/home.png"), Component.translatable("ending.eternalblade2.card.3")));

    private enum Kind { TEXT, CENTERED, PAIR }

    private record Line(Kind kind, FormattedCharSequence text, @Nullable FormattedCharSequence right, int color) {}

    private final List<Line> lines = new ArrayList<>();
    private final ScreenSong song = new ScreenSong(ModSounds.ENDING.get(), this);
    private float scroll, speed = SPEED;
    private boolean fast;
    private int ticks, held, quiet;

    public EndingScreen() {
        super(Component.translatable("ending.eternalblade2.title"));
    }

    /** The server says it's time: it plays as soon as nothing else is on the screen (the world has loaded in). */
    static void queue() {
        pending = true;
    }

    static void tick(Minecraft minecraft) {
        if (!pending || minecraft.level == null || minecraft.player == null || minecraft.screen != null) return;
        pending = false;
        minecraft.setScreen(new EndingScreen());
    }

    @Override
    protected void init() {
        if (lines.isEmpty()) read();
        song.start();
        pace();
    }

    /** How long the cards take, all told. */
    private int cardsLength() {
        return cards.size() * CARD;
    }

    /** The pace that brings the last line to the middle in time, after the cards; again if the window changes size. */
    private void pace() {
        int left = song.ticks() - TAIL - Math.max(ticks, cardsLength());
        float distance = end() - scroll;
        speed = left > 0 && distance > 0 ? Mth.clamp(distance / left, MIN_SPEED, MAX_SPEED) : SPEED;
    }

    private void read() {
        Language language = Language.getInstance();
        List<String> names = new ArrayList<>();
        for (int i = 1; ; i++) {
            String text = language.has("ending.eternalblade2." + i) ? language.getOrDefault("ending.eternalblade2." + i) : null;
            if (text != null && text.startsWith("+ ")) {
                names.add(text.substring(2));
                continue;
            }
            if (!names.isEmpty()) {
                lines.add(new Line(Kind.TEXT, FormattedCharSequence.EMPTY, null, TEXT_COLOR));
                for (int n = 0; n < names.size(); n += 2) {
                    lines.add(new Line(Kind.PAIR, sequence(names.get(n)), n + 1 < names.size() ? sequence(names.get(n + 1)) : null, NAME_COLOR));
                }
                names.clear();
            }
            if (text == null) break;
            if (text.startsWith("* ")) {
                lines.add(new Line(Kind.CENTERED, sequence(text.substring(2)), null, TEXT_COLOR));
                continue;
            }
            if (!lines.isEmpty()) lines.add(new Line(Kind.TEXT, FormattedCharSequence.EMPTY, null, TEXT_COLOR));
            if (text.startsWith("# ")) {
                lines.add(new Line(Kind.CENTERED, sequence(text.substring(2)), null, HEADING_COLOR));
            } else {
                for (FormattedCharSequence line : font.split(Component.literal(text), WIDTH)) {
                    lines.add(new Line(Kind.TEXT, line, null, TEXT_COLOR));
                }
            }
        }
    }

    private static FormattedCharSequence sequence(String text) {
        return Component.literal(text).getVisualOrderText();
    }

    /** How far it scrolls before the last line reaches the middle of the screen. */
    private float end() {
        return height / 2.0F + TEXT_TOP + (lines.size() - 1) * LINE + 6;
    }

    @Override
    public void tick() {
        if (minecraft.isPaused()) {
            minecraft.getMusicManager().tick();
            minecraft.getSoundManager().tick(false);
        }
        ticks++;
        if (scroll >= end()) held++;
        quiet = song.isPlaying() ? 0 : quiet + 1;
        if (held >= HOLD && quiet >= QUIET) onClose();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_SPACE || event.key() == GLFW.GLFW_KEY_LEFT_CONTROL || event.key() == GLFW.GLFW_KEY_RIGHT_CONTROL) {
            // During the cards, on to the next one; during the roll, faster.
            if (ticks < cardsLength()) {
                ticks = (ticks / CARD + 1) * CARD;
                pace();
            } else {
                fast = true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_SPACE || event.key() == GLFW.GLFW_KEY_LEFT_CONTROL || event.key() == GLFW.GLFW_KEY_RIGHT_CONTROL) {
            fast = false;
        }
        return super.keyReleased(event);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(null);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        graphics.fill(0, 0, width, height, 0xFF07040D);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractRenderState(graphics, mouseX, mouseY, a);
        if (ticks < cardsLength()) {
            card(graphics, a);
            return;
        }
        graphics.blit(RenderPipelines.VIGNETTE, VIGNETTE, 0, 0, 0.0F, 0.0F, width, height, width, height);
        // It stops once the last line is in the middle of the screen, and stays there to the end.
        scroll = Mth.clamp(scroll + a * speed * (fast ? FAST : 1.0F), 0.0F, end());
        int top = height;
        graphics.pose().pushMatrix();
        graphics.pose().translate(0.0F, -scroll);
        graphics.nextStratum();

        graphics.pose().pushMatrix();
        graphics.pose().translate(width / 2.0F, top + 10.0F);
        graphics.pose().scale(TITLE_SCALE, TITLE_SCALE);
        graphics.centeredText(font, title, 0, 0, TITLE_COLOR);
        graphics.pose().popMatrix();

        int left = width / 2 - WIDTH / 2;
        int y = top + TEXT_TOP;
        for (int i = 0; i < lines.size(); i++) {
            if (y - scroll + LINE + 8 > 0 && y - scroll < height) {
                Line line = lines.get(i);
                switch (line.kind()) {
                    case TEXT -> graphics.text(font, line.text(), left, y, line.color());
                    case CENTERED -> graphics.centeredText(font, line.text(), width / 2, y, line.color());
                    case PAIR -> {
                        name(graphics, line.text(), y, line.color(), true);
                        if (line.right() != null) name(graphics, line.right(), y, line.color(), false);
                    }
                }
            }
            y += LINE;
        }
        graphics.pose().popMatrix();
    }

    /** A card: its picture fitted to cover the screen and drawing slowly closer, its words over a dark band. */
    private void card(GuiGraphicsExtractor graphics, float a) {
        int index = ticks / CARD;
        float t = ticks % CARD + a;
        Card current = cards.get(index);
        float shown = Mth.clamp(Math.min(t / FADE, (CARD - t) / FADE), 0.0F, 1.0F);
        int w = width, h = Math.round(width * 9 / 16.0F);
        if (h < height) {
            h = height;
            w = Math.round(height * 16 / 9.0F);
        }
        float zoom = 1.0F + DRIFT * Mth.clamp(t / CARD, 0.0F, 1.0F);
        graphics.pose().pushMatrix();
        graphics.pose().translate(width / 2.0F, height / 2.0F);
        graphics.pose().scale(zoom, zoom);
        graphics.blit(RenderPipelines.GUI_TEXTURED, current.picture(), -w / 2, -h / 2, 0.0F, 0.0F, w, h, 256, 256, 256, 256,
                Math.round(shown * 255) << 24 | 0xFFFFFF);
        graphics.pose().popMatrix();
        List<FormattedCharSequence> words = font.split(current.words(), Math.min(width - 40, 320));
        int bandTop = height - 30 - words.size() * LINE;
        graphics.fillGradient(0, bandTop - 24, width, height, 0x00000000, Math.round(shown * 0xC0) << 24);
        float faded = Mth.clamp(Math.min((t - WORDS_AFTER) / FADE, (CARD - FADE / 2.0F - t) / FADE), 0.0F, 1.0F);
        int alpha = Math.round(faded * 255);
        if (alpha > 8) {
            int y = height - 22 - words.size() * LINE;
            for (FormattedCharSequence line : words) {
                graphics.centeredText(font, line, width / 2, y, alpha << 24 | 0xFFFFFF);
                y += LINE;
            }
        }
    }

    /** One of a row's two names, ending at the gutter in the middle or starting from it, shrunk if it won't fit. */
    private void name(GuiGraphicsExtractor graphics, FormattedCharSequence name, int y, int color, boolean leftSide) {
        int room = width / 2 - GUTTER - 10;
        int w = font.width(name);
        float scale = w > room ? room / (float) w : 1.0F;
        graphics.pose().pushMatrix();
        graphics.pose().translate(leftSide ? width / 2.0F - GUTTER - w * scale : width / 2.0F + GUTTER, y + (1.0F - scale) * 4.0F);
        graphics.pose().scale(scale, scale);
        graphics.text(font, name, 0, 0, color);
        graphics.pose().popMatrix();
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public boolean isAllowedInPortal() {
        return true;
    }

    @Override
    public void removed() {
        song.stop();
    }
}
