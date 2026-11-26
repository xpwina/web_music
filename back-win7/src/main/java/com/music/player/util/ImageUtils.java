package com.music.player.util;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * 图片处理工具。
 */
public final class ImageUtils {

    private ImageUtils() {
    }

    /**
     * 将图片等比缩放并居中裁剪为正方形。
     * 仅支持 jpg、png，其余格式或解析失败时返回 null。
     */
    public static byte[] resizeToSquare(byte[] data, String extension, int size) {
        if (data == null || data.length == 0 || size <= 0) {
            return null;
        }
        boolean png = "png".equalsIgnoreCase(extension);
        boolean jpg = "jpg".equalsIgnoreCase(extension) || "jpeg".equalsIgnoreCase(extension);
        if (!png && !jpg) {
            return null;
        }
        try {
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(data));
            if (source == null || source.getWidth() <= 0 || source.getHeight() <= 0) {
                return null;
            }
            BufferedImage target = new BufferedImage(size, size,
                    png ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = target.createGraphics();
            try {
                graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                graphics.setRenderingHint(RenderingHints.KEY_RENDERING,
                        RenderingHints.VALUE_RENDER_QUALITY);
                graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                if (!png) {
                    graphics.setColor(Color.WHITE);
                    graphics.fillRect(0, 0, size, size);
                }
                double scale = Math.max((double) size / source.getWidth(),
                        (double) size / source.getHeight());
                int width = (int) Math.round(source.getWidth() * scale);
                int height = (int) Math.round(source.getHeight() * scale);
                graphics.drawImage(source, (size - width) / 2, (size - height) / 2, width, height, null);
            } finally {
                graphics.dispose();
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            boolean written = ImageIO.write(target, png ? "png" : "jpg", output);
            return written ? output.toByteArray() : null;
        } catch (IOException | RuntimeException ex) {
            return null;
        }
    }
}
