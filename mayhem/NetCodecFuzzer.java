// Copyright 2023 Google LLC
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.
//
////////////////////////////////////////////////////////////////////////////////
import com.code_intelligence.jazzer.api.FuzzedDataProvider;
import java.nio.charset.StandardCharsets;
import org.apache.commons.codec.BinaryDecoder;
import org.apache.commons.codec.BinaryEncoder;
import org.apache.commons.codec.DecoderException;
import org.apache.commons.codec.EncoderException;
import org.apache.commons.codec.StringDecoder;
import org.apache.commons.codec.StringEncoder;
import org.apache.commons.codec.net.BCodec;
import org.apache.commons.codec.net.PercentCodec;
import org.apache.commons.codec.net.QCodec;
import org.apache.commons.codec.net.URLCodec;

/**
 * This fuzzer targets the encode method in different BinaryEncoder and StringEncoder implementation
 * classes and the decode method in different BinaryDecoder and StringDecoder implementation classes
 * of the net package.
 * QuotedPrintableCodec is fuzzed by QuotedPrintableDefaultFuzzer: its strict mode (not fuzzed) encode crashes on every input shorter than
 * 3 bytes (an upstream bug), which would otherwise end this target's run before it reached the other codecs.
 */
public class NetCodecFuzzer {
  public static void fuzzerTestOneInput(FuzzedDataProvider data) {
    try {
      // Create objects for fuzzing the encode and decode methods
      BinaryEncoder binEncoder = null;
      BinaryDecoder binDecoder = null;
      StringEncoder strEncoder = null;
      StringDecoder strDecoder = null;

      switch (data.consumeInt(1, 4)) {
        case 1:
          BCodec bCodec = new BCodec();
          strEncoder = bCodec;
          strDecoder = bCodec;
          break;
        case 2:
          // alwaysEncodeChars is configuration, not untrusted input: the characters to always encode. They
          // are ASCII characters (a negative byte is not a BitSet index), and a short list leaves input
          // bytes for the encode/decode calls below.
          byte[] alwaysEncode = data.consumeBytes(data.consumeInt(0, 16));
          for (int i = 0; i < alwaysEncode.length; i++) {
            alwaysEncode[i] &= 0x7f;
          }
          PercentCodec pCodec = new PercentCodec(alwaysEncode, data.consumeBoolean());
          binEncoder = pCodec;
          binDecoder = pCodec;
          break;
        case 3:
          QCodec qCodec = new QCodec();
          strEncoder = qCodec;
          strDecoder = qCodec;
          break;
        case 4:
          URLCodec uCodec = new URLCodec();
          binEncoder = uCodec;
          binDecoder = uCodec;
          strEncoder = uCodec;
          strDecoder = uCodec;
          break;
      }

      // Fuzz encode and decode methods on the same payload (consuming it per call left later calls empty)
      byte[] payload = data.consumeRemainingAsBytes();
      String text = new String(payload, StandardCharsets.UTF_8);
      if (binEncoder != null) {
        binEncoder.encode(payload);
      }
      if (binDecoder != null) {
        binDecoder.decode(payload);
      }
      if (strEncoder != null) {
        strEncoder.encode(text);
      }
      if (strDecoder != null) {
        strDecoder.decode(text);
      }
    } catch (EncoderException | DecoderException | IllegalArgumentException e) {
      // Known exception
    }
  }
}
