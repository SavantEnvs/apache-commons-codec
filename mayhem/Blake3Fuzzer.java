import com.code_intelligence.jazzer.api.FuzzedDataProvider;

import org.apache.commons.codec.digest.Blake3;

/** Fuzzes Blake3: plain, keyed and key-derivation modes, chunked updates, variable-length output. */
public class Blake3Fuzzer {
  public static void fuzzerTestOneInput(FuzzedDataProvider data) {
    int mode = data.consumeInt(0, 2);
    Blake3 hasher;
    switch (mode) {
      case 0:
        hasher = Blake3.initHash();
        break;
      case 1:
        byte[] key = data.consumeBytes(32);
        if (key.length != 32) {
          return; // Blake3.initKeyedHash documents: "key is not 32 bytes" -> IllegalArgumentException
        }
        hasher = Blake3.initKeyedHash(key);
        break;
      default:
        hasher = Blake3.initKeyDerivationFunction(data.consumeBytes(data.consumeInt(0, 64)));
        break;
    }
    int outLen = data.consumeInt(0, 512);
    while (data.remainingBytes() > 0) {
      byte[] chunk = data.consumeBytes(data.consumeInt(0, 4096));
      hasher.update(chunk);
    }
    byte[] out = hasher.doFinalize(outLen);
    if (out.length != outLen) {
      throw new IllegalStateException("Blake3 output length mismatch");
    }
  }
}
