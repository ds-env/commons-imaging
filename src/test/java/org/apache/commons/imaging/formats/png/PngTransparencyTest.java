/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.commons.imaging.formats.png;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

import org.apache.commons.imaging.Imaging;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests that the tRNS chunk makes exactly the pixels transparent whose unscaled samples it names. Every image has two pixels, and the chunk names the first.
 */
class PngTransparencyTest {

    private static final int GREYSCALE = 0;
    private static final int TRUE_COLOR = 2;

    private static byte[] bytes(final int... values) {
        final byte[] result = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = (byte) values[i];
        }
        return result;
    }

    private static byte[] createPng(final int bitDepth, final int colorType, final byte[] row, final byte[] gAMA, final byte[] tRNS) throws IOException {
        final ByteArrayOutputStream imageData = new ByteArrayOutputStream();
        try (DeflaterOutputStream deflater = new DeflaterOutputStream(imageData)) {
            deflater.write(0); // filter type None
            deflater.write(row);
        }
        final ByteArrayOutputStream result = new ByteArrayOutputStream();
        final DataOutputStream out = new DataOutputStream(result);
        out.write(bytes(0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n'));
        writeChunk(out, "IHDR", ByteBuffer.allocate(13).putInt(2).putInt(1).put((byte) bitDepth).put((byte) colorType).array());
        if (gAMA != null) {
            writeChunk(out, "gAMA", gAMA);
        }
        writeChunk(out, "tRNS", tRNS);
        writeChunk(out, "IDAT", imageData.toByteArray());
        writeChunk(out, "IEND", new byte[0]);
        return result.toByteArray();
    }

    static Stream<Arguments> images() {
        final byte[] gamma = bytes(0, 0, 0xb1, 0x8f); // 1/2.2
        return Stream.of(
                Arguments.of("1 bit", 1, GREYSCALE, bytes(0x80), null, bytes(0, 1)),
                Arguments.of("2 bits", 2, GREYSCALE, bytes(0x90), null, bytes(0, 2)),
                Arguments.of("4 bits", 4, GREYSCALE, bytes(0x5a), null, bytes(0, 5)),
                Arguments.of("4 bits, unused bits of tRNS set", 4, GREYSCALE, bytes(0x5a), null, bytes(0xff, 0xf5)),
                Arguments.of("8 bits", 8, GREYSCALE, bytes(5, 9), null, bytes(0, 5)),
                Arguments.of("8 bits, gamma", 8, GREYSCALE, bytes(5, 9), gamma, bytes(0, 5)),
                Arguments.of("16 bits", 16, GREYSCALE, bytes(0x12, 0x34, 0x56, 0x78), null, bytes(0x12, 0x34)),
                Arguments.of("16 bits, same high byte", 16, GREYSCALE, bytes(0x12, 0x34, 0x12, 0x35), null, bytes(0x12, 0x34)),
                Arguments.of("16 bits, small value", 16, GREYSCALE, bytes(0x00, 0x12, 0x12, 0x34), null, bytes(0x00, 0x12)),
                Arguments.of("RGB, 8 bits", 8, TRUE_COLOR, bytes(1, 2, 3, 1, 2, 4), null, bytes(0, 1, 0, 2, 0, 3)),
                Arguments.of("RGB, 8 bits, unused bits of tRNS set", 8, TRUE_COLOR, bytes(1, 2, 3, 1, 2, 4), null, bytes(9, 1, 9, 2, 9, 3)),
                Arguments.of("RGB, 16 bits", 16, TRUE_COLOR, bytes(0x12, 0x34, 0x12, 0x34, 0x12, 0x34, 0x34, 0xff, 0x34, 0xff, 0x34, 0xff), null,
                        bytes(0x12, 0x34, 0x12, 0x34, 0x12, 0x34)),
                Arguments.of("RGB, 16 bits, same high bytes", 16, TRUE_COLOR, bytes(0x12, 0x34, 0x12, 0x34, 0x12, 0x34, 0x12, 0x34, 0x12, 0x34, 0x12, 0x35),
                        null, bytes(0x12, 0x34, 0x12, 0x34, 0x12, 0x34)));
    }

    private static void writeChunk(final DataOutputStream out, final String type, final byte[] data) throws IOException {
        final byte[] typeBytes = type.getBytes(StandardCharsets.US_ASCII);
        final CRC32 crc = new CRC32();
        crc.update(typeBytes);
        crc.update(data);
        out.writeInt(data.length);
        out.write(typeBytes);
        out.write(data);
        out.writeInt((int) crc.getValue());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("images")
    void testTransparentColor(final String name, final int bitDepth, final int colorType, final byte[] row, final byte[] gAMA, final byte[] tRNS)
            throws IOException {
        final BufferedImage image = Imaging.getBufferedImage(createPng(bitDepth, colorType, row, gAMA, tRNS));
        assertEquals(0, image.getRGB(0, 0) >>> 24, "alpha of the transparent color");
        assertEquals(0xff, image.getRGB(1, 0) >>> 24, "alpha of the other color");
    }
}
