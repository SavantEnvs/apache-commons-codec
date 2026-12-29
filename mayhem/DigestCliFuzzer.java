import com.code_intelligence.jazzer.api.FuzzedDataProvider;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import org.apache.commons.codec.cli.Digest;
import org.apache.commons.codec.digest.MessageDigestAlgorithms;

/** Runs the Digest command line tool on a file holding the fuzz bytes, with a fuzzed algorithm. */
public class DigestCliFuzzer {
  static {
    // The tool prints each digest; silence it once (constant for every input).
    System.setOut(new PrintStream(new OutputStream() {
      @Override
      public void write(int b) {}

      @Override
      public void write(byte[] b, int off, int len) {}
    }));
  }

  public static void fuzzerTestOneInput(FuzzedDataProvider data) throws IOException {
    String[] algos = MessageDigestAlgorithms.values();
    String algo = data.consumeBoolean() ? algos[data.consumeInt(0, algos.length - 1)] : "*";
    byte[] content = data.consumeRemainingAsBytes();
    File f = File.createTempFile("digest", ".bin");
    try {
      Files.write(f.toPath(), content);
      Digest.main(new String[] {algo, f.getPath()});
    } finally {
      f.delete();
    }
  }
}
