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

package org.apache.commons.imaging.mylzw;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteOrder;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MyLzwDecompressorTest {

    /** A clear code may appear at any point of GIF image data, also after another clear code (GIF89a, appendix F). */
    @ParameterizedTest
    @ValueSource(ints = { 1, 2, 3 })
    void testRepeatedClearCodes(final int clearCodes) throws IOException {
        // codes of 3 bits, least significant bit first: clear code 4, colors 0 and 1, end code 5
        int bits = 0;
        int position = 0;
        for (int i = 0; i < clearCodes; i++) {
            bits |= 4 << position;
            position += 3;
        }
        bits |= (0 | 1 << 3 | 5 << 6) << position;
        final byte[] data = { (byte) bits, (byte) (bits >> 8), (byte) (bits >> 16) };

        final MyLzwDecompressor decompressor = new MyLzwDecompressor(2, ByteOrder.LITTLE_ENDIAN, false);
        assertArrayEquals(new byte[] { 0, 1 }, decompressor.decompress(new ByteArrayInputStream(data), 2));
    }
}
