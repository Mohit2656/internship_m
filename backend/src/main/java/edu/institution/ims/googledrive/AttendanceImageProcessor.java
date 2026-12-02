package edu.institution.ims.googledrive;

import org.springframework.stereotype.Component;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Iterator;

@Component
public class AttendanceImageProcessor {
    private static final int MAX_WIDTH = 1280;
    private static final int MAX_HEIGHT = 1280;
    private static final int TARGET_MAX_BYTES = 200 * 1024;
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy").withZone(IST);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm:ss a 'IST'").withZone(IST);

    public record StampInfo(
            String studentUid,
            int internshipNumber,
            Instant attendanceTimestamp,
            BigDecimal capturedLatitude,
            BigDecimal capturedLongitude,
            BigDecimal workplaceLatitude,
            BigDecimal workplaceLongitude,
            String locationStatusLabel
    ) {}

    public byte[] stampAndCompressCameraPhoto(byte[] rawBytes, StampInfo info) {
        try {
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(rawBytes));
            if (source == null) {
                return rawBytes;
            }
            BufferedImage scaled = scaleProportionally(source, MAX_WIDTH, MAX_HEIGHT);
            BufferedImage canvas = new BufferedImage(scaled.getWidth(), scaled.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = canvas.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(scaled, 0, 0, null);

            drawInfoStampFooter(g, canvas.getWidth(), canvas.getHeight(), info);
            g.dispose();

            return compressJpegWithTarget(canvas, TARGET_MAX_BYTES);
        } catch (IOException e) {
            return rawBytes;
        }
    }

    public byte[] compressScreenshotOrPhoto(byte[] rawBytes) {
        try {
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(rawBytes));
            if (source == null) return rawBytes;
            BufferedImage scaled = scaleProportionally(source, MAX_WIDTH, MAX_HEIGHT);
            BufferedImage rgb = new BufferedImage(scaled.getWidth(), scaled.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = rgb.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, rgb.getWidth(), rgb.getHeight());
            g.drawImage(scaled, 0, 0, null);
            g.dispose();
            return compressJpegWithTarget(rgb, TARGET_MAX_BYTES);
        } catch (IOException e) {
            return rawBytes;
        }
    }

    private static BufferedImage scaleProportionally(BufferedImage src, int maxW, int maxH) {
        int w = src.getWidth();
        int h = src.getHeight();
        if (w <= maxW && h <= maxH) return src;
        double scale = Math.min((double) maxW / w, (double) maxH / h);
        int nw = Math.max(320, (int) Math.round(w * scale));
        int nh = Math.max(240, (int) Math.round(h * scale));
        BufferedImage out = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, nw, nh, null);
        g.dispose();
        return out;
    }

    private static void drawInfoStampFooter(Graphics2D g, int w, int h, StampInfo info) {
        int fontSize = Math.max(12, Math.min(18, w / 42));
        Font font = new Font("SansSerif", Font.BOLD, fontSize);
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        int lineH = fm.getHeight() + 2;

        String line1 = String.format("UID: %s  |  Internship: %d  |  Date: %s  |  Time: %s",
                safe(info.studentUid()), info.internshipNumber(),
                DATE_FMT.format(info.attendanceTimestamp()), TIME_FMT.format(info.attendanceTimestamp()));
        String capCoords = (info.capturedLatitude() != null && info.capturedLongitude() != null)
                ? info.capturedLatitude().toPlainString() + ", " + info.capturedLongitude().toPlainString() : "N/A";
        String wpCoords = (info.workplaceLatitude() != null && info.workplaceLongitude() != null)
                ? info.workplaceLatitude().toPlainString() + ", " + info.workplaceLongitude().toPlainString() : "N/A";
        String line2 = String.format("Captured: %s  |  Workplace: %s  |  Status: %s",
                capCoords, wpCoords, safe(info.locationStatusLabel()));

        int padY = 8;
        int boxH = (lineH * 2) + (padY * 2);
        int y0 = Math.max(0, h - boxH);

        g.setColor(new Color(15, 23, 42, 200));
        g.fillRect(0, y0, w, boxH);
        g.setColor(Color.WHITE);
        g.drawString(line1, 12, y0 + padY + fm.getAscent());
        g.drawString(line2, 12, y0 + padY + lineH + fm.getAscent());
    }

    private static byte[] compressJpegWithTarget(BufferedImage image, int targetBytes) throws IOException {
        float[] qualities = new float[]{0.82f, 0.72f, 0.62f, 0.55f, 0.45f};
        BufferedImage current = image;
        byte[] best = null;
        for (int pass = 0; pass < 3; pass++) {
            for (float q : qualities) {
                best = encodeJpeg(current, q);
                if (best.length <= targetBytes) {
                    return best;
                }
            }
            int nextW = Math.max(480, (int) Math.round(current.getWidth() * 0.75));
            int nextH = Math.max(360, (int) Math.round(current.getHeight() * 0.75));
            if (nextW == current.getWidth() && nextH == current.getHeight()) break;
            current = scaleProportionally(current, nextW, nextH);
        }
        return best;
    }

    private static byte[] encodeJpeg(BufferedImage image, float quality) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) {
            ByteArrayOutputStream fallback = new ByteArrayOutputStream();
            ImageIO.write(image, "jpg", fallback);
            return fallback.toByteArray();
        }
        ImageWriter writer = writers.next();
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             MemoryCacheImageOutputStream ios = new MemoryCacheImageOutputStream(baos)) {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            if (param.canWriteCompressed()) {
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(quality);
            }
            writer.write(null, new IIOImage(image, null, null), param);
            ios.flush();
            return baos.toByteArray();
        } finally {
            writer.dispose();
        }
    }

    private static String safe(String v) {
        return v == null || v.isBlank() ? "—" : v.trim();
    }
}
