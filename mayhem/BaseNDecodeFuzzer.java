import com.code_intelligence.jazzer.api.FuzzedDataProvider;

import java.util.Arrays;
import org.apache.commons.codec.CodecPolicy;
import org.apache.commons.codec.DecoderException;
import org.apache.commons.codec.binary.Base16;
import org.apache.commons.codec.binary.Base32;
import org.apache.commons.codec.binary.Base64;
import org.apache.commons.codec.binary.BaseNCodec;
import org.apache.commons.codec.binary.BinaryCodec;
import org.apache.commons.codec.binary.Hex;

/** Feeds raw bytes straight to the Base16/32/64, Hex and Binary decoders with fuzzed options, and checks encode/decode round trips. */
public class BaseNDecodeFuzzer {
  public static void fuzzerTestOneInput(FuzzedDataProvider data) {
    int which = data.consumeInt(0, 4);
    boolean strict = data.consumeBoolean();
    boolean urlSafe = data.consumeBoolean();
    int lineLength = data.consumeInt(0, 100);
    byte[] separator = data.consumeBytes(data.consumeInt(0, 4));
    byte[] input = data.consumeRemainingAsBytes();
    CodecPolicy policy = strict ? CodecPolicy.STRICT : CodecPolicy.LENIENT;

    BaseNCodec codec = null;
    try {
      switch (which) {
        case 0:
          codec = new Base64(lineLength, separator.length == 0 ? new byte[] {'\r', '\n'} : separator, urlSafe, policy);
          break;
        case 1:
          codec = new Base32(lineLength, separator.length == 0 ? new byte[] {'\r', '\n'} : separator, urlSafe, (byte) '=', policy);
          break;
        case 2:
          codec = new Base16(urlSafe, policy);
          break;
        case 3:
          try {
            Hex.decodeHex(new String(input, java.nio.charset.StandardCharsets.ISO_8859_1));
            Hex.decodeHex(Hex.encodeHex(input));
          } catch (DecoderException e) {
            // invalid hex is an expected rejection
          }
          return;
        default:
          byte[] bits = BinaryCodec.fromAscii(input);
          byte[] back = BinaryCodec.toAsciiBytes(bits);
          BinaryCodec.toAsciiString(bits);
          BinaryCodec.fromAscii(new String(input, java.nio.charset.StandardCharsets.ISO_8859_1).toCharArray());
          if (back.length != bits.length * 8) {
            throw new IllegalStateException("BinaryCodec length mismatch");
          }
          return;
      }
    } catch (IllegalArgumentException e) {
      // invalid option combination (e.g. separator containing alphabet characters) is an expected rejection
      return;
    }

    Base64.isBase64(input);
    try {
      codec.decode(input);
    } catch (IllegalArgumentException e) {
      // STRICT policy rejects malformed trailing bits
    }

    // Round trip: encode then decode must give back the original bytes.
    byte[] encoded = codec.encode(input);
    byte[] decoded = codec.decode(encoded);
    if (!Arrays.equals(decoded, input)) {
      throw new IllegalStateException("round trip mismatch");
    }
  }
}
