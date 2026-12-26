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

package org.apache.commons.imaging.formats.gif;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Stream;

import org.apache.commons.imaging.ImageInfo;
import org.apache.commons.imaging.Imaging;
import org.apache.commons.imaging.ImagingException;
import org.apache.commons.imaging.bytesource.ByteSource;
import org.apache.commons.imaging.common.ImageMetadata;
import org.apache.commons.imaging.test.TestResources;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class GifReadTest extends AbstractGifTest {

    public static Stream<File> animatedImageData() throws Exception {
        return getAnimatedGifImages().stream();
    }

    /** Creates a GIF of 2 x 1 pixels with the colors red, green, blue and black. */
    private static byte[] createGif(final byte[]... blocks) throws IOException {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write("GIF89a".getBytes(StandardCharsets.US_ASCII));
        out.write(new byte[] { 2, 0, 1, 0, (byte) 0x91, 0, 0 });
        out.write(new byte[] { -1, 0, 0, 0, -1, 0, 0, 0, -1, 0, 0, 0 });
        for (final byte[] block : blocks) {
            out.write(block);
        }
        out.write(0x3b);
        return out.toByteArray();
    }

    /** Creates an image of 2 x 1 pixels from LZW codes of 3 bits; 4 is the clear code, 5 the end code. */
    private static byte[] createImage(final int... codes) {
        int bits = 0;
        for (int i = 0; i < codes.length; i++) {
            bits |= codes[i] << 3 * i;
        }
        return new byte[] { 0x2c, 0, 0, 0, 0, 2, 0, 1, 0, 0, 2, 2, (byte) bits, (byte) (bits >> 8), 0 };
    }

    public static Stream<File> data() throws Exception {
        return getGifImages().stream();
    }

    public static Stream<File> singleImageData() throws Exception {
        return getGifImagesWithSingleImage().stream();
    }

    @ParameterizedTest
    @MethodSource("data")
    void testBufferedImage(final File imageFile) throws Exception {
        final BufferedImage image = Imaging.getBufferedImage(imageFile);
        assertNotNull(image);
        // TODO assert more
    }

    @ParameterizedTest
    @MethodSource("animatedImageData")
    void testBufferedImagesForAnimatedImageGif(final File imageFile) throws Exception {
        final List<BufferedImage> images = Imaging.getAllBufferedImages(imageFile);
        assertTrue(images.size() > 1);
    }

    @ParameterizedTest
    @MethodSource("singleImageData")
    void testBufferedImagesForSingleImageGif(final File imageFile) throws Exception {
        final List<BufferedImage> images = Imaging.getAllBufferedImages(imageFile);
        assertEquals(1, images.size());
    }

    @Test
    void testConvertInvalidDisposalMethodValues() {
        assertThrows(ImagingException.class, () -> GifImageParser.createDisposalMethodFromIntValue(8));
    }

    @Test
    void testConvertValidDisposalMethodValues() throws ImagingException {
        final DisposalMethod unspecified = GifImageParser.createDisposalMethodFromIntValue(0);
        final DisposalMethod doNotDispose = GifImageParser.createDisposalMethodFromIntValue(1);
        final DisposalMethod restoreToBackground = GifImageParser.createDisposalMethodFromIntValue(2);
        final DisposalMethod restoreToPrevious = GifImageParser.createDisposalMethodFromIntValue(3);
        final DisposalMethod toBeDefined1 = GifImageParser.createDisposalMethodFromIntValue(4);
        final DisposalMethod toBeDefined2 = GifImageParser.createDisposalMethodFromIntValue(5);
        final DisposalMethod toBeDefined3 = GifImageParser.createDisposalMethodFromIntValue(6);
        final DisposalMethod toBeDefined4 = GifImageParser.createDisposalMethodFromIntValue(7);
        assertEquals(unspecified, DisposalMethod.UNSPECIFIED);
        assertEquals(doNotDispose, DisposalMethod.DO_NOT_DISPOSE);
        assertEquals(restoreToBackground, DisposalMethod.RESTORE_TO_BACKGROUND);
        assertEquals(restoreToPrevious, DisposalMethod.RESTORE_TO_PREVIOUS);
        assertEquals(toBeDefined1, DisposalMethod.TO_BE_DEFINED_1);
        assertEquals(toBeDefined2, DisposalMethod.TO_BE_DEFINED_2);
        assertEquals(toBeDefined3, DisposalMethod.TO_BE_DEFINED_3);
        assertEquals(toBeDefined4, DisposalMethod.TO_BE_DEFINED_4);
    }

    @Test
    void testCreateMetadataWithDisposalMethods() {
        for (final DisposalMethod disposalMethod : DisposalMethod.values()) {
            final GifImageMetadataItem metadataItem = new GifImageMetadataItem(0, 0, 0, disposalMethod);
            assertEquals(disposalMethod, metadataItem.getDisposalMethod());
        }
    }

    @ParameterizedTest
    @MethodSource("data")
    void testImageDimensions(final File imageFile) throws Exception {
        final ImageInfo imageInfo = Imaging.getImageInfo(imageFile);
        final GifImageMetadata metadata = (GifImageMetadata) Imaging.getMetadata(imageFile);
        final List<BufferedImage> images = Imaging.getAllBufferedImages(imageFile);

        int width = 0;
        int height = 0;
        for (int i = 0; i < images.size(); i++) {
            final BufferedImage image = images.get(i);
            final GifImageMetadataItem metadataItem = metadata.getItems().get(i);
            final int xOffset = metadataItem.getLeftPosition();
            final int yOffset = metadataItem.getTopPosition();
            width = Math.max(width, image.getWidth() + xOffset);
            height = Math.max(height, image.getHeight() + yOffset);
        }

        assertEquals(width, metadata.getWidth());
        assertEquals(height, metadata.getHeight());
        assertEquals(width, imageInfo.getWidth());
        assertEquals(height, imageInfo.getHeight());
    }

    @ParameterizedTest
    @MethodSource("data")
    void testImageInfo(final File imageFile) throws Exception {
        final ImageInfo imageInfo = Imaging.getImageInfo(imageFile);
        assertNotNull(imageInfo);
        // TODO assert more
    }

    @ParameterizedTest
    @MethodSource("data")
    void testMetadata(final File imageFile) throws IOException {
        final ImageMetadata metadata = Imaging.getMetadata(imageFile);
        assertNotNull(metadata);
        assertInstanceOf(GifImageMetadata.class, metadata);
        assertTrue(((GifImageMetadata) metadata).getWidth() > 0);
        assertTrue(((GifImageMetadata) metadata).getHeight() > 0);
        assertNotNull(metadata.getItems());
    }

    /**
     * The GIF image Lzw compression may contain a table with length inferior to the length of entries in the image data. Which results in an
     * ArrayOutOfBoundsException. This verifies that instead of throwing an AOOBE, we are handling the case and informing the user why the parser failed to read
     * it, by throwin an ImageReadException with a more descriptive message.
     *
     * <p>
     * See Google OSS Fuzz issue 33464
     * </p>
     *
     * @throws IOException Thrown if it fails to read the test image
     */
    @Test
    void testUncaughtExceptionOssFuzz33464() throws IOException {
        final File file = TestResources.resourceToFile("/images/gif/oss-fuzz-33464/clusterfuzz-testcase-minimized-ImagingGifFuzzer-5174009164595200");
        final GifImageParser parser = new GifImageParser();
        assertThrows(ImagingException.class, () -> parser.getBufferedImage(ByteSource.file(file), new GifImagingParameters()));
    }

    /**
     * The GIF image data may lead to out of bound array access. This test verifies that we handle that case and raise an appropriate exception.
     *
     * <p>
     * See Google OSS Fuzz issue 33501
     * </p>
     *
     * @throws IOException Thrown if it fails to read the test image
     */
    @Test
    void testUncaughtExceptionOssFuzz33501() throws IOException {
        final File file = TestResources.resourceToFile("/images/gif/oss-fuzz-33501/clusterfuzz-testcase-minimized-ImagingGifFuzzer-5914278319226880");
        final GifImageParser parser = new GifImageParser();
        assertThrows(ImagingException.class, () -> parser.getBufferedImage(ByteSource.file(file), new GifImagingParameters()));
    }

    /**
     * Test that invalid indexes are validated when accessing GIF color table array.
     *
     * <p>
     * See Google OSS Fuzz issue 34185
     * </p>
     *
     * @throws IOException Thrown if it fails to read the test image
     */
    @Test
    void testUncaughtExceptionOssFuzz34185() throws IOException {
        final File file = TestResources.resourceToFile("/images/gif/IMAGING-318/clusterfuzz-testcase-minimized-ImagingGifFuzzer-5005192379629568");
        final GifImageParser parser = new GifImageParser();
        assertThrows(ImagingException.class, () -> parser.getBufferedImage(ByteSource.file(file), new GifImagingParameters()));
    }

    @Test
    void testGraphicControlExtensionBeforePlainText() throws IOException {
        final byte[] redTransparent = { 0x21, (byte) 0xf9, 4, 1, 0, 0, 0, 0 };
        final byte[] plainText = { 0x21, 0x01, 12, 0, 0, 0, 0, 2, 0, 1, 0, 1, 1, 0, 1, 1, 'a', 0 };
        final byte[] gif = createGif(redTransparent, plainText, createImage(4, 0, 1, 5));

        // the extension applies to the text only
        assertEquals(0xffff0000, Imaging.getBufferedImage(gif).getRGB(0, 0));
        assertEquals(0xffff0000, Imaging.getAllBufferedImages(gif).get(0).getRGB(0, 0));
        assertEquals(1, ((GifImageMetadata) Imaging.getMetadata(gif)).getItems().size());
    }

    @Test
    void testGraphicControlExtensionBeforeSecondImage() throws IOException {
        final byte[] redTransparent = { 0x21, (byte) 0xf9, 4, 9, 7, 0, 0, 0 }; // delay 7, restore to background
        final byte[] gif = createGif(createImage(4, 0, 1, 5), redTransparent, createImage(4, 0, 1, 5));

        assertEquals(0xffff0000, Imaging.getBufferedImage(gif).getRGB(0, 0));
        final List<BufferedImage> images = Imaging.getAllBufferedImages(gif);
        assertEquals(2, images.size());
        assertEquals(0xffff0000, images.get(0).getRGB(0, 0));
        assertEquals(0, images.get(1).getRGB(0, 0) >>> 24);
        assertEquals(0xff00ff00, images.get(1).getRGB(1, 0));

        final List<GifImageMetadataItem> items = ((GifImageMetadata) Imaging.getMetadata(gif)).getItems();
        assertEquals(2, items.size());
        assertEquals(0, items.get(0).getDelay());
        assertEquals(DisposalMethod.UNSPECIFIED, items.get(0).getDisposalMethod());
        assertEquals(7, items.get(1).getDelay());
        assertEquals(DisposalMethod.RESTORE_TO_BACKGROUND, items.get(1).getDisposalMethod());
    }
}
