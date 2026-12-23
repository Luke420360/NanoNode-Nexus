package com.example.nanonodenexus.ui;

import com.example.nanonodenexus.Game;
import javafx.scene.Group;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.InnerShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.paint.Color;

import java.util.HashMap;
import java.util.Map;

/** Pixel-Sprite, mittig auf seiner Zelle, mit Bildwechsel, Trefferblitz und Zustandsfarben. */
public class SpriteView extends Group {

    private static final Map<String, Image> CACHE = new HashMap<>();
    private static final double FRAME_TIME = 0.18;

    private final ImageView imageView;
    private final Image[] frames;
    private final Group pips = new Group();
    private final ColorAdjust hitEffect = new ColorAdjust(0, -0.4, 0.75, 0);
    private final InnerShadow chillEffect = new InnerShadow(BlurType.TWO_PASS_BOX, Color.web("#5ac8ff"), 14, 0.45, 0, 0);
    private final double baseX;
    private final double baseY;
    private boolean animated = true;
    private boolean chilled;
    private InnerShadow tint;
    private final Circle shield = new Circle(Game.CELL / 2.0, Game.CELL / 2.0, 0);
    private double flashTimer;
    private double frameTimer;
    private int frame;

    /** @param size Kantenlänge in Pixeln einschließlich des Leuchtrands */
    public SpriteView(double size, String... images) {
        frames = new Image[images.length];
        for (int i = 0; i < images.length; i++) frames[i] = load(images[i]);
        imageView = new ImageView(frames[0]);
        imageView.setFitWidth(size);
        imageView.setFitHeight(size);
        baseX = (Game.CELL - size) / 2;
        baseY = (Game.CELL - size) / 2;
        setMouseTransparent(true);
        shield.setRadius(size * 0.42);
        shield.setFill(Color.web("#5ad2ff", 0.12));
        shield.setStroke(Color.web("#5ad2ff", 0.8));
        shield.setStrokeWidth(2);
        shield.setVisible(false);
        getChildren().addAll(imageView, pips, shield);
        setOffset(0, 0);
    }

    public static synchronized Image load(String name) {
        return CACHE.computeIfAbsent(name, n -> new Image(SpriteView.class.getResource("/assets/textures/" + n).toExternalForm()));
    }

    public void setOffset(double x, double y) {
        imageView.setTranslateX(baseX + x);
        imageView.setTranslateY(baseY + y);
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
    }

    public void setFrame(int index) {
        frame = index % frames.length;
        imageView.setImage(frames[frame]);
    }

    /** Die Sprites schauen nach links, nach rechts werden sie gespiegelt. */
    public void setFacing(double directionX) {
        if (Math.abs(directionX) > 0.1) imageView.setScaleX(directionX > 0 ? -1 : 1);
    }

    public void flash() {
        flashTimer = 0.07;
        updateEffect();
    }

    public void setChilled(boolean chilled) {
        if (this.chilled == chilled) return;
        this.chilled = chilled;
        updateEffect();
    }

    /** Dauerhafte Färbung, etwa für gehackte Bots und Türme. null entfernt sie. */
    public void setTint(Color color) {
        tint = color == null ? null : new InnerShadow(BlurType.TWO_PASS_BOX, color, 18, 0.6, 0, 0);
        updateEffect();
    }

    public void setShield(boolean visible) {
        shield.setVisible(visible);
    }

    public void setGhost(boolean ghost) {
        imageView.setOpacity(ghost ? 0.3 : 1);
    }

    /** Kleine Marken unter dem Turm für die Ausbaustufe. */
    public void setPips(int count, Color color) {
        pips.getChildren().clear();
        for (int i = 0; i < count; i++) {
            Rectangle pip = new Rectangle(Game.CELL / 2.0 - count * 5 + i * 10 + 1, 43, 8, 4);
            pip.setFill(Color.WHITE);
            pip.setStroke(color);
            pips.getChildren().add(pip);
        }
    }

    public void update(double tpf) {
        if (flashTimer > 0) {
            flashTimer -= tpf;
            if (flashTimer <= 0) updateEffect();
        }
        if (animated && frames.length > 1) {
            frameTimer += tpf;
            if (frameTimer >= FRAME_TIME) {
                frameTimer = 0;
                setFrame(frame + 1);
            }
        }
    }

    private void updateEffect() {
        imageView.setEffect(flashTimer > 0 ? hitEffect : tint != null ? tint : chilled ? chillEffect : null);
    }
}
