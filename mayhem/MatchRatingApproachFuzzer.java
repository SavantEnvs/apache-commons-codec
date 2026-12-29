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
import org.apache.commons.codec.language.MatchRatingApproachEncoder;

/**
 * This fuzzer targets MatchRatingApproachEncoder (encode and isEncodeEquals), split out of
 * LanguageStringEncoderFuzzer because encode throws StringIndexOutOfBoundsException on short input.
 */
public class MatchRatingApproachFuzzer {
  public static void fuzzerTestOneInput(FuzzedDataProvider data) {
    try {
      MatchRatingApproachEncoder encoder = new MatchRatingApproachEncoder();
      String a = data.consumeString(data.consumeInt(0, 64));
      String b = data.consumeRemainingAsString();
      encoder.encode(a);
      encoder.isEncodeEquals(a, b);
    } catch (IllegalArgumentException e) {
      // Known exception
    }
  }
}
