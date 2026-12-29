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
import org.apache.commons.codec.DecoderException;
import org.apache.commons.codec.EncoderException;
import org.apache.commons.codec.net.QuotedPrintableCodec;

/**
 * This fuzzer targets the encode and decode methods of QuotedPrintableCodec (bytes and strings) in its default,
 * non-strict mode. The strict mode throws ArrayIndexOutOfBoundsException on input shorter than 3 bytes
 * (see mayhem/known-findings/QuotedPrintableFuzzer).
 */
public class QuotedPrintableDefaultFuzzer {
  public static void fuzzerTestOneInput(FuzzedDataProvider data) {
    try {
      QuotedPrintableCodec codec = new QuotedPrintableCodec();
      byte[] payload = data.consumeRemainingAsBytes();
      String text = new String(payload, StandardCharsets.UTF_8);
      codec.encode(payload);
      codec.decode(payload);
      codec.encode(text);
      codec.decode(text);
    } catch (EncoderException | DecoderException | IllegalArgumentException e) {
      // Known exception
    }
  }
}
