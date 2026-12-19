package com.careflow.gui.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.CubicCurve2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

/** Small line icons drawn with Graphics2D, so no image files are needed. */
public final class Icons {

    /** The icons, each paired with the strokes that draw it on a 24 x 24 canvas. */
    public enum Name {
        HOME(Icons::home),
        PERSON(Icons::person),
        PEOPLE(Icons::people),
        CALENDAR(Icons::calendar),
        LIST(Icons::list),
        PLUS(Icons::plus),
        PILL(Icons::pill),
        DOLLAR(Icons::dollar),
        CHART(Icons::chart),
        SHIELD(Icons::shield),
        USERS(Icons::people),
        CLOCK(Icons::clock),
        LOGOUT(Icons::logout),
        EYE(Icons::eye),
        EYE_OFF(Icons::eyeOff),
        SEARCH(Icons::search),
        ARROW_LEFT(Icons::arrowLeft),
        ARROW_RIGHT(Icons::arrowRight),
        CHECK(Icons::check),
        EDIT(Icons::edit);

        private final Consumer<Graphics2D> drawing;

        Name(Consumer<Graphics2D> drawing) {
            this.drawing = drawing;
        }
    }

    private Icons() {
    }

    /** Draws the icon inside the square starting at (x, y) with the given size. */
    public static void paint(Graphics2D g, Name name, int x, int y, int size, Color color, float stroke) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(x, y);
        g2.scale(size / 24.0, size / 24.0);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(stroke * 24f / size, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        name.drawing.accept(g2);
        g2.dispose();
    }

    private static void home(Graphics2D g2) {
        Path2D p = new Path2D.Double();
        p.moveTo(3, 11);
        p.lineTo(12, 3);
        p.lineTo(21, 11);
        p.moveTo(5.5, 9.5);
        p.lineTo(5.5, 20);
        p.lineTo(18.5, 20);
        p.lineTo(18.5, 9.5);
        g2.draw(p);
        g2.draw(new Line2D.Double(10, 20, 10, 14));
        g2.draw(new Line2D.Double(14, 20, 14, 14));
        g2.draw(new Line2D.Double(10, 14, 14, 14));
    }

    private static void person(Graphics2D g2) {
        g2.draw(new Ellipse2D.Double(8, 3.5, 8, 8));
        g2.draw(new Arc2D.Double(4.5, 14, 15, 14, 0, 180, Arc2D.OPEN));
    }

    private static void people(Graphics2D g2) {
        g2.draw(new Ellipse2D.Double(7.5, 4, 7, 7));
        g2.draw(new Arc2D.Double(3.5, 14, 15, 12, 0, 180, Arc2D.OPEN));
        g2.draw(new Arc2D.Double(15, 5, 5.5, 6, 270, 180, Arc2D.OPEN));
        g2.draw(new Arc2D.Double(16.5, 14, 6, 9, 0, 110, Arc2D.OPEN));
    }

    private static void calendar(Graphics2D g2) {
        g2.draw(new RoundRectangle2D.Double(3.5, 5, 17, 15.5, 3, 3));
        g2.draw(new Line2D.Double(3.5, 10, 20.5, 10));
        g2.draw(new Line2D.Double(8, 3, 8, 7));
        g2.draw(new Line2D.Double(16, 3, 16, 7));
        g2.fill(new Ellipse2D.Double(7, 13, 2, 2));
        g2.fill(new Ellipse2D.Double(11, 13, 2, 2));
        g2.fill(new Ellipse2D.Double(15, 13, 2, 2));
    }

    private static void list(Graphics2D g2) {
        for (int i = 0; i < 3; i++) {
            double y0 = 6 + i * 6;
            g2.fill(new Ellipse2D.Double(3.5, y0 - 1.3, 2.6, 2.6));
            g2.draw(new Line2D.Double(9, y0, 20.5, y0));
        }
    }

    private static void plus(Graphics2D g2) {
        g2.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Double(12, 4.5, 12, 19.5));
        g2.draw(new Line2D.Double(4.5, 12, 19.5, 12));
    }

    private static void pill(Graphics2D g2) {
        g2.draw(new RoundRectangle2D.Double(3.5, 8.5, 17, 7, 7, 7));
        g2.rotate(Math.toRadians(-45), 12, 12);
        g2.draw(new RoundRectangle2D.Double(3.5, 8.5, 17, 7, 7, 7));
    }

    private static void dollar(Graphics2D g2) {
        g2.draw(new Line2D.Double(12, 3, 12, 21));
        Path2D s = new Path2D.Double();
        s.moveTo(16.5, 7.5);
        s.curveTo(15.5, 5.5, 8, 5.5, 8, 9);
        s.curveTo(8, 12.5, 16.5, 11.5, 16.5, 15);
        s.curveTo(16.5, 18.5, 8.5, 18.5, 7.5, 16);
        g2.draw(s);
    }

    private static void chart(Graphics2D g2) {
        g2.draw(new Line2D.Double(4, 20, 20, 20));
        g2.draw(new RoundRectangle2D.Double(5.5, 12, 3.5, 8, 1, 1));
        g2.draw(new RoundRectangle2D.Double(10.5, 7, 3.5, 13, 1, 1));
        g2.draw(new RoundRectangle2D.Double(15.5, 3.5, 3.5, 16.5, 1, 1));
    }

    private static void shield(Graphics2D g2) {
        Path2D p = new Path2D.Double();
        p.moveTo(12, 3);
        p.lineTo(19.5, 6);
        p.lineTo(19.5, 12);
        p.curveTo(19.5, 16.5, 16, 19.5, 12, 21);
        p.curveTo(8, 19.5, 4.5, 16.5, 4.5, 12);
        p.lineTo(4.5, 6);
        p.closePath();
        g2.draw(p);
        g2.draw(new Line2D.Double(9, 12, 11.2, 14.2));
        g2.draw(new Line2D.Double(11.2, 14.2, 15.2, 9.8));
    }

    private static void clock(Graphics2D g2) {
        g2.draw(new Ellipse2D.Double(3.5, 3.5, 17, 17));
        g2.draw(new Line2D.Double(12, 7.5, 12, 12));
        g2.draw(new Line2D.Double(12, 12, 15.5, 14));
    }

    private static void eye(Graphics2D g2) {
        g2.draw(new CubicCurve2D.Double(2, 12, 6, 5, 18, 5, 22, 12));
        g2.draw(new CubicCurve2D.Double(2, 12, 6, 19, 18, 19, 22, 12));
        g2.draw(new Ellipse2D.Double(8.5, 8.5, 7, 7));
    }

    private static void eyeOff(Graphics2D g2) {
        eye(g2);
        g2.draw(new Line2D.Double(4, 20, 20, 4));
    }

    private static void search(Graphics2D g2) {
        g2.draw(new Ellipse2D.Double(4, 4, 11.5, 11.5));
        g2.draw(new Line2D.Double(13.5, 13.5, 20, 20));
    }

    private static void arrowLeft(Graphics2D g2) {
        g2.draw(new Line2D.Double(5, 12, 19, 12));
        g2.draw(new Line2D.Double(11, 6, 5, 12));
        g2.draw(new Line2D.Double(11, 18, 5, 12));
    }

    private static void arrowRight(Graphics2D g2) {
        g2.draw(new Line2D.Double(5, 12, 19, 12));
        g2.draw(new Line2D.Double(13, 6, 19, 12));
        g2.draw(new Line2D.Double(13, 18, 19, 12));
    }

    private static void check(Graphics2D g2) {
        g2.draw(new Line2D.Double(5, 12.5, 10, 17.5));
        g2.draw(new Line2D.Double(10, 17.5, 19, 7));
    }

    private static void edit(Graphics2D g2) {
        g2.draw(new Line2D.Double(5, 19, 6, 14.5));
        g2.draw(new Line2D.Double(6, 14.5, 16, 4.5));
        g2.draw(new Line2D.Double(16, 4.5, 19.5, 8));
        g2.draw(new Line2D.Double(19.5, 8, 9.5, 18));
        g2.draw(new Line2D.Double(9.5, 18, 5, 19));
    }

    private static void logout(Graphics2D g2) {
        Path2D p = new Path2D.Double();
        p.moveTo(10, 4);
        p.lineTo(5, 4);
        p.lineTo(5, 20);
        p.lineTo(10, 20);
        g2.draw(p);
        g2.draw(new Line2D.Double(9, 12, 20, 12));
        g2.draw(new Line2D.Double(16, 8, 20, 12));
        g2.draw(new Line2D.Double(16, 16, 20, 12));
    }
}
