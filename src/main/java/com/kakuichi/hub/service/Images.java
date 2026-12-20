package com.kakuichi.hub.service;

import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import javax.servlet.http.Part;
import java.util.Iterator;

/** アップロード画像を検証してPNGへ再エンコードし、埋め込みスクリプトやメタ情報を除去する。 */
public final class Images {
    private Images() {}
    public static byte[] read(Part part) throws IOException {
        if (part == null || part.getSize() == 0) return null;
        if (part.getSize() > 5 * 1024 * 1024) throw new IllegalArgumentException("画像は1枚5MB以内にしてください。");
        try (InputStream in = part.getInputStream(); ImageInputStream stream = ImageIO.createImageInputStream(in)) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new IllegalArgumentException("PNGまたはJPEG画像を選択してください。");
            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName();
                if (!format.equalsIgnoreCase("png") && !format.equalsIgnoreCase("jpeg")) throw new IllegalArgumentException("PNGまたはJPEG画像を選択してください。");
                reader.setInput(stream, true, true);
                int w = reader.getWidth(0), h = reader.getHeight(0);
                if (w < 1 || h < 1 || w > 4096 || h > 4096 || (long)w*h > 10000000) throw new IllegalArgumentException("画像は4096px以内・1000万画素以内にしてください。");
                BufferedImage image = reader.read(0);
                ByteArrayOutputStream out = new ByteArrayOutputStream(); ImageIO.write(image, "png", out);
                if (out.size() > 8*1024*1024) throw new IllegalArgumentException("変換後の画像が大きすぎます。画像を縮小してください。");
                return out.toByteArray();
            } finally { reader.dispose(); }
        }
    }
}
