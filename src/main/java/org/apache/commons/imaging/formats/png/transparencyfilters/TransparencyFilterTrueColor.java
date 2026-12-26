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
package org.apache.commons.imaging.formats.png.transparencyfilters;

import static org.apache.commons.imaging.common.BinaryFunctions.read2Bytes;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import org.apache.commons.imaging.ImagingException;

/**
 * Transparency filter for true color PNG images.
 */
public final class TransparencyFilterTrueColor extends AbstractTransparencyFilter {
    private final int transparentRed;
    private final int transparentGreen;
    private final int transparentBlue;

    /**
     * Constructs a new transparency filter for true color images with 8 bits per sample.
     *
     * @param bytes The transparency chunk data.
     * @throws IOException Thrown if an I/O error occurs.
     */
    public TransparencyFilterTrueColor(final byte[] bytes) throws IOException {
        this(bytes, 8);
    }

    /**
     * Constructs a new transparency filter for true color images.
     *
     * @param bytes    The transparency chunk data.
     * @param bitDepth The bit depth of the image; higher bits of the transparent color are ignored.
     * @throws IOException Thrown if an I/O error occurs.
     * @since 1.0.0-alpha7
     */
    public TransparencyFilterTrueColor(final byte[] bytes, final int bitDepth) throws IOException {
        super(bytes);

        final ByteArrayInputStream is = new ByteArrayInputStream(bytes);
        final int mask = (1 << bitDepth) - 1;
        transparentRed = read2Bytes("transparentRed", is, "tRNS: Missing transparentColor", getByteOrder()) & mask;
        transparentGreen = read2Bytes("transparentGreen", is, "tRNS: Missing transparentColor", getByteOrder()) & mask;
        transparentBlue = read2Bytes("transparentBlue", is, "tRNS: Missing transparentColor", getByteOrder()) & mask;
    }

    @Override
    public int filter(final int rgb, final int sample) throws ImagingException, IOException {
        return filter(rgb, rgb >> 16 & 0xff, rgb >> 8 & 0xff, rgb & 0xff);
    }

    /**
     * Applies the filter to a pixel, comparing its samples in the bit depth of the image.
     *
     * @param rgb   The RGB color value.
     * @param red   The unscaled red sample.
     * @param green The unscaled green sample.
     * @param blue  The unscaled blue sample.
     * @return The RGB color value, or 0 if the pixel is transparent.
     * @since 1.0.0-alpha7
     */
    public int filter(final int rgb, final int red, final int green, final int blue) {
        if (red == transparentRed && green == transparentGreen && blue == transparentBlue) {
            return 0x00;
        }

        return rgb;
    }
}
